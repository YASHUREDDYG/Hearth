# Hearth Feature Matrix

This matrix describes behavior present in the current source tree. It does not treat a visible card or a demo value as a working service.

| Feature | App | Browser dashboard | Server support | Status |
| --- | --- | --- | --- | --- |
| Start/stop local Hearth server and PIN login | Yes | PIN login | Embedded HTTP server and session token rotated on server start | Implemented |
| Android device telemetry | Yes | Live status endpoint | Android battery, storage, memory, network, and uptime APIs | Implemented; unavailable readings are shown explicitly |
| Restricted diagnostics | Yes | Terminal endpoint | Allowlisted commands, shell operators rejected | Implemented |
| Local JSON database CRUD | Vault view | Database view | JSON files in app-private storage | Implemented |
| Local database snapshots | Vault view | No | ZIP archive, retention, and restore | Implemented |
| Scheduled local backups | Settings | No | Android periodic jobs persisted across reboot | Implemented |
| Additional backup destination | Settings | No | Copies ZIPs through the Android folder picker, including cloud providers that support folder selection | Implemented |
| Family/admin home views | Yes | No | Local UI state | Implemented |
| Battery charging protection | Settings | No | Best-effort rooted device-specific command | Partial; requires root and compatible hardware |
| Health alert history | Settings | No | Local-only event log | Implemented; external delivery unavailable |
| Service catalog installs and media services | Unavailable | Unavailable | No bundled runtime installer or service binaries | Unavailable |
| Linux/Alpine runtime and SSH/SFTP | Unavailable | Unavailable | No runtime or daemon is bundled | Unavailable |
| Public tunnels and cluster task offload | Unavailable | Unavailable | No provider client or authenticated peer transport | Unavailable |
| Local language model inference | AI screen with model download | Authenticated chat | Embedded LiteRT-LM with SmolLM2 | Implemented |
| Read-only folder and website hosting | Settings folder picker | Separate port 8088 | Serves selected folder using Android document permissions | Implemented |
| Repository webhook deployment | Unavailable | Unavailable | No build runner or webhook adapter | Unavailable |
| Static project site | N/A | GitHub Pages | `docs/` deployment workflow | Implemented |

The app, dashboard, and site should describe a capability as available only when it has a real implementation and reports its current state.
