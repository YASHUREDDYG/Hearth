# Hearth Dashboard Threat Model

## Scope and trust boundary

The Android app can start a local HTTP server that is reachable on the phone's network interfaces. The embedded dashboard and API share the same origin. This build uses plain HTTP, so requests and responses are not encrypted on the network. Use Hearth only on a trusted local network; do not forward its port or expose it to the public internet.

## Protected assets

- The temporary six-digit dashboard PIN and its associated session token.
- Hearth's app-private JSON database and local snapshot archives.
- Project keys and project metadata stored under `files/hearth_projects/`.
- Android device information returned by the authenticated status endpoint.
- The limited Android diagnostic command interface.

## Implemented controls

- Dashboard API routes require the current session token in `X-Hearth-Auth` or a Bearer authorization header. The PIN is only accepted by the JSON login endpoint and is not returned by status responses or accepted in a URL.
- The PIN and 256-bit token use `SecureRandom`. The token rotates when the embedded server starts. Failed login attempts from an address are limited to five per minute.
- The server accepts bounded request bodies. Login, terminal, and database write requests require JSON content types.
- Cross-origin access is not enabled. The dashboard uses same-origin API calls, and the server does not send permissive CORS headers.
- HTTP responses include a restrictive Content Security Policy, `X-Content-Type-Options`, `X-Frame-Options`, and a no-referrer policy.
- Diagnostic input is parsed against a command and argument allowlist. Root mode does not bypass that allowlist. The unprivileged path launches commands without a shell.
- Database collection and document path segments are validated. Snapshot restore validates archive paths before replacing the local database directory.
- Project keys are stored only as SHA-256 hashes. A project-key request is limited to `/api/project/me` and collections prefixed by that project's namespace; it cannot access status, terminal, AI, website, snapshots, or project management.
- Change events are bounded in memory and are intended for local-LAN clients; they are not a durable replication log. The transport remains plain HTTP and must not be exposed publicly.
- Dashboard content derived from stored documents is inserted as text rather than executable HTML.

## Limitations

- HTTP does not protect the PIN, token, or data from a device that can observe the local network. Do not use Hearth on an untrusted network.
- The PIN has six digits. Rate limiting slows repeated guessing from one source address but does not replace network isolation.
- Rooted device controls depend on the phone's root manager and device-specific kernel paths. A displayed warning does not guarantee that charging stopped.
- The app does not provide cloud backup, remote tunnel access, or external alert delivery in this build.

## Manual verification

See [Manual QA](manual-qa.md) for checks covering unauthenticated API access, login behavior, restricted commands, database paths, and snapshot restoration.
