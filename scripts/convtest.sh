#!/bin/bash
# Runs on the emulator of livetest.yml: AVI films are turned into MP4 by the converter with the page left at once, and the results are compared with the originals.
APK=$1; P=com.umutk.pulse; A=$P/com.umutk.pulse.extras.convert.ConvertActivity; mkdir -p out avi
V="-f lavfi -i testsrc2=s=640x352:r=25:d=40"; S="-f lavfi -i sine=440:d=40"
ffmpeg -v error -y $V $S -c:v libxvid -q:v 4 -bf 2 -c:a libmp3lame avi/xvid.avi
ffmpeg -v error -y $V $S -c:v mpeg4 -vtag DX50 -q:v 3 -bf 2 -mpeg_quant 1 -c:a pcm_s16le avi/divx.avi
ffmpeg -v error -y $V $S -c:v mjpeg -q:v 4 -c:a pcm_s16le avi/mjpeg.avi
ffmpeg -v error -y $V $S -c:v libx264 -c:a aac avi/plain.mkv
adb install -r -g "$APK" || adb install -r "$APK"
adb shell appops set $P MANAGE_EXTERNAL_STORAGE allow
adb shell mkdir -p /sdcard/Download/c; for f in avi/*; do adb push "$f" /sdcard/Download/c/; done
shot() { adb exec-out screencap -p > "out/$1.png"; }
tap() { adb shell uiautomator dump /sdcard/u.xml > /dev/null; adb pull /sdcard/u.xml out/u.xml > /dev/null; X=$(python3 - "$1" <<'PY'
import re,sys
s=open('out/u.xml',encoding='utf8').read()
m=[x for x in re.finditer(r'text="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',s) if x[1]==sys.argv[1]]
if m: a=[int(v) for v in m[-1].groups()[1:]]; print((a[0]+a[2])//2,(a[1]+a[3])//2)
PY
); echo "tap $1: $X"; [ -n "$X" ] && adb shell input tap $X; }
adb logcat -c
adb shell am start -n $A --esal paths /sdcard/Download/c/xvid.avi,/sdcard/Download/c/divx.avi,/sdcard/Download/c/mjpeg.avi,/sdcard/Download/c/plain.mkv
sleep 15; shot 1-page; tap Convert; sleep 3; shot 2-busy
adb shell input keyevent HOME; sleep 2; adb shell cmd statusbar expand-notifications; sleep 2; shot 3-note; adb shell cmd statusbar collapse
adb shell dumpsys notification --noredact | grep -A40 "pkg=$P" | grep -E "android.title|android.text|progress" | tee out/note.txt
adb shell input keyevent KEYCODE_APP_SWITCH; sleep 2; shot 4-overview; adb shell input keyevent HOME
for i in $(seq 1 80); do sleep 6; adb shell dumpsys activity services $P | grep -q FileOpService || break; done
adb shell am start -n $A --ez run true; sleep 4; shot 5-done
adb logcat -d > out/log.txt; grep -E "Converter|FATAL|AndroidRuntime" -A12 out/log.txt | head -80
bad=0
for n in xvid:avi divx:avi mjpeg:avi plain:mkv; do b=${n%:*}; e=${n#*:}
  if ! adb pull /sdcard/Download/c/$b.mp4 out/$b.mp4 > /dev/null; then echo "::error::$b: no MP4"; bad=1; continue; fi
  ffprobe -v error -show_entries stream=codec_name,width,height,duration,nb_frames -of csv=p=0 out/$b.mp4
  Q=$(ffmpeg -hide_banner -i out/$b.mp4 -i avi/$b.$e -lavfi "[0:v]settb=1/25,setpts=N[a];[1:v]settb=1/25,setpts=N[b];[a][b]psnr" -f null - 2>&1 | grep -oE "average:[0-9.inf]+" | tail -1 | cut -d: -f2)
  echo "$b PSNR $Q"; python3 -c "import sys; sys.exit(0 if '$Q'=='inf' or float('${Q:-0}')>24 else 1)" || { echo "::error::$b: the picture is not the same ($Q)"; bad=1; }
done
grep -q "Process: $P" out/log.txt && { echo "::error::Pulse crashed"; bad=1; }
exit $bad
