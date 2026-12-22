"""Reversible polyform exchange primitives for Ɣơ.

All transforms are explicit, lossless, and profile-scoped. This module does not
hide execution, discover networks, or provide encryption. HMAC authenticates an
envelope when the caller supplies an external secret key.
"""
from __future__ import annotations

from dataclasses import dataclass
import hashlib
import hmac
from typing import Iterable, Sequence


PROFILE = "yoro-polyform-exchange/0.1"
MAX_BYTES = 1_000_000


class PolyformError(ValueError):
    """Invalid, lossy, unauthenticated, or incompatible polyform data."""


@dataclass(frozen=True)
class Polyform:
    profile: str
    operation: str
    payload: bytes
    source_length: int
    source_sha256: str
    # output position -> original source position
    order: tuple[int, ...]
    # Optional HMAC-SHA256, calculated over all preceding fields.
    authentication: str | None = None


def _digest(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def _validate_order(order: Sequence[int], length: int) -> tuple[int, ...]:
    result = tuple(order)
    if len(result) != length or any(type(i) is not int for i in result):
        raise PolyformError("order must contain one integer position per byte")
    if set(result) != set(range(length)):
        raise PolyformError("order must be a complete, duplicate-free permutation")
    return result


def _auth_message(value: Polyform) -> bytes:
    fields = (
        value.profile,
        value.operation,
        str(value.source_length),
        value.source_sha256,
        ",".join(map(str, value.order)),
        value.payload.hex(),
    )
    return "\n".join(fields).encode("ascii")


def _authenticate(value: Polyform, key: bytes | None) -> Polyform:
    if key is None:
        return value
    if not isinstance(key, bytes) or len(key) < 32:
        raise PolyformError("authentication key must contain at least 32 bytes")
    tag = hmac.new(key, _auth_message(value), hashlib.sha256).hexdigest()
    return Polyform(
        value.profile, value.operation, value.payload, value.source_length,
        value.source_sha256, value.order, tag,
    )


def permute(data: bytes, order: Sequence[int], *, key: bytes | None = None) -> Polyform:
    """Anagram/reorder bytes while retaining an explicit inverse permutation."""
    if not isinstance(data, bytes):
        raise TypeError("data must be bytes")
    if len(data) > MAX_BYTES:
        raise PolyformError("source exceeds maximum size")
    positions = _validate_order(order, len(data))
    raw = Polyform(PROFILE, "permute", bytes(data[i] for i in positions),
                   len(data), _digest(data), positions)
    return _authenticate(raw, key)


def reverse(data: bytes, *, key: bytes | None = None) -> Polyform:
    return permute(data, tuple(range(len(data) - 1, -1, -1)), key=key)


def flip_bits(data: bytes, *, key: bytes | None = None) -> Polyform:
    """Bitwise complement each byte; applying flip_bits to the payload restores it."""
    if not isinstance(data, bytes):
        raise TypeError("data must be bytes")
    if len(data) > MAX_BYTES:
        raise PolyformError("source exceeds maximum size")
    raw = Polyform(PROFILE, "flip-bits", bytes(byte ^ 0xFF for byte in data),
                   len(data), _digest(data), tuple(range(len(data))))
    return _authenticate(raw, key)


def intertwine(parts: Sequence[bytes], *, key: bytes | None = None) -> tuple[Polyform, ...]:
    """Create independently reversible strands; no source bytes are discarded."""
    if not parts:
        raise PolyformError("at least one strand is required")
    if any(not isinstance(part, bytes) for part in parts):
        raise TypeError("every strand must be bytes")
    if sum(map(len, parts)) > MAX_BYTES:
        raise PolyformError("combined strands exceed maximum size")
    return tuple(
        _authenticate(
            Polyform(PROFILE, f"strand:{index}", part, len(part), _digest(part),
                     tuple(range(len(part)))),
            key,
        )
        for index, part in enumerate(parts)
    )


def restore(value: Polyform, *, key: bytes | None = None) -> bytes:
    """Restore canonical source bytes and reject tampered or unauthenticated data."""
    if not isinstance(value, Polyform) or value.profile != PROFILE:
        raise PolyformError("unsupported polyform profile")
    if value.source_length < 0 or value.source_length > MAX_BYTES:
        raise PolyformError("invalid source length")
    if len(value.payload) != value.source_length:
        raise PolyformError("payload length mismatch")
    positions = _validate_order(value.order, value.source_length)

    if value.authentication is not None:
        if key is None or not isinstance(key, bytes) or len(key) < 32:
            raise PolyformError("authenticated polyform requires its external key")
        expected = hmac.new(key, _auth_message(
            Polyform(value.profile, value.operation, value.payload,
                     value.source_length, value.source_sha256, positions)
        ), hashlib.sha256).hexdigest()
        if not hmac.compare_digest(expected, value.authentication):
            raise PolyformError("authentication failed: polyform was altered")
    elif key is not None:
        raise PolyformError("expected authenticated polyform, received unsigned data")

    if value.operation == "flip-bits":
        original = bytes(byte ^ 0xFF for byte in value.payload)
    elif value.operation == "permute" or value.operation.startswith("strand:"):
        restored = bytearray(value.source_length)
        for output_index, source_index in enumerate(positions):
            restored[source_index] = value.payload[output_index]
        original = bytes(restored)
    else:
        raise PolyformError("unknown reversible operation")

    if not hmac.compare_digest(_digest(original), value.source_sha256):
        raise PolyformError("source digest mismatch: transformation is not reversible")
    return original
