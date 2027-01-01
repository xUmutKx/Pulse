#!/bin/bash
# sh.sh columns job... : three at a time, leftovers cleaned, one sheet /tmp/a.jpg
pkill -f "^/tmp/chromium" 2>/dev/null; rm -f /tmp/s/*.png; C=$1; shift; cd /home/claude/t; export W=${W:-800} H=${H:-470}
L=("$@"); for((i=0;i<${#L[@]};i+=3)); do timeout 50 node shot.mjs "${L[@]:i:3}" || echo late "${L[@]:i:3}"; pkill -f "^/tmp/chromium" 2>/dev/null; done
python3 sheet.py /tmp/a.jpg $C $(ls -tr /tmp/s/*.png)
