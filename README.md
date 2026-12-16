# CodEXgen

**CodEXgen** is a local-first Android and Python project for code creation, Git workflows, dependency insight, and experimental data exploration.

> **Guiding invariant:** We protect what is unconditional, and we take responsibility for what is consequential.
>
> Across every module, preserve human dignity, agency, privacy, and the right to decline; scale evidence, authorization, review, reversibility, and human accountability to the impact of each action.
>
> **Creative operating belief:** Pushing limits reached creates possibility. Purpose gives it direction. Structure gives it continuity.
>
> **Y-ORIGIN** applies this belief to module identity: randomized, reproducible naming sequences explore unconventional possibilities; purpose gives accepted names meaning; stable identifiers, provenance, collision checks, and rename history preserve continuity. Its Y connects micro, meso, and macro architecture, asks why each component exists, and supports generative branching. See [Essence Alignment](docs/ESSENCE-ALIGNMENT.md).
>
> **Resonance stewardship:** let faith inspire purpose, compassion, humility, and service; let technical propagation remain voluntary, traceable, privacy-preserving, and evidence-based. See [Resonance Stewardship](docs/RESONANCE-STEWARDSHIP.md).

## What is included

- **CodeGen** — a native Android Views screen for local code scaffolding.
- **Git Freedom Bridge** — local repository work, branch operations, selected-file commits, and guarded GitHub workflows.
- **Data Resonance** — app-local SQLite observations with optional labels, units, timestamps, and frequency metadata. Its current frequency and biomarker fields are annotations, not biological controls; see [Resonance Stewardship](docs/RESONANCE-STEWARDSHIP.md).
- **Olpirt + Pons** — a native dependency-contract audit through JNI.
- **Stride / Python** — exploratory perception, creativity, adaptive-feedback, signal simulation, and a local-first JOB engine for resumable journeys, branching, event history, and purpose-scoped metrics. See [Universal Workflow — JOBs](docs/UNIVERSAL-WORKFLOW-JOBS.md).
- **Geometry & Design** — a separate library for mathematical reasoning, shape studies, and constructive designs; it is kept distinct from measured graphs and observation records.

## Shared Pantheon Node.js runtime

All Pantheon Node.js target processes share the exact **Node.js 11.15.0** runtime contract. The version is pinned in `.nvmrc`, `.node-version`, and `pantheon/node-runtime.json`; the root npm test checks the active process before a node is allowed to proceed. CI runs that check under the same pinned runtime.

Node.js 11 is end-of-life and receives no security fixes. This pin is retained as an explicit compatibility requirement, not a security recommendation. Keep network-facing nodes isolated, minimize dependencies, and do not expose untrusted workloads to this runtime.

Use Node Version Manager to select the shared runtime:

```bash
nvm install
nvm use
npm test
```

See [Pantheon Node Runtime](pantheon/NODE_RUNTIME.md) for the node contract and upgrade boundary.

## Build

The active Android app is the **API 11 compatibility profile**. It uses Android Views, Java-compatible source, C++11 JNI, and the legacy Gradle toolchain.

Install JDK 8, Android SDK platform 29, Build Tools 29.0.3, CMake 3.10.2, and NDK 16.1.4479499. The CI workflow uses JDK 17 temporarily for current Android SDK tools, then JDK 8 for Gradle.

```bash
./gradlew :app:assembleDebug
```

Run the Python checks:

```bash
python -m compileall -q python tests generated_modules hypotheticals
PYTHONPATH=python python -m unittest discover -s tests -v
```

A commit is not proof of a successful build. Check the GitHub Actions result for the branch before treating an APK as verified.

## Read the project literature

Start with the [documentation index](docs/README.md) for technical notes and project literature. The [Geometry & Design library](geometry/README.md) separately organizes geometric intellect, shapes, and constructive designs.

## NOS — Network of Symbiotic Systems

The NOS foundation defines a shared trust, reset, quarantine, restoration, and adapter contract for upstream and downstream bridges. It starts as a specification and inventory; each bridge must be assessed and implemented before it can be called compliant. See [NOS Foundation](NOS/README.md), [Bridge Registry](NOS/BRIDGES/registry.yaml), and [Integration Plan](NOS/INTEGRATION-PLAN.md).

## Important boundaries

- Git publishing and other remote actions must remain user-authorized.
- Keep credentials and private configuration out of source control.
- The current Olpirt report audits declared dependency contracts; it must not be described as verified runtime provider wiring unless integration tests prove that.
- Frequency values are digital metadata or simulation inputs, not established biological control methods. The project does not claim to modify DNA/RNA, consciousness, or physical matter.
- Hypothetical and fictional models are not validated scientific mechanisms.
- Geometric concepts and designs are not empirical observations; keep measured datasets, telemetry, and statistical plots in their relevant research or observation records.

## Project status

The source tree and CI workflow are evolving. Consult the linked documentation and latest workflow run for the current implementation and verification status.
