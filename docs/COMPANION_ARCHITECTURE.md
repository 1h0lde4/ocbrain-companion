# OCBrain Companion architecture

Status: implementation baseline for the separate Companion repository. This document constrains Companion work; it does not modify or supersede OCBrain's authoritative Workspace architecture.

## 1. Authority and scope

The Companion is a client of OCBrain, not a second OCBrain.

- The PC is the sole authority for Workspace state, principal ownership, Governance, verification, execution, file ingestion, artifact provenance, and task outcomes.
- The Android app renders the same Project / Session / Discussion / Message / Task / Execution / File / Artifact domain.
- The Companion has no independent cognitive kernel, task executor, project database, or memory store.
- The PC integration must call the Workspace Application Layer and query projections; it must not call Orchestrator, Planner, WorkflowRuntime, ExecutionRuntime, adapters, or storage directly from the network transport.
- The OCBrain repository's canonical docs/architecture/WORKSPACE_ARCHITECTURE.md is the normative semantic reference. Its existing core/workspace/domain.py is explicitly a non-conformant candidate and must not be treated as an approved model.

## 2. User-control and deployment

Normative Companion rule: no separate external service is required for any core feature.

Default:
- PC gateway is an optional module mounted in the existing OCBrain desktop application lifecycle.
- Phone connects directly to the PC on the local network.
- Internet connectivity is disabled until the owner configures it.
- Remote access uses a direct, user-configured PC endpoint or a private VPN controlled by the user.
- The application does not modify router configuration, open firewall ports, create port forwarding, enroll in a VPN, or expose a listener publicly without explicit user action.
- The app does not require a cloud account, subscription, hosted broker, relay, external notification provider, analytics, or remote telemetry.

Optional:
- A user-operated relay can be added only after explicit owner choice. It is not a dependency of the APK or desktop.
- A private VPN is an optional route chosen and configured by the owner, not an OCBrain-managed account or service.

Connectivity limits:
- Direct remote reachability depends on the owner's network. Carrier-grade NAT, symmetric NAT, firewall policy, and restrictive networks can prevent direct connections.
- If direct connectivity fails, Companion must explain the limitation and leave the decision to the owner. It must not silently fall back to a hosted service.
- A VPN or relay route may be shown only when the owner has configured it.

## 3. Transport

- REST for queries and commands.
- SSE for PC → phone event delivery, including monotonic event sequence IDs and replay after a cursor.
- Same protocol semantics over LAN, direct internet endpoint, or user-controlled VPN.
- No WebSocket parallel event architecture.
- Large file bytes use a separate resumable transfer API, not SSE.
- Offline drafts and synchronization metadata are local client state; authoritative Workspace state stays on the PC.

## 4. Workspace model and navigation

Hierarchy:

    Project
      └─ Session
           └─ Discussion
                ├─ Message
                └─ Task
                     └─ Execution
                          └─ Artifact
      └─ File (project-scoped)

Required mobile areas:
1. Home: connection state, recent authorized workspace items, approvals/alerts, running tasks and recent results.
2. Projects: project list, lifecycle, project search, sessions, settings.
3. Discussions: sessions, independent discussions, messages, branch lineage, task status, composer and attachments.
4. Files & Artifacts: project-scoped file explorer, quarantine/acceptance state, preview/download, artifact version, lineage and verification dimensions.
5. Settings: paired PCs/devices, local discovery permission, user-configured remote endpoint/VPN route, device revocation, data/cache controls, privacy controls.

Mobile navigation adapts layout but never changes domain identity or hierarchy. A mobile discussion switcher is a presentation of distinct Discussion IDs, not a combined conversation.

Context flows downward only:
Project → Session → Discussion → Task → Execution.

Sibling discussions have zero context leakage. Server-side authorization and context validation are mandatory; the client cannot enforce the invariant alone.

Workspace persistence is not Memory. The mobile cache must not promote or write Memory. The User Cognitive Model is never an authority source.

## 5. Files versus Artifacts

Files:
- Project-scoped canonical UUID identity.
- Relative paths only in user-facing metadata; never expose absolute host paths or storage locators.
- Inbound files are quarantined and validated before becoming visible to the project.
- File version/concurrency semantics are preserved.
- Selected, attached, referenced, read, in-context, indexed, and memorized are independent interaction properties.
- Upload never grants execution authority.

Artifacts:
- Versioned, provenance-bearing objects.
- Preserve source task/execution IDs, input file/artifact IDs, capability/model metadata, and verification status.
- A File promoted to an Artifact remains a distinct File; promotion does not mutate its domain type.
- Verification status, contradiction relations, and supersession relations remain independent.

## 6. Commands and authority

Every mutation is a typed command with a client-generated command_id.

- The phone may supply the command ID, command type, timestamp, target entity, and payload.
- The phone may not assert issued_by, principal ID, ownership, device role, permission, Governance decision, or execution result.
- The PC derives principal and device identity from paired-device authentication.
- The PC runs the existing GovernanceKernel for operations requiring authorization.
- The PC Workspace Application Layer owns idempotency, transactional mutation, EventStream append-before-projection, and the response.
- A duplicate command ID returns its original outcome and never re-executes.
- The transport gateway never calls Runtime or mutates projections.

## 7. Authentication and trust

Before any network operation is enabled, the implementation must provide:
- explicit one-time pairing approved on the PC;
- independently generated device identity per phone;
- PC identity verification;
- private-key protection using platform keystores;
- a standard, reviewed secure-channel protocol (no custom cryptography);
- TLS with PC certificate/public-key pinning established during pairing;
- per-device authentication and revocable credentials;
- explicit operation permissions enforced by the PC;
- replay protection, request limits, payload limits, and audit events;
- key rotation, device replacement, recovery and revocation semantics.

A paired identity is not unlimited authority. Network reachability is not authorization.

The initial implementation intentionally leaves these facilities disabled. Do not substitute a development token, self-signed certificate trust prompt without identity verification, or custom cryptographic handshake.

## 8. Offline and event synchronization

- Commands are persisted in a client outbox before transmission, with a stable command ID.
- Client retries reuse the same ID and never create a new command merely because a response was lost.
- PC-side command idempotency is mandatory.
- SSE uses the canonical event sequence cursor.
- On reconnect, phone requests events after its last durably applied cursor.
- Cursor advances only after an event is durably applied to the local projection cache.
- Duplicate events are harmless; out-of-order events are buffered or trigger resynchronization.
- Missing/compacted history triggers an explicit full projection resync, not silent continuation.
- UI distinguishes queued, transmitted, delivered, authenticated, accepted, executing, and completed.
- A transport acknowledgment is never represented as Governance approval or successful execution.

## 9. Android platform

- Android 17 / API 37 local-network access is requested only when the user enables LAN connection/discovery.
- Internet permission does not imply user consent to enable internet routes.
- No FCM or third-party push is required. Foreground SSE is the initial live-update model; reconnection and full synchronization recover missed state.
- Background operation remains subject to Android lifecycle restrictions. Immediate delivery while app is force-stopped is not promised.
- Notifications are local and derived from synchronized Workspace state.

## 10. File transfer

- Chunked/resumable transfer separate from SSE.
- Per-chunk and whole-file integrity verification.
- Bounded file size, accepted MIME/format policy, decompression limits and path normalization.
- PC staging/quarantine, malware/content validation and acceptance before project visibility.
- File IDs, not absolute paths, cross the protocol.
- Download authorization is checked on every transfer session/chunk; expired/revoked device access terminates transfers.
- No automatic execution of received files.

## 11. Non-goals

- Second Workspace database.
- Second cognitive kernel or runtime.
- Mandatory relay, broker, cloud account or vendor service.
- Public unauthenticated PC API.
- Automatic router/VPN/firewall modification.
- WebSocket-based alternate event system.
- Automatic Memory promotion from mobile files/discussions.
- Silent cross-project or sibling-discussion context sharing.
