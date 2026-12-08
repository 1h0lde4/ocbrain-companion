# Implementation status

Updated with the initial repository foundation.

| Area | Status | Evidence / limitation |
|---|---|---|
| Android project/build configuration | Implemented, not yet build-verified here | Kotlin + Compose project, API 37; CI configured |
| Android Workspace navigation shell | Implemented | Home, Projects, Discussions, Files & Artifacts, Settings |
| Workspace client value objects | Implemented | Read-model types and hierarchical scope validation |
| Transport-neutral command contract | Implemented | Strict parser, UUID/idempotency ID, no client-supplied principal |
| PC gateway boundary | Implemented as dependency-injected contract | No listener or standalone service created |
| Governance mediation seam | Implemented as mandatory injected port | Denial blocks command submission |
| Principal-filtered query seam | Implemented as mandatory injected port | Actual Workspace query service not yet wired |
| SSE event adapter | Implemented as optional FastAPI router | Requires event source and authenticator from OCBrain |
| PC desktop composition integration | Not implemented | Must be wired in OCBrain repository after Workspace application services exist |
| Device pairing / QR | Not implemented | No credential is generated or accepted |
| Device authentication implementation | Not implemented | Authenticator port is required; no permissive fallback |
| TLS and PC identity pinning | Not implemented | Network operations are not enabled |
| End-to-end encryption | Not implemented | Must adopt reviewed protocol/library, no homemade cryptography |
| Durable Android outbox/cache | Not implemented | No local Workspace database |
| LAN discovery and permission UX | Not implemented | API 37 permission declared; no discovery/network calls |
| Internet endpoint / VPN UI | Not implemented | No external route or service configured |
| Relay | Not implemented | Optional only; absent from default |
| File upload/download | Not implemented | No file API; quarantine remains PC responsibility |
| FCM/background push | Not implemented | No push SDK or service dependency |
| Notifications | Not implemented | No background promise |
| Release APK | Not built | Android SDK not available in initial authoring environment; CI must confirm |

## Authority rules

- This table reports code that exists, not accepted architecture decisions in the upstream OCBrain project.
- A port/interface does not prove its upstream implementation exists.
- A CI workflow definition does not prove a build passed.
- The repository is an early development foundation, not a production-ready companion.
