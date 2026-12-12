#!/usr/bin/env python3
"""Deterministic fixture checks for the bundled ORCHID symbol database."""
import hashlib
import json
import pathlib
import subprocess
import sys

DATABASE = pathlib.Path("app/src/main/assets/orchid/orchid-symbol-database.v1.json")


def require(condition, message):
    if not condition:
        raise AssertionError(message)


def main():
    data = json.loads(DATABASE.read_text(encoding="utf-8"))
    require(data.get("format") == "ORCHID_SYMBOL_DATABASE", "database format mismatch")
    require(str(data.get("schemaVersion", "")).startswith("1."), "unsupported schema version")

    records = data.get("records")
    keywords = data.get("keywordRecords")
    require(isinstance(records, list) and isinstance(keywords, list), "record collections missing")
    all_records = records + keywords
    ids = [record.get("id") for record in all_records]
    require(all(isinstance(value, str) and value.strip() for value in ids), "record ID missing")
    require(len(ids) == len(set(ids)), "duplicate record IDs across collections")

    for record in all_records:
        require(isinstance(record.get("glyph"), str) and record["glyph"], f"empty glyph: {record.get('id')}")
        require(isinstance(record.get("name"), str) and record["name"].strip(), f"empty name: {record.get('id')}")
        require(isinstance(record.get("kind"), str) and record["kind"].strip(), f"empty kind: {record.get('id')}")

    profiles = data.get("encodingProfiles")
    require(isinstance(profiles, list) and profiles, "encoding profiles missing")
    n8 = next((profile for profile in profiles if profile.get("id") == "N8-A1-A8-V1"), None)
    require(n8 is not None, "N8-A1-A8-V1 profile missing")
    require(n8.get("unitWidth") == 8 and n8.get("unitCount") == 8, "N8 dimensions changed")
    require(n8.get("totalBits") == 64, "N8 total bit width must remain 64")

    payload = n8.get("bytes")
    expected = ["10100001", "10100010", "10100011", "10100100",
                "10100101", "10100110", "10100111", "10101000"]
    require(isinstance(payload, list) and len(payload) == 8, "N8 must contain exactly eight bytes")
    actual = [item.get("bits") for item in payload]
    require(actual == expected, "N8 bytes/order/leading zeros changed")
    require(all(isinstance(bits, str) and len(bits) == 8 and set(bits) <= {"0", "1"} for bits in actual),
            "N8 contains a non-binary or non-eight-bit value")
    zeros = sum(bits.count("0") for bits in actual)
    ones = sum(bits.count("1") for bits in actual)
    counts = n8.get("counts", {})
    require((zeros, ones) == (35, 29), "N8 bit population changed")
    require(counts.get("zero") == zeros and counts.get("one") == ones and counts.get("total") == 64,
            "N8 declared bit counts do not match payload")

    everweave = next((r for r in all_records if r.get("id") == "ORC-EVERWEAVE-001"), None)
    require(everweave is not None, "EVERWEAVE record missing")
    require(everweave.get("glyph") == "⟲⋈⟲⋈⟲⤻", "EVERWEAVE glyph changed")
    layer_ids = {
        "ORC-LAYER-CORE-001", "ORC-LAYER-CORE-002", "ORC-LAYER-CORE-003",
        "ORC-LAYER-STAR-001", "ORC-LAYER-STAR-002", "ORC-LAYER-TIME-001",
        "ORC-LAYER-TIME-007", "ORC-LAYER-TIME-008", "ORC-LAYER-TIME-009",
    }
    layer_records = {record["id"]: record for record in all_records}
    require(layer_ids.issubset(layer_records), "Core, star, or clock-time fixture records missing")
    require(all(layer_records[item].get("origin") == "ORCHID_LAYER_FIXTURE_V1" for item in layer_ids),
            "Layer fixture provenance missing or changed")
    require(sum(record.get("kind") == "core-layer" for record in all_records) >= 12,
            "Far-left Core layer is not populated")
    require(sum(record.get("kind") == "favorite-layer" for record in all_records) >= 8,
            "Star/Favorites layer is not populated")
    require(sum(record.get("kind") == "time-layer" for record in all_records) >= 12,
            "Clock/Time layer is not populated")

    quantum = [record for record in all_records if record.get("kind") == "quantum-layer"]
    require(len(quantum) == 47, f"Quantum bridge fixture count changed: {len(quantum)}")
    require(all(record.get("origin") == "ORCHID_QUANTUM_BRIDGE_V1" for record in quantum),
            "Quantum bridge fixture provenance missing or changed")
    quantum_names = {record.get("name") for record in quantum}
    for required in ("REAL SCALAR", "COMPLEX SCALAR", "VECTOR", "MATRIX", "TENSOR PRODUCT",
                     "HILBERT SPACE", "KET", "BRA", "QUBIT", "SUPERPOSITION",
                     "BORN PROBABILITY", "HADAMARD", "CNOT", "UNITARY OPERATOR",
                     "MEASUREMENT", "ENTANGLEMENT", "QUANTUM CIRCUIT"):
        require(required in quantum_names, f"Quantum transition stage missing: {required}")


    generated_path = pathlib.Path("app/src/main/assets/orchid/generated-seven-layer-symbols.v1.json")
    subprocess.run([sys.executable, "tools/generate_orchid_symbols.py", "--check"], check=True)
    generated = json.loads(generated_path.read_text(encoding="utf-8"))
    expected_layers = ["TIME", "LOTUS", "STAR", "MEMORY", "REASONING", "IMAGINATION", "ETERNAL PROSPERITY"]
    require(generated.get("format") == "ORCHID_GENERATED_SYMBOLS", "generated symbol format mismatch")
    require(generated.get("layers") == expected_layers, "seven generated layer names/order changed")
    require(generated.get("symbolCount") == 85, "generated symbol count changed")
    generated_symbols = generated.get("symbols")
    require(isinstance(generated_symbols, list) and len(generated_symbols) == 85, "generated symbol collection missing")
    generated_ids = [symbol.get("id") for symbol in generated_symbols]
    require(len(generated_ids) == len(set(generated_ids)), "duplicate generated symbol IDs")
    require(not (set(ids) & set(generated_ids)), "generated IDs collide with canonical database IDs")
    generated_tokens = [symbol.get("glyph") for symbol in generated_symbols]
    require(len(generated_tokens) == len(set(generated_tokens)), "generated insertion tokens are not unique")
    require(all(isinstance(token, str) and token.isascii() and token.startswith("ORC.") for token in generated_tokens),
            "generated symbols must use unique ASCII insertion tokens, not reused Unicode glyphs")
    generator = generated.get("generator", {})
    require(generator.get("name") == "ORCHID Independent Vector Symbol Engine", "independent generator identity missing")
    require(generator.get("humanReviewRequired") is True, "human review gate missing")
    for layer in expected_layers:
        layer_items = [symbol for symbol in generated_symbols if symbol.get("layer") == layer]
        require(len(layer_items) == (13 if layer == "MEMORY" else 12), f"{layer} generated symbol count changed")
    returning_link = next((symbol for symbol in generated_symbols if symbol.get("id") == "ORC-GEN-MEMORY-013"), None)
    require(returning_link is not None, "Returning Link memory symbol missing")
    require(returning_link.get("glyph") == "ORC.MEMORY.013" and returning_link.get("name") == "RETURNING LINK",
            "Returning Link token/name mismatch")
    for symbol in generated_symbols:
        require(symbol.get("origin") == "ORCHID_VECTOR_ENGINE_V1", f"generated origin missing: {symbol.get('id')}")
        require(symbol.get("generatorVersion") == generator.get("version"), f"generator version mismatch: {symbol.get('id')}")
        params = symbol.get("generationParameters", {})
        spec = f"{symbol.get('seed')}|{symbol.get('id')}|{params.get('family')}|{params.get('variant')}|{symbol.get('generatorVersion')}"
        require(symbol.get("specHash") == hashlib.sha256(spec.encode("utf-8")).hexdigest(),
                f"generation specification hash mismatch: {symbol.get('id')}")
        paths = symbol.get("vectorPaths")
        require(isinstance(paths, list) and paths, f"vector paths missing: {symbol.get('id')}")
        require(all(isinstance(path, list) and len(path) >= 2 for path in paths), f"invalid vector stroke: {symbol.get('id')}")
        require(all(isinstance(point, list) and len(point) == 2 and
                    all(isinstance(coord, int) and 0 <= coord <= 1000 for coord in point)
                    for path in paths for point in path), f"invalid vector coordinate: {symbol.get('id')}")
        vector_payload = json.dumps(paths, separators=(",", ":"))
        require(symbol.get("contentHash") == hashlib.sha256(vector_payload.encode("utf-8")).hexdigest(),
                f"vector content hash mismatch: {symbol.get('id')}")

    print(f"ORCHID fixture PASS: {len(records)} records + {len(keywords)} keywords; "
          f"N8=64 bits (35 zero, 29 one); IDs unique; Core/Star/Time and 47 Quantum bridge fixtures populated; 85 generated symbols across seven layers (13 Memory).")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print(f"ORCHID fixture FAIL: {error}", file=sys.stderr)
        sys.exit(1)
