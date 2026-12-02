# DIG and CANIS ChatGPT interface recovery

This branch preserves recovered source artifacts and provides a separate MCP compatibility scaffold. It does not claim that every historical DIG component has been recovered or that the service is deployed.

## Recovered historical source

A repository-wide commit search found:

- Commit: `19dd0dc9c3548287d1dc1d0110049bc8d5aac087`
- Repository: `Vanellye/olpirt-stride-next`
- Date: 2026-11-30
- Message: `feat(canis): add DIG verification and ChatGPT API contract`
- Parent: `d028b2309d0df092bc76f6bf8140763bf09d8084`

The commit adds:
- `gateway-go/dig.sh`: Termux Bash verification runflow (Git hygiene, native companion registry, Go tests/build, OpenAPI checks, gateway health, bearer-auth rejection, registry discovery, and companion interactions).
- `gateway-go/openapi.yaml`: OpenAPI 3.1 REST contract for CANIS Sett Gateway with `getGatewayHealth`, `listCanisCompanions`, `getCanisCompanion`, and `interactWithCanisCompanion`.
- `gateway-go/main.go`: authenticated Go HTTP server backed by the native CANIS bridge.
- `gateway-go/native/`: Go/C++ native bridge and tests.

The exact DIG runflow and OpenAPI contract are preserved under `legacy/` in this branch. Their source commit is retained as provenance. The shell script is a verification runner, not itself the ChatGPT server. The OpenAPI file is a REST Action contract, not an MCP manifest.

## Runtime architecture

- Original CANIS REST server: Go gateway at `gateway-go/main.go` in the source repository.
- Original ChatGPT-facing contract: OpenAPI 3.1 at `gateway-go/openapi.yaml`.
- DIG verification runflow: `legacy/dig.sh`.
- MCP compatibility scaffold: `server.mjs` (read-only status and envelope validation only).

The previously configured private CANIS Sett Gateway MCP endpoint is a separate existing integration; its reachability and current ChatGPT connection status have not been re-probed in this branch operation.

## MCP scaffold

- `dig_runtime_status`
- `dig_validate_envelope`

The scaffold is authenticated, read-only, and deliberately separate from the historical CANIS REST contract. It does not execute the DIG shell script or call the native CANIS gateway. No arbitrary shell, Git write, filesystem mutation, hardware, wallet, or publishing capability is enabled.

## Deployment and ChatGPT reconnection

The repository branch is not a live service. To reconnect ChatGPT, deploy the original Go gateway or the MCP adapter to a public HTTPS host, configure a bearer secret in the host's secret manager, and connect the private ChatGPT plugin to the correct endpoint and schema. The OpenAPI contract can support an Actions-style connector; the MCP adapter supports an MCP connection. Do not mix their transports.

## Evidence status

- `SOURCE_VERIFIED`: historical commit and source files inspected.
- `SOURCE_PRESERVED`: DIG runflow and OpenAPI contract copied with source commit recorded.
- `IMPLEMENTATION_PROPOSED`: compatibility MCP scaffold added.
- `NOT_RUN`: no Go build, shell DIG run, MCP protocol test, deployment, live health check, or ChatGPT invocation was performed by this branch update.
- `NOT_CONFIGURED_HERE`: no production bearer token or deployment secret is included.
