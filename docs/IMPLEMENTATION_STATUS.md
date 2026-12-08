# Implementation status

Last updated: 2026-12-08

This status distinguishes code that exists from architecture that is only specified.

| Area | Status | Limitation |
|---|---|---|
| Separate GitHub repository | Implemented | This repository |
| Android Compose project scaffold | Implemented, not build-verified here | No Android SDK/Gradle toolchain in implementation environment |
| Mobile navigation shell | Implemented | Home, Projects, Discussions, Files, Settings |
| Workspace client data models | Implemented | DTOs only; no data source |
| Python protocol value objects | Implemented | Standard-library dataclasses |
| Python protocol unit tests | Implemented | Standard-library unittest |
| Workspace REST API integration | Not implemented | Upstream Workspace application/query APIs not verified as available |
| SSE client/server integration | Not implemented | Cursor contract described; no live transport |
| PC gateway hosted in OCBrain | Not implemented | Must integrate into existing desktop lifecycle |
| Device pairing / QR | Not implemented | No trust established |
| Device authentication / revocation | Not implemented | No credentials issued or stored |
| TLS pinning / end-to-end encryption | Not implemented | No custom cryptography used |
| Local network discovery | Not implemented | Manual endpoint workflow to be designed |
| Direct internet / VPN route | Not implemented | Explicit user configuration only |
| Optional relay | Not implemented; not required | Must remain opt-in and user-controlled |
| File transfer / quarantine | Not implemented | Must integrate with canonical OCBrain File lifecycle |
| Notifications / background sync | Not implemented | No FCM or external push requirement |
| APK packaging | Not implemented | No APK artifact exists |

## Verification

The implementation environment had Java but no Android SDK, Gradle executable, or `gh` CLI. Therefore no Android compilation or APK generation has been claimed.

Run Python protocol tests with:

```bash
python -m unittest discover -s pc/tests -v
```

The GitHub Actions Android workflow must pass before treating the app scaffold as build-verified.
