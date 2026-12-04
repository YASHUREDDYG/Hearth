# Hearth Source Audit

## Project structure

The repository contains seven Gradle modules: `app`, `ui`, `dashboard-api`, `server`, `cluster`, `ai`, and `core`. The app is built with Jetpack Compose and targets Android 12 (API 31) or newer.

## Verified flows

- The foreground service runs the local HTTP dashboard.
- The dashboard accepts the session PIN and reads device telemetry.
- Authenticated API routes provide restricted shell access and database operations.

## Work requiring a real runtime

The source tree also contains screens and managers for Linux packages, remote tunnels, SSH, snapshots, automation, and clustering. Each must use a real process or network protocol before it can be reported as operational. The feature matrix tracks their runtime status.
