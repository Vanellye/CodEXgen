#!/usr/bin/env python3
"""Validate AETHERFOLD-3 evidence labels and fail-closed hardware boundary."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent
VALID_STATUSES = {"OBSERVED", "PUBLISHED", "INFERRED", "SYNTHETIC", "UNKNOWN"}
EXPECTED_TRACKS = {
    "damage_prevention",
    "inherited_repair_disorders",
    "age_associated_damage",
    "cancer_research",
}
EXPECTED_PATHWAYS = {"BER", "NER", "MMR", "HR", "NHEJ"}
PROHIBITED_COMMAND_STATES = {
    "magnetron_command",
    "rf_output_command",
    "gas_delivery_command",
    "interlock_modification",
    "biological_exposure",
}


def load(name):
    return json.loads((ROOT / name).read_text(encoding="utf-8"))


def validate():
    evidence = load("evidence_registry.json")
    hardware = load("hardware_boundary.json")
    assert set(evidence["claim_statuses"]) == VALID_STATUSES
    assert {x["id"] for x in evidence["research_tracks"]} == EXPECTED_TRACKS
    assert {x["id"] for x in evidence["pathways"]} == EXPECTED_PATHWAYS
    assert all(x["status"] in {"RESEARCH_FRAMEWORK_ONLY"} for x in evidence["research_tracks"])
    assert all(x["status"] == "MODEL_REGISTRY_ONLY" for x in evidence["pathways"])
    assert evidence["experimental_references"][0]["status"] == "METADATA_REGISTERED_RAW_DATA_NOT_REANALYZED"
    assert all(x["status"] == "METADATA_ONLY" for x in evidence["elements"])
    assert hardware["physical_device_state"] == "UNKNOWN_NOT_VERIFIED"
    assert hardware["software_workflow_state"] == "NO_HARDWARE_OPERATION_PERFORMED"
    assert all(hardware[key] == "PROHIBITED" for key in PROHIBITED_COMMAND_STATES)
    assert evidence["claims"][0]["status"] == "SYNTHETIC"
    assert evidence["claims"][1]["status"] == "UNKNOWN"
    assert evidence["claims"][2]["status"] == "UNKNOWN"
    return {
        "tracks": len(evidence["research_tracks"]),
        "pathways": len(evidence["pathways"]),
        "elements": len(evidence["elements"]),
        "claims": len(evidence["claims"]),
        "hardware_commands_prohibited": len(PROHIBITED_COMMAND_STATES),
        "result": "PASS",
    }


if __name__ == "__main__":
    print(json.dumps(validate(), indent=2))
