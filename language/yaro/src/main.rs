use std::{collections::{BTreeMap, BTreeSet}, env, fs, process};

#[derive(Debug, Clone, PartialEq, Eq)]
enum Decl {
    Language(String),
    Companion(String),
    Trait { name: String, meaning: String },
    Crossbreed { name: String, parents: Vec<String> },
    Invariant { name: String, expression: String },
    Evolution { name: String, proposal: String },
}

#[derive(Debug, Clone, PartialEq, Eq)]
struct Program { declarations: Vec<Decl> }

fn quoted(s: &str) -> Result<String, String> {
    let s = s.trim();
    if !s.starts_with('"') || !s.ends_with('"') || s.len() < 2 {
        return Err("expected a double-quoted string".into());
    }
    Ok(s[1..s.len()-1].to_string())
}

fn identifier(s: &str) -> bool {
    !s.is_empty() && s.chars().all(|c| c.is_ascii_alphanumeric() || c == '_' || c == '-')
}

fn parse(source: &str) -> Result<Program, String> {
    let mut declarations = Vec::new();
    for (line_no, raw) in source.lines().enumerate() {
        let line = raw.trim();
        if line.is_empty() || line.starts_with('#') { continue; }
        let fail = |m: &str| format!("line {}: {}", line_no + 1, m);
        if let Some(v) = line.strip_prefix("language ") {
            if !v.starts_with("YARO/") { return Err(fail("language declaration must use YARO/version")); }
            declarations.push(Decl::Language(v.to_string()));
        } else if let Some(v) = line.strip_prefix("companion ") {
            if !identifier(v) { return Err(fail("invalid companion identifier")); }
            declarations.push(Decl::Companion(v.to_string()));
        } else if let Some(v) = line.strip_prefix("trait ") {
            let (name, meaning) = v.split_once(" means ").ok_or_else(|| fail("expected: trait NAME means \"meaning\""))?;
            if !identifier(name.trim()) { return Err(fail("invalid trait identifier")); }
            declarations.push(Decl::Trait { name: name.trim().into(), meaning: quoted(meaning).map_err(|e| fail(&e))? });
        } else if let Some(v) = line.strip_prefix("crossbreed ") {
            let (name, rhs) = v.split_once(" = ").ok_or_else(|| fail("expected: crossbreed NAME = PARENT + PARENT"))?;
            if !identifier(name.trim()) { return Err(fail("invalid crossbreed identifier")); }
            let parents: Vec<String> = rhs.split(" + ").map(|p| p.trim().to_string()).collect();
            if parents.len() < 2 || parents.iter().any(|p| !identifier(p)) { return Err(fail("crossbreed requires at least two valid parent identifiers")); }
            declarations.push(Decl::Crossbreed { name: name.trim().into(), parents });
        } else if let Some(v) = line.strip_prefix("invariant ") {
            let (name, expression) = v.split_once(" = ").ok_or_else(|| fail("expected: invariant NAME = \"expression\""))?;
            if !identifier(name.trim()) { return Err(fail("invalid invariant identifier")); }
            declarations.push(Decl::Invariant { name: name.trim().into(), expression: quoted(expression).map_err(|e| fail(&e))? });
        } else if let Some(v) = line.strip_prefix("evolution propose ") {
            let (name, proposal) = v.split_once(" = ").ok_or_else(|| fail("expected: evolution propose NAME = \"proposal\""))?;
            if !identifier(name.trim()) { return Err(fail("invalid proposal identifier")); }
            declarations.push(Decl::Evolution { name: name.trim().into(), proposal: quoted(proposal).map_err(|e| fail(&e))? });
        } else {
            return Err(fail("unknown statement; execution is never inferred"));
        }
    }
    validate(&declarations)?;
    Ok(Program { declarations })
}

fn validate(ds: &[Decl]) -> Result<(), String> {
    let mut names = BTreeSet::new();
    let mut traits = BTreeSet::new();
    let mut breeds = Vec::new();
    let mut languages = 0;
    for d in ds {
        let name = match d {
            Decl::Language(_) => { languages += 1; continue; }
            Decl::Companion(n) => n,
            Decl::Trait { name, .. } => { traits.insert(name.clone()); name }
            Decl::Crossbreed { name, parents } => { breeds.push((name.clone(), parents.clone())); name }
            Decl::Invariant { name, .. } => name,
            Decl::Evolution { name, .. } => name,
        };
        if !names.insert(name.clone()) { return Err(format!("duplicate declaration: {name}")); }
    }
    if languages != 1 { return Err("program must declare exactly one language version".into()); }
    for (name, parents) in breeds {
        for p in parents {
            if !traits.contains(&p) && !names.contains(&p) {
                return Err(format!("crossbreed {name} references unknown parent {p}"));
            }
        }
    }
    Ok(())
}

fn manifest(p: &Program) -> String {
    let mut out = String::from("YARO-MANIFEST/1\n");
    for d in &p.declarations {
        match d {
            Decl::Language(v) => out.push_str(&format!("language={v}\n")),
            Decl::Companion(n) => out.push_str(&format!("companion={n}\n")),
            Decl::Trait { name, meaning } => out.push_str(&format!("trait={name}|{meaning}\n")),
            Decl::Crossbreed { name, parents } => out.push_str(&format!("crossbreed={name}|{}\n", parents.join("+"))),
            Decl::Invariant { name, expression } => out.push_str(&format!("invariant={name}|{expression}\n")),
            Decl::Evolution { name, proposal } => out.push_str(&format!("proposal={name}|{proposal}\n")),
        }
    }
    out
}

fn main() {
    let args: Vec<String> = env::args().collect();
    if args.len() != 2 {
        eprintln!("usage: yaro <source.yaro>");
        process::exit(2);
    }
    let source = fs::read_to_string(&args[1]).unwrap_or_else(|e| { eprintln!("{e}"); process::exit(2) });
    match parse(&source) {
        Ok(program) => print!("{}", manifest(&program)),
        Err(error) => { eprintln!("YARO validation failed: {error}"); process::exit(1); }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    const SAMPLE: &str = r#"
language YARO/1
companion YARO-0001
trait memory means "preserve experience with provenance"
trait boundary means "protect consent and scope"
crossbreed YaroGlyph = memory + boundary
invariant byte_integrity = "all byte values round-trip without loss"
evolution propose semantic_growth = "new meanings require tests and signed approval"
"#;

    #[test] fn parses_yaro_and_crossbreed() { assert!(parse(SAMPLE).is_ok()); }
    #[test] fn rejects_unknown_parent() { let s = SAMPLE.replace("memory + boundary", "memory + absent"); assert!(parse(&s).unwrap_err().contains("unknown parent")); }
    #[test] fn rejects_duplicate_declarations() { let s = SAMPLE.replace("trait boundary", "trait memory"); assert!(parse(&s).unwrap_err().contains("duplicate")); }
    #[test] fn rejects_unapproved_executable_unknown_syntax() { assert!(parse("language YARO/1\nexecute shell \"rm -rf /\"").is_err()); }
    #[test] fn deterministic_manifest() { let p = parse(SAMPLE).unwrap(); assert_eq!(manifest(&p), manifest(&p)); }
}
