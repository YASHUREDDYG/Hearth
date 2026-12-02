# 📄 Hearth: Quantified Resume Bullet Points

These bullet points are tailored for Senior Android Engineer, Mobile Systems Architect, and Lead Android Developer resumes.

---

## Senior Android Engineering Resume Bullets

### Jetpack Compose & Modern Declarative UI
- **Architected and executed 100% Jetpack Compose migration** for smart home display application (Hearth), purging 100% of legacy layout XML files and achieving a **< 340ms cold start time**.
- **Designed custom AGSL (Android Graphic Shader Language) liquid motion backgrounds**, delivering fluid 60 FPS GPU-accelerated runtime animations while maintaining thermal stability during 24/7 display operation.
- **Enforced strict WCAG 2.1 AA accessibility compliance** across all Compose components, ensuring >= 48dp touch targets, dynamic color contrast adaptability, and complete TalkBack semantics integration.

### Modular Architecture & Clean Engineering
- **Engineered a 7-module AGP (Android Gradle Plugin) architecture** (`:app`, `:ui`, `:dashboard-api`, `:server`, `:cluster`, `:ai`, `:core`) separating UI, embedded server, P2P network, and local automation layers following Clean Architecture and SOLID principles.
- **Implemented type-safe Jetpack Navigation 3** with `@Serializable` route destinations and scoped ViewModels using `lifecycle-viewmodel-navigation3` and Hilt dependency injection.
- **Created automated CI/CD compliance validation script** in Python (`scripts/ui-diff-check.py`) to enforce zero-XML layout policies and code quality gates across multi-module builds.

### Embedded Web Server & Systems Engineering
- **Built an embedded local web server (`:server`) using Ktor and Netty**, serving a real-time REST and WebSocket smart home dashboard on port 8080 directly from the Android device under a **25 MB RAM footprint**.
- **Developed local peer-to-peer (P2P) cluster synchronization (`:cluster`)** using Android Network Service Discovery (NSD/mDNS), enabling multi-device display coordination with **0 cloud latency or telemetry leakage**.
- **Engineered an on-device rules & sensor engine (`:ai`)** that dynamically adjusts display brightness and background sync frequency based on battery state and ambient thermal thresholds, protecting hardware battery longevity for plugged displays.

---

## Summary Statement (Resume Profile / Intro)

> *"Senior Android Engineer with expertise in Kotlin 2.x, 100% Jetpack Compose, Clean Architecture, and multi-module Android Gradle Plugin engineering. Lead developer of **Hearth**, a 7-module open-source smart display hub featuring embedded Ktor web server, P2P mDNS cluster sync, and AGSL liquid shader animations."*
