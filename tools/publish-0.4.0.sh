#!/usr/bin/env bash
# Publishes hadith 0.4.0: GitHub release + hadith.apk asset + hadith/update.json on main.
# Reads the token from $GH_TOKEN_FILE (vault), never prints it.
set -euo pipefail
REPO="kayanwidgets/kayan-releases"
TAG="${TAG:-hadith-0.4.0}"
TITLE="${TITLE:-الموسوعة الحديثية ٠٫٤٫٠}"
APK="${APK:-/workspace/hadith/out/hadith-0.4.0.apk}"
VC="${VC:-14}"
VN="${VN:-0.4.0}"
TOKEN_FILE="${GH_TOKEN_FILE:?set GH_TOKEN_FILE}"
TOKEN="$(cat "$TOKEN_FILE")"
NOTES="${NOTES:-تصغير السبحة العائمة: أقصى مقاس ٢٤٠ وأصغر مقاس ٥٦، والافتراضي ٨٨. وفي المقاسات الصغيرة بقى القرص والخرز والعدد بس.}"

api() { curl -sS -m 120 -H "Authorization: Bearer $TOKEN" -H "Accept: application/vnd.github+json" "$@"; }

echo "== existing release?"
RID=$(api "https://api.github.com/repos/$REPO/releases/tags/$TAG" | jq -r '.id // empty')
if [ -z "$RID" ]; then
  echo "== create release"
  RID=$(api -X POST "https://api.github.com/repos/$REPO/releases" \
    -d "$(jq -nc --arg t "$TAG" --arg n "$TITLE" --arg b "$NOTES" \
      '{tag_name:$t,name:$n,body:$b,draft:false,prerelease:false}')" | jq -r '.id')
  echo "release id $RID"
else
  echo "release id $RID (reusing)"
fi

echo "== upload asset"
OLD=$(api "https://api.github.com/repos/$REPO/releases/$RID/assets" | jq -r '.[] | select(.name=="hadith.apk") | .id')
for id in $OLD; do
  echo "deleting old asset $id"
  api -X DELETE "https://api.github.com/repos/$REPO/releases/assets/$id" >/dev/null
done
SIZE=$(stat -c%s "$APK")
UP=$(curl -sS -m 600 -X POST \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/vnd.android.package-archive" \
  --data-binary @"$APK" \
  "https://uploads.github.com/repos/$REPO/releases/$RID/assets?name=hadith.apk")
echo "$UP" | jq -r '{state:.state,size:.size,name:.name,browser_download_url:.browser_download_url}'

echo "== update.json"
SHA=$(sha256sum "$APK" | cut -d' ' -f1)
URL="https://github.com/$REPO/releases/download/$TAG/hadith.apk"
BODY=$(jq -nc --argjson vc "$VC" --arg vn "$VN" --arg url "$URL" --arg sha "$SHA" \
  --argjson size "$SIZE" --arg notes "$NOTES" \
  '{versionCode:$vc,versionName:$vn,url:$url,sha256:$sha,size:$size,notes:$notes}')
CUR=$(api "https://api.github.com/repos/$REPO/contents/hadith/update.json?ref=main")
CSHA=$(echo "$CUR" | jq -r '.sha')
CB64=$(printf '%s\n' "$BODY" | base64 -w0)
api -X PUT "https://api.github.com/repos/$REPO/contents/hadith/update.json" \
  -d "$(jq -nc --arg m "hadith $VN" --arg c "$CB64" --arg s "$CSHA" \
    '{message:$m,content:$c,sha:$s,branch:"main"}')" | jq -r '{commit:.commit.sha}'
echo "published $TAG sha256 $SHA"
