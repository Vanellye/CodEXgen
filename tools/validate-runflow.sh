#!/usr/bin/env bash
set -euo pipefail

protocol="docs/ERIA-RUNFLOW-OPERATING-PROTOCOL.md"
test -s "$protocol"

required_sections=(
  "## Canonical cycle"
  "## State model"
  "## Automated validation"
  "## Evidence and origin discipline"
  "## Stop and recovery rules"
)
for section in "${required_sections[@]}"; do
  grep -Fq "$section" "$protocol" || {
    echo "Missing Runflow section: $section" >&2
    exit 1
  }
done

required_states=(
  "DRAFT"
  "READY"
  "AUTHORIZED"
  "RUNNING"
  "BLOCKED"
  "UNRESOLVED"
  "REVIEW"
  "RECOVERY-REQUIRED"
  "RECOVERED"
  "COMPLETE"
  "LEARNED"
)
for state in "${required_states[@]}"; do
  grep -Fq "**$state**" "$protocol" || {
    echo "Missing Runflow state: $state" >&2
    exit 1
  }
done

grep -Fq "does not grant repository, account, or external-system permissions" "$protocol"
grep -Fq "does not start execution of any pending task" "$protocol"

echo "Runflow contract validation passed."
