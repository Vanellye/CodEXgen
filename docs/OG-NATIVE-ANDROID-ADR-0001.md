# Ɣơ Native Android Architecture Decision Record 0001

**Status:** Proposed migration baseline — not an implementation-complete claim  
**Date:** 2026-12-22  
**Canonical repository:** `Vanellye/CodEXgen`  
**Migration branch:** `migration/og-native-android-foundation-20261222`  
**Protected baseline:** `main` and all historical OG/0, Ɣơ/1, Ɣơ/2, and ERIA records

## Decision

The three defensive Android products will move toward Ɣơ (`.og`) as their sole authored application-language source. Kotlin and Python are not permitted in the target application/runtime implementation. Existing Kotlin, Python, JavaScript, Gradle, and historical codec material remains preserved as migration evidence until an independently reviewed replacement passes its gates.

This ADR does not claim that Ɣơ is already a general-purpose compiler, VM, Android runtime, or APK backend. The current repository explicitly describes the language package as a codec/parser prototype. The migration must build those missing capabilities in order.

## Android packaging strategy

Use a staged native Android packaging path:

1. Author application behavior and shared services in versioned `.og` modules.
2. Implement a deterministic Ɣơ compiler and typed intermediate representation (IR).
3. Add a narrowly scoped Android NativeActivity/NDK backend. Generated C/C++ is build output only; it is never the authored source of truth and must be reproducible from pinned `.og` inputs.
4. Use Android SDK/NDK and Gradle packaging with Groovy build scripts rather than Kotlin DSL. Gradle remains a build orchestrator, not an application-language runtime.
5. Keep platform APIs behind explicit, capability-checked adapters. No ambient filesystem, network, process-launch, credential, accessibility, or device-admin authority is granted to Ɣơ modules by default.

A pure-`.og` APK claim is prohibited until a working compiler/backend, reproducible build, runtime tests, and install verification demonstrate it.

## Product isolation

Build three independent application targets with separate application IDs, signing identities, storage namespaces, permissions, and release manifests:

- **Null Void Forge:** command dashboard, evidence explorer, provenance, quarantine, audit.
- **Aegis Nexus:** event graph, explainable anomaly analysis, resource-aware monitoring, defensive rule workbench.
- **Omega Genesis:** policy boundaries, evidence classification/separation, deterministic replay, defensive rule evaluation.

A shared Ɣơ runtime and telemetry contract may be reused only through versioned interfaces. Product-specific data and permissions remain isolated. Do not merge release artifacts or package identities.

## Telemetry bridge contract

Maintain two separate authorized ingress adapters:

- Android-supported app/device diagnostics collected with explicit user-visible permissions and OS-compliant scheduling.
- User-selected files and downloaded artifacts accessed through Android's document-selection APIs, read-only by default.

Normalize only after source identity, consent, timestamp, provenance, classification, size limits, and integrity metadata are validated. Use bounded queues, backpressure, encrypted app-private storage, redaction, and append-only audit records. Never imply collection of all device or other-app private data.

## Language and profile authority

Do not conflate OG/0, Ɣơ/1, Ɣơ/2, og-nibble-pairs/0.2, Yoro/Yoro-star-exchange, LMC1, or ERIA. The existing source-recovery inventory marks Ɣơ/1 as unresolved. Preserve the original fixtures and blob identities. No new profile is promoted by renaming an adapter or synthesizing historical fixtures.

The grammar/parser prototype is not executable authority. Unsupported syntax fails closed. Parsing and compilation never execute input or generated output.

## Migration gates

### G0 — Immutable baseline
- Record main commit, existing package IDs, source inventory, and fixture digests.
- Keep all work on this branch; never rewrite main or historical refs.
- Inventory Kotlin, Python, JavaScript, Gradle Kotlin DSL, and generated files separately.

### G1 — Ɣơ authority and contract
- Reconcile profile authority and retain distinct version identities.
- Specify grammar, lexical rules, typed values, error model, source spans, module/import model, and resource limits.
- Define a canonical typed IR schema and versioned conformance fixtures.

### G2 — Native compiler core
- Implement a bounded parser, type checker, deterministic IR serializer, and diagnostic model in Ɣơ/native toolchain components.
- Prove lossless round trips, zero preservation, integer range behavior, floating-point bit preservation, and malformed-input rejection.
- Keep compiler host tooling separate from the runtime delivered in APKs.

### G3 — Sandboxed runtime
- Define deterministic scheduling, memory/stack/fuel limits, capability manifests, cancellation, and fault isolation.
- Deny ambient network, filesystem writes, subprocesses, credentials, and arbitrary reflection by default.
- Test denial paths as rigorously as successful paths.

### G4 — Android backend
- Generate deterministic NDK-compatible output from typed IR.
- Package via NativeActivity/NDK and Groovy Gradle scripts.
- Verify ABI, min/target SDK, permissions, signing inputs, and build provenance.
- No Kotlin app sources, Kotlin Gradle DSL, or Python runtime/generator in the target path.

### G5 — Telemetry and product integration
- Implement device and artifact adapters behind explicit consent and capability boundaries.
- Integrate SENTINEL (detection), TRACKER (provenance/static inspection), and RESTORER (preservation/recovery) through versioned events.
- Build Forge, Aegis, and Omega independently against the same approved contract.

### G6 — Quality and release
- Unit, property, fuzz, negative, regression, differential, stress, restart, revocation, and resource-exhaustion tests.
- Reproducible builds from clean runners.
- APK signature verification, install/upgrade/uninstall tests, and artifact hash manifests.
- Independent review before any merge or release.

## Legacy retirement rule

No Kotlin or Python source is deleted, bulk-converted, or disabled merely to satisfy a language-count check. Each component is retired only after:
1. A Ɣơ replacement exists.
2. Its interface and behavior are specified.
3. Golden and differential tests pass.
4. Security and resource-boundary tests pass.
5. Independent review approves the replacement.
6. A rollback path and provenance record exist.

After all consumers have migrated, legacy adapters may be moved to a clearly labeled archival area in a separate reviewed change. Historical evidence is never rewritten.

## Current verified state

At the time this ADR was prepared:
- The repository's README describes Kotlin/Compose as the Android application source of truth.
- The Ɣơ package README describes version 0.1.0 as a byte codec prototype, not a compiler or VM.
- The compiler roadmap places typed values, parser/IR, interpreter, optimizer, and backend in future stages.
- The source-recovery inventory marks Ɣơ/1 unresolved and identifies OG/0 and Ɣơ/2 separately.
- The existing adapter workflow still runs Python, JavaScript, and Kotlin checks.
- The existing Android workflow builds an ORCHID target from the current app tree; it is not evidence that the three defensive APKs exist.

No compiler, runtime, product APK, signed release, or successful migration test is claimed by this ADR.
