# SIGILWAVE Transmission Audio Contract v0.1

Input is signed PCM16 little-endian, 8–192 kHz, mono/stereo, complete sample frames only. The endpoint validates the transmission digest and emits a canonical 44-byte RIFF/WAVE header. It does not decode MP3/AAC/Opus, resample, or invent samples.

## Corpus
Seven deterministic fixtures: QUIET (silence), PRE_QUIET (low tone then silence), POST_QUIET (silence then low tone), LOUD (high but unclipped tone), CONTINUOUS (steady tone), INTERMITTENT (bursts), UNKNOWN (seeded synthetic noise). UNKNOWN is a test label, not an observed anomaly.

## Assessment and playback candidates
Metrics: peak, RMS, DC offset, clipped-sample fraction, peak/RMS dBFS. The suitability value is a transparent engineering heuristic in [0,1], not a statistical probability. Candidate profiles are PRESERVE, PEAK_NORMALIZE, SOFT_LIMIT, and EDGE_FADE. The candidate generator emits separate WAVs with source/output SHA-256 lineage and explicit parameters; the original PCM is never mutated. Clipping cannot be reconstructed by normalization.

## File safety
Writes are staged to a temporary file. If a destination exists, it is moved to a temporary backup and restored if publication fails. This is rollback-safe publication, not a claim of filesystem-wide atomic replacement.

## Freedom Bridge
Imports are staged into a new app-private workspace. Exports require an explicit user-selected document tree. Path traversal, credential files, Git metadata, build caches, duplicate names, and over-limit transfers are rejected or skipped. The bridge does not commit, push, merge, or contact GitHub.

## Playback
Creating a WAV never starts playback. Android playback remains a separate explicit action. No microphone, camera, packet capture, Bluetooth routing, or call-audio routing is enabled.

## Verification
Run `./gradlew :app:testDebugUnitTest`. Tests cover headers, fixture determinism, signal metrics, candidate WAV outputs, lossless UTF-8, and path validation. Device playback must be separately tested on an Android emulator/device.
