# OCBrain Companion

Android companion client and PC-side integration contracts for OCBrain.

> **Status:** early implementation scaffold. This repository does not yet provide a production-ready communication channel or a distributable APK.

## Product boundary

OCBrain Companion is a mobile client for the existing OCBrain Workspace. The OCBrain PC remains the sole authority for workspace state, governance, approvals, task execution, files, artifacts, and results.

The Companion must not implement a second cognitive kernel, independent execution authority, or a parallel Workspace database.

## User-control default

- No mandatory cloud service, hosted relay, broker, vendor account, or subscription.
- Local-network connectivity is the default.
- Internet connectivity is opt-in and uses a direct PC endpoint or a private VPN controlled by the user.
- A relay may be added only when the user explicitly requests and operates/configures it.
- No automatic router changes, port forwarding, VPN enrollment, or public API exposure.
- The PC-side gateway is part of the OCBrain desktop lifecycle, not a separately required Windows service.

## Workspace model

The mobile client follows the canonical OCBrain hierarchy:

```
Project
  ├─ Session
  │    └─ Discussion
  │         ├─ Message
  │         └─ Task
  │              └─ Execution
  │                   └─ Artifact
  └─ File (project-scoped)
```

Context inheritance is downward only: Project → Session → Discussion → Task → Execution. Sibling discussions remain isolated. Workspace persistence is not Memory. Files and Artifacts remain distinct domain concepts.

The upstream OCBrain Workspace architecture remains authoritative for Workspace semantics. Companion-specific integration rules are recorded in `docs/architecture/COMPANION_ARCHITECTURE.md`.

## Transport

- REST for queries and commands.
- Server-Sent Events (SSE) for server-to-client updates.
- Monotonic event sequence/cursor and reconnect/replay.
- Same application protocol over LAN and user-configured private network routes.
- No WebSocket-based parallel event architecture.

All mutations are typed commands with client-generated idempotency IDs. A network route or optional relay never becomes an execution or governance authority.

## Repository layout

- `android/` — Android application.
- `pc/` — PC-side protocol contracts and future integration boundary.
- `protocol/` — transport-neutral protocol definitions.
- `docs/` — architecture, threat model, and implementation status.

## Development status

The current scaffold implements the Android Workspace shell and transport-neutral protocol value objects. It deliberately does not pretend that upstream Workspace APIs, authentication/Principal support, PC integration, device pairing, end-to-end cryptography, file ingestion, or internet reachability are already implemented.

See [Implementation status](docs/IMPLEMENTATION_STATUS.md) before treating any feature as available.

## Build

The Android project uses Kotlin, Jetpack Compose, and Gradle. Build with a locally installed compatible JDK and Android SDK:

```bash
cd android
gradle assembleDebug
```

The Python contract tests use the standard library:

```bash
cd pc
python -m unittest discover -s tests -v
```

A GitHub Actions workflow builds the debug APK and runs protocol tests. A distributable APK is not yet provided. See the build notes in `android/README.md`.

## Security

Do not expose the PC gateway to the public internet. Do not use cleartext HTTP for LAN or remote sessions. Device pairing, certificate/key pinning, authorization, replay protection, and file quarantine must be implemented and security-tested before enabling network operations.
