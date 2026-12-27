/** Ŷæṛö draft parser. Parses syntax to a source-spanned AST only; never evaluates input. */
const KEYWORDS = new Set(["type","gate","transform","let","on","measure","in","as","assert","return"]);
const SINGLE = new Set(["§","☆","k","∞","△","∴","↔","†","⊕","⊗","!","{","}","(",")","[","]",",",";",":","=","&","→"]);
function byteOffset(source, index) {
  return new TextEncoder().encode(source.slice(0, index)).length;
}
export function tokenizeYaero(source) {
  if (typeof source !== "string") throw new TypeError("source must be a string");
  const tokens = [];
  let i = 0;
  while (i < source.length) {
    const start = i, ch = source[i];
    if (/\s/u.test(ch)) { i++; continue; }
    if (ch === '"') {
      i++;
      let escaped = false, closed = false;
      while (i < source.length) {
        const c = source[i++];
        if (escaped) escaped = false;
        else if (c === "\\") escaped = true;
        else if (c === '"') { closed = true; break; }
      }
      if (!closed) throw new SyntaxError(`Unterminated string at byte ${byteOffset(source,start)}`);
      const raw = source.slice(start,i);
      try { JSON.parse(raw); } catch { throw new SyntaxError(`Invalid string at byte ${byteOffset(source,start)}`); }
      tokens.push({kind:"string",value:raw,start:byteOffset(source,start),end:byteOffset(source,i)});
      continue;
    }
    const number = source.slice(i).match(/^\d+/u);
    if (number) { i += number[0].length; tokens.push({kind:"number",value:number[0],start:byteOffset(source,start),end:byteOffset(source,i)}); continue; }
    const ident = source.slice(i).match(/^[\p{L}_][\p{L}\p{N}_]*/u);
    if (ident) { i += ident[0].length; tokens.push({kind:KEYWORDS.has(ident[0])?"keyword":"identifier",value:ident[0],start:byteOffset(source,start),end:byteOffset(source,i)}); continue; }
    const sym = [...SINGLE].find(s => source.startsWith(s,i));
    if (sym) { i += sym.length; tokens.push({kind:"symbol",value:sym,start:byteOffset(source,start),end:byteOffset(source,i)}); continue; }
    throw new SyntaxError(`Unexpected character ${JSON.stringify(ch)} at byte ${byteOffset(source,i)}`);
  }
  tokens.push({kind:"eof",value:"<eof>",start:byteOffset(source,source.length),end:byteOffset(source,source.length)});
  return tokens;
}
export function parseYaero(source) {
  const tokens = tokenizeYaero(source); let p = 0;
  const peek = () => tokens[p];
  const at = value => peek().value === value;
  const take = value => {
    const t = peek();
    if (value !== undefined && t.value !== value) throw new SyntaxError(`Expected ${value}, found ${t.value} at byte ${t.start}`);
    p++; return t;
  };
  const node = (type,start,end,fields={}) => ({type,span:{start,end},...fields});
  const parseType = () => {
    const name = take();
    if (!["identifier","keyword"].includes(name.kind)) throw new SyntaxError(`Expected type name at byte ${name.start}`);
    let args=[];
    if (at("[")) { take("["); args.push(parseExpression()); while(at(",")){take(",");args.push(parseExpression());} take("]"); }
    return node("Type",name.start,(tokens[p-1]||name).end,{name:name.value,args});
  };
  const parsePrimary = () => {
    const t=peek();
    if (at("†")) { take(); const value=parsePrimary(); return node("Inverse",t.start,value.span.end,{value}); }
    if (at("☆")||at("k")||at("∞")) { take(); return node("Literal",t.start,t.end,{value:t.value}); }
    if (t.kind==="number") {take();return node("Number",t.start,t.end,{value:Number(t.value)});}
    if (t.kind==="string") {take();return node("String",t.start,t.end,{value:JSON.parse(t.value)});}
    if (at("∴")) {take();const value=parsePrimary();return node("Derived",t.start,value.span.end,{value});}
    if (at("(")) {
      take(); const values=[parseExpression()];
      while(at(",")){take(",");values.push(parseExpression());}
      const end=take(")");
      return node(values.length===1?"Group":"Tuple",t.start,end.end,{values});
    }
    if (t.kind==="identifier"||t.kind==="keyword") {
      take(); let expr=node("Identifier",t.start,t.end,{name:t.value});
      for (;;) {
        if(at("(")){take();const args=[];if(!at(")")){args.push(parseExpression());while(at(",")){take(",");args.push(parseExpression());}}const end=take(")");expr=node("Call",expr.span.start,end.end,{callee:expr,args});}
        else if(at("[")){take();const indices=[parseExpression()];while(at(",")){take(",");indices.push(parseExpression());}const end=take("]");expr=node("Index",expr.span.start,end.end,{target:expr,indices});}
        else break;
      }
      return expr;
    }
    throw new SyntaxError(`Expected expression, found ${t.value} at byte ${t.start}`);
  };
  const precedence={"→":1,"&":2,"⊕":3,"⊗":4};
  const parseExpression=(min=1)=>{
    let left=parsePrimary();
    while(precedence[peek().value]>=min){
      const op=take(), right=parseExpression(precedence[op.value]+1);
      const kind={"→":"Transform","&":"Compose","⊕":"Superposition","⊗":"Tensor"}[op.value];
      left=node(kind,left.span.start,right.span.end,{left,right});
    }
    return left;
  };
  const parseStatement=()=>{
    const t=peek();
    if(at("§")){take();const name=take();if(name.kind!=="identifier")throw new SyntaxError(`Expected scope name at byte ${name.start}`);take("{");const body=[];while(!at("}")){if(peek().kind==="eof")throw new SyntaxError("Unclosed scope");body.push(parseStatement());}const end=take("}");return node("Scope",t.start,end.end,{name:name.value,body});}
    if(at("type")){take();const name=take();take("=");const value=parseType();const end=take(";");return node("TypeDeclaration",t.start,end.end,{name:name.value,value});}
    if(at("let")){take();const name=take();if(name.kind!=="identifier")throw new SyntaxError(`Expected binding name at byte ${name.start}`);take(":");const valueType=parseType();take("=");const value=parseExpression();const end=take(";");return node("Let",t.start,end.end,{name:name.value,valueType,value});}
    if(at("assert")){take();const value=parseExpression();const end=take(";");return node("Assert",t.start,end.end,{value});}
    if(at("return")){take();const value=parseExpression();const end=take(";");return node("Return",t.start,end.end,{value});}
    if(at("!")){take();const effects=[take().value];while(at(",")){take(",");effects.push(take().value);}const end=take(";");return node("Effect",t.start,end.end,{effects});}
    if(at("measure")){take();const value=parseExpression();take("in");const basis=take();take("as");const binding=take();take("!");const effect=take();const end=take(";");if(effect.value!=="measurement")throw new SyntaxError(`Measurement must declare measurement effect at byte ${effect.start}`);return node("Measure",t.start,end.end,{value,basis:basis.value,binding:binding.value,effect:effect.value,irreversible:true});}
    const value=parseExpression();
    if(at("on")){take();const target=parseExpression();const end=take(";");return node("Apply",t.start,end.end,{operation:value,target});}
    const end=take(";");return node("ExpressionStatement",t.start,end.end,{value});
  };
  const body=[];while(peek().kind!=="eof")body.push(parseStatement());
  return {type:"Program",grammar:"yaero-0.2-draft",sourceBytes:byteOffset(source,source.length),body};
}
