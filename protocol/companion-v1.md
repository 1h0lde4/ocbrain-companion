# OCBrain Companion Protocol v1 — draft contract

**Status: provisional integration contract.** The routes below are proposals, not current upstream OCBrain endpoints. Workspace APIs and Principal/authentication integration must be implemented and verified before exposing them.

## Transport invariants

- REST handles queries and commands.
- SSE handles server-to-client event updates.
- SSE event IDs are monotonically increasing within a named stream.
- Clients reconnect with the last durably applied event cursor.
- LAN and explicitly configured private-network connections use the same protocol.
- No WebSocket event path is introduced.
- No public internet route is enabled by default.
- No external relay or push service is required.

## Proposed query surface

All paths below are proposals, not current upstream endpoints.

| Method | Proposed route | Purpose |
|---|---|---|
| GET | `/companion/v1/health` | PC gateway readiness and protocol version |
| GET | `/companion/v1/workspace/projects` | Authorized project-list projection |
| GET | `/companion/v1/projects/{project_id}/sessions` | Sessions within an authorized project |
| GET | `/companion/v1/sessions/{session_id}/discussions` | Discussions within an authorized session |
| GET | `/companion/v1/discussions/{discussion_id}/messages` | Discussion message history |
| GET | `/companion/v1/projects/{project_id}/files` | Authorized project-file projection |
| GET | `/companion/v1/projects/{project_id}/artifacts` | Artifact projection with provenance references |
| GET | `/companion/v1/events` | SSE stream, supports Last-Event-ID |

## Command surface

Mutating requests use a typed CommandEnvelope with a client-generated UUID `command_id`. The PC validates the request, authenticates its Principal, checks target ownership/scope, invokes the Workspace Application Layer, and returns the command lifecycle result.

Duplicate command IDs return the prior result and must not execute again.

Transport-level delivery acknowledgements are distinct from server acceptance, Governance approval, execution, and completion.

## Command lifecycle

The client must represent without conflation:

`ISSUED → ACCEPTED → VALIDATING → EXECUTING → COMMITTED | FAILED | CANCELLED | SUPERSEDED`

Only the PC can authoritatively report acceptance, governance outcome, execution state, or completion.

## File transfer

File transfer will use an authenticated resumable HTTPS endpoint, not WebSocket frames. Each transfer is bound to a project and file/transfer identity. The PC stages incoming bytes in quarantine, validates size/type/hash and scans as appropriate, then uses the canonical Workspace File lifecycle. Upload does not grant instruction or execution authority.

## Network routes

1. Local route: user-approved LAN endpoint.
2. Internet route: direct PC endpoint or user-controlled VPN.
3. Optional relay: out of scope for v1; may be designed only after explicit user opt-in.

The client must never perform router configuration, open firewall ports, enroll in a VPN, or publish the PC API without explicit user action.

## Security prerequisites before enabling requests

- Verified PC identity and authenticated device identity.
- TLS with deliberate trust/pinning lifecycle.
- Device-specific revocation.
- Replay protection and server-side idempotency.
- Per-operation authorization through the OCBrain Application Layer/Governance.
- Bounded request, response, and file sizes.
- Redacted errors and auditable security events.
