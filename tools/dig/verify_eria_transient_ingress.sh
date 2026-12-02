#!/usr/bin/env bash
set -euo pipefail

source_file="app/src/main/java/com/vanellye/eria/research/LosslessTransientIngress.kt"
test_file="app/src/test/java/com/vanellye/eria/research/LosslessTransientIngressTest.kt"

test -s "$source_file"
test -s "$test_file"

grep -Fq "interface TransientAppendOnlyJournal" "$source_file"
grep -Fq "fun appendAndSync(point: TransientPoint)" "$source_file"
grep -Fq "journal.appendAndSync(point)" "$source_file"
grep -Fq "point.eventIndex != last + 1L" "$source_file"
grep -Fq "lastAcceptedEventIndex = maxOf" "$source_file"

grep -Fq "gapAppliesBackpressureInsteadOfSkippingAnEvent" "$test_file"
grep -Fq "failedDurableWriteLeavesCursorReadyForRetry" "$test_file"
grep -Fq "identicalRetryIsIdempotentAndConflictingDuplicateIsNotOverwritten" "$test_file"
grep -Fq "restoresCursorFromJournalAndRejectsRegression" "$test_file"
grep -Fq "rejectsInvalidProvenanceAndNonFiniteValuesBeforeStorage" "$test_file"

echo "DIG.tool inspection: PASS (append-only journal boundary, contiguous sequencing, retry, idempotency, cursor recovery, provenance guards)"
echo "Scope: static contract inspection only; persistence guarantees require a concrete journal adapter and storage-level tests."
