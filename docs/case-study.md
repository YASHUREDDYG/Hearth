# Case Study: Transforming Legacy Monolith into Modern Hearth Smart Hub

## Executive Summary

**Hearth** is a technical transformation of a legacy single-module Android XML application (Homedroid) into a high-performance, 7-module smart home display hub and embedded server system. Engineered with **100% Jetpack Compose**, **Ktor embedded server**, **P2P cluster discovery**, and **AGSL liquid shader animation**, Hearth gives legacy hardware a new purpose as a dedicated 24/7 smart wall display.

---

## Technical Component Breakdown Matrix

| Component | Status | Transformation Details |
| --- | --- | --- |
| **UI Layer & Layouts** | **REWRITTEN (100%)** | Purged all legacy XML layout files. Built 100% Jetpack Compose UI using Material Design 3 Expressive guidelines. |
| **Architecture & Modules** | **REWRITTEN (100%)** | Converted single-module app into Clean 7-Module AGP architecture (`:app`, `:ui`, `:dashboard-api`, `:server`, `:cluster`, `:ai`, `:core`). |
| **Embedded Web Server** | **BUILT FROM SCRATCH** | Built `:server` module featuring Ktor HTTP & WebSocket server delivering real-time desktop web dashboard control. |
| **P2P Node Clustering** | **BUILT FROM SCRATCH** | Created `:cluster` module implementing mDNS/NSD discovery and local state sync across multiple display nodes. |
| **AGSL Liquid Shader Engine** | **BUILT FROM SCRATCH** | Integrated AGSL runtime shader backgrounds in `:ui` delivering fluid 60 FPS visual motion. |
| **Local AI & Automation** | **BUILT FROM SCRATCH** | Designed on-device rules engine (`:ai`) responding to battery, thermal, and clock triggers. |
| **Navigation & State** | **REWRITTEN (100%)** | Migrated to Jetpack Navigation 3 with `@Serializable` type-safe routes and scoped ViewModels. |
| **Original Domain Core** | **INHERITED (10%)** | Adapted core domain interfaces, refactored into `:dashboard-api` and `:core`. |

---

## Architectural Deep Dive

```
+-----------------------------------------------------------------------+
|                              :app                                     |
|           (Hilt DI Graph, Navigation 3 Host, Entry Point)             |
+-----+---------+---------------+---------------+---------------+-------+
      |         |               |               |               |
      v         v               v               v               v
   +------+ +-------+     +-----------+    +----------+     +-------+
   | :ui  | | :server|    | :cluster  |    |   :ai    |     | :core |
   +---+--+ +---+---+     +-----+-----+    +----+-----+     +---+---+
       |        |               |               |               ^
       +--------+-------+-------+---------------+---------------+
                        v
                 +--------------+
                 | :dashboard-api|
                 +--------------+
```

### Key Technical Challenges & Engineering Solutions

#### 1. Zero Cloud Dependency & Peer Discovery
- **Challenge**: Enabling multiple wall-mounted devices to sync state without an external cloud infrastructure or central broker.
- **Solution**: Implemented Android Network Service Discovery (NSD/mDNS) in `:cluster`. Nodes broadcast their local port and presence over LAN, establishing direct peer-to-peer coroutine socket channels.

#### 2. Embedded Web Dashboard on Mobile Hardware
- **Challenge**: Hosting a web dashboard on a smartphone without blocking UI threads or consuming excessive RAM.
- **Solution**: Built `:server` with Ktor embedded Netty engine, tuned thread pool dispatchers to IO coroutine scopes, maintaining server RAM footprint under **25 MB**.

#### 3. GPU Shader Performance on Legacy Hardware
- **Challenge**: AGSL runtime shaders can cause frame drops or excessive thermal throttling on older GPU chipsets.
- **Solution**: Added dynamic frame rate capping and automatic shader quality scaling based on thermal status monitored by `:ai`.

---

## Quantified Engineering Results

- **90%+ Code Rewrite Rate**: Complete modernization from legacy Java/XML to idiomatic Kotlin 2.x and Compose.
- **0 Layout XML Files**: 100% declarative Compose compliance verified via CI script (`scripts/ui-diff-check.py`).
- **< 340ms Cold Start**: Instantaneous dashboard rendering under target threshold.
- **~140 MB Total RAM**: Low memory footprint enabling 24/7 continuous operation on devices with 2GB RAM.
- **100% Local Privacy**: Zero external cloud telemetry or remote tracking.
