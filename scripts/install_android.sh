#!/usr/bin/env bash
set -euo pipefail

REPO="jiangziqing04-maker/Antigravity-Chinese-change"
PKG="com.antigravity.chinesechange"
SVC="$PKG/$PKG.core.host.AgAccessibilityService"

if ! command -v adb >/dev/null 2>&1; then
  echo "Error: adb not found. Install Android Platform-Tools and retry." >&2
  exit 1
fi

if ! command -v curl >/dev/null 2>&1; then
  echo "Error: curl not found." >&2
  exit 1
fi

DEVICE_COUNT=$(adb devices | awk 'NR>1 && $2=="device" {c++} END {print c+0}')
if [ "$DEVICE_COUNT" -eq 0 ]; then
  echo "Error: no authorized Android device found via adb devices." >&2
  exit 1
fi

TMP_DIR=$(mktemp -d)
trap 'rm -rf "$TMP_DIR"' EXIT

echo "Fetching latest release metadata from $REPO ..."
META_JSON=$(curl -fsSL "https://api.github.com/repos/$REPO/releases/latest")

APK_URL=$(printf '%s' "$META_JSON" | node -e 'const d=JSON.parse(require("fs").readFileSync(0,"utf8")); const a=(d.assets||[]).find(x=>x.name.endsWith(".apk")); console.log(a?a.browser_download_url:"");' 2>/dev/null || true)
APK_NAME=$(printf '%s' "$META_JSON" | node -e 'const d=JSON.parse(require("fs").readFileSync(0,"utf8")); const a=(d.assets||[]).find(x=>x.name.endsWith(".apk")); console.log(a?a.name:"");' 2>/dev/null || true)
SUM_URL=$(printf '%s' "$META_JSON" | node -e 'const d=JSON.parse(require("fs").readFileSync(0,"utf8")); const a=(d.assets||[]).find(x=>x.name==="SHA256SUMS.txt"); console.log(a?a.browser_download_url:"");' 2>/dev/null || true)

if [ -z "$APK_URL" ] || [ -z "$SUM_URL" ]; then
  echo "Error: could not locate APK or SHA256SUMS.txt in latest release." >&2
  exit 1
fi

echo "Downloading $APK_NAME and SHA256SUMS.txt ..."
curl -fsSL "$APK_URL" -o "$TMP_DIR/$APK_NAME"
curl -fsSL "$SUM_URL" -o "$TMP_DIR/SHA256SUMS.txt"

echo "Verifying SHA-256 checksum ..."
EXPECTED=$(grep "$APK_NAME" "$TMP_DIR/SHA256SUMS.txt" | awk '{print $1}')
if command -v sha256sum >/dev/null 2>&1; then
  ACTUAL=$(sha256sum "$TMP_DIR/$APK_NAME" | awk '{print $1}')
else
  ACTUAL=$(shasum -a 256 "$TMP_DIR/$APK_NAME" | awk '{print $1}')
fi

if [ -z "$EXPECTED" ] || [ "$EXPECTED" != "$ACTUAL" ]; then
  echo "Error: SHA-256 mismatch! expected=$EXPECTED actual=$ACTUAL" >&2
  exit 1
fi
echo "SHA-256 verified: $ACTUAL"

echo "Installing $APK_NAME ..."
adb install -r "$TMP_DIR/$APK_NAME"

echo "Granting SYSTEM_ALERT_WINDOW permission ..."
adb shell appops set "$PKG" SYSTEM_ALERT_WINDOW allow

echo "Enabling Accessibility Service losslessly ..."
CUR=$(adb shell settings get secure enabled_accessibility_services | tr -d '\r')
if [ -z "$CUR" ] || [ "$CUR" = "null" ]; then
  NEXT="$SVC"
elif [[ ":$CUR:" == *":$SVC:"* ]]; then
  NEXT="$CUR"
else
  NEXT="$CUR:$SVC"
fi
adb shell settings put secure enabled_accessibility_services "$NEXT"
adb shell settings put secure accessibility_enabled 1

echo "Launching Antigravity Chinese change ..."
adb shell am start -n "$PKG/.ui.MainActivity" >/dev/null
echo "Done! Installed and configured $PKG successfully."
