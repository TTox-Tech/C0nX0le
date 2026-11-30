#!/usr/bin/env bash
# C0nX0le by TTox.Tech — Clean Origin Repository Export Helper
# Strips local build caches, keystores, and workspace scratch artifacts before pushing to Git origin.
# Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech

set -euo pipefail

DEST="${1:-../C0nX0le-clean}"

echo "Exporting clean upstream C0nX0le repository to: $DEST"
rm -rf "$DEST"
mkdir -p "$DEST"

# Copy strictly tracked source, docs, scripts, pc-bridge, and release APK
for item in \
  .github \
  .gitignore \
  README.md \
  DEVPLAN.md \
  STATE.md \
  SECURITY.md \
  CONTRIBUTING.md \
  CHANGELOG.md \
  build.gradle.kts \
  settings.gradle.kts \
  gradle.properties \
  gradle \
  app \
  docs \
  pc-bridge \
  scripts \
  releases
do
  if [ -e "$item" ]; then
    cp -a "$item" "$DEST/"
  fi
done

# Remove any generated Gradle / Kotlin / Python build outputs and export-only helpers
rm -rf \
  "$DEST/app/build" \
  "$DEST/.gradle" \
  "$DEST/.kotlin" \
  "$DEST/pc-bridge/__pycache__" \
  "$DEST/scripts/__pycache__" \
  "$DEST"/debug.keystore* \
  "$DEST/metadata.json" \
  "$DEST/scripts/prepare_origin_repo.sh" \
  "$DEST/scripts/build_atomic_git_history.sh" \
  "$DEST/.github/workflows/atomic-history.yml"

# Strip workspace-only ignore lines from exported .gitignore
python3 - "$DEST/.gitignore" <<'PY'
import pathlib, sys
p = pathlib.Path(sys.argv[1])
lines = p.read_text(encoding="utf-8").splitlines()
drop = {"public/", "metadata.json", ".*studio*/", ".build-outputs/"}
p.write_text("\n".join(l for l in lines if l.strip() not in drop) + "\n", encoding="utf-8")
PY

# Replace local debug keystore block in exported app/build.gradle.kts with clean CI env-var signing
python3 - "$DEST/app/build.gradle.kts" <<'PY'
import pathlib, re, sys
p = pathlib.Path(sys.argv[1])
src = p.read_text(encoding="utf-8")
old_block = re.search(r'    val debugKeystoreFile = rootProject\.file\("debug\.keystore"\).*?    \}\n\n    compileOptions', src, re.S)
if old_block:
    clean_block = '''    signingConfigs {
        create("release") {
            val ksPath = System.getenv("C0NX0LE_KEYSTORE_PATH")
            if (!ksPath.isNullOrBlank()) {
                storeFile = file(ksPath)
                storePassword = System.getenv("C0NX0LE_KEYSTORE_PASSWORD") ?: ""
                keyAlias = System.getenv("C0NX0LE_KEY_ALIAS") ?: ""
                keyPassword = System.getenv("C0NX0LE_KEY_PASSWORD") ?: ""
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (!System.getenv("C0NX0LE_KEYSTORE_PATH").isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions'''
    src = src[:old_block.start()] + clean_block + src[old_block.end():]
    p.write_text(src, encoding="utf-8")
PY

echo "Clean origin repository created at: $DEST"
echo "Next steps:"
echo "  cd \"$DEST\""
echo "  git init && git add . && git status"
