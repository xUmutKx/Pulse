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
for f in out/$V-*.txt; do echo "===== $f"; grep -E "AndroidRuntime|FATAL|Caused by|^\s+at |Exception|Error|art   |pulse" "$f" | grep -vE "chatty|GoogleApi|Finsky" | head -150; done
