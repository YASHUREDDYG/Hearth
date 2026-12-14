<div align="center">

# <img src="docs/hearth-logo.svg" alt="" width="42" height="42" align="absmiddle"> Hearth

### *Give your old phone a new home.*

[![Website](https://img.shields.io/badge/Website-yashureddyg.github.io%2FHearth-c96442?style=for-the-badge&logo=googlechrome&logoColor=white)](https://yashureddyg.github.io/Hearth/)
[![GitHub Releases](https://img.shields.io/badge/GitHub-Releases-2ea44f?style=for-the-badge&logo=github&logoColor=white)](https://github.com/YASHUREDDYG/Hearth/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Architecture](https://img.shields.io/badge/Architecture-Clean%20%2B%207--Module-blue?style=for-the-badge)](https://developer.android.com/topic/architecture)
[![License](https://img.shields.io/badge/License-Hearth%20Private%20Source-7A4E3D.svg?style=for-the-badge)](LICENSE)

---

**Hearth** turns an Android phone into a local home-server control panel. The app includes a PIN-protected browser dashboard, live device telemetry, a restricted diagnostic shell, a local REST data store, and phone-side controls.

</div>

---

## 🏛️ Modular Architecture

Hearth is split across seven Android Gradle modules:

```mermaid
graph TD
    APP[:app] --> UI[:ui]
    APP --> API[:dashboard-api]
    APP --> SERVER[:server]
    APP --> CLUSTER[:cluster]
    APP --> AI[:ai]
    APP --> CORE[:core]
    UI --> CORE
    API --> CORE
    SERVER --> CORE
    SERVER --> AI
    CLUSTER --> CORE
    AI --> CORE
```

### Module Breakdown

| Module | Purpose & Core Responsibility |
| --- | --- |
| **`:app`** | Android application, Hilt dependency graph, and screen navigation. |
| **`:ui`** | Compose components and screens. |
| **`:dashboard-api`** | Dashboard state and widget interfaces. |
| **`:server`** | Embedded HTTP server, PIN login, telemetry, diagnostic shell, and local data endpoints. |
| **`:cluster`** | Network discovery and node-related code. |
| **`:ai`** | AI-facing application interface. A model runtime is not bundled. |
| **`:core`** | Shared models, telemetry, errors, and shell access. |

---

## ✨ Key Features

- **Phone and browser controls**: Use the Android app or open the local dashboard from another device on the same network.
- **Live device status**: See battery, temperature, storage, memory, network address, and server state.
- **PIN-protected REST API**: The dashboard signs in with the session PIN shown in the app. API requests require the resulting session token.
- **Diagnostic shell**: Run allowlisted read-only commands. Root mode requires a root grant and keeps the same command restrictions.
- **Local data store**: Browse and edit Hearth database collections from the dashboard.
- **HearthDB projects**: Create a namespaced project, download a `hearth-config.json`, and use its scoped project key from another app. Project keys can access only that project's database collections.
- **Local snapshots**: Back up and restore the app's local JSON database from the Android Vault.

The embedded dashboard uses plain HTTP on the local network. Use it only on a trusted network and do not expose its port to the public internet. The current build does not bundle service runtimes for media, Linux/Alpine, SSH/SFTP, public tunnels, cluster task offload, model inference, or webhook deployment. External alert delivery and scheduled/cloud backups are also unavailable. The app reports those capabilities as unavailable instead of claiming a successful start.

Project configs are created from Dashboard → Hearth REST Database. The secret key is returned only in the download response and only its SHA-256 hash is stored on the phone. Rotate or revoke keys from the same screen.

The project database API now stamps `_rev` and `_updatedAt`, persists a bounded encrypted change log, exposes `GET /api/db/_changes?since=<revision>` and `GET /api/db/_changes/stream?since=<revision>` (SSE), and supports `where=field:value`, `sort=field` (prefix with `-` for descending), and bounded `limit` collection queries. Authenticated node sessions can submit higher-revision batches to `POST /api/db/_replicate`. A standalone client SDK is available at [`sdk/HearthDB.kt`](sdk/HearthDB.kt).

---

## 🛠️ Quick Start & Setup

### Requirements
- Android Studio Ladybug (2024.2.1+) or newer
- JDK 17
- Android SDK 31+ (Android 12+)

### Building from Source

1. For private evaluation, obtain access and inspect the repository locally:
   ```bash
   git clone https://github.com/YASHUREDDYG/Hearth.git
   cd Hearth
   ```

2. Run the repository layout check:
   ```bash
   python scripts/ui-diff-check.py
   ```

3. Build the debug APK and run unit tests:
   ```bash
   ./gradlew assembleDebug testDebugUnitTest
   ```

4. Launch on connected Android device/emulator.

### Accessing Embedded Web Dashboard
Once the server is running, open the address shown in the app (usually `http://<device-ip-address>:8080`) from a device on the same trusted Wi-Fi network. Enter the six-digit session PIN displayed in the app.

---

---

## 📄 License

Hearth is source-available for private evaluation and inspection only under the [Hearth Private Source License](LICENSE). It is not open source. Production use, redistribution, derivative work, forks, and mirrors require prior written authorization.
