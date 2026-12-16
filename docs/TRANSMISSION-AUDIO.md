# Transmission Audio Contract

This is the compatibility entry point for ERIA's PCM16 transmission path. Expanded implementation and test corpus: [SIGILWAVE](../SIGILWAVE/README.md).

The sender places signed PCM16 little-endian bytes in a `TransmissionFrame`; the transceiver validates its digest; `WavAudioTransmissionEndpoint` encodes mono/stereo PCM16 as RIFF/WAVE. File creation is explicit and atomic. Playback remains a separate explicit action through `TransmissionAudioPlayer.play(file)`.

Supported rates: 8–192 kHz; mono/stereo; complete sample frames only. Compressed formats require a separately reviewed decoder. The endpoint does not resample or synthesize missing samples.

SIGILWAVE adds deterministic QUIET, PRE_QUIET, POST_QUIET, LOUD, CONTINUOUS, INTERMITTENT and synthetic UNKNOWN fixtures; signal metrics; explicit PRESERVE, PEAK_NORMALIZE, SOFT_LIMIT and EDGE_FADE candidates; SHA-256 lineage; and a local-first document-tree Freedom Bridge.

Its playback-suitability value is an engineering heuristic, not a calibrated probability or listener-preference prediction. Original audio is preserved. No mic/camera capture, network sniffing, Bluetooth routing, call-audio routing, or remote Git mutation is enabled by this contract.

Run `./gradlew :app:testDebugUnitTest`. Device playback still needs emulator/device verification.
