#!/usr/bin/env python3
"""
Automated GitHub Release creation script for Hearth.
Utilizes GitHub CLI (gh) to create release v1.0.0 and upload app-hearth-latest.apk.
"""

import os
import sys
import subprocess

REPO_NAME = "yashwanth4545/Hearth"
TAG = "v1.0.0"
TITLE = "Hearth v1.0.0 - Initial Release"
APK_PATH = os.path.join("docs", "app-hearth-latest.apk")

RELEASE_NOTES = """# 🫀 Hearth v1.0.0 - Initial Release

*Give your old phone a new home.*

We are excited to announce the initial release of **Hearth**! Hearth transforms legacy Android smartphones and tablets into dedicated, modern, cloud-independent smart home hubs.

### ✨ Highlights & Features
- **📱 100% Jetpack Compose UI**: Built with modern declarative Jetpack Compose, Material Design 3 Expressive components, and Navigation 3.
- **🌐 Embedded Web Dashboard (`:server`)**: Local HTTP & WebSocket web server running on port 8080.
- **🔗 P2P Node Clustering (`:cluster`)**: Automatic mDNS/NSD local network peer discovery to sync state across wall-mounted devices.
- **⚡ On-Device AI & Sensor Rules Engine (`:ai`)**: Execute local rules using battery state, ambient thermal sensors, and clock signals.
- **🌊 AGSL Liquid Shader Visuals (`:ui`)**: Android Graphic Shader Language runtime shader background rendering fluid motion effects.
- **♿ Inclusive Accessibility & Thermal Management**: 48dp touch targets, TalkBack support, WCAG AA contrast compliance, and thermal throttling.

### 📥 Installation Instructions
1. Download `app-hearth-latest.apk` from the Assets section below.
2. Enable **Install from Unknown Sources** on your Android device (Android 8.0+ / API 26 required).
3. Open the APK file on your device to complete installation.
"""

def main():
    print(f"🚀 Preparing GitHub Release {TAG} for {REPO_NAME}...")

    if not os.path.exists(APK_PATH):
        print(f"❌ Error: Asset APK not found at {APK_PATH}")
        sys.exit(1)

    print(f"✓ Asset found: {APK_PATH}")

    # Check if gh CLI is installed
    try:
        subprocess.run(["gh", "--version"], check=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    except (subprocess.SubprocessError, FileNotFoundError):
        print("❌ Error: GitHub CLI ('gh') is not installed or not in PATH.")
        print("   Please install 'gh' or refer to docs/RELEASE_INSTRUCTIONS.md for web interface steps.")
        sys.exit(1)

    # Create release command
    cmd = [
        "gh", "release", "create", TAG, APK_PATH,
        "--repo", REPO_NAME,
        "--title", TITLE,
        "--notes", RELEASE_NOTES,
        "--latest"
    ]

    print("Running command:", " ".join(cmd))
    try:
        subprocess.run(cmd, check=True)
        print(f"🎉 Release {TAG} created successfully!")
        print(f"🔗 View release: https://github.com/{REPO_NAME}/releases/tag/{TAG}")
    except subprocess.CalledProcessError as e:
        print(f"❌ Failed to create release: {e}")
        sys.exit(1)

if __name__ == "__main__":
    main()
