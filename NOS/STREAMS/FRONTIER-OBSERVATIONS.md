# NOS Frontier Observation Streams — Evidence Register

Status: research-source map, not a claim that NOS is connected to these instruments or data feeds.

## Scientific boundary

No verified stream has been established as existing outside physical law or quantum theory. The useful frontier is to observe phenomena whose underlying source or mechanism remains incompletely understood, while keeping raw measurements, instrument state, statistical significance, and interpretation separate.

## Public scientific stream families

| Stream family | What is observed | What remains open | NOS handling |
|---|---|---|---|
| Gravitational waves | Interferometer strain time series, triggers, event metadata, noise/background estimates | Unmodeled sources, stochastic backgrounds, source populations | Preserve strain products, detector state, calibration, quality flags, coincidence and significance |
| Neutrinos | Detector event candidates, timing, energy estimates, direction/reconstruction, veto and background metadata | Source populations, extreme-energy origins, multimessenger associations | Preserve event quality, detector uptime, background model, coincidence windows |
| Dark-matter searches | Detector interactions, recoil candidates, calibration and background distributions; astronomical lensing/inference datasets | Particle identity and non-gravitational interactions | Label candidates and anomalies as candidates until independent confirmation |
| Electromagnetic transients | Radio, optical, X-ray and gamma-ray event streams and alert metadata | Some source mechanisms and progenitors | Preserve instrument bandpass, localization uncertainty, time reference and cross-match provenance |
| Cosmic microwave background and large-scale structure | Sky maps, polarization, spectra, lensing and survey catalogs | Early-universe parameters and possible model tensions | Keep mapmaking, foreground subtraction, calibration and cosmological inference as separate transformations |
| Quantum experiments | Measurement outcomes, control settings, device calibration, error syndromes and readout | Device-specific noise, interpretation questions, limits of models | Distinguish measured outcomes, device logs, theoretical predictions and simulated samples |

These are streams of physical observations. They may reveal new particles, sources, or improved theories, but that would extend or revise physics through evidence—not demonstrate a signal outside all physical law.

## Current reference points

- NASA's dark-matter overview describes converging astronomical evidence, including gravitational effects and lensing, while the particle identity remains unresolved: https://science.nasa.gov/dark-matter/
- LIGO Scientific Collaboration describes gravitational-wave burst searches as searches that can include unknown or unanticipated sources: https://ligo.org/gravitational-wave-science/
- LIGO's multimessenger summary reports no significant neutrino emission for the individual gravitational-wave events in that analysis, while demonstrating the value of joint searches: https://ligo.org/science-summaries/o3_subthreshold/
- A 2026 report on an LZ detector event describes a possible dark-matter hint at 2.6 sigma, below the conventional 5-sigma discovery threshold; it remains an anomaly requiring more data, not a discovery: https://www.astro.purdue.edu/news/2026/a-single-unexplained-event-offers-a-new-clue-in-the-search-for-dark-matter.html
- The Particle Data Group's 2025 dark-matter review summarizes the evidence and the unresolved identity of most dark matter: https://pdg.lbl.gov/2025/reviews/rpp2025-rev-dark-matter.pdf

## Repository stream references discovered

A search of the repository's **default branch** found these stream-related artifacts:

- `docs/TRANSMISSION-AUDIO.md`: describes an explicit PCM16-to-WAV path. It states that receiving a transmission does not itself create a file or start playback; file creation and local playback are separate explicit actions.
- `app/src/main/java/com/vanellye/eria/contracts/WavAudioTransmission.kt`: defines a WAV endpoint that verifies the frame integrity and encodes mono/stereo PCM16 into RIFF/WAVE.
- `GitFreedomBridge.kt`: contains file input/output stream use while importing a user-selected workspace into the app-private clone.

Important branch distinction: these paths were found on the repository default branch during discovery. They were not all present at the `olpirt/stride-next` base ref when this PR was prepared. They must be reconciled by path and history before adaptation; do not assume the draft branch already contains them or overwrite newer main-branch work.

## Unknown-origin and extraordinary claims

When an input is unexplained:
1. preserve the authorized raw sample and acquisition context;
2. check sensor health, calibration, saturation, timing, clocks, environmental interference, data loss and processing history;
3. compare independent instruments and independent pipelines;
4. publish uncertainty and alternative explanations;
5. label hypotheses explicitly and keep simulations separate;
6. do not classify a signal as supernatural, extra-dimensional, or outside physics solely because it is quiet, loud, anomalous, encrypted, or currently unexplained.

NOS should accept unknown observations for careful study, not convert uncertainty into certainty.
