import { createHash } from "node:crypto";
import { parseYaero } from "./parser.mjs";

const SELF_INVERSE = new Set(["H","X","Y","Z","CNOT","SWAP"]);
const GATE_ARITY = Object.freeze({H:1,X:1,Y:1,Z:1,CNOT:2,SWAP:2});
const EFFECTS = new Set(["measurement","io","randomness","external"]);
const fail = (code,message,span=null) => ({code,message,span});
const spanOf = n => n?.span ?? null;
const canonical = value => {
  if (Array.isArray(value)) return value.map(canonical);
  if (value && typeof value === "object") {
    return Object.fromEntries(Object.keys(value).sort().map(k => [k,canonical(value[k])]));
  }
  return value;
};
export function canonicalSerialize(value) {
  return JSON.stringify(canonical(value));
}
export function digest(value) {
  return createHash("sha256").update(typeof value === "string" ? value : canonicalSerialize(value),"utf8").digest("hex");
}
function typeName(type) {
  if (!type) return "Unknown";
  if (type.type === "Type") return type.name + (type.args?.length ? "[" + type.args.map(typeName).join(",") + "]" : "");
  if (type.type === "Identifier") return type.name;
  if (type.type === "Number") return String(type.value);
  if (type.type === "Index") return typeName(type.target) + "[" + type.indices.map(typeName).join(",") + "]";
  if (type.type === "Call") return typeName(type.callee) + "(" + type.args.map(typeName).join(",") + ")";
  return type.type;
}
function parseDeclaredType(astType) {
  const name = astType?.name;
  const arg = astType?.args?.[0];
  if (["Qubit","ClassicalBit","Amplitude","Probability","Unknown","Missing","Zero","One","Boolean"].includes(name)) return {kind:name};
  if (name === "Register") {
    const size = Number(arg?.value);
    if (!Number.isSafeInteger(size) || size < 1) return {kind:"Invalid",reason:"Register size must be a positive integer"};
    return {kind:"Register",qubits:size};
  }
  if (name === "State") return arg?.type === "Index" && arg.target?.name === "Register" ? {kind:"State",of:"Register",qubits:Number(arg.indices[0]?.value)} : {kind:"State",of:typeName(arg)};
  if (name === "Density") return {kind:"Density",of:typeName(arg)};
  return {kind:"Named",name:name ?? "Unknown"};
}
function sameType(a,b) { return canonicalSerialize(a) === canonicalSerialize(b); }
function infer(expr,env,diagnostics) {
  if (!expr) return {kind:"Unknown"};
  switch (expr.type) {
    case "Number": return {kind:"Integer"};
    case "String": return {kind:"String"};
    case "Literal": return expr.value === "☆" ? {kind:"Zero"} : expr.value === "k" ? {kind:"One"} : {kind:"Continuation"};
    case "Identifier": {
      const value=env.get(expr.name);
      if (!value) diagnostics.push(fail("E_UNBOUND", "Unbound identifier: "+expr.name,spanOf(expr)));
      return value ?? {kind:"Unknown"};
    }
    case "Index": {
      if (expr.target?.type === "Identifier" && ["zero_state","basis_state"].includes(expr.target.name)) {
        const n=expr.indices.length===1 ? expr.indices[0]?.value : null;
        if (!Number.isSafeInteger(n)||n<1) diagnostics.push(fail("E_STATE_DIMENSION","State constructor requires a positive integer register size",spanOf(expr)));
        return {kind:"State",of:"Register",qubits:Number.isSafeInteger(n)?n:null};
      }
      const base=infer(expr.target,env,diagnostics);
      const indices=expr.indices.map(x=>infer(x,env,diagnostics));
      if (base.kind !== "Register") diagnostics.push(fail("E_INDEX_TYPE","Only a Register can be indexed",spanOf(expr)));
      if (indices.length !== 1 && indices.length !== 2) diagnostics.push(fail("E_INDEX_ARITY","Register indexing accepts one or two indices",spanOf(expr)));
      for (const ix of indices) if (ix.kind !== "Integer") diagnostics.push(fail("E_INDEX_INTEGER","Register indices must be integers",spanOf(expr)));
      return indices.length === 2 ? {kind:"QubitTuple",arity:2} : {kind:"Qubit"};
    }
    case "Call": {
      const callee=expr.callee?.name;
      if (callee === "zero_state" || callee === "basis_state") {
        const n=expr.args[0]?.value;
        if (!Number.isSafeInteger(n)||n<1) diagnostics.push(fail("E_STATE_DIMENSION","State constructor requires a positive integer register size",spanOf(expr)));
        return {kind:"State",of:"Register",qubits:Number.isSafeInteger(n)?n:null};
      }
      if (callee === "normalized") return {kind:"Boolean"};
      diagnostics.push(fail("E_CALL_UNKNOWN","No typed function declaration for call: "+(callee ?? "<expression>"),spanOf(expr)));
      return {kind:"Unknown"};
    }
    case "Inverse": {
      if (expr.value?.type !== "Identifier" || !SELF_INVERSE.has(expr.value.name)) {
        diagnostics.push(fail("E_INVERSE_UNPROVEN","Inverse requires a registered operation with a verified inverse contract",spanOf(expr)));
        return {kind:"Unknown"};
      }
      return {kind:"Gate",name:expr.value.name,arity:GATE_ARITY[expr.value.name],inverse:true};
    }
    case "Superposition": {
      const a=infer(expr.left,env,diagnostics),b=infer(expr.right,env,diagnostics);
      if (a.kind!=="State"||b.kind!=="State"||a.of!==b.of||a.qubits!==b.qubits) diagnostics.push(fail("E_SUPERPOSITION_TYPE","Superposition operands must be states over the same register space",spanOf(expr)));
      return {kind:"State",of:a.of??"Unknown",qubits:a.qubits??null};
    }
    case "Tensor": {
      const a=infer(expr.left,env,diagnostics),b=infer(expr.right,env,diagnostics);
      if (a.kind!=="State"||b.kind!=="State") diagnostics.push(fail("E_TENSOR_TYPE","Tensor operands must be quantum states",spanOf(expr)));
      return {kind:"State",of:"Tensor",qubits:(a.qubits??0)+(b.qubits??0)};
    }
    case "Group": return infer(expr.values[0],env,diagnostics);
    case "Tuple": return {kind:"Tuple",items:expr.values.map(x=>infer(x,env,diagnostics))};
    case "Derived": return infer(expr.value,env,diagnostics);
    default:
      diagnostics.push(fail("E_EXPR_UNSUPPORTED","Unsupported expression node: "+expr.type,spanOf(expr)));
      return {kind:"Unknown"};
  }
}
function lowerStatement(stmt,env,diagnostics,options) {
  switch(stmt.type) {
    case "Scope": {
      const local=new Map(env), body=[];
      for(const child of stmt.body) body.push(...lowerStatement(child,local,diagnostics,options));
      return [{kind:"Scope",name:stmt.name,body,sourceSpan:spanOf(stmt)}];
    }
    case "Let": {
      const declared=parseDeclaredType(stmt.valueType);
      if(declared.kind==="Invalid") diagnostics.push(fail("E_TYPE_DECLARATION",declared.reason,spanOf(stmt)));
      const actual=infer(stmt.value,env,diagnostics);
      const compatible=sameType(declared,actual) ||
        (declared.kind==="Register"&&actual.kind==="State"&&actual.of==="Register"&&declared.qubits===actual.qubits) ||
        (declared.kind==="State"&&actual.kind==="State"&&declared.of==="Register["+actual.qubits+"]");
      if(!compatible && declared.kind!=="Invalid") diagnostics.push(fail("E_TYPE_MISMATCH","Binding "+stmt.name+" declares "+typeName(stmt.valueType)+" but expression has type "+actual.kind,spanOf(stmt)));
      env.set(stmt.name,declared);
      return [{kind:"Bind",name:stmt.name,valueType:declared,value:lowerExpression(stmt.value),sourceSpan:spanOf(stmt)}];
    }
    case "Apply": {
      const op=stmt.operation?.name ?? stmt.operation?.value?.name;
      const targetType=infer(stmt.target,env,diagnostics);
      if (stmt.operation?.type === "Inverse") infer(stmt.operation,env,diagnostics);
      const arity=GATE_ARITY[op];
      if (!arity) diagnostics.push(fail("E_GATE_UNREGISTERED","Gate has no registered semantic contract: "+(op??"<expression>"),spanOf(stmt)));
      if (arity===1 && targetType.kind!=="Qubit") diagnostics.push(fail("E_GATE_TARGET","Single-qubit gate requires one indexed qubit",spanOf(stmt.target)));
      if (arity===2 && targetType.kind!=="QubitTuple") diagnostics.push(fail("E_GATE_TARGET","Two-qubit gate requires an ordered pair of indexed qubits",spanOf(stmt.target)));
      return [{kind:"ApplyGate",gate:op??null,targets:lowerExpression(stmt.target),inverse:stmt.operation?.type==="Inverse",unitary:true,effect:"pure",sourceSpan:spanOf(stmt)}];
    }
    case "Measure": {
      const input=infer(stmt.value,env,diagnostics);
      if (!["Register","State"].includes(input.kind)) diagnostics.push(fail("E_MEASURE_TYPE","Measurement requires a quantum register or state",spanOf(stmt.value)));
      if (input.qubits && input.qubits>options.maxQubits) diagnostics.push(fail("E_RESOURCE_LIMIT","Measurement exceeds configured qubit limit",spanOf(stmt)));
      env.set(stmt.binding,{kind:"ClassicalBit"});
      return [{kind:"Measure",input:lowerExpression(stmt.value),basis:stmt.basis,bind:stmt.binding,effects:["measurement"],reversible:false,sourceSpan:spanOf(stmt)}];
    }
    case "Assert": {
      const t=infer(stmt.value,env,diagnostics);
      if (t.kind!=="Boolean"&&stmt.value.type!=="Call") diagnostics.push(fail("E_ASSERT_TYPE","Assertion expression must be boolean",spanOf(stmt)));
      return [{kind:"Assert",value:lowerExpression(stmt.value),sourceSpan:spanOf(stmt)}];
    }
    case "Effect": {
      for(const e of stmt.effects) if(!EFFECTS.has(e)) diagnostics.push(fail("E_EFFECT_UNKNOWN","Unknown effect: "+e,spanOf(stmt)));
      return [{kind:"EffectBarrier",effects:stmt.effects,sourceSpan:spanOf(stmt)}];
    }
    case "Return": return [{kind:"Return",value:lowerExpression(stmt.value),sourceSpan:spanOf(stmt)}];
    case "ExpressionStatement": return [{kind:"Expression",value:lowerExpression(stmt.value),sourceSpan:spanOf(stmt)}];
    default:
      diagnostics.push(fail("E_STMT_UNSUPPORTED","Unsupported statement: "+stmt.type,spanOf(stmt)));
      return [{kind:"Opaque",syntaxKind:stmt.type,sourceSpan:spanOf(stmt)}];
  }
}
function lowerExpression(expr) {
  if (!expr) return null;
  const out={kind:expr.type,sourceSpan:spanOf(expr)};
  for(const key of ["name","value","values","left","right","callee","args","target","indices"]) if(expr[key]!==undefined) {
    const v=expr[key];
    out[key]=Array.isArray(v)?v.map(x=>x?.type?lowerExpression(x):x):v?.type?lowerExpression(v):v;
  }
  return out;
}
function semanticKey(value) {
  if (Array.isArray(value)) return value.map(semanticKey);
  if (value && typeof value === "object") return Object.fromEntries(Object.keys(value).filter(k=>k!=="sourceSpan").sort().map(k=>[k,semanticKey(value[k])]));
  return value;
}
export function optimizeReversible(ir) {
  const diagnostics=[], optimized=[];
  for(const node of ir.body) {
    if (node.kind === "Scope") {
      const nested=optimizeReversible({ ...ir, body:node.body });
      diagnostics.push(...nested.optimization.diagnostics);
      optimized.push({ ...node, body:nested.body });
      continue;
    }
    const prev=optimized[optimized.length-1];
    if(node.kind==="ApplyGate"&&prev?.kind==="ApplyGate"&&node.gate===prev.gate&&SELF_INVERSE.has(node.gate)&&canonicalSerialize(semanticKey(node.targets))===canonicalSerialize(semanticKey(prev.targets))&&!node.inverse&&!prev.inverse) {
      optimized.pop();
      diagnostics.push({code:"O_SELF_INVERSE_CANCEL",message:"Removed adjacent verified self-inverse gate pair",sourceSpans:[prev.sourceSpan,node.sourceSpan]});
    } else optimized.push(node);
  }
  return {...ir,body:optimized,optimization:{rules:["adjacent-self-inverse-cancellation"],diagnostics}};
}
export function compileYaero(source,options={}) {
  const settings={maxQubits:options.maxQubits??12};
  if(!Number.isSafeInteger(settings.maxQubits)||settings.maxQubits<1||settings.maxQubits>20) throw new RangeError("maxQubits must be an integer from 1 through 20");
  const ast=parseYaero(source), diagnostics=[],env=new Map();
  const body=[];
  for(const stmt of ast.body) body.push(...lowerStatement(stmt,env,diagnostics,settings));
  const ir={irVersion:"yaero-ir/0.1",grammar:ast.grammar,source:{sha256:digest(source),byteLength:ast.sourceBytes},limits:settings,body};
  const optimized=optimizeReversible(ir);
  return {ir:optimized,diagnostics,valid:diagnostics.length===0,canonical:canonicalSerialize(optimized),irSha256:digest(optimized)};
}
