# PC-side integration boundary

The PC-side Companion gateway must be hosted inside the OCBrain desktop application's existing process/lifecycle. This repository does not create a separate Windows service.

The gateway must be a thin adapter over the OCBrain Workspace Application Layer and Query Layer. It must not call ExecutionRuntime, GovernanceKernel, repositories, or EventStream directly from the Android app.

## Current state

Only transport-neutral envelope value objects are implemented. There is no listener, HTTP server, authentication, Principal integration, pairing, TLS configuration, device registry, Workspace API adapter, event subscription, or file-transfer endpoint.

This is intentional: the canonical OCBrain Workspace APIs and Principal/authentication layer are not yet available as a verified integration surface. Do not fill that gap with a parallel Workspace implementation here.

When upstream integration is ready, the gateway must:
1. Bind only to loopback by default.
2. Require explicit owner action before LAN binding.
3. Never configure router forwarding or public exposure.
4. Authenticate every paired device and authorize every command.
5. Route mutations through OCBrain's Application Layer.
6. Read from the Workspace Query Layer/projections.
7. Stream event updates through SSE using the upstream monotonic sequence.
8. Reuse existing file quarantine/acceptance and project-scoping rules.
