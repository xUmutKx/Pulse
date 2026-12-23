S=/tmp/claude-0/s/897111858058/scratchpad; cd $S/ga; J=$S/m3/kt; c=$1; shift
timeout 100 java -Xmx4g -cp out:$J/json-20240303.jar:$J/kotlin-stdlib-2.0.21.jar:$J/lib/android.jar com.umutk.pulse.extras.maps.$c "$@" 2>&1 | grep -v Picked | cut -c1-600
