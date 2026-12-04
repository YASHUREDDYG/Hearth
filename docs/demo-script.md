# Hearth Demo Script

This demo shows behavior that can be verified in the current build. Use a physical Android device for telemetry and network checks.

## 0:00–0:20 — Start Hearth

Show the Home screen and explain that Hearth runs a local server from an Android phone. Point out that sensor values appear only when Android reports them.

## 0:20–0:45 — Open the local dashboard

Start the server in the app. Show the address and six-digit PIN. From another device on the same trusted Wi-Fi network, open the address and sign in. Explain that the dashboard uses plain HTTP and should not be exposed to the public internet.

## 0:45–1:10 — Use live controls

Refresh device status. Run an allowed diagnostic such as `uptime`, then try `uptime; id` to show that shell operators are rejected. In the database view, add and remove a sample JSON record.

## 1:10–1:35 — Back up local data

In the Android Vault, create a local snapshot, change a database record, restore the snapshot, and verify the original record returns.

## 1:35–2:00 — Explain availability

Show the service catalog and explain that Linux, SSH/SFTP, tunnels, peer offload, local AI, and external deployments need runtimes or provider integrations that are not included in this build. Hearth labels those capabilities unavailable rather than showing a simulated success.
