# OCBrain Companion protocol v1 (initial contract)

Status: initial contract. Command/query/SSE contracts are under implementation. Pairing, secure channel establishment, file transfer, and production event replay are not yet implemented.

## Design constraints

1. PC remains the only Workspace, Governance, Verification, and Execution authority.
2. Phone is a paired client. It never supplies its own trusted principal identity.
3. No mandatory relay, hosted service, broker, FCM, analytics service, or cloud account.
4. LAN is the default route. Internet access is user-configured direct connectivity or a user-controlled private VPN.
5. REST carries queries and commands. SSE carries server-to-client events.
6. A relay, if explicitly added later, is ciphertext-only delivery infrastructure and cannot authorize or execute commands.
7. The same protocol and authorization semantics apply over every route.

## Command request

The phone sends a client-generated idempotency ID. The body intentionally omits issued_by, principal_id, device permissions, and governance decisions. The PC derives those values from the authenticated paired-device record.

Required fields:

- protocol_version: currently 1.0
- command_id: UUID generated once by the client and reused for retries
- command_type: typed operation name, e.g. task.submit
- issued_at: timezone-aware ISO-8601 timestamp
- payload: JSON object
- target_entity_id and target_entity_type: supplied together when scoped to an entity

A retry with the same command_id must return the original result and must never execute a second time. That guarantee belongs to the PC Workspace Application Layer, not the mobile client or network gateway.

## Workspace queries

The read API exposes only PC-owned projections. Query resources are:

- projects
- sessions
- discussions
- messages
- tasks
- executions
- files
- artifacts

The PC must enforce principal authorization on both the requested scope and returned rows. Unauthorized project existence must not leak through empty-result differences, counts, error details, or search metadata.

A Discussion query must include its parent Session and Project scope. The PC independently verifies the complete hierarchy.

## Server-Sent Events

- Each event has a stable event_id and a monotonically increasing positive sequence.
- The SSE id field is the decimal sequence number.
- Reconnect uses Last-Event-ID; query after_sequence is an alternative when no header is present.
- If both cursor values are supplied, they must agree.
- Replay returns events strictly after the supplied cursor, filtered for the authenticated principal/device.
- Event IDs, sequence cursors, and execution IDs remain distinct identifiers.

## Delivery states

These are distinct facts and must not be collapsed:

- queued: stored by a transport component; no claim about PC acceptance
- delivered: bytes reached the receiving device
- authenticated: sender/device identity was validated
- accepted: PC Application Layer accepted the command
- executing: runtime began the execution
- completed: task reached a terminal outcome

A relay receipt cannot mean accepted, authorized, executing, or completed.

## Files

File bytes are transferred separately from SSE and from command JSON. Transfer must be resumable and integrity-checked. The PC stages incoming bytes in quarantine, validates size/type/content, scans supported formats, and only then exposes an accepted file in the target Project.

The mobile client never supplies an absolute PC filesystem path. File IDs are canonical identities; storage locators remain PC-internal. Upload does not grant execution authority. File and Artifact remain separate types.

## Error semantics

Errors must distinguish authentication failure, authorization denial, invalid contract, stale cursor, unsupported protocol version, unavailable host, and transient transport failure. Detailed host internals and filesystem paths must not be returned to the phone.

## Explicitly not in v1 implementation yet

- QR pairing and trusted PC identity establishment
- Device key generation/storage, key rotation, revocation
- End-to-end encryption and certificate/public-key pinning
- TLS server lifecycle in the OCBrain desktop
- LAN discovery and Android 17 permission UX
- Direct internet endpoint validation / VPN connection UX
- Durable client outbox/inbox and crash-safe retries
- Workspace API/projection integration upstream
- File chunk upload/download and quarantine integration
- Notifications and background synchronization
