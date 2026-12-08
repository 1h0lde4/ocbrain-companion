# Android application

This is the native Android client shell. It is built with Kotlin and Jetpack Compose.

## Build prerequisites

- JDK 17
- Android SDK Platform 35 and matching build tools
- Gradle 8.9

From this directory:

```bash
gradle assembleDebug
```

The expected debug APK path is `app/build/outputs/apk/debug/app-debug.apk`.

## Current behavior

The app currently provides the navigation shell for Home, Projects, Discussions, Files, and Settings. It intentionally displays empty states instead of inventing Workspace data.

No HTTP client, endpoint discovery, device pairing, credentials, local database, or command execution is enabled yet. Do not enter a public endpoint or expose an OCBrain PC API for this scaffold.

## Network security

Cleartext traffic is disabled in the manifest. Network support must not be added by enabling cleartext HTTP. The production connection implementation must use authenticated TLS with a deliberate trust/pinning lifecycle and must not trust arbitrary user-entered certificates.
