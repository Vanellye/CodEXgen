# Telemetry and Artifact Intake Boundary 0.1 (Experimental)

## Objective
Provide useful diagnostics without pretending Android exposes privileged system telemetry. Separate (A) app-owned lifecycle diagnostics from (B) artifacts the user explicitly selects. The channels have different permissions, retention, and trust levels.

## A. App-owned diagnostics bridge (first implementation)
- Sources: only this application's NativeActivity lifecycle/window callbacks and app-owned error counters.
- Event allowlist: start, resume, pause, stop, window-ready, low-memory, configuration-changed, destroy.
- Payload: monotonic timestamp and enumerated event kind only. No account identifiers, contact data, location, other-app data, clipboard, notification text, or file paths.
- Storage: bounded 256-event in-memory ring buffer. No disk persistence, network transport, background service, or external export.
- Consent: disabled by default. The bridge accepts records only after an explicit user opt-in is connected to a real consent UI. Revocation immediately clears the ring buffer.
- Failure behavior: telemetry failure never blocks application startup or normal UI; overflow overwrites oldest in-memory diagnostic events.

## B. User-selected artifact intake (next adapter; not enabled in this shell)
- Use Android Storage Access Framework ACTION_OPEN_DOCUMENT with CATEGORY_OPENABLE; allow user-selected files only.
- Do not request broad storage permissions, enumerate shared storage, recursively crawl directories, or inspect other apps' private data.
- Retain a URI grant only when the user explicitly chooses that option; revoke/forget it on request.
- Treat every file as untrusted bytes. Enforce configurable size limits before reading; stream in bounded chunks; compute digest while reading; do not execute, load, or parse as code by default.
- Keep artifact bytes local. Export/share only after a separate, explicit action. Display source URI/name only within the user-authorized review session; redact from routine diagnostics.
- Quarantine is a logical app-private copy plus digest/provenance record, never a claim that Android has isolated the original file from other processes.

## C. Device/system telemetry reality
- No root, accessibility abuse, VPN interception, notification listener, usage access, package inventory, log scraping, permission bypass, or hidden background collection.
- Android exposes only documented, permission-gated APIs and user-visible consent flows. Other apps' private data and arbitrary system internals remain inaccessible.
- Additional source adapters require a separate threat model, exact permission rationale, consent UX, retention policy, and platform-version tests.

## D. Three Wolves event routing
- SENTINEL receives allowlisted event envelopes for detection.
- TRACKER attaches source, timestamp, digest, and provenance to review records.
- RESTORER handles user-approved local quarantine/recovery workflows.
- Each consumer receives only the fields required for its role; no wolf receives ambient filesystem/network authority.

## Current implementation status
The native shell contains the bounded local diagnostics ring and lifecycle hooks. It is inert until a real consent surface calls the opt-in gate. The Storage Access Framework adapter and consent UI are not yet implemented. No live device telemetry or file intake is claimed.
