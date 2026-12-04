# Hearth Project Summary

These bullets describe implemented work in Hearth and avoid unmeasured performance or compliance claims.

- Built a modular Android application with Jetpack Compose screens, Hilt wiring, and separate UI, core, server, AI, and cluster modules.
- Implemented a local Android HTTP dashboard with PIN login, random session tokens, login throttling, authenticated API routes, and restrictive browser security headers.
- Added a bounded JSON document API with validated collection and document names, private local storage, and create/read/update/delete operations.
- Implemented local database snapshots with ZIP archives, retention pruning, path validation, and restore through a temporary directory.
- Restricted diagnostic commands and arguments before process execution; root mode keeps the same allowlist.
- Added Android telemetry for battery, network, memory, storage, and uptime, with unavailable values shown when the operating system cannot provide readings.
- Added automated unit tests for implemented behavior and explicit unavailable states, plus Android lint and build checks.

The current build does not include Linux/Alpine, SSH/SFTP, public tunnel, local model inference, remote backup, peer offload, or webhook deployment runtimes. Do not describe those as shipped features.
