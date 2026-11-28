# SILK mirror adapter boundary

This folder defines the data contract for future destination adapters.

- `transfer.schema.json` validates the versioned mirror envelope.
- `destinations.json` names AshShow/V, Ash, and Lumi / VaN Knowledge HQ as pending handoff targets.
- The local ORCHID keyboard never performs remote writes.
- A future adapter must preserve source payload, source record ID, origin, parent lineage, and derived-layer attribution.
- Remote writes must be explicitly authorized and must return a verifiable destination receipt.
- Do not put credentials, tokens, or secrets in this repository.

Current implementation status: local SILK language + ORCHID keyboard integration is implemented; remote delivery adapters are not connected.
