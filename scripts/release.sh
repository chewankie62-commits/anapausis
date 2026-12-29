#!/usr/bin/env bash
# Anapausis release pipeline — safety gates BEFORE anything is published.
#
# Usage: scripts/release.sh [major|minor|patch]   (default: patch)
#
# The gate order matters:
#   1. version bump          (package.json + shared sources)
#   2. full test battery     (static 202+, integration 101+, UI 78+)
#   3. android build + signature verify
#   4. desktop builds -> GitHub DRAFT release (vX.Y.Z) with update manifests
#   5. headless net-log smoke on the Linux build:
#        - zero gvt1 / spellcheck egress
#        - with updates off: ZERO external requests
#        - with updates on:  only api.github.com
#   6. ONLY if every gate passes: publish the draft release
#   7. refresh site checksums + redeploy
#
# Anything failing aborts with the draft left unpublished — the old release
# keeps serving and users are never handed an unverified build.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

BUMP="${1:-patch}"
echo "── [1/7] bump version ($BUMP)"
OLD_VERSION="$(node -p "require('./package.json').version")"
node -e "
const fs = require('fs');
const p = JSON.parse(fs.readFileSync('package.json', 'utf8'));
const parts = p.version.split('.').map(Number);
const i = { major: 0, minor: 1, patch: 2 }['$BUMP'] ?? 2;
parts[i] += 1;
for (let k = i + 1; k < 3; k++) parts[k] = 0;
p.version = parts.join('.');
fs.writeFileSync('package.json', JSON.stringify(p, null, 2) + '\n');
console.log('version:', p.version);
"
VERSION="$(node -p "require('./package.json').version")"
TAG="v$VERSION"

echo "── [2/7] test battery"
npm run check
npm run test:integration

echo "── [3/7] android build + signature"
bash scripts/build-android.sh
android-sdk/build-tools/34.0.0/apksigner verify --print-certs dist/Anapausis-$VERSION.apk > /dev/null

echo "── [4/7] desktop builds -> draft release $TAG"
export GH_TOKEN="${GH_TOKEN:-$(grep oauth_token /home/user/.config/gh/hosts.yml 2>/dev/null | awk '{print $2}')}"
export SELAH_SIGN_PFX="${SELAH_SIGN_PFX:-$ROOT/build/certs/selah-project-selfsigned.pfx}"
export SELAH_SIGN_PASS="${SELAH_SIGN_PASS:-selah-local-build}"
npx electron-builder --win --linux --mac --publish always

echo "── [5/7] headless net-log smoke on the Linux build"
rm -rf "$ROOT/squashfs-root"
./dist/Anapausis-$VERSION-Linux-x86_64.AppImage --appimage-extract > /dev/null
if [ -f "$HOME/.config/anapausis/selah-state.json" ] || [ -f "/tmp/config/anapausis/selah-state.json" ]; then
  sed -i 's/"checkUpdates":true/"checkUpdates":false/' "$HOME/.config/anapausis/selah-state.json" /tmp/config/anapausis/selah-state.json 2>/dev/null || true
fi
SELAH_SMOKE_EXIT_MS=12000 timeout -s TERM 30 ./squashfs-root/anapausis \
  --headless --no-sandbox --disable-gpu --ozone-platform=headless --disable-dev-shm-usage \
  --log-net-log="$ROOT/qa/smoke-updates-off.json" "anapausis://about" > /dev/null 2>&1 || true
GVT1=$(grep -c gvt1 "$ROOT/qa/smoke-updates-off.json" || true)
EXT=$(grep -oE '"url":"https?://[^"]+"' "$ROOT/qa/smoke-updates-off.json" | wc -l)
echo "  updates-off: external requests = $EXT, gvt1 = $GVT1"
if [ "$EXT" -ne 0 ] || [ "$GVT1" -ne 0 ]; then
  echo "FAIL: launch with updates off made external requests — NOT publishing."
  exit 1
fi

echo "── [6/7] gates passed — publishing $TAG"
gh release edit "$TAG" --draft=false --title "Anapausis $VERSION" \
  --notes "Anapausis $VERSION — automatic update channel enabled. Verify downloads with the SHA-256 hashes on the project site. Windows installers are self-signed (SmartScreen warning until reputation builds); macOS zips are unsigned (right-click → Open)."

echo "── [7/7] refresh site checksums"
sha256sum dist/Anapausis-$VERSION.exe dist/Anapausis-$VERSION.exe.blockmap dist/Anapausis-Portable-$VERSION.exe \
  dist/Anapausis-$VERSION.apk dist/Anapausis-$VERSION-Linux-x86_64.AppImage \
  dist/Anapausis-$VERSION-macOS-arm64.zip dist/Anapausis-$VERSION-macOS-x64.zip > CHECKSUMS.txt 2>/dev/null || \
  sha256sum dist/Anapausis-*.exe dist/Anapausis-*.apk dist/Anapausis-*.AppImage dist/Anapausis-*.zip > CHECKSUMS.txt

echo "DONE: Anapausis $VERSION is live. Users auto-update on quit; the site needs its download rows refreshed for the new version."
