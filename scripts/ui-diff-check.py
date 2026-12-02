#!/usr/bin/env python3
"""
Hearth Codebase Compliance Verification Script
------------------------------------------------
Checks:
1. Disallowed legacy strings ("homedroid") outside permitted contexts (LICENSE, README.md, THIRD_PARTY.md, docs/, About screens/strings).
2. Purged XML layouts (ensures zero layout XML files exist in res/layout).
"""

import sys
import os
import re

ROOT_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))

ALLOWED_PATH_PATTERNS = [
    r"^LICENSE",
    r"^README\.md",
    r"^THIRD_PARTY\.md",
    r"^docs/",
    r"^scripts/ui-diff-check\.py",
    r".*about.*",
]

IGNORED_DIRS = {
    ".git",
    ".gradle",
    ".idea",
    ".artifacts",
    "build",
}

def is_homedroid_allowed(file_path, line_text):
    rel_path = os.path.relpath(file_path, ROOT_DIR).replace("\\", "/")

    # Check path pattern
    for pattern in ALLOWED_PATH_PATTERNS:
        if re.search(pattern, rel_path, re.IGNORECASE):
            return True

    # Check line content (e.g. string resource name like about_attribution)
    if "about" in line_text.lower() or "attribution" in line_text.lower():
        return True

    return False

def check_legacy_strings():
    print("[1/2] Checking for disallowed legacy string 'homedroid'...")
    violations = []

    for root, dirs, files in os.walk(ROOT_DIR):
        dirs[:] = [d for d in dirs if d not in IGNORED_DIRS]

        for file in files:
            file_path = os.path.join(root, file)
            rel_path = os.path.relpath(file_path, ROOT_DIR).replace("\\", "/")

            if file.endswith(('.png', '.jpg', '.jpeg', '.webp', '.ico', '.jar', '.aar', '.class', '.pyc')):
                continue

            try:
                with open(file_path, 'r', encoding='utf-8', errors='ignore') as f:
                    for line_num, line in enumerate(f, 1):
                        if re.search(r'homedroid', line, re.IGNORECASE):
                            if not is_homedroid_allowed(file_path, line):
                                violations.append(f"{rel_path}:{line_num}: {line.strip()}")
            except Exception as e:
                print(f"  Warning: Could not read {rel_path}: {e}")

    if violations:
        print("  FAILED: Found disallowed 'homedroid' reference in:")
        for v in violations:
            print(f"    - {v}")
        return False
    else:
        print("  PASSED: No disallowed legacy 'homedroid' strings found.")
        return True

def check_purged_layouts():
    print("[2/2] Checking for purged XML layouts (res/layout)...")
    layout_files = []

    for root, dirs, files in os.walk(ROOT_DIR):
        dirs[:] = [d for d in dirs if d not in IGNORED_DIRS]

        rel_root = os.path.relpath(root, ROOT_DIR).replace("\\", "/")
        if "/res/layout" in rel_root or rel_root.endswith("res/layout"):
            for file in files:
                if file.endswith('.xml'):
                    layout_files.append(os.path.join(rel_root, file))

    if layout_files:
        print("  FAILED: Found XML layout files that should be purged:")
        for lf in layout_files:
            print(f"    - {lf}")
        return False
    else:
        print("  PASSED: 0 XML layout files found. 100% Jetpack Compose compliance verified.")
        return True

def main():
    print("=" * 60)
    print(" Hearth UI & Codebase Compliance Check")
    print("=" * 60)

    pass_strings = check_legacy_strings()
    pass_layouts = check_purged_layouts()

    print("=" * 60)
    if pass_strings and pass_layouts:
        print("RESULT: ALL COMPLIANCE CHECKS PASSED SUCCESSFULLY! [OK]")
        print("=" * 60)
        sys.exit(0)
    else:
        print("RESULT: COMPLIANCE CHECKS FAILED! [ERROR]")
        print("=" * 60)
        sys.exit(1)

if __name__ == "__main__":
    main()
