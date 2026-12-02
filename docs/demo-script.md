# 🎬 Hearth 2-Minute Video Presentation Script

**Total Duration**: 2 Minutes (120 Seconds)  
**Tone**: Technical, polished, enthusiastic, and clear.  
**Visual Style**: Split screen showing physical wall-mounted tablet running Hearth, desktop browser controlling web dashboard, and Android Studio architecture diagram.

---

## Script & Timeline Breakdown

### [0:00 - 0:20] Hook & Introduction
- **Visual**: Camera pans over a sleek wall-mounted legacy Android tablet running Hearth.
- **Presenter (Voiceover)**:  
  *"Millions of old Android phones and tablets sit forgotten in drawers. What if you could give your old phone a new home? Meet **Hearth**—an open-source, cloud-independent smart home hub that transforms legacy Android hardware into a premium, dedicated wall display and local server."*

### [0:20 - 0:50] 100% Compose UI & Liquid Motion
- **Visual**: Close-up of the Hearth UI on the tablet. Demonstrating smooth touch interactions, card toggles, dynamic Material 3 Expressive theme, and fluid AGSL shader background animations.
- **Presenter (Voiceover)**:  
  *"Hearth is built with **100% Jetpack Compose** and **Material Design 3 Expressive guidelines**. Notice the fluid visual feedback—powered by custom **AGSL runtime liquid shaders** rendering at a rock-solid 60 frames per second. The entire UI is accessible with 48dp touch targets and full TalkBack support."*

### [0:50 - 1:15] Embedded Web Dashboard (`:server`)
- **Visual**: Screen cuts to a desktop browser accessing `http://192.168.1.50:8080`. Presenter toggles a smart switch on the desktop screen, and the wall-mounted tablet instantly reflects the change via WebSocket.
- **Presenter (Voiceover)**:  
  *"Behind the UI lies an embedded **Ktor web server** running directly inside the app. From any laptop or phone on your Wi-Fi network, you can access the live Web Dashboard. State changes sync instantly over bi-directional WebSockets—with zero reliance on external cloud servers."*

### [1:15 - 1:40] Cluster Sync & Local AI Automation (`:cluster` & `:ai`)
- **Visual**: Showing two Android devices side by side syncing node status automatically. Terminal overlay displaying mDNS/NSD discovery logs.
- **Presenter (Voiceover)**:  
  *"Hearth doesn't operate in isolation. With peer-to-peer **mDNS cluster discovery**, multiple Hearth displays automatically sync across your house. Plus, our on-device **AI automation engine** continuously monitors battery health and thermal sensors to throttle display brightness during 24/7 plugged operation."*

### [1:40 - 2:00] Architecture & Conclusion
- **Visual**: Diagram showing the 7-module Clean Architecture (`:app`, `:ui`, `:dashboard-api`, `:server`, `:cluster`, `:ai`, `:core`).
- **Presenter (Voiceover)**:  
  *"Architected across 7 clean Kotlin modules with Hilt DI and Jetpack Navigation 3, Hearth is production-ready and fully open-source. Check out the link below to transform your old devices today. Give your old phone a new home with Hearth!"*

---

## Production Notes & Cue Checklist
- [ ] Screen recording 1: Physical device recording showing AGSL shader background.
- [ ] Screen recording 2: Desktop browser web dashboard interacting with Ktor WebSocket.
- [ ] Screen recording 3: Logcat mDNS peer discovery in `:cluster`.
- [ ] Audio: Clear voiceover with background atmospheric acoustic music.
