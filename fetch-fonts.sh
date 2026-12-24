#!/bin/bash
# ينزّل خطوط QPC2 في app/assets/qpc/ ويكمّل الناقص
set -u
DIR="$(cd "$(dirname "$0")" && pwd)/app/assets/qpc"
BASE="https://raw.githubusercontent.com/zonetecde/mushaf-layout/HEAD/fonts/QPC2"
mkdir -p "$DIR"
need=0
for i in $(seq -f "%03g" 1 604); do
  f="$DIR/p$i.woff2"
  if [ ! -s "$f" ] || [ "$(stat -c%s "$f")" -lt 5000 ]; then need=$((need+1)); echo "$i"; fi
done > /tmp/quran-missing.txt
need=$(wc -l < /tmp/quran-missing.txt)
echo "ناقص: $need ملف"
cat /tmp/quran-missing.txt | xargs -P 10 -I{} curl -sfL -o "$DIR/p{}.woff2" "$BASE/p{}.woff2"
[ -s "$DIR/QPC2BSML.ttf" ] || curl -sfL -o "$DIR/QPC2BSML.ttf" "$BASE/QPC2BSML.ttf"
[ -s "$DIR/../Surahs.ttf" ] || curl -sfL -o "$DIR/../Surahs.ttf" "https://raw.githubusercontent.com/zonetecde/mushaf-layout/HEAD/fonts/Surahs.ttf"
ls "$DIR"/p*.woff2 | wc -l
