"""Fail-closed Gate C quarantine for SQEIB network endpoints.

Historical packet formats, stores, and test fixtures are retained.
No environment variable, request, key, or handshake can override this.
"""
from types import MappingProxyType


GATE_C_QUARANTINE = MappingProxyType({
    "policy_id": "GATE-C-QUARANTINE-2026-12-16",
    "frozen": True,
    "mode": "DENY_ALL_NETWORK_HANDSHAKES",
    "blocked_surfaces": (
        "sqeib-tcp-endpoint-server",
        "sqeib-tcp-endpoint-client",
        "peer-sync-handshake",
        "packet-transmission",
        "gateway-ingress-egress",
        "cross-track-adapters",
    ),
    "preserved": ("source-history", "lineage-stores", "keys-as-evidence",
                  "test-fixtures", "audit-records"),
})


class GateCQuarantined(RuntimeError):
    """Raised before any quarantined network endpoint is created."""

    code = "GATE_C_QUARANTINED"


def assert_bridge_not_quarantined(surface="SQEIB network endpoint"):
    raise GateCQuarantined(
        f"{GATE_C_QUARANTINE['policy_id']}: {surface} is frozen."
    )
