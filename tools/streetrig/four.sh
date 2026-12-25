S=/tmp/claude-0/-home-user-Pulse/2ae7cffc-bdb0-54fb-91e9-a8e13a0bb9ce/scratchpad
timeout 600 bash $S/g.sh "$@" 2>&1 | tail -20
