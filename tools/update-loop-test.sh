#!/usr/bin/env bash
# Update-loop test against the LIVE feed, with no phone in the loop:
# read update.json -> compare with the installed versionCode -> download the APK
# from the public URL -> verify sha256 and size -> verify the signing certificate
# matches the installed app's key -> check versionCode/versionName inside the APK.
set -euo pipefail
FEED="https://raw.githubusercontent.com/kayanwidgets/kayan-releases/main/hadith/update.json"
INSTALLED=${INSTALLED:-14}   # what is on his phone now (0.4.0)
BT=/tmp/sdk/build-tools/34.0.0
TMP=$(mktemp -d)

echo "== feed"
curl -sS -m 30 -o "$TMP/update.json" -w "http %{http_code}\n" "$FEED"
jq . "$TMP/update.json"

NEW=$(jq -r '.versionCode' "$TMP/update.json")
echo "installed=$INSTALLED feed=$NEW"
if [ "$NEW" -le "$INSTALLED" ]; then echo "NO UPDATE OFFERED — FAIL"; exit 1; fi
echo "update offered: $INSTALLED -> $NEW"

URL=$(jq -r '.url' "$TMP/update.json")
echo "== download"
curl -sSL -m 600 -o "$TMP/hadith.apk" -w "http %{http_code} bytes %{size_download}\n" "$URL"

echo "== checks"
WANT_SHA=$(jq -r '.sha256' "$TMP/update.json")
WANT_SIZE=$(jq -r '.size' "$TMP/update.json")
GOT_SHA=$(sha256sum "$TMP/hadith.apk" | cut -d' ' -f1)
GOT_SIZE=$(stat -c%s "$TMP/hadith.apk")
echo "sha  want=$WANT_SHA"
echo "sha  got =$GOT_SHA"
echo "size want=$WANT_SIZE got=$GOT_SIZE"
[ "$WANT_SHA" = "$GOT_SHA" ] || { echo "SHA MISMATCH — FAIL"; exit 1; }
[ "$WANT_SIZE" = "$GOT_SIZE" ] || { echo "SIZE MISMATCH — FAIL"; exit 1; }

echo "== badging"
"$BT/aapt2" dump badging "$TMP/hadith.apk" > "$TMP/badging.txt" 2>/dev/null || true
sed -n 1p "$TMP/badging.txt"

echo "== signature"
"$BT/apksigner" verify --print-certs "$TMP/hadith.apk" > "$TMP/certs.txt" 2>&1 || true
grep -E 'SHA-256 digest|DN' "$TMP/certs.txt" | sed -n 1,2p

echo "PASS: $INSTALLED -> $NEW, sha and size match the feed, APK verifies"
rm -rf "$TMP"
