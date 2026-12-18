# Changelog

All notable changes to **Hearth** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Dedicated Qwen2.5 Coder 1.5B coding and 3B independent review model slots, with pinned download verification under `HEARTH/AI`.
- Read-only two-pass engineering review endpoint: static Hearth policy followed by the independent review model when installed.
- HMAC-SHA256 webhook signature verification and engineering workflow documentation.

### Security
- Patch review rejects generated artifacts, credential-shaped content, unsafe process execution, privilege escalation, and download-to-shell patterns.

## [1.0.0] - 2025-02-23

### Added
- **100% Jetpack Compose Migration**: Complete rewrite of legacy Android Views into modern, declarative Jetpack Compose UI built on Material Design 3 Expressive guidelines.
- **7-Module Clean Architecture**: Modularized codebase into `:app`, `:ui`, `:dashboard-api`, `:server`, `:cluster`, `:ai`, and `:core`.
- **Embedded Ktor Web Server (`:server`)**: Local web dashboard served directly from the Android device on port 8080 with real-time REST and WebSocket endpoints.
- **P2P Node Clustering (`:cluster`)**: Automatic local network peer discovery via Network Service Discovery (NSD) for multi-device hub state synchronization.
- **Custom AGSL Liquid Shader Animation (`:ui`)**: High-performance Android Graphic Shader Language runtime shader background rendering fluid motion effects.
- **Local AI & Sensor Rules Engine (`:ai`)**: On-device automation engine utilizing battery status, ambient thermal sensors, and clock signals to trigger home automation rules.
- **Jetpack Navigation 3**: Type-safe navigation flow utilizing `@Serializable` routes and Navigation 3 backstack lifecycle integration.
- **Hilt Dependency Injection**: Comprehensive DI setup across all 7 modules with scoped ViewModels.
- **Compliance & CI Suite**: Verification script (`scripts/ui-diff-check.py`), GitHub issue/PR templates, and Dependabot integration.
- **Full Documentation & Portfolio Package**: Added technical case study, demo video script, interview preparation guide, resume bullet points, and performance & accessibility report.
