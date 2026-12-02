# Hearth Signature Features Architecture & Design

This document details the architectural design and domain model for Hearth's five core signature features.

---

## 1. Smart Battery & Thermal Sentry

### Overview
Dedicated to repurposing old Android phones as 24/7 always-plugged-in home servers while extending battery lifespan and preventing thermal swelling or runaway heating.

### Design & Mechanics
- **Target Charge Threshold**: Default 80% charge ceiling (customizable 50% - 95%).
- **Thermal Threshold**: Default 45.0°C overheat trigger (customizable 38°C - 55°C).
- **Protection Levels**:
  - `NORMAL`: Battery temperature and charge are within safe operational parameters.
  - `WARNING`: Temperature approaching safety limit or battery level reached charge ceiling.
  - `CRITICAL`: Temperature exceeded max safe limit or thermal runaway detected. Triggers thermal throttling (reducing server task priority / CPU frequencies) and stops charging signals.

### Class Structure
- `BatteryThermalState`: Current battery level, temperature (°C), charging state, thermal throttling flag, safety level.
- `SentryConfig`: Target charge limit, max temperature threshold, auto-protection toggle, thermal throttling toggle.
- `BatteryThermalManager`: Service logic evaluating battery telemetries, enforcing protection rules, and signaling alerts.

---

## 2. One-Tap App Templates (Spaces)

### Overview
Provides 1-click deployment templates allowing users to deploy containerized or modular server workloads (Home Automation, File Storage, Media Streaming, Security Camera Vault).

### Preset Spaces
1. **Home Assistant / Automation**: Port 8123 (512MB RAM) - Central hub for home IoT controls.
2. **Pi-hole Alt / Network Security**: Port 8080 (256MB RAM) - Network-wide ad & telemetry blocker.
3. **Vault NAS / File Storage**: Port 9000 (512MB RAM) - Encrypted local object & document storage.
4. **Media Server / Stream**: Port 8096 (1024MB RAM) - Lightweight media transcode & stream service.
5. **Security Guard / Cam Vault**: Port 8443 (512MB RAM) - Local RTSP motion recorder and sentry.

### Deployment Lifecycle
`AVAILABLE` ➔ `DEPLOYING` ➔ `INSTALLED` (or `FAILED` on exception).

---

## 3. Scheduled Snapshot Vault

### Overview
Automates local and remote backup/restore snapshots for system state, database, container configurations, and user data.

### Design & Features
- **Backup Targets**: Local Storage (`LOCAL`) or Cloud Storage (`REMOTE_CLOUD`).
- **Frequencies**: Hourly, Daily, Weekly.
- **Snapshot Retention**: Automatically prunes snapshots older than configured count (default 7).
- **Class Model**:
  - `Snapshot`: Unique ID, display name, timestamp, size in bytes, target location, status, list of backed-up services.
  - `SnapshotConfig`: Auto-backup toggle, frequency schedule, target location, retention count.
  - `SnapshotManager`: Handles creation, listing, restoration, and deletion of snapshots.

---

## 4. Family-Friendly Home View

### Overview
Provides a dual-mode user experience:
1. **ADMIN Mode**: Complete server telemetry, hardware controls, template deployment, snapshot management, and system settings.
2. **FAMILY Mode**: Simplified, non-technical interface highlighting high-level home status, quick app shortcuts (Media, Storage, Smart Home), and zero administrative clutter.

### State & Controls
- `UserRole`: `ADMIN` vs `FAMILY`.
- Easy one-tap toggle on the Home screen to seamlessly switch views.

---

## 5. Server Health Alerts (Telegram/WhatsApp)

### Overview
Out-of-band notification system dispatching alerts for critical events (battery overheat, charge limit reached, server offline events, storage depletion).

### Design & Dispatcher
- **Alert Channels**: `BATTERY_HIGH_TEMP`, `BATTERY_FULL`, `SERVER_OFFLINE`, `STORAGE_LOW`.
- **Config**: Webhook URL, Telegram Bot Token, Telegram Chat ID, channel subscription flags.
- **HealthAlertNotifier**: Monitors system state breaches and dispatches formatted alerts via simulated Webhook / Telegram API endpoints with full history logging.
