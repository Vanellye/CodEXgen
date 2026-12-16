#!/usr/bin/env python3
"""Kill-restart test worker: transmit state-0..state-(N-1) durably.

Resumes from whatever the on-disk lineage already holds (recovery
reconciles A from B on open), prints progress per packet, sleeps
briefly between packets so the parent test can SIGKILL it
mid-sequence. Payload for index i is always b"state-i", so the
final lineage is fully determined regardless of where kills land.
"""
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from sqeib.store import DurableBridge


def main() -> int:
    db_dir, total = sys.argv[1], int(sys.argv[2])
    bridge = DurableBridge(db_dir)
    start = len(bridge.b.accepted)
    print(f"RESUME accepted={start} reconciled={bridge.reconciled}", flush=True)
    for i in range(start, total):
        _, accepted, reason = bridge.transmit(f"state-{i}".encode())
        print(f"TX {i} accepted={accepted} {reason}", flush=True)
        if not accepted:
            return 1
        time.sleep(0.05)
    print(f"DONE accepted={len(bridge.b.accepted)} head={bridge.b.head}",
          flush=True)
    bridge.close()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
