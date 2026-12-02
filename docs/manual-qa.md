# Hearth Manual QA Verification Checklist

This manual QA checklist provides step-by-step verification procedures for testing Hearth on physical Android hardware (real-phone testing).

---

## 1. Smart Battery & Thermal Sentry Verification

### Objective
Verify that the Smart Battery & Thermal Sentry correctly monitors telemetry, enforces maximum charge ceilings, triggers thermal throttling on high temperatures, and halts charging to preserve battery longevity.

### Test Procedure
1. **Charge Ceiling Limit Test**:
   - Launch Hearth and navigate to **Admin Dashboard**.
   - Note the **Smart Battery & Thermal Sentry** card displaying current battery percentage and charge threshold (default 80%).
   - Open **Settings**, navigate to **Sentry Configuration**, and set **Charge Limit Ceiling** to 75%.
   - Connect physical USB charging cable to the phone when battery is at 78%.
   - **Expected Result**: Sentry state shifts to `WARNING` ("CHARGE LIMIT REACHED"), charging current is programmatically interrupted/disassembled, and a `BATTERY_FULL` notification is logged.

2. **Thermal Overheat Simulation Test**:
   - In **Settings** ➔ **Developer / Simulation Tools**, toggle **Simulate Overheat** to set battery temperature to 46.5°C (> 45.0°C safety threshold).
   - Return to **Admin Dashboard**.
   - **Expected Result**: 
     - Sentry status displays `CRITICAL` ("OVERHEAT - THROTTLED") with red warning indicators.
     - Thermal Throttling flag displays `Throttled`.
     - Out-of-band high temperature alert is dispatched via `HealthAlertNotifier`.
   - Disable simulation; verify status returns to `NORMAL` ("SAFE").

---

## 2. One-Tap Spaces Deployment Lifecycle Verification

### Objective
Verify the end-to-end deployment lifecycle for containerized/modular application spaces (Home Assistant, Pi-hole, Vault NAS, Media Server).

### Test Procedure
1. **Deployment Lifecycle (`AVAILABLE` ➔ `INSTALLED`)**:
   - Scroll to **One-Tap Spaces & App Templates** section on the Admin Dashboard.
   - Locate **Pi-hole DNS** (Port 8053, Status: `Available`).
   - Tap **1-Tap Deploy**.
   - **Expected Result**: 
     - Status briefly updates to `Deploying...`.
     - Card updates status chip to `Installed` and button changes to `Stop`.
     - Active spaces counter increments by +1.

2. **Service Termination (`INSTALLED` ➔ `AVAILABLE`)**:
   - Tap **Stop** on the installed **Pi-hole DNS** space.
   - **Expected Result**: Status reverts to `Available` and button changes back to `1-Tap Deploy`.

---

## 3. Scheduled Snapshot Vault Backup & Restore Verification

### Objective
Verify manual instant snapshot creation, scheduled backup cadence, restoration, and snapshot retention pruning.

### Test Procedure
1. **Instant Snapshot Creation**:
   - Scroll to **Scheduled Snapshot Vault** on the Admin Dashboard.
   - Tap **Create Instant System Snapshot**.
   - **Expected Result**: A new snapshot entry appears with current timestamp, format name (e.g., `Snapshot-YYYYMMDD-HHMM`), target location (`LOCAL`/`REMOTE_CLOUD`), and calculated payload size.

2. **Retention Pruning Test**:
   - Open **Settings** ➔ **Snapshot Vault Config** and set **Max Retention Count** to 3.
   - Tap **Create Instant System Snapshot** multiple times until total created count exceeds 3.
   - **Expected Result**: The snapshot list automatically prunes older backups, keeping only the 3 most recent snapshots.

3. **Restore Verification**:
   - Select the latest snapshot and tap **Restore**.
   - **Expected Result**: Confirmation dialog appears; upon confirming, system state restore completes with success notification.

---

## 4. Family-Friendly Mode PIN Toggle Verification

### Objective
Verify seamless switching between non-technical **FAMILY Mode** and administrative **ADMIN Mode**, enforced by security PIN safeguards.

### Test Procedure
1. **Admin to Family Mode Transition**:
   - On the top header of the Home screen, locate the **Admin / Family** chip toggle.
   - Tap the chip to switch to **Family** mode.
   - **Expected Result**: 
     - UI smoothly transitions to **Family Home** interface.
     - Admin cards (Sentry gauge, Spaces deployment, Snapshot Vault) are hidden.
     - Large, simplified tiles (Media Player, Family Vault, Smart Climate, Lighting) are displayed.

2. **Family to Admin Mode PIN Safeguard**:
   - Tap the **Family** chip to switch back to **Admin** mode.
   - **Expected Result**: 
     - Security PIN dialog appears.
     - Entering correct PIN (default `1234`) unlocks **Admin Dashboard**.
     - Entering incorrect PIN displays error feedback and denies administrative access.

---

## 5. Telegram / Webhook Health Alert Dispatch Verification

### Objective
Verify out-of-band notification dispatching for critical system events via Telegram Bot and custom Webhook endpoints.

### Test Procedure
1. **Configuration**:
   - Open **Settings** screen.
   - Under **Health Alerts & Notifications**, configure:
     - **Telegram Bot Token**: `123456789:ABCdefGHIjklMNOpqrsTUVwxyz`
     - **Telegram Chat ID**: `-100123456789`
     - **Webhook URL**: `https://api.hearth.local/webhook`
   - Enable alert channels: **Battery Temp**, **Battery Full**, **Server Offline**.

2. **Test Dispatch**:
   - Tap **Test Health Notification Dispatch**.
   - **Expected Result**: 
     - Toast / snackbar confirms notification dispatch.
     - Active network inspector or webhook test endpoint receives HTTP POST payload with JSON body containing `title`, `message`, `severity`, and `timestamp`.
     - Telegram channel receives test message format: `[HEARTH ALERT] Hearth Health Alert Test`.

---

## 6. Local IP Web Dashboard Access Verification (`http://<phone-ip>:8080`)

### Objective
Verify HTTP Web Dashboard access hosted by the phone's embedded web server on the local Wi-Fi network.

### Test Procedure
1. **Discover Phone IP Address**:
   - Ensure the Android device is connected to local Wi-Fi.
   - Open **Settings** screen in Hearth and check **Web Server Endpoint** (e.g., `http://192.168.1.150:8080`).

2. **Client Web Browser Test**:
   - On a secondary device (laptop, tablet, or secondary phone) connected to the same Wi-Fi network, open a web browser.
   - Navigate to `http://<phone-ip>:8080` (e.g., `http://192.168.1.150:8080`).
   - **Expected Result**:
     - Web Dashboard loads with responsive HTML/CSS UI.
     - Live telemetries match Android app state: Battery level, Temperature, Active Spaces, System Uptime.
     - Response headers contain `X-Powered-By: Hearth-Server` and HTTP status code `200 OK`.
