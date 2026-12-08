# OCBrain Companion — Architecture and integration boundary

**Status:** implementation baseline for this Companion repository; transport/security details remain provisional until their proof obligations are met.

## Product definition

OCBrain Companion is an Android client for the OCBrain PC Workspace. It is not a second Workspace, cognitive kernel, memory system, Orchestrator, GovernanceKernel, or execution runtime.

The PC is authoritative for Project, Session, Discussion, Message, Task, Execution, File and Artifact state; identity and ownership; Governance decisions; execution outcomes; file ingestion; event history; and synchronization sequence. Android presents those resources and requests changes through the PC application boundary.

## User-control default

- No mandatory cloud relay, hosted broker, account, subscription, analytics service, or push provider.
- PC gateway is hosted inside the OCBrain desktop lifecycle, not a separate mandatory Windows service.
- Local networking is the default.
- Internet access is opt-in and configured by the owner using a direct endpoint or a private VPN they control.
- An optional relay is permitted only after explicit user request and user-controlled deployment/configuration.
- No automatic router/firewall changes, port forwarding, VPN enrollment, DNS setup, or public exposure.
- Remote mode remains disabled until explicitly configured.
- Disconnect and remote-access disablement must always be available to the owner.

If the PC is behind unreachable NAT/CGNAT and no owner-controlled VPN or reachable endpoint exists, remote connectivity may be unavailable. The product must explain the constraint rather than silently introduce a third-party service.

## Workspace model

The mobile client follows the upstream hierarchy:

```
Project
  ├─ Session
  │    └─ Discussion (branchable)
  │         ├─ Message (append-only)
  │         └─ Task
  │              └─ Execution
  │                   └─ Artifact (versioned/provenance-bearing)
  └─ File (project-scoped)
```

Context inheritance flows downward only: Project → Session → Discussion → Task → Execution. Sibling discussions have zero context leakage. Workspace persistence is not Memory. Files and Artifacts are distinct domain concepts. File interaction properties such as selected, attached, referenced, read, in-context, indexed and memorized must not be collapsed into one lifecycle.

The upstream `docs/architecture/WORKSPACE_ARCHITECTURE.md` remains authoritative for Workspace semantics. This document adapts those requirements to the mobile client; it does not replace or amend the upstream architecture.

## UI model

The initial mobile navigation has Home, Projects, Discussions, Files & Artifacts, and Settings. On small screens, parallel desktop discussion tabs become a discussion switcher/navigation stack; entity identity and isolation are unchanged. No sample project or fabricated discussion content may be shown as real workspace data.

## Transport

- REST for commands and queries.
- SSE for server-to-client event deltas.
- Monotonic sequence/cursor and replay after reconnect.
- No WebSocket-based parallel event architecture.

LAN and internet/private-VPN paths carry the same protocol. A transport route is not an authority boundary. Commands carry client-generated UUID idempotency keys. Delivery, command acceptance, Governance approval, execution, and completion are distinct states. The phone must not optimistically display authoritative mutations or approvals.

## Network routes

1. Existing authenticated LAN route.
2. Explicitly configured direct internet endpoint.
3. Explicitly configured owner-controlled VPN route.

The owner selects and controls the route. Discovery may suggest a LAN PC but may not silently pair, trust, or connect to it. No cleartext HTTP, arbitrary certificate trust, or public listener before security and pairing requirements are implemented and tested.

## PC gateway boundary

The PC gateway is a thin adapter hosted inside the OCBrain desktop lifecycle. Query handlers read authorized Workspace projections/query services. Command handlers call the Workspace Application Layer. Event handlers subscribe to the authoritative event/projection update mechanism and expose SSE cursors. File handlers use canonical file-ingestion/quarantine rules.

The gateway must not call low-level runtime internals from the client-facing layer and must not decide Governance outcomes. The current upstream repository does not yet establish a verified full Workspace API/Principal integration surface. The Companion must not create a duplicate domain/service implementation to work around that gap.

## Security and delivery

Before enabling network operations, implement and test device identity, owner-approved pairing, key rotation/revocation, PC identity verification, TLS trust/pinning, per-operation authorization, replay resistance, command idempotency, bounded request/response/file sizes, durable synchronization, and safe errors. File transfers must be resumable, integrity-checked, project-bound, quarantined, and accepted by the PC.

End-to-end encryption must use an established audited protocol/library. This repository does not implement custom cryptography.

## Explicit non-goals for the initial slice

- No cloud relay.
- No FCM dependency.
- No hosted account or identity provider.
- No duplicate Workspace database.
- No second cognitive runtime.
- No public API listener.
- No execution outside the existing OCBrain Governance path.
