# DIG transient gateway

This branch preserves recovered historical DIG/CANIS artifacts and adds a separate transient MCP staging gateway. The gateway is not the historical DIG executable and does not execute repository operations.

## Transient gateway v0.2.0

- MCP endpoint: `POST /mcp` (Streamable HTTP JSON-RPC; stateless request/response mode).
- Health endpoint: `GET /health`.
- Authentication: bearer token from `DIG_MCP_BEARER_TOKEN`; no token is committed.
- Transient state: in-memory only, default TTL 5 minutes; configurable from 30 seconds to 15 minutes using `DIG_TRANSIENT_TTL_MS`.
- Tools: `dig_runtime_status`, `dig_stage_request`, `dig_get_request`.
- Allowlisted request labels: `verify_source`, `validate_contract`, `inspect_status`.
- Staging requires `dry_run: true`; duplicate request IDs are rejected until expiry.
- Staged requests expire automatically and are lost on process restart.

The gateway validates and stages a bounded request envelope. It does not execute `dig.sh`, spawn a shell, invoke the Go/C++ CANIS runtime, mutate files or Git, fetch remote data, touch hardware, or publish anything. A staged request is `STAGED_HOLD`, not approval or completion.

## Local verification

Requires Node.js 20 or later:

```sh
npm test
DIG_MCP_BEARER_TOKEN='set-in-host-secret-manager' npm start
```

Never commit a production bearer token. Use the hosting provider's secret manager.

## Historical source provenance

A repository-wide commit search found commit `19dd0dc9c3548287d1dc1d0110049bc8d5aac087` in `Vanellye/olpirt-stride-next` (2026-11-30), message `feat(canis): add DIG verification and ChatGPT API contract`.

That historical commit contains:
- `gateway-go/dig.sh`: Termux Bash verification runflow.
- `gateway-go/openapi.yaml`: OpenAPI 3.1 REST contract for CANIS Sett Gateway.
- `gateway-go/main.go`: authenticated Go HTTP server.
- `gateway-go/native/`: Go/C++ bridge and tests.

The exact DIG runner and OpenAPI contract are preserved in `legacy/` on this branch. The shell script is a verification runner, not the ChatGPT server. The OpenAPI contract is a REST Actions contract, not an MCP manifest. The Go gateway is a separate runtime.

## Release evidence

- Historical source: inspected and preserved with provenance.
- Go/native gateway: a separate GitHub Actions run passed on `olpirt-stride-next` commit `681b1f39519ffa680df8e08676c1920e81b729c0`.
- Transient MCP gateway: implementation and tests committed; its own CI result must be checked before claiming tests passed.
- Deployment, live endpoint health, production token configuration, private ChatGPT connection, and live companion interaction: not verified by these commits.
- `main` has not been modified or merged.
