"""Strict v0.1 symbolic-data envelope validation; codec formats remain unchanged."""
from __future__ import annotations

import hashlib
import re
from datetime import datetime
from typing import Any, Mapping

from language.og.reference.og_codec import decode as decode_og0
from language.og.python.yoro_star_codec import decode_bytes as decode_yoro2

MAX_BYTES = 1_000_000
TOP_LEVEL_KEYS = {
    "track", "unit_id", "format_id", "format_version", "payload_kind",
    "byte_length", "encoded_payload", "integrity_digest", "provenance",
}
PROVENANCE_KEYS = {"source", "created_at", "adapter"}
ID_RE = re.compile(r"^[A-Za-z0-9][A-Za-z0-9._:-]{0,127}$")
DIGEST_RE = re.compile(r"^sha256:[a-f0-9]{64}$")


class SymbolicParticleError(ValueError):
    """Raised when an envelope is malformed or fails integrity validation."""


def decode_envelope(envelope: Mapping[str, Any]) -> bytes:
    """Validate metadata, decode the declared immutable profile, and verify SHA-256."""
    if not isinstance(envelope, Mapping) or set(envelope) != TOP_LEVEL_KEYS:
        raise SymbolicParticleError("Envelope keys are missing or unknown")
    if envelope["track"] != "symbolic-data":
        raise SymbolicParticleError("Wrong track discriminator")
    if not isinstance(envelope["unit_id"], str) or not ID_RE.fullmatch(envelope["unit_id"]):
        raise SymbolicParticleError("Invalid unit_id")
    if envelope["format_id"] not in ("OG/0", "Ɣơ/2"):
        raise SymbolicParticleError("Unsupported or unresolved format profile")
    expected_version = {"OG/0": "0.1", "Ɣơ/2": "2"}[envelope["format_id"]]
    if envelope["format_version"] != expected_version:
        raise SymbolicParticleError("Profile version mismatch")
    if envelope["payload_kind"] not in ("bytes", "utf-8"):
        raise SymbolicParticleError("Unsupported payload_kind")
    length = envelope["byte_length"]
    if isinstance(length, bool) or not isinstance(length, int) or not 0 <= length <= MAX_BYTES:
        raise SymbolicParticleError("byte_length outside permitted bounds")
    encoded = envelope["encoded_payload"]
    if not isinstance(encoded, str) or len(encoded) > MAX_BYTES * 8:
        raise SymbolicParticleError("encoded_payload invalid or too large")
    digest = envelope["integrity_digest"]
    if not isinstance(digest, str) or not DIGEST_RE.fullmatch(digest):
        raise SymbolicParticleError("Invalid integrity digest")
    provenance = envelope["provenance"]
    if not isinstance(provenance, Mapping) or set(provenance) != PROVENANCE_KEYS:
        raise SymbolicParticleError("Provenance is incomplete or contains unknown fields")
    if any(not isinstance(provenance[k], str) or not provenance[k].strip() for k in PROVENANCE_KEYS):
        raise SymbolicParticleError("Provenance values must be non-empty strings")
    try:
        timestamp = datetime.fromisoformat(provenance["created_at"].replace("Z", "+00:00"))
        if timestamp.tzinfo is None:
            raise ValueError("timezone required")
    except ValueError as exc:
        raise SymbolicParticleError("created_at must be an ISO-8601 timestamp with timezone") from exc

    try:
        if envelope["format_id"] == "OG/0":
            raw = decode_og0(encoded)
        else:
            raw = bytes(decode_yoro2(encoded))
    except Exception as exc:
        raise SymbolicParticleError("Codec rejected encoded_payload") from exc
    if len(raw) != length:
        raise SymbolicParticleError("Decoded byte length mismatch")
    if envelope["payload_kind"] == "utf-8":
        try:
            raw.decode("utf-8", errors="strict")
        except UnicodeDecodeError as exc:
            raise SymbolicParticleError("Payload is not valid UTF-8") from exc
    actual = "sha256:" + hashlib.sha256(raw).hexdigest()
    if actual != digest:
        raise SymbolicParticleError("Integrity digest mismatch")
    return raw
