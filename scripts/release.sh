#!/usr/bin/env bash
# Build the signed release APK and (optionally) publish a GitHub release.
#
#   scripts/release.sh 0.1.0             build + checksum only
#   scripts/release.sh 0.1.0 --publish   also tag, push and create the release
#
# Signing requires keystore.properties in the repo root (gitignored).
set -euo pipefail

VERSION="${1:?usage: scripts/release.sh <version> [--publish]}"
PUBLISH="${2:-}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

if [ ! -f keystore.properties ]; then
  echo "ERROR: keystore.properties missing — refusing to ship a debug-signed APK." >&2
  exit 1
fi

./gradlew :app:verifyRoborazziDebug :app:assembleRelease --console=plain

APK=app/build/outputs/apk/release/app-release.apk
[ -f "$APK" ] || { echo "ERROR: $APK not found" >&2; exit 1; }

APKSIGNER="${ANDROID_HOME:-/opt/android-sdk}/build-tools/35.0.0/apksigner"
if [ -x "$APKSIGNER" ]; then
  "$APKSIGNER" verify --print-certs "$APK"
else
  echo "WARN: apksigner not found at $APKSIGNER, skipping signature check"
fi

mkdir -p dist
cp "$APK" "dist/emoji-maker-$VERSION.apk"
sha256sum "dist/emoji-maker-$VERSION.apk" > dist/sha256.txt
echo "Built dist/emoji-maker-$VERSION.apk"
cat dist/sha256.txt

if [ "$PUBLISH" = "--publish" ]; then
  git tag -a "v$VERSION" -m "EmojiMaker $VERSION"
  git push origin HEAD --tags
  gh release create "v$VERSION" \
    "dist/emoji-maker-$VERSION.apk" \
    dist/sha256.txt \
    --title "EmojiMaker $VERSION (UI prototype)" \
    --notes-file "docs/release-notes-$VERSION.md"
fi
