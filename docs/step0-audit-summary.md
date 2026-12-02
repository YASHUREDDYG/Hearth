# Step 0: Audit Summary

This document classifies every module and proposes a rewrite order for transforming "Homedroid" into "Hearth".

## Module Classification

The repository currently consists of a single `app` module. The expected legacy architecture (services, supervisor, IPC, native/build pipeline, dashboard API, cluster protocol, AI runtime, routines) is not present in the current filesystem, which appears to be a fresh Jetpack Compose template for "Hearth".

| Module | Classification | Notes |
| --- | --- | --- |
| `:app` | **REWRITE** | The main application module currently contains only the default Jetpack Compose template. Needs to be rewritten/built to implement Hearth functionality. |
| *Native Binaries* | **KEEP** | Not found in the current repository. |
| *Bundled Tools* | **KEEP** | Standard Gradle wrapper is kept. |

## Proposed Rewrite Order

Given that the codebase is currently a clean slate, the rewrite order should focus on building the new architecture step-by-step while maintaining a buildable state:

1. **Phase 1: Foundation (KEEP/REWRITE)**
   * Retain standard Gradle build scripts and `:app` module structure.
   * Implement core themes and UI infrastructure for Hearth (Material 3, Edge-to-Edge).

2. **Phase 2: Core Architecture**
   * Introduce Jetpack Navigation 3.
   * Implement base Adaptive Scaffold layouts.

3. **Phase 3: Feature Implementation**
   * Gradually build out the Hearth screens and features inside the `app` module, as there are no legacy screens to migrate over.

*(Note: The app is currently buildable and will remain buildable as long as we add new dependencies and components incrementally in `:app`.)*
