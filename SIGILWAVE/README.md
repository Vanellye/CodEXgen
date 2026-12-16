# SIGILWAVE

**OG codename:** Symbolic Interchange, Generative Language, Integrity, Learning, Waveform and Audio.

A language-neutral audio/code interchange workspace. It preserves source bytes, creates reproducible PCM16 WAV corpora, measures signal quality, labels deterministic playback derivatives, and transfers artifacts through an explicit local-first Freedom Bridge.

- Original inputs are immutable; transforms are separately hashed derivatives.
- Fixture classes: QUIET, PRE_QUIET, POST_QUIET, LOUD, CONTINUOUS, INTERMITTENT, UNKNOWN.
- Signal scores are transparent heuristics, not calibrated probabilities or listener-preference guarantees.
- UTF-8 source text and symbols round-trip without normalization or transliteration.
- The Freedom Bridge uses user-selected document trees and bounded streams; it has no Git credentials or remote mutation methods.

Run `./gradlew :app:testDebugUnitTest` from the repository root. Device playback requires an emulator/device run.
