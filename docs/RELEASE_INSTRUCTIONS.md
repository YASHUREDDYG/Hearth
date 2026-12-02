# GitHub Release Instructions for Hearth v1.0.0

This guide provides step-by-step instructions for publishing the **Hearth v1.0.0** release on GitHub and attaching the pre-built application package (`app-hearth-latest.apk`).

---

## 📦 Release Metadata Summary

- **Repository**: [`yashwanth4545/Hearth`](https://github.com/yashwanth4545/Hearth)
- **Release Tag**: `v1.0.0`
- **Target Branch**: `main`
- **Release Title**: `Hearth v1.0.0 - Initial Release`
- **Asset Artifact**: `docs/app-hearth-latest.apk` (or freshly compiled `app/build/outputs/apk/debug/app-debug.apk`)
- **Direct Download Link**: `https://github.com/yashwanth4545/Hearth/releases/download/v1.0.0/app-hearth-latest.apk`

---

## 🌐 Method 1: Web Interface Setup (GitHub.com)

Follow these steps to create and publish the release via your browser:

### Step 1: Open the New Release Form
Navigate directly to:
👉 **[https://github.com/yashwanth4545/Hearth/releases/new](https://github.com/yashwanth4545/Hearth/releases/new)**

*(Alternatively, go to `https://github.com/yashwanth4545/Hearth`, click **Releases** on the right sidebar, and click **Draft a new release**).*

---

### Step 2: Configure Tag & Target Branch
1. Click the **Choose a tag** dropdown menu.
2. Type `v1.0.0`.
3. Select **Create new tag: v1.0.0 on publish**.
4. Ensure **Target** is set to `main`.

```
+-------------------------------------------------------------+
| Choose a tag: [ v1.0.0                       ]              |
|               └─ Create new tag: v1.0.0 on publish          |
| Target:       [ Target: main                 ]              |
+-------------------------------------------------------------+
```

---

### Step 3: Enter Release Title & Description
- **Release Title**: `Hearth v1.0.0 - Initial Release`
- **Release Notes** (Copy and paste the markdown below into the description field):

```markdown
# 🫀 Hearth v1.0.0 - Initial Release

*Give your old phone a new home.*

We are excited to announce the initial release of **Hearth**! Hearth transforms legacy Android smartphones and tablets into dedicated, modern, cloud-independent smart home hubs.

---

### ✨ Highlights & Features

- **📱 100% Jetpack Compose UI**: Built with modern declarative Jetpack Compose, Material Design 3 Expressive components, and Navigation 3.
- **🌐 Embedded Web Dashboard (`:server`)**: Local HTTP & WebSocket web server running on port 8080. Control your home hub from any desktop browser on your Wi-Fi network.
- **🔗 P2P Node Clustering (`:cluster`)**: Automatic mDNS/NSD local network peer discovery to sync state across multiple wall-mounted devices without cloud dependencies.
- **⚡ On-Device AI & Sensor Rules Engine (`:ai`)**: Execute local rules using battery state, ambient thermal sensors, and clock signals.
- **🌊 AGSL Liquid Shader Visuals (`:ui`)**: Android Graphic Shader Language runtime shader background rendering fluid visual motion effects.
- **♿ Inclusive Accessibility & Thermal Management**: 48dp touch targets, TalkBack support, WCAG AA contrast compliance, and battery thermal protection.

---

### 📥 Installation Instructions

1. Download `app-hearth-latest.apk` from the Assets section below.
2. Enable **Install from Unknown Sources** on your Android device (Android 8.0+ / API 26 required).
3. Open the APK file on your device to complete installation.
4. Launch Hearth and access the web dashboard at `http://<device-ip>:8080`.
```

---

### Step 4: Attach the APK Binary
1. Locate `docs/app-hearth-latest.apk` in your local project repository.
2. Drag and drop `docs/app-hearth-latest.apk` into the dashed **Attach binaries by dropping them here or selecting them** box at the bottom of the release page.
3. Wait for the upload progress bar to complete (file name: `app-hearth-latest.apk`).

```
+-------------------------------------------------------------+
|  Attach binaries by dropping them here or selecting them.  |
|  [ 📄 app-hearth-latest.apk (Uploaded 100%) ]              |
+-------------------------------------------------------------+
```

---

### Step 5: Finalize and Publish
1. Ensure the checkbox **Set as latest release** is checked.
2. Click the green **Publish release** button.

---

## 💻 Method 2: GitHub CLI (`gh`)

If you have the [GitHub CLI (`gh`)](https://cli.github.com/) installed and authenticated:

### 1. Authenticate (if not already logged in)
```bash
gh auth login
```

### 2. Create Tag and Publish Release
Run the following command from the root directory of the repository:

```bash
gh release create v1.0.0 docs/app-hearth-latest.apk \
  --repo yashwanth4545/Hearth \
  --title "Hearth v1.0.0 - Initial Release" \
  --notes "Initial release of Hearth - Modern 100% Jetpack Compose Smart Home Hub." \
  --latest
```

---

## 🛠️ Method 3: Helper Script (`scripts/create-release.py`)

A helper script is provided in `scripts/create-release.py` to automate building the APK (if needed) and creating the GitHub Release via `gh` CLI.

### Usage:
```bash
python scripts/create-release.py
```

---

## ✅ Verification Checklist

After publishing the release, verify the following:

- [ ] Release page exists at `https://github.com/yashwanth4545/Hearth/releases/tag/v1.0.0`.
- [ ] Asset `app-hearth-latest.apk` is attached and downloadable.
- [ ] Download link `https://github.com/yashwanth4545/Hearth/releases/download/v1.0.0/app-hearth-latest.apk` yields HTTP status `200` or `302 redirect`.
- [ ] `README.md` and `docs/index.html` release links resolve properly.
