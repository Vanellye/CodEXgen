#!/usr/bin/env python3
"""Validate the provisional 64-entry SILK Warrior-Mirror registry."""
import hashlib
import json
import pathlib
import sys

PATHS = [
    pathlib.Path("app/src/main/assets/orchid/silk-warrior-mirror.v1.json"),
    pathlib.Path("docs/silk-warrior-mirror/silk-warrior-mirror.v1.json"),
]

def fnv64(value: str) -> str:
    result = 0xCBF29CE484222325
    for byte in value.encode("utf-8"):
        result ^= byte
        result = (result * 0x100000001B3) & 0xFFFFFFFFFFFFFFFF
    return f"{result:016x}"

def require(ok, message):
    if not ok:
        raise AssertionError(message)

def validate(path):
    data = json.loads(path.read_text(encoding="utf-8"))
    require(data.get("format") == "SILK_WARRIOR_MIRROR_REGISTRY", "format mismatch")
    require(data.get("generator", {}).get("symbol_count") == 64, "declared symbol count mismatch")
    symbols = data.get("symbols")
    require(isinstance(symbols, list) and len(symbols) == 64, "registry must contain exactly 64 symbols")
    ids = [item.get("id") for item in symbols]
    require(len(set(ids)) == 64 and all(ids), "IDs must be unique and non-empty")
    require(len({item.get("language_token") for item in symbols}) == 64, "language tokens must be unique")
    require(len({item.get("base_id") for item in symbols}) == 8, "expected eight silhouette families")
    require(len({item.get("time_trail", {}).get("phase") for item in symbols}) == 8, "expected eight trail phases")
    require(any(item.get("base_id") == "RETURNING-LINK" for item in symbols), "Returning Link family missing")
    for item in symbols:
        emoji = item.get("emoji_4d", {})
        require(emoji.get("art") and emoji.get("text_fallback") and emoji.get("ascii_fallback"), f"emoji_4d fallback missing: {item.get('id')}")
        require(item.get("provenance", {}).get("status") == "provisional-generated-unreviewed", "provisional status missing")
        require(item.get("provenance", {}).get("human_review_required") is True, "human review gate missing")
        trail = item.get("time_trail", {}).get("points")
        paths = item.get("silhouette_paths")
        require(isinstance(trail, list) and len(trail) > 2, "time trail missing")
        require(isinstance(paths, list) and paths, "silhouette paths missing")
        require(all(0 <= p[0] <= 1000 and 0 <= p[1] <= 1000 for p in trail), "time trail out of bounds")
        payload = json.dumps({"silhouette_paths": paths, "time_trail": trail}, separators=(",", ":"), ensure_ascii=False)
        require(item["provenance"]["content_hash"] == fnv64(payload), f"content hash mismatch: {item['id']}")
        spec = "|".join([item["id"], item["base_id"], item["time_trail"]["phase"], "SILK-WARRIOR-MIRROR-1.1.0", "SILK-4D-SEED-2026-11-28"])
        require(item["provenance"]["spec_hash"] == fnv64(spec), f"spec hash mismatch: {item['id']}")
    return len(symbols)

def main():
    counts = [validate(path) for path in PATHS]
    require(PATHS[0].read_bytes() == PATHS[1].read_bytes(), "Android and web registries differ")
    print(f"SILK registry PASS: {counts[0]} symbols, 8 families x 8 phases, Returning Link, emoji_4d fallbacks and provenance verified.")

if __name__ == "__main__":
    try:
        main()
    except Exception as exc:
        print(f"SILK registry FAIL: {exc}", file=sys.stderr)
        sys.exit(1)
