# OCBrain Companion

Android companion client and PC-side integration contracts for OCBrain.

Status: initial implementation in progress. The Android Workspace shell and protocol/gateway contracts are present. This is not yet a production-ready communication channel and no distributable APK is claimed.

## Product boundary

OCBrain Companion is a mobile client for the existing OCBrain Workspace. The OCBrain PC remains the sole authority for workspace state, governance, approvals, task execution, files, artifacts, and results.

The Companion must not implement a second cognitive kernel, independent execution authority, or a parallel Workspace database.

## User-control default

- No mandatory cloud service, hosted relay, broker, vendor account, or subscription.
- Local-network connectivity is the default.
- Internet connectivity is opt-in and uses a direct PC endpoint or a private VPN controlled by the user.
- A relay may be added only when the user explicitly requests and operates/configures it.
- No automatic router changes, port forwarding, VPN enrollment, or public API exposure.
- The PC-side gateway is an optional module in the OCBrain desktop lifecycle, not a separately required Windows service.
- No FCM, analytics, telemetry, crash-reporting service, or third-party push service is required.

## Workspace model

The mobile client follows the canonical OCBrain hierarchy:

    Project
      ├─ Session
      │    └─ Discussion
      │         ├─ Message
      │         └─ Task
      │              └─ Execution
      │                   └─ Artifact
      └─ File (project-scoped)

Context inheritance is downward only: Project → Session → Discussion → Task → Execution. Sibling discussions remain isolated. Workspace persistence is not Memory. Files and Artifacts remain distinct domain concepts.

The upstream OCBrain Workspace architecture remains authoritative for Workspace semantics. Companion-specific integration rules are recorded in docs/COMPANION_ARCHITECTURE.md.

## Transport

- REST for queries and commands.
- Server-Sent Events (SSE) for server-to-client updates.
- Monotonic event sequence/cursor and reconnect/replay.
- Same application protocol over LAN and user-configured private network routes.
- No WebSocket-based parallel event architecture.
- No relay in the default design.

All mutations are typed commands with client-generated idempotency IDs. The PC derives the issuing principal from authenticated device identity; the phone cannot assert its own authority. Governance and the existing Workspace application layer remain mandatory.

## Repository layout

- android/ — native Android application (Kotlin + Jetpack Compose).
- pc/ — PC-side protocol contracts and fail-closed integration boundary.
- protocol/ — transport-neutral protocol schemas.
- docs/ — architecture, security boundaries, and implementation status.

## Build

The Android project requires JDK 17 or newer, Gradle 9.9.1, and Android SDK Platform 37:

    cd android
    gradle assembleDebug testDebugUnitTest

A GitHub Actions workflow performs the Android build and Python contract tests. The current execution environment did not have an Android SDK, so an APK build must be confirmed by CI before it is described as build-verified.

The Python contract tests use the standard library:

    python -m unittest discover -s pc/tests -v

## Security status

The first implementation deliberately does not enable network access, pairing, tokens, certificate trust, or encryption. Do not expose an OCBrain endpoint to the public internet. Do not use cleartext HTTP for LAN or remote sessions.

Device pairing, cryptographic identity, key rotation/revocation, end-to-end encryption, authorization integration, replay protection, durable synchronization, and file quarantine integration must be implemented and security-tested before network operations are enabled.

See docs/IMPLEMENTATION_STATUS.md.
