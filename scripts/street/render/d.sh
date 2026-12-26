# name closetN set yaw [more]
JO=-Xmx1800m timeout 150 bash go.sh 36.0 33.0 $1 closet=$2 set=$3 head=0 yaw=$4 pitch=-4 w=600 h=1000 $5 $6 $7 2>&1 | grep -i "err [1-9]\|exc\|snaps"
