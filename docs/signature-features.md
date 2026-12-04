# Hearth Feature Notes

This document describes behavior implemented in the current Hearth build. A screen or data model alone does not mean a service is available.

## Device status and protection

The app reads battery level, battery temperature, charging state, storage, memory, network address, and uptime from Android APIs. Missing readings remain unavailable. The thermal sentry evaluates readings and records local alerts. Rooted devices can attempt supported battery charging controls after the user enables protection; device-specific sysfs paths may reject the command. Hearth does not throttle CPU frequency.

## Local dashboard and diagnostic shell

The foreground Android service hosts the embedded dashboard and HTTP API on the local network. A six-digit PIN exchanges for a session token that is rotated when the server starts. Authenticated routes require the token in `X-Hearth-Auth`; the PIN is not returned by status endpoints or accepted in a URL. Login attempts are rate-limited. The diagnostic terminal allows a limited set of read-only commands and rejects shell operators, including in root mode.

## Local database and snapshots

The authenticated database API stores JSON documents in the app's private files directory and supports collection listing plus document create, read, update, and delete. Local snapshots archive that database directory, enforce a retention limit, and restore through a temporary directory before replacing the current data. Cloud backup and scheduled backups are not configured.

## Availability boundaries

This build does not bundle service runtimes or provider clients for app templates, Linux/Alpine, SSH/SFTP, public tunnels, cluster pairing, model inference, or webhook deployment. Those views report unavailable or empty state. Health alerts are recorded locally and are not delivered to Telegram or webhooks. GitHub Pages publishes the static Hearth project site; it is not an Android-hosted service deployment feature.
