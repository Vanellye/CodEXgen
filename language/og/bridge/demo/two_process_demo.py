#!/usr/bin/env python3
"""SQEIB two-process socket demo (Stage 2).

Spawns endpoint-B (server) and endpoint-A (client) as separate
processes; packets cross a real localhost socket (the classical
channel), each endpoint persists its lineage append-only in its
own SQLite store, one packet is deliberately tampered in flight
and must be rejected + logged, never dropped.

Run:  python3 demo/two_process_demo.py [db-dir]
Exit code 0 iff the client reports DEMO-OK.

HONEST LABELS: entangled pair = exact statevector simulation
(shared pair_id+seed replicates joint outcomes across processes —
simulation centralisation, stated plainly); socket carries the
payload; correlation tag is not authentication.
"""
from __future__ import annotations

import subprocess
import sys
import tempfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from sqeib.quarantine import assert_bridge_not_quarantined

HERE = Path(__file__).resolve().parent


def main() -> int:
    assert_bridge_not_quarantined('SQEIB two-process demo startup')
    db_dir = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(
        tempfile.mkdtemp(prefix="sqeib-demo-"))
    print(f"db-dir: {db_dir}")
    server = subprocess.Popen(
        [sys.executable, str(HERE / "endpoint_node.py"), "server",
         "--db-dir", str(db_dir)],
        stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    try:
        port_line = server.stdout.readline().strip()
        assert port_line.startswith("PORT "), port_line
        port = int(port_line.split()[1])
        print(f"endpoint-B listening on 127.0.0.1:{port}")
        client = subprocess.run(
            [sys.executable, str(HERE / "endpoint_node.py"), "client",
             "--db-dir", str(db_dir), "--port", str(port)],
            capture_output=True, text=True, timeout=60)
        print(client.stdout, end="")
        if client.stderr:
            print(client.stderr, end="", file=sys.stderr)
        server_out, _ = server.communicate(timeout=30)
        print("--- endpoint-B log ---")
        print(server_out, end="")
        return client.returncode
    finally:
        if server.poll() is None:
            server.kill()


if __name__ == "__main__":
    raise SystemExit(main())
