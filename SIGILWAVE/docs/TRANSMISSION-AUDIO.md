# SIGILWAVE Transmission Audio Contract v0.1

Input is signed PCM16 little-endian, 8–192 kHz, mono/stereo, complete sample frames only. The endpoint validates the transmission digest and emits a canonical 44-byte RIFF/WAVE header. It does not decode MP3/AAC/Opus, resample, or invent samples.

## Corpus
Seven deterministic fixtures: QUIET (silence), PRE_QUIET (low tone then silence), POST_QUIET (silence then low tone), LOUD (high but unclipped tone), CONTINUOUS (steady tone), INTERMITTENT (bursts), UNKNOWN (seeded synthetic noise). UNKNOWN is a test label, not an observed anomaly.

## Assessment
Metrics: peak, RMS, DC offset, clipped-sample fraction, peak/RMS dBFS. The suitability value is a transparent engineering heuristic in [0,1], not a statistical probability. Candidate profiles: PRESERVE, PEAK_NORMALIZE, SOFT_LIMIT, EDGE_FADE. Every transform is explicit, deterministic, parameterized, and hashed; the original remains unchanged. Clipping cannot be reconstructed by normalization.

## Boundaries
WAV writes are staged to a temporary file and published only after success. Creating a WAV never starts playback. Android playback is a separate explicit action. No microphone, camera, packet capture, Bluetooth routing, or call-audio routing is enabled. The Freedom Bridge requires a user-selected document tree and does not commit, push, merge, or contact GitHub.

Run `./gradlew :app:testDebugUnitTest`. Physical playback must be separately tested on Android hardware/emulator.
