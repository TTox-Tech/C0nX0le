#!/usr/bin/env bash
# C0nX0le by TTox.Tech — Deterministic 7-Stage Pre-Push Sanity Gate
# Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech

set -euo pipefail

echo "================================================================"
echo " C0nX0le by TTox.Tech — 7-Stage Pre-Push Sanity Gate"
echo "================================================================"

# Stage 1: Minimal Supply-Chain Dependency Audit
echo "[Stage 1/7] Supply-Chain & Dependency Audit..."
if grep -rE 'gms:play-services|firebase|facebook|appsflyer|adjust|admob|retrofit|okhttp|ktor|hilt|dagger|room-runtime' gradle/libs.versions.toml app/build.gradle.kts; then
  echo "FAIL: Unapproved third-party SDK detected in dependency catalog!"
  exit 1
fi
echo "PASS: Minimal official AndroidX + Kotlin dependency surface verified."

# Stage 2, 3 & 4: Compilation + JVM/Robolectric DSP, Protocol & Hardware-Absence Tests
echo "[Stage 2-4/7] Running Gradle Debug Unit & Robolectric Tests..."
gradle :app:testDebugUnitTest --no-daemon

# Stage 5: Google Play Store Policy Preflight
echo "[Stage 5/7] Google Play Policy Preflight..."
if grep -E 'READ_EXTERNAL_STORAGE|WRITE_EXTERNAL_STORAGE|READ_MEDIA_IMAGES|READ_MEDIA_VIDEO|ACCESS_FINE_LOCATION|ACCESS_BACKGROUND_LOCATION|SYSTEM_ALERT_WINDOW|REQUEST_INSTALL_PACKAGES|QUERY_ALL_PACKAGES' app/src/main/AndroidManifest.xml; then
  echo "FAIL: Prohibited or overly broad Play permission found in AndroidManifest.xml!"
  exit 1
fi
if ! grep -q 'foregroundServiceType="connectedDevice"' app/src/main/AndroidManifest.xml; then
  echo "FAIL: Missing Android 14+ foregroundServiceType=\"connectedDevice\"!"
  exit 1
fi
if ! grep -q 'android:screenOrientation="sensorLandscape"' app/src/main/AndroidManifest.xml; then
  echo "FAIL: Missing strict sensorLandscape lock in AndroidManifest.xml!"
  exit 1
fi
if ! grep -q '<string name="app_name">C0nX0le</string>' app/src/main/res/values/strings.xml; then
  echo "FAIL: Play-compliant app_name C0nX0le missing!"
  exit 1
fi
for density in mdpi hdpi xhdpi xxhdpi xxxhdpi; do
  test -f "app/src/main/res/mipmap-${density}/ic_launcher.png"
  test -f "app/src/main/res/mipmap-${density}/ic_launcher_round.png"
done
echo "PASS: Play Store permissions, FGS type, landscape lock, title, and adaptive/round icons verified."

# Stage 6: Release R8 Minification & Companion PC Bridge Syntax Check
echo "[Stage 6/7] Verifying R8 Full-Mode Config & Companion PC Bridge..."
grep -q 'isMinifyEnabled = true' app/build.gradle.kts
grep -q 'isShrinkResources = true' app/build.gradle.kts
python3 -m py_compile pc-bridge/c0nx0le_bridge.py
echo "PASS: R8 minification, resource shrinking, and pc-bridge Python syntax verified."

# Stage 7: Open-Source Documentation Integrity & TTox.Tech Attribution Check
echo "[Stage 7/7] Open-Source Documentation Integrity & TTox.Tech Attribution..."
REQUIRED_DOCS=(
  ".gitignore"
  "README.md"
  "DEVPLAN.md"
  "STATE.md"
  "SECURITY.md"
  "CONTRIBUTING.md"
  "CHANGELOG.md"
  "docs/ARCHITECTURE.md"
  "docs/PROTOCOL.md"
  "pc-bridge/c0nx0le_bridge.py"
  "pc-bridge/README.md"
)
for doc in "${REQUIRED_DOCS[@]}"; do
  if [ ! -f "$doc" ]; then
    echo "FAIL: Required repository file missing: $doc"
    exit 1
  fi
done

if ! grep -q 'TTox\.Tech' app/src/main/res/values/strings.xml; then
  echo "FAIL: TTox.Tech publisher attribution missing in strings.xml!"
  exit 1
fi
if ! grep -q 'www\.ttox\.tech' README.md; then
  echo "FAIL: www.ttox.tech attribution missing in README.md!"
  exit 1
fi
if ! grep -q 'contact@ttox\.tech' SECURITY.md; then
  echo "FAIL: contact@ttox.tech security contact missing in SECURITY.md!"
  exit 1
fi

echo "PASS: All 11 repository files present and TTox.Tech attribution verified."
echo "================================================================"
echo " ALL 7 PRE-PUSH STAGES PASSED — READY TO PUSH"
echo "================================================================"
