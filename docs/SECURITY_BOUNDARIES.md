# Companion security boundaries

## Current state

No network operations are enabled in the Android application. The PC package provides dependency-injected contracts only. The optional FastAPI adapter is not mounted by any running OCBrain instance.

## Mandatory before enabling pairing or networking

1. Adopt a reviewed device pairing and secure-channel protocol. Do not create custom cryptography.
2. Bind the PC's cryptographic identity to the one-time pairing ceremony and verify it on the phone.
3. Protect device private keys with Android Keystore and PC-side OS-protected storage.
4. Use TLS and establish certificate/public-key trust during owner-approved pairing. No user-facing accept-any-certificate bypass.
5. Authenticate each device independently and support rotation/revocation.
6. Derive principal identity on the PC. Never trust issuer, owner, role, permission, or approval claims from the phone.
7. Enforce per-operation GovernanceKernel checks on the PC.
8. Ensure query filters and result rows are authorized; prevent cross-project metadata leakage.
9. Protect commands with client-generated idempotency IDs and PC-side deduplication.
10. Enforce SSE replay/cursor authorization and synchronize after cursor expiry/compaction.
11. Bound request size, concurrency, event replay range, file sizes, and file chunk count.
12. Place inbound files in PC quarantine; validate before project visibility. Never execute uploaded content automatically.
13. Ensure errors do not disclose host paths, secrets, tokens, internal stack traces, or private project metadata.
14. Provide a user-visible remote-access kill switch and do not modify router/firewall/VPN settings automatically.

## User-control constraints

- No mandatory relay, cloud identity, broker, FCM, analytics, crash-reporting service, or telemetry upload.
- Local LAN route is the default and must be explicitly enabled by the user.
- Internet route remains off until the owner explicitly configures a direct endpoint or private VPN.
- A user-operated relay may be offered only as a separate opt-in deployment.
- If direct internet reachability is impossible (e.g. CGNAT or restrictive firewall), report that honestly; do not silently fall back to a hosted service.
