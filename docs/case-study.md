# Hearth System Overview

Hearth is an Android application with an embedded local HTTP server and a browser dashboard. The app is split into modules for the application shell, shared UI, core models, server, dashboard contracts, cluster networking, and AI interfaces.

## Working flows

- The foreground service starts the HTTP server and displays its current address and session PIN.
- The browser dashboard authenticates with that PIN and reads current device telemetry.
- Authenticated API calls expose a restricted diagnostic shell and local database operations.
- The Android app provides server, settings, telemetry, and administrative screens.

## Runtime boundary

Screens must report real state and actions must reach a working backend. Media services, a general-purpose Linux container, model inference, and peer task offload are not bundled in the current APK. These capabilities must not be shown as installed or running until their runtimes and controls are present.

## Build

The project requires Android SDK 31 or newer and JDK 17. Run `python scripts/ui-diff-check.py` for the Compose layout check, then `gradlew.bat assembleDebug testDebugUnitTest` to build and run unit tests.
