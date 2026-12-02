# Security Policy

## Supported Versions

Hearth is actively maintained for security updates. The following versions are supported:

| Version | Supported          |
| ------- | ------------------ |
| 1.0.x   | :white_check_mark: |
| < 1.0.0 | :x:                |

## Security Architecture Overview

Hearth runs as a local smart home dashboard hub and embedded web server. Key security guarantees include:
- **Zero Cloud Leakage**: All node discovery (NSD/mDNS), server endpoints (Ktor), and AI/Sensor automation operate strictly on your local network (LAN). No user telemetry or home data is transmitted to third-party servers.
- **Embedded Web Dashboard Authentication**: Web dashboard administrative endpoints enforce configurable local passkeys and network isolation filters.
- **Cluster Peer Verification**: Nodes in the Hearth cluster communicate over encrypted local channels with device key validation.

## Reporting a Vulnerability

We take the security of Hearth seriously. If you discover a security vulnerability, please report it privately:

1. **Do NOT open a public GitHub issue.**
2. Send a detailed report describing the vulnerability to the project maintainers or via GitHub Private Vulnerability Reporting.
3. Include the following details:
   - Description of the issue and potential impact.
   - Steps to reproduce or proof-of-concept payload.
   - Affected modules or endpoints (e.g. `:server`, `:cluster`).
4. You will receive an acknowledgment within 48 hours and updates as the vulnerability is investigated and patched.

Thank you for helping keep Hearth secure!
