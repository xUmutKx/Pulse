#!/bin/sh
# many.sh nights skill : four players at once, a short table
cd "$(dirname "$0")"; for i in 1 2 3 4; do timeout ${3:-50} node bot.js $1 $2 > /tmp/bot$i.txt 2>&1 & done; wait; cat /tmp/bot?.txt | grep -v '^[.#=|X^-]*$' | cut -c1-${4:-420}
