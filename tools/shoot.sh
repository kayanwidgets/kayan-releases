#!/bin/bash
cd /workspace/quran
SCREENS="splash welcome features goal home mushaf listen tajweed review level achievement stats settings"
for th in dark light; do
  for s in $SCREENS; do
    out="shots/${s}-${th}.png"
    extra=""
    [ "$s" = "mushaf" ] && extra="&surah=2"
    rm -f "$out"
    google-chrome --headless=new --disable-gpu --hide-scrollbars \
      --user-data-dir="/tmp/cr-${s}-${th}" \
      --force-device-scale-factor=2 --window-size=393,852 \
      --screenshot="$out" \
      "file:///workspace/quran/app/index.html?screen=${s}&theme=${th}&fs=1.3&still=1${extra}" >/dev/null 2>&1
  done
done
echo done
