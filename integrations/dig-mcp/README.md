# DIG MCP compatibility recovery

This directory starts a **new compatibility implementation**, not a claim that the historical DIG.tool source or its original schema has been recovered.

## Evidence and lineage

The repository investigation covered both connected GitHub identities:

- `Vanellye`: CodEXgen/ERIA, CodEXgen-2, Ash, WANA, Manticore, DataEnvelopeMint, the-land-of-mu, the-land-of-mu-listening, olpirt-stride-next, Genesis38, spirit-workplay, and other visible repositories.
- `vanellyetm-ux`: Lumi, Ash, write-access, and -ilk--mirror.

The strongest reusable contracts found were:

- Pantheon runtime and contract boundaries in `pantheon/RUNTIME-INTEGRATION.md`.
- TRUE NORTH data envelope, provenance, validation, authorization, and adapter rules in `docs/TRUE-NORTH-DATA-ARCHITECTURE.md`.
- GHOST–OLPIRT bridge and transfer schema in the $ilk mirror.
- Lumi's evidence/promotion ladder and Ash's human-approved knowledge stewardship.

No indexed source matching `DIG.tool` or `DIG_TOOL` was found. Non-indexed repositories/branches remain a search gap. Therefore this runtime is explicitly marked `COMPATIBILITY_SCAFFOLD`.

## Exposed MCP tools

- `dig_runtime_status`: reports runtime identity, state, and disabled capabilities.
- `dig_validate_envelope`: validates a minimal request envelope and always returns `action_taken: false`. An approval reference is not authenticated approval.

No shell, arbitrary code, filesystem mutation, Git write, remote fetch, hardware, wallet, or publication capability is present.

## Run

Requires Node.js 18+.

```sh
DIG_MCP_BEARER_TOKEN='set-a-long-random-secret-in-your-host-secret-store' PORT=8787 npm start
```

- Health: `GET /health`
- MCP endpoint: `POST /mcp`
- Transport: sessionless MCP Streamable HTTP JSON-RPC POST, protocol version `2025-03-26`.
- Authentication: Bearer token required. Keep it in the hosting provider's secret store; never commit it or paste it into chat.

## ChatGPT connection

After deployment to an HTTPS endpoint, configure a private ChatGPT MCP/plugin connection to the endpoint's `/mcp` path using bearer authentication. This repository commit alone does not create or activate that connection. Test with `initialize`, `tools/list`, `dig_runtime_status`, and `dig_validate_envelope` before enabling any further capability.

## Recovery gate

To restore the original interface faithfully, recover its historical tool names, JSON schemas, error behavior, transport assumptions, and authorization semantics from source/history or a known-good export. Add contract fixtures and compatibility tests before expanding the tool list. Keep the original and compatibility namespaces distinct until equivalence is demonstrated.
