"""Lossless positive-possibility exchange profile; legacy codecs remain unchanged."""
from dataclasses import dataclass
from hashlib import sha256
from pathlib import Path

PROFILE = "yoro-star-exchange/1"
ZERO_TOKEN = "☆"
POSSIBILITY_MARKER = "·"
ROLE = "positive-possibility"

@dataclass(frozen=True)
class PossibilityRecord:
    marker: str
    source_sha256: str
    byte_offset: int
    role: str = ROLE

@dataclass(frozen=True)
class Exchange:
    profile: str
    source_sha256: str
    byte_length: int
    tokens: tuple[str, ...]
    possibilities: tuple[PossibilityRecord, ...]

def encode_exchange(data: bytes) -> Exchange:
    raw = bytes(data)
    digest = sha256(raw).hexdigest()
    tokens = tuple(ZERO_TOKEN if b == 0 else f"{b:02X}" for b in raw)
    records = tuple(PossibilityRecord(POSSIBILITY_MARKER, digest, i) for i, b in enumerate(raw) if b == 0)
    return Exchange(PROFILE, digest, len(raw), tokens, records)

def decode_exchange(value: Exchange) -> bytes:
    if not isinstance(value, Exchange) or value.profile != PROFILE:
        raise ValueError("Unsupported exchange profile")
    if not isinstance(value.byte_length, int) or value.byte_length < 0:
        raise ValueError("Invalid byte length")
    if len(value.source_sha256) != 64 or any(c not in "0123456789abcdef" for c in value.source_sha256):
        raise ValueError("Invalid source digest")
    if len(value.tokens) != value.byte_length:
        raise ValueError("Token count mismatch")
    out = bytearray()
    zero_offsets = []
    for offset, token in enumerate(value.tokens):
        if token == ZERO_TOKEN:
            zero_offsets.append(offset)
            out.append(0)
        elif isinstance(token, str) and len(token) == 2 and token != "00" and all(c in "0123456789ABCDEF" for c in token):
            out.append(int(token, 16))
        else:
            raise ValueError(f"Invalid byte token at offset {offset}")
    if len(value.possibilities) != len(zero_offsets):
        raise ValueError("Possibility record count mismatch")
    for record, offset in zip(value.possibilities, zero_offsets):
        if (record.marker != POSSIBILITY_MARKER or record.role != ROLE or
                record.source_sha256 != value.source_sha256 or record.byte_offset != offset):
            raise ValueError("Invalid positive-possibility provenance")
    result = bytes(out)
    if sha256(result).hexdigest() != value.source_sha256:
        raise ValueError("Source digest mismatch")
    return result

def interpret_semantic_state(state: dict) -> dict:
    if not isinstance(state, dict) or not isinstance(state.get("kind"), str):
        raise ValueError("Invalid semantic state")
    kind = state["kind"]
    if kind == "signed":
        value = state.get("value")
        if isinstance(value, bool) or not isinstance(value, int):
            raise ValueError("Signed value must be an integer")
        role = "boundary-signal" if value < 0 else "origin-reference" if value == 0 else "forward-magnitude"
        return {"kind": kind, "raw_value": value, "positive_role": role}
    if kind == "null": return {"kind": kind, "positive_role": "explicit-absence"}
    if kind == "void": return {"kind": kind, "positive_role": "intentional-no-return"}
    if kind == "gap":
        capacity = state.get("capacity")
        if isinstance(capacity, bool) or not isinstance(capacity, int) or capacity < 0:
            raise ValueError("Gap capacity must be a nonnegative integer")
        return {"kind": kind, "raw_capacity": capacity, "positive_role": "reserved-capacity"}
    if kind == "missing": return {"kind": kind, "positive_role": "unresolved-input"}
    if kind == "bytes":
        value = state.get("value")
        if not isinstance(value, (bytes, bytearray)): raise ValueError("Byte state requires bytes")
        return {"kind": kind, "byte_length": len(value), "positive_role": "preserved-content" if value else "preserved-empty-content"}
    raise ValueError("Unknown semantic state")

def validate_exchange_vectors(path: str | Path) -> int:
    count = 0
    for line in Path(path).read_text(encoding="utf-8").splitlines():
        if not line.strip() or line.startswith("#"): continue
        name, hex_bytes, digest, token_field, offset_field = line.split("|")
        raw = bytes.fromhex(hex_bytes)
        encoded = encode_exchange(raw)
        expected_tokens = tuple() if token_field == "-" else tuple(token_field.split("."))
        expected_offsets = tuple() if offset_field == "-" else tuple(map(int, offset_field.split(",")))
        if encoded.source_sha256 != digest or encoded.tokens != expected_tokens:
            raise AssertionError(f"Exchange vector mismatch: {name}")
        if tuple(x.byte_offset for x in encoded.possibilities) != expected_offsets:
            raise AssertionError(f"Possibility offsets mismatch: {name}")
        if decode_exchange(encoded) != raw: raise AssertionError(f"Round-trip mismatch: {name}")
        count += 1
    return count
