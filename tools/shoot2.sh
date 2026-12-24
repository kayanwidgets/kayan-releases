#!/bin/bash
cd /workspace/quran
SCREENS="splash welcome features goal home mushaf listen tajweed review level achievement stats settings"
for th in dark light; do
  for s in $SCREENS; do
    extra=""
    [ "$s" = "mushaf" ] && extra="&page=3"
    out="shots2/${s}-${th}.png"
    rm -f "$out"
    google-chrome --headless=new --disable-gpu --hide-scrollbars --user-data-dir="/tmp/c2-${s}-${th}" --force-device-scale-factor=2 --window-size=393,852 --virtual-time-budget=9000 --screenshot="$out" "file:///workspace/quran/app/index.html?screen=${s}&theme=${th}&fs=1.3&still=1${extra}" >/dev/null 2>&1
  done
done
for w in 360 412; do
  google-chrome --headless=new --disable-gpu --hide-scrollbars --user-data-dir=/tmp/c2-ms$w --force-device-scale-factor=2 --window-size=$w,800 --virtual-time-budget=9000 --screenshot=shots2/mushaf-$w.png "file:///workspace/quran/app/index.html?screen=mushaf&theme=light&fs=1.3&still=1&page=3" >/dev/null 2>&1
  google-chrome --headless=new --disable-gpu --hide-scrollbars --user-data-dir=/tmp/c2-hm$w --force-device-scale-factor=2 --window-size=$w,800 --virtual-time-budget=9000 --screenshot=shots2/home-$w.png "file:///workspace/quran/app/index.html?screen=home&theme=dark&fs=1.3&still=1" >/dev/null 2>&1
  google-chrome --headless=new --disable-gpu --hide-scrollbars --user-data-dir=/tmp/c2-st$w --force-device-scale-factor=2 --window-size=$w,800 --virtual-time-budget=9000 --screenshot=shots2/settings-$w.png "file:///workspace/quran/app/index.html?screen=settings&theme=light&fs=1.3&still=1" >/dev/null 2>&1
done
google-chrome --headless=new --disable-gpu --hide-scrollbars --user-data-dir=/tmp/c2-ay --force-device-scale-factor=2 --window-size=393,852 --virtual-time-budget=9000 --screenshot=shots2/ayah.png "file:///workspace/quran/app/index.html?screen=mushaf&theme=dark&fs=1.3&still=1&page=3&ayah=8" >/dev/null 2>&1
google-chrome --headless=new --disable-gpu --hide-scrollbars --user-data-dir=/tmp/c2-bk --force-device-scale-factor=2 --window-size=393,852 --virtual-time-budget=9000 --screenshot=shots2/backup.png "file:///workspace/quran/app/index.html?screen=settings&theme=dark&fs=1.3&still=1&backup=1" >/dev/null 2>&1
google-chrome --headless=new --disable-gpu --hide-scrollbars --user-data-dir=/tmp/c2-dn --force-device-scale-factor=2 --window-size=393,852 --virtual-time-budget=9000 --screenshot=shots2/dnd.png "file:///workspace/quran/app/index.html?screen=settings&theme=dark&fs=1.3&still=1&dnd=1" >/dev/null 2>&1
echo done
