# NOS Stream Registry

Status: inventory schema and initial coverage plan; not a live feed list.

| Stream ID | Domain | Expected form | Direction | State | Required controls |
|---|---|---|---|---|---|
| code-change-stream | Git and code changes | commits, diffs, generated artifacts | both | needs-assessment | signer, provenance, digest, review |
| build-test-stream | build and CI | logs, test results, artifact attestations | downstream | planned | secret redaction, provenance, retention |
| bridge-transport-stream | bridge traffic | authenticated envelopes, offsets, receipts | both | planned | TLS, scope, replay defense, bounded queues |
| app-event-stream | app and workflow | state transitions, job events | local/both | planned | schema, authorization, minimal audit |
| device-health-stream | Android and Termux | OS-approved health/security metadata | local/upstream | not-implemented | explicit permissions, Keystore, minimization |
| audio-resonance-stream | ERIA audio | WAV/audio samples and derived spectra | both | needs-assessment | sample metadata, consent, source/transform lineage |
| quiet-window-stream | all applicable modalities | QUIET, PRE_QUIET, POST_QUIET windows | both | planned | declared thresholds, clock quality, baseline |
| loud-burst-stream | all applicable modalities | LOUD bursts and outliers | both | planned | raw preservation, rate limits, anomaly review |
| scientific-observation-stream | authorized instruments/public datasets | measurements and calibration metadata | upstream | planned | calibration, uncertainty, replication |
| quantum-research-stream | published/authorized quantum experiments | measurement records, device metadata, model outputs | upstream | planned | separate observation from simulation and hypothesis |
| unknown-origin-stream | authorized unclassified inputs | opaque records and metadata | ingress | planned | HOLD, provenance request, restricted quarantine |

## Research frontier\n\nSee [Frontier Observation Streams](FRONTIER-OBSERVATIONS.md) for public scientific stream families, current evidence boundaries, and repository stream references discovered during branch research.\n\n## Discovery checklist

Search only sources the operator owns or is authorized to inspect. Inventory:
- declared application event buses and job queues;
- file, socket, pipe, stdin/stdout and network stream APIs;
- WebSocket, RPC, HTTP streaming and provider webhooks;
- CI logs, build outputs and repository event feeds;
- Android/Termux services and explicitly enabled device telemetry;
- ERIA WAV/audio pipelines and creative transformation outputs;
- approved scientific datasets and instrument exports.

Do not perform covert packet capture, microphone activation, device surveillance, or broad endpoint probing. Unknown means not yet inventoried; it does not prove a hidden stream exists.
