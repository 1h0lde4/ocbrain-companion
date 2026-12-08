# Companion threat model — initial

**Status:** threat categories captured; mitigations and validation are incomplete. Network operations remain disabled in the Android scaffold.

## Assets

PC identity and private keys; paired-device identities and credentials; Workspace project/session/discussion data; messages and task payloads; project Files and Artifacts; command IDs and event cursors; PC availability and local network surface.

## Trust boundaries

1. Android app ↔ local network.
2. Android app ↔ owner-configured internet/VPN route.
3. Network route ↔ PC gateway.
4. PC gateway ↔ Workspace Query/Application Layers.
5. File upload staging ↔ quarantine/acceptance.
6. Optional owner-operated relay ↔ encrypted message envelopes (future, opt-in only).

## Threats and required controls

| Threat | Required control |
|---|---|
| Rogue device pairing | One-time challenge, PC-side explicit approval, device-specific identity |
| PC impersonation | Authenticated PC identity and pin lifecycle |
| Stolen phone | Per-device revocation, OS-backed key protection, optional app lock |
| Replay of command | Fresh command UUID, replay tracking, idempotent application handler |
| Duplicate delivery | Durable queues and deduplication; delivery ACK is not acceptance |
| Unauthorized Workspace access | Principal ownership checks and per-operation authorization at PC |
| Sibling discussion context leak | Server-enforced scope; client navigation is not an enforcement boundary |
| Malicious/oversized file | Chunk/total-size limits, quarantine, format checks, hash verification and scanning |
| Network eavesdropping | TLS; end-to-end content encryption if relay mode is implemented |
| Cleartext downgrade | Cleartext disabled; reject insecure endpoint schemes |
| Public exposure by mistake | No default public listener; explicit owner action; no automatic port forwarding |
| Notification disclosure | Generic notification by default; private previews are opt-in |
| Stale/offline UI | Mark cache stale; resync with cursor; never claim cached status is authoritative |

## Current security posture

Implemented in the scaffold: Android manifest disallows cleartext traffic; no network listener/client is enabled; no cloud, relay, push or analytics dependency exists.

Not implemented: device pairing/identity; TLS trust/pinning or client authentication; end-to-end encryption; PC authorization integration; replay store; durable synchronization; file ingestion/scanning; remote endpoint exposure.

Do not expose an OCBrain PC endpoint until these controls have been implemented and independently tested.
