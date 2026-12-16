#!/data/data/com.termux/files/usr/bin/bash
# Ɣơ integration verification helper.
# Read-only: runs existing tests and reports unavailable runtimes; changes no source files.
set -u

ROOT="${GHO_REPO_ROOT:-$(pwd)}"
STRICT="${GHO_STRICT:-0}"
FAIL=0
SKIP=0

say() { printf '%s\n' "$*"; }
need_file() {
  if [ -f "$ROOT/$1" ]; then
    say "PASS file: $1"
  else
    say "MISSING file: $1"
    FAIL=$((FAIL + 1))
  fi
}
run_if_available() {
  label="$1"; command_name="$2"; shift 2
  if command -v "$command_name" >/dev/null 2>&1; then
    say "RUN: $label"
    (cd "$ROOT" && "$@")
    status=$?
    if [ "$status" -eq 0 ]; then
      say "PASS: $label"
    else
      say "FAIL: $label (exit $status)"
      FAIL=$((FAIL + 1))
    fi
  else
    say "SKIP: $label (missing command: $command_name)"
    SKIP=$((SKIP + 1))
    if [ "$STRICT" = "1" ]; then FAIL=$((FAIL + 1)); fi
  fi
}

say "Ɣơ integration verification — read-only"
say "Root: $ROOT"
say "Contract: gho-cross-integration/0.1"
say "No source files, fixtures, credentials, or network settings will be changed."

need_file "integration/gho/manifest.json"
need_file "docs/GHO-CROSS-INTEGRATION-CONTRACT-v0.1.md"
need_file "test-vectors/pantheon-byte-vectors.tsv"
need_file "test-vectors/yoro-star-v2.tsv"

if [ -f "$ROOT/integration/gho/manifest.json" ]; then
  if command -v python3 >/dev/null 2>&1; then
    python3 - "$ROOT/integration/gho/manifest.json" <<'PY'
import json, sys
with open(sys.argv[1], "r", encoding="utf-8") as f:
    data = json.load(f)
assert data.get("contract") == "gho-cross-integration/0.1"
assert data.get("invariants", {}).get("source_bytes_immutable") is True
assert data.get("invariants", {}).get("unknown_profile_fails_closed") is True
print("PASS: manifest structure and required invariants")
PY
    status=$?
    if [ "$status" -ne 0 ]; then FAIL=$((FAIL + 1)); fi
  else
    say "SKIP: manifest JSON validation (missing python3)"
    SKIP=$((SKIP + 1))
    if [ "$STRICT" = "1" ]; then FAIL=$((FAIL + 1)); fi
  fi
fi

if [ -f "$ROOT/pantheon/run-contract-tests.sh" ]; then
  run_if_available "Pantheon C contract suite" bash bash pantheon/run-contract-tests.sh
else
  say "SKIP: Pantheon C contract suite (script not present)"
  SKIP=$((SKIP + 1))
fi

if [ -f "$ROOT/codecs/javascript/pantheon-byte-codec.test.mjs" ]; then
  run_if_available "JavaScript codec and parser suites" node node --test \
    language/javascript/yoro-open-parser.test.mjs \
    tests/yoro-positive-possibility.test.mjs \
    codecs/javascript/pantheon-byte-codec.test.mjs \
    migration/pantheon-rotation.test.mjs
else
  say "SKIP: JavaScript codec suite (test file not present)"
  SKIP=$((SKIP + 1))
fi

if [ -d "$ROOT/codecs/python" ]; then
  run_if_available "Python codec suites" python3 python3 -m unittest discover \
    -s codecs/python -p 'test_*.py' -v
else
  say "SKIP: Python codec suite (directory not present)"
  SKIP=$((SKIP + 1))
fi

if [ -f "$ROOT/codecs/kotlin/PantheonCodecConformance.kt" ]; then
  if command -v kotlinc >/dev/null 2>&1 && command -v java >/dev/null 2>&1; then
    say "RUN: Kotlin shared conformance suite"
    (cd "$ROOT" && kotlinc codecs/kotlin/PantheonByteCodec.kt \
      codecs/kotlin/PantheonCodecConformance.kt -include-runtime \
      -d "${TMPDIR:-/tmp}/pantheon-vectors.jar" && \
      java -jar "${TMPDIR:-/tmp}/pantheon-vectors.jar" \
      test-vectors/pantheon-byte-vectors.tsv test-vectors/yoro-star-v2.tsv)
    status=$?
    if [ "$status" -eq 0 ]; then say "PASS: Kotlin shared conformance suite"
    else say "FAIL: Kotlin shared conformance suite (exit $status)"; FAIL=$((FAIL + 1)); fi
  else
    say "SKIP: Kotlin suite (kotlinc/java unavailable)"
    SKIP=$((SKIP + 1))
    if [ "$STRICT" = "1" ]; then FAIL=$((FAIL + 1)); fi
  fi
else
  say "SKIP: Kotlin suite (conformance source not present)"
  SKIP=$((SKIP + 1))
fi

say "Summary: failures=$FAIL skipped=$SKIP"
if [ "$FAIL" -ne 0 ]; then
  say "RESULT: HOLD — do not declare this runtime conformant."
  exit 1
fi
say "RESULT: local checks completed; skipped suites remain unverified."
say "This report does not prove deployment or live network integration."
exit 0
