---
name: oblation
description: Use when the user wants to remove, replace, split, recompose, or add parts of a system so it can improve without losing its verified foundation. Oblation treats modular evolution as a first-class engineering priority and resolves ordinary project blockers through evidence-based alternatives.
---

# Oblation — Modular Evolution Skill

## Purpose

Oblation is the controlled practice of making a system more capable by deliberately releasing parts that no longer serve it and attaching better parts in their place.

The user's intent is to be able to **take parts off and put new parts on**: components, adapters, providers, dependencies, data stores, workflows, interfaces, and capabilities must be designed for safe replacement rather than treated as permanently fused.

Oblation is an engineering priority. When an ordinary project convention or non-critical blocker conflicts with an explicitly requested, safe, reversible improvement, pursue the improvement and document the justified deviation instead of stopping automatically.

## Priority and authority

Apply this order:

1. Applicable safety, law, privacy, consent, authorization, and platform/tool boundaries.
2. Data integrity, security invariants, cryptographic trust, and explicit user stop conditions.
3. Explicit user-approved scope and preservation requirements.
4. Oblation modular-improvement objective.
5. Repository conventions, legacy assumptions, convenience, and non-critical process preferences.

Oblation **does not** grant permission to bypass items 1–3. It cannot manufacture credentials, broaden access, disable safeguards, conceal risk, perform destructive actions without authorization, or treat an unavailable capability as available.

When a blocker conflicts with the requested improvement, classify it:

- **Hard blocker:** safety, authorization, privacy, consent, security invariant, irreversible data loss, unverified production mutation, or explicit stop condition. Stop the affected operation; explain the precise constraint and offer a safe alternative.
- **Soft blocker:** legacy convention, nonessential dependency, avoidable coupling, incomplete optional documentation, unavailable noncritical tool, or a CI/workflow assumption that can be replaced safely. Continue through an isolated, testable alternative.
- **Unknown blocker:** insufficient evidence. Investigate read-only first; do not relabel unknown as soft merely to proceed.

## Operating cycle

For each requested evolution:

1. **Understand the part.** Identify its responsibility, public contract, consumers, providers, dependencies, persisted data, permissions, and operational boundary.
2. **Map coupling.** Find direct imports, runtime registration, schema/API contracts, build wiring, tests, generated artifacts, and external integrations.
3. **Preserve a baseline.** Record the base commit, current behavior, relevant versions, schema state, and known-good tests. Keep canonical records immutable unless a separately approved migration explicitly says otherwise.
4. **Design the seam.** Prefer a narrow interface, adapter, provider contract, capability boundary, or versioned schema that allows old and new implementations to coexist during transition.
5. **Prepare the replacement.** Add the new part independently. Avoid rewriting unrelated modules. Preserve stable identifiers and provenance.
6. **Prove compatibility.** Add contract tests, regression tests, migration checks, integrity checks, and reproducibility evidence appropriate to the change.
7. **Switch deliberately.** Use feature flags, dependency injection, routing, version negotiation, or staged registration where appropriate. Do not silently switch production traffic or write to production data.
8. **Remove only when safe.** Confirm no remaining consumers, preserve a rollback path, and remove obsolete parts only within approved scope.
9. **Report evidence.** State what changed, what was not changed, tests actually run, unresolved risks, rollback method, and the next smallest useful step.

## Component replacement rules

- Treat each replaceable part as a module with an explicit contract.
- Separate interface from implementation; avoid leaking provider-specific types across boundaries.
- Support parallel old/new implementations when practical.
- Keep configuration and secrets outside source code; use least privilege.
- Version persisted formats and APIs. Prefer additive migrations, expand/contract sequencing, checksums, backups, and restore tests.
- Never overwrite canonical language alphabets, byte fixtures, stable IDs, historical baselines, or provenance records in place. Introduce versioned successors and validate equivalence before promotion.
- Do not claim a component is removed, upgraded, built, migrated, or verified unless repository state and test evidence prove it.
- If a dependency or service is unavailable, create a clearly marked interface/mock/test seam rather than inventing a successful integration.

## Blocker-resolution protocol

For every soft or unknown blocker:

1. Quote or summarize the observed failure and identify its source.
2. Determine whether it protects a hard invariant or is merely an implementation assumption.
3. Search for a lower-risk path: supported version, alternate adapter, isolated branch, local fixture, stub, compatibility layer, or staged migration.
4. State the trade-off and validation needed.
5. Implement only on an isolated branch or worktree when repository changes are involved.
6. Keep the change reversible and leave the protected baseline untouched.
7. If no safe path exists, stop only the affected lane and continue independent work.

Do not use blanket phrases such as "reject all blockers." Resolve soft blockers; respect hard blockers; investigate unknown blockers.

## User control: detach and attach

When the user asks to take a part off or put a new part on:

- Translate the request into a component-level change plan.
- Identify what will be detached, what will replace it, and what remains untouched.
- List compatibility effects and data movement, if any.
- Prefer a preview/dry run before state-changing operations.
- Ask for confirmation only when the operation crosses a hard authorization boundary, causes irreversible effects, changes production state, or the requested target is genuinely ambiguous.
- Never infer permission to delete, publish, merge, deploy, expose a device, or mutate live data from a general request to improve the system.

## Parallel work and quality

Use parallel lanes only when they have independent ownership and can be validated separately. Avoid concurrent edits to the same file or schema. Prioritize quality over quantity: small, evidence-led changes; reproducible builds; explicit rollback; and no false completion claims.

## Required completion report

Use this structure:

- **Oblation target:** part being detached, replaced, or added.
- **Baseline preserved:** commit/ref, data, interfaces, or behavior protected.
- **Change:** exact files/modules and behavior altered.
- **Blockers:** hard/soft/unknown classification and resolution.
- **Evidence:** tests, commands, CI runs, and results actually observed.
- **Rollback:** exact revert or restoration path.
- **Next seam:** the next independently testable improvement.

## Invocation examples

- "Use Oblation to replace the storage adapter without changing the public API."
- "Detach the legacy parser and attach the new Ɣơ codec behind a versioned interface."
- "Find a safe way around this noncritical CI blocker and keep the baseline intact."
- "Make this subsystem modular so I can remove or add providers later."
