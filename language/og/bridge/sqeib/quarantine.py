"""Fail-closed Gate C quarantine for every SQEIB bridge route."""
from types import MappingProxyType

GATE_C_QUARANTINE = MappingProxyType({
    "policy_id": "GATE-C-QUARANTINE-2026-12-16",
    "frozen": True,
    "mode": "DENY_ALL_NETWORK_HANDSHAKES_AND_BRIDGE_TRANSMISSION",
    "blocked_surfaces": (
        "in-memory-bridge-transmission",
        "durable-bridge-construction",
        "durable-bridge-transmission",
        "tcp-endpoint-server",
        "tcp-endpoint-client",
        "peer-sync-handshake",
        "gateway-ingress-egress",
    ),
    "preserved": ("source-history", "lineage-stores", "keys", "test-fixtures"),
})

class GateCQuarantined(RuntimeError):
    code = "GATE_C_QUARANTINED"

def assert_bridge_not_quarantined(surface="SQEIB bridge"):
    raise GateCQuarantined(
        GATE_C_QUARANTINE["policy_id"] + ": " + surface + " is frozen."
    )
