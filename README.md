<div align="center">

# 🫀 Hearth

### *Give your old phone a new home.*

[![Website](https://img.shields.io/badge/Website-yashwanth4545.github.io%2FHearth-c96442?style=for-the-badge&logo=googlechrome&logoColor=white)](https://yashwanth4545.github.io/Hearth/)
[![GitHub Release](https://img.shields.io/badge/Release-v1.0.0-2ea44f?style=for-the-badge&logo=github&logoColor=white)](https://github.com/yashwanth4545/Hearth/releases/tag/v1.0.0)
[![Android CI](https://img.shields.io/badge/Android-100%25%20Compose-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Architecture](https://img.shields.io/badge/Architecture-Clean%20%2B%207--Module-blue?style=for-the-badge)](https://developer.android.com/topic/architecture)
[![License](https://img.shields.io/badge/License-MIT-orange.svg?style=for-the-badge)](LICENSE)

---

**Hearth** transforms legacy Android smartphones and tablets into dedicated, modern smart home hubs. Featuring 100% Jetpack Compose UI, embedded Ktor web server, peer-to-peer cluster sync, on-device AI sensor automation, and AGSL liquid shader visual effects, Hearth brings high-performance, cloud-independent home automation to wall-mounted hardware.

</div>

---

## 🏛️ Modular Architecture

Hearth is engineered following **Clean Architecture** principles across a 7-module Android Gradle Plugin (AGP) architecture:

```mermaid
graph TD
    subgraph App Layer
        A[:app] --> UI[:ui]
        A --> DAPI[:dashboard-api]
        A --> SRV[:server]
        A --> CLS[:cluster]
        A --> AI[:ai]
        A --> CORE[:core]
    end

    subgraph Feature Modules
        UI --> DAPI
        UI --> CORE
        SRV --> DAPI
        SRV --> CORE
        CLS --> CORE
        AI --> CORE
    end

    subgraph Data & Core Layer
        DAPI --> CORE
    end
```

### Module Breakdown

| Module | Purpose & Core Responsibility |
| --- | --- |
| **`:app`** | Application entry point, Hilt DI dependency graph root, Navigation 3 setup. |
| **`:ui`** | Design system, Material 3 Expressive components, custom AGSL liquid motion shaders. |
| **`:dashboard-api`** | Dashboard widget contracts, state flow interfaces, dynamic card providers. |
| **`:server`** | Embedded Ktor HTTP & WebSocket web server exposing local REST endpoints on port 8080. |
| **`:cluster`** | Network Service Discovery (NSD/mDNS) & P2P inter-device state synchronization. |
| **`:ai`** | On-device automation engine running local rules based on ambient thermal, battery, and clock triggers. |
| **`:core`** | Room database, DataStore user preferences, network dispatchers, and utility extensions. |

---

## ✨ Key Features

- **📱 100% Jetpack Compose UI**: Built entirely with modern declarative Jetpack Compose, Material Design 3 Expressive components, and Navigation 3.
- **🌐 Embedded Web Dashboard (`:server`)**: Access and control your smart home hub from any desktop browser on your local network via an embedded Ktor HTTP & WebSocket server.
- **🔗 P2P Node Clustering (`:cluster`)**: Connect multiple wall-mounted Hearth nodes across your home using automatic mDNS/NSD discovery without relying on cloud services.
- **⚡ On-Device AI & Sensor Rules (`:ai`)**: Execute local automation workflows driven by battery charge levels, ambient thermal sensors, and scheduled triggers.
- **🌊 AGSL Liquid Shader Visuals (`:ui`)**: Custom Android Graphic Shader Language (AGSL) liquid motion backgrounds delivering smooth 60 FPS visual feedback.
- **♿ Inclusive Accessibility & Thermal Controls**: 48dp touch targets, TalkBack integration, WCAG AA contrast compliance, and automatic thermal throttling for 24/7 display longevity.

---

## 🛠️ Quick Start & Setup

### Requirements
- Android Studio Ladybug (2024.2.1+) or newer
- JDK 17
- Android SDK 26+ (Android 8.0+)

### Building from Source

1. Clone the repository:
   ```bash
   git clone https://github.com/yashwanth4545/Hearth.git
   cd Hearth
   ```

2. Run local compliance verification:
   ```bash
   python scripts/ui-diff-check.py
   ```

3. Build debug APK and run unit tests:
   ```bash
   ./gradlew assembleDebug testDebugUnitTest
   ```

4. Launch on connected Android device/emulator.

### Accessing Embedded Web Dashboard
Once launched, open any browser on the same Wi-Fi network and navigate to:
`http://<device-ip-address>:8080`

---

## 📜 Attribution

Hearth began as a complete modern rewrite and architectural transformation of **Homedroid** by sudiptacmd.

---

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
