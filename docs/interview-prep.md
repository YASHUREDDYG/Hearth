# Hearth Engineering Notes

Use these notes to discuss the current source tree accurately. Verify any claim against the implementation before using it in a presentation or interview.

## How is the app organized?

Hearth is a seven-module Android Gradle project: `app`, `ui`, `dashboard-api`, `server`, `cluster`, `ai`, and `core`. Shared models and Android telemetry live in `core`; Compose screens live in `ui`; the app module wires navigation and dependencies. The `server`, `cluster`, and `ai` modules contain service boundaries, but several integrations are intentionally unavailable because this build does not bundle their runtimes.

## How does the browser dashboard authenticate?

The app generates a six-digit PIN and a 256-bit session token with `SecureRandom`. The JSON login endpoint exchanges the PIN for the token; API routes require the token in an authentication header. The PIN is not accepted in URLs or returned from status. Failed logins are limited per source address. The token rotates when the server starts.

## Why use a restricted diagnostic command parser?

The diagnostic endpoint can start OS processes, so it validates command names and arguments before execution. The unprivileged path passes an argument list directly to `ProcessBuilder`, without a shell. Optional root mode uses the same read-only command allowlist and requires a root grant.

## How are local records and snapshots stored?

The database manager stores validated JSON documents as files in the app's private files directory. Local snapshots archive that database directory, prune to a configured retention count, validate archive paths, and restore through a temporary directory before swapping data.

## What work remains?

This build has no bundled Linux container, SSH/SFTP daemon, tunnel provider, peer task transport, model inference runtime, cloud backup, scheduled backup, or webhook deploy runner. Those services need their real integrations before their controls can be enabled. See the [feature matrix](feature-matrix.md).
