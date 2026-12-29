#!/bin/sh
# sh.sh name w h dpr lang touch pages
timeout 110 node "$(dirname "$0")/pages.js" "$@"
