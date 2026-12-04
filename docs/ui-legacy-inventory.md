# Hearth UI Structure

Hearth uses Jetpack Compose for phone screens. The embedded browser dashboard is served from `app/src/main/assets/dashboard/`; GitHub Pages uses the separate static site files in this folder.

## Main app routes

- Home: server state and device status
- Spaces: service and template controls
- AI: local assistant interface
- Terminal: restricted device diagnostics
- Vault: database, backups, and deployment controls
- Pulse: device telemetry
- Routines: automation controls
- Cluster: device discovery and node controls
- Settings: alerts, server, and device options

UI entries should be wired to a real backend state. Demo defaults and success-shaped placeholder responses are not valid product state.
