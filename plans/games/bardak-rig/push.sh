#!/bin/bash
# lays only our own folder over the newest main and pushes; never forces
cd /home/claude/pulse; P=extras/src/arcade/bardak; M=$(git rev-parse HEAD); MSG=$(git log -1 --format=%s)
for i in 1 2 3 4 5; do git push -q origin HEAD:main 2>/dev/null && { git log -1 --format='pushed %h'; exit 0; }
 git fetch -q origin main && git checkout -q -B work origin/main && git rm -rq --cached --ignore-unmatch $P && git checkout -q $M -- $P && git commit -qm "$MSG"; done; echo failed; exit 1
