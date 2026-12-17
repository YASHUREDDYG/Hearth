# Hearth v5

## Spaces runtime shortcuts

- Reduced the Termux tools panel to the three supported runtime shortcuts only.
- Alpine opens an isolated `proot-distro` Alpine workspace.
- SSH/SFTP starts the fixed OpenSSH runtime on port 8022.
- Site tunnel starts the fixed cloudflared route for the Hearth site.
- Peer diagnostics, GGUF chat, and deployment webhook shortcuts were removed.
- All runtime launches use a fixed allowlist and reject arbitrary command text.
- Termux installation and `RUN_COMMAND` permission are checked before launch.

Hearth does not claim Android root. Alpine root is limited to the proot Linux filesystem.
