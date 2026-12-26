S=/tmp/claude-0/-home-user-Pulse/2ae7cffc-bdb0-54fb-91e9-a8e13a0bb9ce/scratchpad
cd $S/rp; [ "$1" = c ] && { bash ck2.sh 60 | grep -A2 "error:"; shift; }; o=$1; shift; bash many.sh $o "$@"
