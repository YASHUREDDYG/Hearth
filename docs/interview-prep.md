# 🎯 Hearth: Senior Android Engineering Interview Preparation

This document contains **10 technical interview questions and comprehensive senior-level answers** based on the architectural design, performance tuning, and technical implementation of **Hearth**.

---

## 1. Modularization Architecture
**Q: Why did you choose a 7-module AGP architecture (`:app`, `:ui`, `:dashboard-api`, `:server`, `:cluster`, `:ai`, `:core`) for Hearth instead of a single-module setup?**

**A:**
A multi-module architecture provides clear architectural boundaries, strict dependency control, and build optimization:
1. **Separation of Concerns**: `:server` (Ktor server) and `:cluster` (P2P NSD discovery) have zero dependency on UI code (`:ui`), ensuring network code remains headless and reusable.
2. **Build Speed & Caching**: Gradle build caching and parallel module compilation significantly reduce build times during incremental changes.
3. **Dependency Scoping**: Third-party dependencies like Ktor are isolated inside `:server`, preventing leakage into presentation or core logic layers.
4. **Enforced Clean Boundaries**: Features communicate only through API contracts defined in `:dashboard-api` and shared utilities in `:core`, eliminating tight coupling.

---

## 2. Embedded Server in Mobile Apps
**Q: What are the primary challenges of embedding a Ktor web server (`:server`) inside an Android app, and how did you prevent UI thread blocking and memory leaks?**

**A:**
- **Dispatcher Scoping**: The Ktor engine runs on a dedicated `CoroutineScope` backed by `Dispatchers.IO`. Netty worker threads are capped at 2 to minimize CPU context switching on mobile hardware.
- **Memory Management**: The server operates within a strict **25 MB RAM budget** by utilizing streaming HTTP responses and recycling buffers.
- **Lifecycle Awareness**: The embedded server is bound to the application lifecycle via Hilt singletons. Server sockets automatically unbind on application termination or background state transitions to prevent socket leaks (`EADDRINUSE`).

---

## 3. Custom AGSL Shaders & GPU Performance
**Q: How do AGSL (Android Graphic Shader Language) shaders work in Jetpack Compose, and how did you ensure 60 FPS performance without thermal throttling?**

**A:**
- **AGSL in Compose**: Created a `RuntimeShader` instance with GLSL-like shader code and attached it to a Composable using `Modifier.graphicsLayer` or `DrawScope.drawRect` with a custom `ShaderBrush`.
- **Performance Optimization**:
  1. Animated time parameters (`uTime`) are driven by a continuous `withFrameNanos` Compose animation loop.
  2. Frame rates are dynamically capped (e.g., down to 30 FPS or paused) when the device is idle or when thermal triggers indicate CPU/GPU temperatures above 42°C.
  3. Single shader instance reuse across composition lifecycle prevents allocations in render frames.

---

## 4. Navigation 3 & State Scoping
**Q: Why did you use Jetpack Navigation 3 over legacy NavController, and how is ViewModel state scoped across module boundaries?**

**A:**
- **Navigation 3 Benefits**: Navigation 3 relies on explicit `NavBackStack` data structures and `@Serializable` route keys, removing string-based route parsing bugs.
- **Scoped ViewModels**: Used `lifecycle-viewmodel-navigation3` to scope ViewModels directly to backstack entry lifecycles. When a route is popped, the corresponding ViewModel and its coroutine scope are automatically cleared, preventing memory retention.

---

## 5. Local Peer-to-Peer (P2P) Node Discovery
**Q: How does the `:cluster` module discover other Hearth devices on the local Wi-Fi network without a cloud broker?**

**A:**
- **Android NSD / mDNS**: Uses Android's `NsdManager` to register a local service type `_hearth-hub._tcp`.
- **Peer Resolution**: Neighboring devices running Hearth listen for service registration broadcasts, resolve the host IP and port, and initiate an encrypted TCP socket handshake.
- **State Synchronization**: State updates use reactive `StateFlow` channels piped over socket streams, syncing status in real-time without cloud latency or external dependency.

---

## 6. 24/7 Display & Thermal Management
**Q: Wall-mounted displays operate plugged-in 24/7. How does Hearth protect device battery health and prevent screen burn-in or thermal degradation?**

**A:**
- **On-Device Sensor Engine (`:ai`)**: Monitors `Intent.ACTION_BATTERY_CHANGED` and hardware thermal sensors (`HardwarePropertiesManager`).
- **Thermal Mitigation**: If CPU/battery temperatures cross 42°C, the app dynamically reduces display brightness, pauses shader background rendering, and increases poll intervals for background jobs.
- **Burn-In Protection**: UI elements apply subtle periodic pixel shifting (pixel-orbiting) on static dashboard cards.

---

## 7. Accessibility & Inclusive Design in Compose
**Q: How did you ensure WCAG 2.1 AA accessibility compliance in custom Jetpack Compose UI?**

**A:**
- **Touch Target Enforcers**: All clickable elements use `Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)` or M3 standards.
- **Color Contrast**: Verified all text and control surface tokens maintain >= 4.5:1 contrast in both light and dark dynamic themes.
- **TalkBack Integration**: Used `Modifier.semantics(mergeDescendants = true)` on complex cards to create readable single-focus nodes with descriptive `contentDescription` and `stateDescription` strings.

---

## 8. Migration Strategy from Legacy XML to Jetpack Compose
**Q: How did you execute a 100% rewrite of legacy XML layouts into Compose without introducing regressions?**

**A:**
1. **Audit & Inventory**: inventoried legacy views, strings, colors, and layouts.
2. **Design System First**: Built `:ui` token layers (`Theme.kt`, `Color.kt`, `Type.kt`) and reusable Expressive M3 components.
3. **Incremental Screen Migration**: Replaced legacy Activity/Fragment layouts screen-by-screen with Compose hosts.
4. **CI Enforcement**: Wrote `scripts/ui-diff-check.py` to assert 0 layout XML files exist in `res/layout`, guaranteeing 100% Compose migration.

---

## 9. Memory Footprint Optimization for Legacy Hardware
**Q: How did you keep Hearth's total operational RAM footprint under 150 MB on devices with only 2GB RAM?**

**A:**
- **Vector Graphics**: Replaced all bitmap drawables with vector graphics (`material-icons-extended`).
- **Compose Recomposition Hygiene**: Derived state objects using `derivedStateOf` and stable keys in `LazyColumn`/`LazyGrid` to avoid allocation spikes.
- **Room & Netty Memory Caps**: Fixed query cache sizes in Room database (`:core`) and restricted Netty chunk buffers in `:server`.

---

## 10. Testing & Quality Assurance
**Q: What is your testing strategy across a 7-module Android project?**

**A:**
- **Unit Testing**: Unit tests in every module testing view models, data repositories, Ktor routing logic, and AI rule execution engines.
- **Mocking & Isolation**: Core interfaces in `:dashboard-api` allow mocking data providers for fast unit test execution (`./gradlew testDebugUnitTest`).
- **CI Automation**: GitHub Actions and local scripts verify builds, test runs, and codebase compliance before PR approval.
