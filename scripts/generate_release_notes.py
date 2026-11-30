#!/usr/bin/env python3
"""Generate GitHub Release notes and SHA256SUMS.txt for C0nX0le by TTox.Tech."""

import hashlib
import os
import re
import sys


def sha256(path: str) -> str:
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        for chunk in iter(lambda: handle.read(65536), b""):
            digest.update(chunk)
    return digest.hexdigest()


def main() -> int:
    if len(sys.argv) < 4:
        print("Usage: generate_release_notes.py <version_name> <version_code> <apk_path>")
        return 1

    version = sys.argv[1]
    version_code = sys.argv[2]
    apk_path = sys.argv[3]
    bridge_path = "pc-bridge/c0nx0le_bridge.py"

    with open("CHANGELOG.md", "r", encoding="utf-8") as handle:
        changelog = handle.read()

    pattern = rf"(## \[{re.escape(version)}\].*?)(?=\n---\n|\n## \[|\Z)"
    match = re.search(pattern, changelog, flags=re.DOTALL)
    body = (
        match.group(1).strip()
        if match
        else f"## C0nX0le v{version}\n\nOfficial release by TTox.Tech."
    )

    apk_hash = sha256(apk_path)
    apk_mb = os.path.getsize(apk_path) / (1024 * 1024)
    bridge_hash = sha256(bridge_path)

    with open("SHA256SUMS.txt", "w", encoding="utf-8") as out:
        out.write(f"{apk_hash}  {os.path.basename(apk_path)}\n")
        out.write(f"{bridge_hash}  {os.path.basename(bridge_path)}\n")

    notes = (
        f"{body}\n\n"
        "---\n\n"
        f"### Release Artifacts (`v{version}` · Build `{version_code}`)\n"
        "| File | Size | SHA-256 |\n"
        "| :--- | :---: | :--- |\n"
        f"| `{os.path.basename(apk_path)}` | `{apk_mb:.2f} MB` | `{apk_hash}` |\n"
        f"| `c0nx0le_bridge.py` | Companion PC Receiver | `{bridge_hash}` |\n\n"
        "### Quick Install\n"
        f"1. Download **`{os.path.basename(apk_path)}`** on your Android phone (Android 9 / API 28+).\n"
        "2. For low-latency 200 Hz Wi-Fi / USB PC play, run `python3 c0nx0le_bridge.py --pin 482910` "
        "on Linux (`uinput`) or Windows (`ViGEmBus`), or pair directly via **Bluetooth Classic HID** "
        "with zero PC software.\n\n"
        "*Published by [TTox.Tech](https://www.ttox.tech) · `contact@ttox.tech`*\n"
    )

    with open("release_notes.md", "w", encoding="utf-8") as out:
        out.write(notes)

    print(f"Generated release_notes.md and SHA256SUMS.txt for C0nX0le v{version}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
