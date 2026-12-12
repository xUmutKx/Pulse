#!/usr/bin/env bash
# Publishes each standalone app (scripts/standalone_apps.txt) to a page repository of its own, github.com/xUmutKx/<repo>.
# Those repositories hold NO code: a README with the app's features and screenshots (scripts/showcase_readme.py) and a
# release with its APK (files/Pulse-<id>-<version>.apk). The code stays in Pulse; Pulse Core is Pulse itself and has no page.
#
#   GH_TOKEN=<token> bash scripts/publish_standalone.sh <version>          the apps built in this run (files/Pulse-<id>-<version>.apk)
#   GH_TOKEN=<token> bash scripts/publish_standalone.sh - --pages          every app: its page, and the newest APK of it in Pulse's releases
#
# The token (the APPS_TOKEN secret) must be able to write to those repositories; a repository that is not there is made,
# private, when the token may create repositories.
set -u
VER="$1"; MODE="${2:-}"
SHA="${GITHUB_SHA:-$(git rev-parse HEAD 2>/dev/null || echo main)}"
TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT

# the newest APK of each app in Pulse's releases: id<TAB>file name<TAB>asset id<TAB>release (only for --pages)
if [ "$MODE" = "--pages" ]; then
  for pg in 1 2 3 4 5; do gh api "repos/xUmutKx/Pulse/releases?per_page=100&page=$pg" --jq '.[] | select(.draft|not) | .tag_name as $t | .assets[] | [.name, .id, .created_at, $t] | @tsv' 2>/dev/null; done |
    sort -t$'\t' -k3,3r | awk -F'\t' 'match($1, /^Pulse-[a-z0-9]+-[0-9.]+\.apk$/) { split($1, a, "-"); if (!(a[2] in s)) { s[a[2]] = 1; print a[2] "\t" $1 "\t" $2 "\t" $4 } }' > "$TMP/newest.tsv"
fi

while IFS='|' read -r ID ALIAS NAME REPO SRC; do
  case "$ID" in ''|'#'*|core) continue ;; esac
  APK=""; AVER=""; FROM="${SHA:0:7}"
  if [ "$VER" != "-" ] && [ -f "files/Pulse-$ID-$VER.apk" ]; then APK="files/Pulse-$ID-$VER.apk"; AVER="$VER"; fi
  if [ -z "$APK" ] && [ "$MODE" = "--pages" ]; then
    ROW=$(awk -F'\t' -v id="$ID" '$1 == id' "$TMP/newest.tsv")
    if [ -n "$ROW" ]; then
      FILE=$(cut -f2 <<<"$ROW"); AID=$(cut -f3 <<<"$ROW"); FROM=$(cut -f4 <<<"$ROW")
      AVER=${FILE#Pulse-$ID-}; AVER=${AVER%.apk}
      gh api -H "Accept: application/octet-stream" "repos/xUmutKx/Pulse/releases/assets/$AID" > "$TMP/$FILE" && APK="$TMP/$FILE" || { echo "::warning::could not download $FILE"; AVER=""; }
    fi
  fi
  [ -n "$APK" ] || [ "$MODE" = "--pages" ] || { echo "no files/Pulse-$ID-$VER.apk"; continue; }

  if ! gh api "repos/xUmutKx/$REPO" >/dev/null 2>&1; then
    gh api user/repos -f name="$REPO" -F private=true -F has_wiki=false -F has_projects=false -f description="$(python3 -I scripts/showcase_readme.py "$ID" --about)" >/dev/null \
      || { echo "::warning::xUmutKx/$REPO does not exist and could not be made: create it on github.com (private, empty)"; continue; }
  fi

  # the page: README and media only; anything else in the repository (code copied there by older runs) is taken out
  W="$TMP/$REPO"; rm -rf "$W"
  git clone -q "https://x-access-token:$GH_TOKEN@github.com/xUmutKx/$REPO.git" "$W" 2>/dev/null || { mkdir -p "$W" && git -C "$W" init -q; }
  ( cd "$W" && git rm -rq --ignore-unmatch . >/dev/null 2>&1; rm -rf src media README.md )
  PAGE_VER="$AVER"
  [ -n "$PAGE_VER" ] || PAGE_VER=$(gh release view --repo "xUmutKx/$REPO" --json tagName -q .tagName 2>/dev/null | sed 's/^v//')
  python3 -I scripts/showcase_readme.py "$ID" "$W" "$PAGE_VER" || { echo "::warning::no page for $ID"; continue; }
  cp LICENSE "$W/" 2>/dev/null
  ( cd "$W" && git add -A && { git diff --cached --quiet || git -c user.name=xUmutKx -c user.email=xUmutKx@users.noreply.github.com commit -qm "$NAME${AVER:+ $AVER}"; } \
      && git branch -M main && git push -q "https://x-access-token:$GH_TOKEN@github.com/xUmutKx/$REPO.git" main ) || echo "::warning::could not push $REPO"

  [ -n "$APK" ] || continue
  if gh release view "v$AVER" --repo "xUmutKx/$REPO" >/dev/null 2>&1; then echo "$REPO already has v$AVER"; continue; fi
  gh release create "v$AVER" "$APK" --repo "xUmutKx/$REPO" --target main --title "$NAME $AVER" --notes "$NAME $AVER, built from [Pulse](https://github.com/xUmutKx/Pulse) ($FROM). Android 5.0 and newer; it installs beside Pulse with its own package, com.umutk.pulse.$ID." \
    || echo "::warning::no release on $REPO"
done < scripts/standalone_apps.txt
