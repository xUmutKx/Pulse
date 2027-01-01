#!/bin/bash
# push.sh "message": my own files, and my registration lines laid anew (reg.py), on top of the newest main. No force; nobody else's work is touched.
cd /home/claude/pulse || exit 1; MINE="extras/src/arcade/yuzyil docs/media/games/c/yuzyil.webp docs/site/covers/en/yuzyil.jpg docs/site/covers/tr/yuzyil.jpg docs/site/icons/yuzyil.png app/src/main/assets/gameicons/yuzyil.webp"
REG="docs/site/games.json app/src/main/assets/console/games.json extras/src/arcade/salon/library.js extras/src/arcade/salon/shelf.js docs/site/icons.js README.md extras/src/arcade/_GELISTIRME.md app/src/main/java/com/umutk/pulse/extras/gamehub/GameTexts.kt app/src/main/java/com/umutk/pulse/extras/gamehub/WebRacks.kt"
for i in 1 2 3 4 5; do
  git fetch -q origin main || exit 1
  T=$(mktemp -d); tar cf $T/m.tar $MINE; git checkout -q HEAD -- $REG; git reset -q; git stash push -q -u -- $MINE 2>/dev/null; git merge -q --ff-only origin/main || { echo "CANNOT FORWARD"; git status --short | head; exit 1; }
  rm -rf extras/src/arcade/yuzyil; tar xf $T/m.tar; git stash drop -q 2>/dev/null; python3 -W ignore /home/claude/t/reg.py | grep -v ^has
  git add $MINE $REG; git diff --cached --quiet && { echo "nothing new"; exit 0; }
  git -c user.name=xUmutKx -c user.email=xUmutKx@users.noreply.github.com commit -qm "$1" || exit 1
  git push -q origin HEAD:main && { git log -1 --format='pushed %h %an | %s'; git diff --stat HEAD~1 | tail -1; exit 0; }
  git reset -q --soft HEAD~1; sleep 2; done; exit 1
