#!/bin/bash
# Runs on the emulator of livetest.yml: the APK alone, then the APK with the small update in place as Live.kt puts it there. Logs go to out/.
APK=$1; PZIP=$2; N=$3; V=$4; mkdir -p out
P=com.umutk.pulse
start() { adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 > /dev/null 2>&1; sleep 30; }
adb install -r -g "$APK" || adb install -r "$APK"
adb logcat -c; start
adb logcat -d > out/$V-apk.txt; adb shell pidof $P > out/$V-apk-pid.txt
adb shell am force-stop $P
adb root; sleep 4
SRC=$(adb shell pm path $P | head -1 | sed 's/package://' | tr -d '\r')
D=/data/user/0/$P/files/live
adb push "$PZIP" /data/local/tmp/p.zip
adb shell "mkdir -p $D && cp /data/local/tmp/p.zip $D/p$N.zip && printf '%s\n%s\n%s' $D/p$N.zip $SRC $N > $D/cur && rm -f $D/boot $D/bad && U=\$(stat -c %u /data/user/0/$P) && chown -R \$U:\$U /data/user/0/$P/files && chmod 444 $D/p$N.zip && restorecon -R /data/user/0/$P/files; ls -la $D; cat $D/cur"
adb logcat -c; start
adb logcat -d > out/$V-patched.txt; adb shell pidof $P > out/$V-patched-pid.txt
adb shell "ls -la $D; cat $D/boot 2>/dev/null | wc -c" > out/$V-state.txt
PID=$(adb shell pidof $P | tr -d '\r' | cut -d' ' -f1)
[ -n "$PID" ] && adb shell "grep -c live/p$N.zip /proc/$PID/maps" > out/$V-uses.txt 2>&1
for f in out/$V-*.txt; do echo "===== $f"; grep -E "AndroidRuntime|FATAL|Caused by|^\s+at |Exception|Error|art   |pulse" "$f" | grep -vE "chatty|GoogleApi|Finsky" | head -150; done
# the verdict: Pulse stands on the new code, with no crash of its own
if grep -q "Process: $P" out/$V-patched.txt; then echo "::error::$V: Pulse crashed on the small update"; exit 1; fi
if [ -z "$PID" ]; then echo "::error::$V: Pulse is not running on the small update"; exit 1; fi
# a dex that is stored compressed in the zip is taken out of it by Android ("Falling back to extracting file"), so the zip itself is not in the maps then: the log line shows it was read
if { [ "$(tr -dc 0-9 < out/$V-uses.txt)" = "0" ] || [ ! -s out/$V-uses.txt ]; } && ! grep -q "live/p$N.zip!classes" out/$V-patched.txt; then echo "::error::$V: Pulse runs, but not on the small update"; exit 1; fi
echo "$V: Pulse started on small update $N"
