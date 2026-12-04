#!/usr/bin/env python3
"""Check Hearth's Compose-only Android UI convention."""

import os
import sys

ROOT_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
IGNORED_DIRS = {".git", ".gradle", ".idea", ".artifacts", "build"}


def check_purged_layouts():
    layout_files = []
    for root, dirs, files in os.walk(ROOT_DIR):
        dirs[:] = [name for name in dirs if name not in IGNORED_DIRS]
        normalized = os.path.relpath(root, ROOT_DIR).replace("\\", "/")
        if normalized == "res/layout" or normalized.endswith("/res/layout"):
            layout_files.extend(
                os.path.join(normalized, name) for name in files if name.endswith(".xml")
            )
    if layout_files:
        print("Found XML layout files in Android res/layout:")
        for path in layout_files:
            print(f"  - {path}")
        return False
    print("No Android XML layouts found; Compose UI convention holds.")
    return True


if __name__ == "__main__":
    sys.exit(0 if check_purged_layouts() else 1)
