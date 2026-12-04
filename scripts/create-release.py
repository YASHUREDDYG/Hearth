#!/usr/bin/env python3
"""Prepare or explicitly publish a Hearth GitHub release."""

import argparse
import re
import subprocess
import sys
from pathlib import Path


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--repo", required=True, help="GitHub repository in OWNER/NAME form")
    parser.add_argument("--tag", required=True, help="Release tag, for example v1.2.3")
    parser.add_argument("--apk", required=True, type=Path, help="Signed APK to attach")
    parser.add_argument("--title", help="Release title (defaults to Hearth <tag>)")
    parser.add_argument(
        "--publish",
        action="store_true",
        help="Create the release. Without this flag, only print the command that would run.",
    )
    return parser.parse_args()


def main() -> int:
    args = parse_args()
    if not re.fullmatch(r"[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+", args.repo):
        print("--repo must use OWNER/NAME form", file=sys.stderr)
        return 2
    if not re.fullmatch(r"v\d+\.\d+\.\d+(?:[-+][A-Za-z0-9.-]+)?", args.tag):
        print("--tag must be a semantic version tag such as v1.2.3", file=sys.stderr)
        return 2

    apk_path = args.apk.resolve()
    if not apk_path.is_file() or apk_path.suffix.lower() != ".apk":
        print(f"APK not found: {apk_path}", file=sys.stderr)
        return 2
    with apk_path.open("rb") as apk:
        if apk.read(4) != b"PK\x03\x04":
            print("The selected file does not look like a valid APK archive", file=sys.stderr)
            return 2

    title = args.title or f"Hearth {args.tag}"
    notes = (
        f"Hearth {args.tag}. See the repository README and feature matrix for the capabilities "
        "and availability limits of this build."
    )
    command = [
        "gh", "release", "create", args.tag, str(apk_path),
        "--repo", args.repo,
        "--title", title,
        "--notes", notes,
        "--latest",
    ]
    if not args.publish:
        print("Dry run only; no release was created.")
        print(subprocess.list2cmdline(command))
        print("Pass --publish to create this release.")
        return 0

    try:
        subprocess.run(["gh", "auth", "status"], check=True)
        existing = subprocess.run(
            ["gh", "release", "view", args.tag, "--repo", args.repo],
            check=False,
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
        )
        if existing.returncode == 0:
            print(f"Release {args.tag} already exists in {args.repo}", file=sys.stderr)
            return 2
        subprocess.run(command, check=True)
    except FileNotFoundError:
        print("GitHub CLI (gh) is required", file=sys.stderr)
        return 2
    except subprocess.CalledProcessError as error:
        print(f"Release command failed with exit code {error.returncode}", file=sys.stderr)
        return error.returncode or 1
    print(f"Published {args.repo} release {args.tag}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
