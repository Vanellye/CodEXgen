# Codex Upgrade Register — 2026-12-26

Status: audit branch opened; no production/default-branch changes.

## Execution boundary
This repository can be inspected and reviewed through GitHub. A runner with repository checkout credentials and the project's actual runtime is still required before claiming dependency upgrades, migrations, tests, builds, or deployment. Do not treat manifest edits alone as a verified upgrade.

## Required workflow
1. Capture the exact base commit, lockfile state, toolchain versions, database engine/version, migration head, and CI baseline.
2. Create an isolated restore point/backup before any schema or data migration.
3. Resolve dependency updates with the native package manager in a reproducible environment; update lockfiles in the same commit.
4. Run static checks, unit/integration tests, migration dry-run, schema drift checks, and application build.
5. Run migration against a disposable database snapshot first; verify counts, constraints, indexes, integrity checks, and rollback.
6. Preserve canonical language/symbol records and stable identifiers. Use append-only, versioned successor records for semantic changes.
7. Publish an evidence-backed pull request. No merge, deployment, live database write, destructive cleanup, or secret change without a separate approved gate.

## Scope
- Dependency inventory: identify direct/transitive dependencies and actual upstream compatibility.
- Database inventory: identify live engines, schema owners, migrations, backup/restore strategy, indexes, constraints, and data lineage.
- Security: least-privilege credentials, no credentials in logs, dependency vulnerability review, and supply-chain provenance.
- Runtime: verify build toolchains match pinned requirements and preserve declared platform support.

## Current inspection findings
- CodEXgen declares PGlite, PostgreSQL client `pg`, and Kysely; its `build` script chains `db:migrate`. The referenced `scripts/migrate.mjs` was not accessible at the inspected path, so the migration runner's behavior has not been verified.
- CodEXgen includes `app/src/main/assets/orchid/orchid-symbol-database.v1.json` and a Kotlin read-only loader. Existing documentation requires stable IDs, fixed-width bit preservation, and versioned successor records. Do not rewrite the canonical dataset in place.
- olpirt-stride-next has a Go module (`go 1.23`) and a C++11 CMake project. No `go.sum` was found at the inspected path. Confirm dependency graph and build targets before changing toolchain declarations.
- Genesis38 uses Android Gradle Plugin 8.7.3, compileSdk 35, minSdk 26, targetSdk 34. Update only after confirming wrapper, Java, SDK, and CI compatibility.

## Evidence required to close
- Exact commands and toolchain versions.
- Dependency diff and lockfile diff.
- Database backup identifier/hash, migration dry-run output, pre/post schema diff, integrity results, and rollback test.
- CI run URL and passing test/build results.
- Reviewer disposition and residual risks.
