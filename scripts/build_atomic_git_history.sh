#!/usr/bin/env bash
# C0nX0le by TTox.Tech — Atomic Conventional Commit History Generator
# Exports a clean repository and splits every module/feature into nuclear atomic commits
# ready to push directly to https://github.com/TTox-Tech/C0nX0le.git.
# Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech

set -euo pipefail

DEST="${1:-../C0nX0le-atomic}"
REMOTE_URL="${2:-https://github.com/TTox-Tech/C0nX0le.git}"

bash scripts/prepare_origin_repo.sh "$DEST"

cd "$DEST"

git init -b main

# Ensure git author identity is configured if running in a fresh environment
if ! git config user.name >/dev/null 2>&1; then
  git config user.name "TTox.Tech"
fi
if ! git config user.email >/dev/null 2>&1; then
  git config user.email "contact@ttox.tech"
fi

commit_group() {
  local msg="$1"
  shift
  git add "$@"
  if ! git diff --cached --quiet; then
    git commit -m "$msg" >/dev/null
    echo "  [+] $msg"
  fi
}

echo ""
echo "Building atomic commit history in: $DEST"

commit_group "chore(build): initialize Gradle 9.3.1, Compose BOM, ProGuard & Android manifest" \
  .gitignore \
  build.gradle.kts \
  settings.gradle.kts \
  gradle.properties \
  gradle \
  app/build.gradle.kts \
  app/proguard-rules.pro \
  app/src/main/AndroidManifest.xml

commit_group "feat(resources): add custom adaptive launcher icons, fonts & CNC hardware textures" \
  app/src/main/res

commit_group "feat(models): define canonical controller snapshots, handedness & 48-feature hardware models" \
  app/src/main/java/tech/ttox/c0nx0le/model

commit_group "feat(dsp): implement 1-Euro filter, Flick Stick, curves, gyro/tilt inversion & classifiers" \
  app/src/main/java/tech/ttox/c0nx0le/engine/DspAlgorithms.kt

commit_group "feat(sensors): build 200Hz HandlerThread SensorFusionHub, 18-sensor profiler & 2-stage recalibration" \
  app/src/main/java/tech/ttox/c0nx0le/engine/HardwareProfiler.kt \
  app/src/main/java/tech/ttox/c0nx0le/engine/SensorFusionHub.kt

commit_group "feat(haptics): implement 5-tier volumetric LRA haptic engine & trigger break-wall feedback" \
  app/src/main/java/tech/ttox/c0nx0le/engine/VolumetricHapticEngine.kt

commit_group "feat(transport): add 40B HMAC-SHA256 UDP, Cemuhook DSU v1001 & composite Bluetooth HID" \
  app/src/main/java/tech/ttox/c0nx0le/transport

commit_group "feat(data): add local JSON ProfileRepository vault & C0nX0leViewModel orchestrator" \
  app/src/main/java/tech/ttox/c0nx0le/data \
  app/src/main/java/tech/ttox/c0nx0le/viewmodel

commit_group "feat(ui-theme): add CNC hardware Material 3 theme, AdaptiveViewport & shared components" \
  app/src/main/java/tech/ttox/c0nx0le/ui/theme \
  app/src/main/java/tech/ttox/c0nx0le/ui/components

commit_group "feat(ui-play): build landscape PlaySurfaceScreen with Southpaw mirroring & gyro recalibration" \
  app/src/main/java/tech/ttox/c0nx0le/ui/screens/PlaySurfaceScreen.kt

commit_group "feat(ui-trackpad): add expanded full-surface etched-glass DesktopTrackpadDeck" \
  app/src/main/java/tech/ttox/c0nx0le/ui/screens/DesktopTrackpadDeck.kt

commit_group "feat(ui-console): add CommandHub, LayoutStudio, SensorLab, About screens & MainActivity shell" \
  app/src/main/java/tech/ttox/c0nx0le/MainActivity.kt \
  app/src/main/java/tech/ttox/c0nx0le/ui/screens/CommandHubScreen.kt \
  app/src/main/java/tech/ttox/c0nx0le/ui/screens/LayoutStudioScreen.kt \
  app/src/main/java/tech/ttox/c0nx0le/ui/screens/SensorLabScreen.kt \
  app/src/main/java/tech/ttox/c0nx0le/ui/screens/AboutTToxScreen.kt

commit_group "feat(pc-bridge): add zero-dependency Python 3 uinput/ViGEmBus companion PC receiver" \
  pc-bridge

commit_group "test(core): add 14 deterministic JVM DSP, wire-protocol & Robolectric hardware tests" \
  app/src/test

commit_group "ci(workflows): add GitHub Actions CI verification, auto-release & pre-push sanity gate" \
  .github \
  scripts

commit_group "docs(project): add README, architecture, wire protocol, security, roadmap & changelog" \
  README.md \
  DEVPLAN.md \
  STATE.md \
  SECURITY.md \
  CONTRIBUTING.md \
  CHANGELOG.md \
  docs

VERSION_NAME=$(grep -oP 'versionName\s*=\s*"\K[^"]+' app/build.gradle.kts | head -n 1)
TAG_NAME="v${VERSION_NAME}"

commit_group "release(${TAG_NAME}): package verified R8-minified C0nX0le ${TAG_NAME} APK" \
  releases

# Verify zero uncommitted or untracked files remain
if [ -n "$(git status --porcelain)" ]; then
  echo "ERROR: Uncommitted files remain:"
  git status --short
  exit 1
fi

git tag -a "${TAG_NAME}" -m "C0nX0le ${TAG_NAME} — Official Release by TTox.Tech"
git remote add origin "$REMOTE_URL"

echo ""
echo "Atomic history ready ($(git rev-list --count HEAD) commits, tag ${TAG_NAME}, clean working tree)!"
echo "Push to GitHub:"
echo "  cd \"$DEST\""
echo "  git push -u origin main --tags --force"
