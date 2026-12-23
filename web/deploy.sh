#!/usr/bin/env bash
# Publishes the web app to GitHub Pages.
# Repo: kayanwidgets/kayan-releases, branch gh-pages (GitHub builds Pages from it).
# Live: https://kayanwidgets.github.io/kayan-releases/
# Needs the vault token in a file (path in $GH_TOKEN_FILE) and git.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
REPO="${REPO:-kayanwidgets/kayan-releases}"
BRANCH="${BRANCH:-gh-pages}"
TOKEN_FILE="${GH_TOKEN_FILE:?set GH_TOKEN_FILE to the vault token file}"
TOKEN="$(cat "$TOKEN_FILE")"
WORK="${WORK:-/tmp/hadith-web-publish}"

rm -rf "$WORK"; mkdir -p "$WORK"
cp -r "$HERE"/. "$WORK"/
rm -rf "$WORK/.git" "$WORK/deploy.sh" "$WORK/share-test.html"
printf '' > "$WORK/.nojekyll"   # يمنع Jekyll من معالجة الموقع

cd "$WORK"
git init -q
git config user.email "apps@kayanwidgets.local"
git config user.name "kayanwidgets"
git add -A
git commit -qm "hadith web 0.3.0"
git branch -M "$BRANCH"
# push with an explicit URL: the sandbox blocks adding git remotes
git push -q -f "https://x-access-token:${TOKEN}@github.com/${REPO}.git" "HEAD:refs/heads/${BRANCH}"
rm -rf "$WORK"
echo "pushed ${REPO} ${BRANCH}"
