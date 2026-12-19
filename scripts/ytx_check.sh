#!/bin/sh
# YTX otomatik kontrol: uygulamayi acar, mini oynaticiyi surukler, tam acip kapatir, sonra kare/CPU/bellek/arka plan raporu verir.
P=com.umutk.pulse; R=${R:-$HOME/ytx_rapor.txt}
if [ "$(id -u)" = 0 ]; then S="sh -c"; elif command -v rish >/dev/null 2>&1; then S="rish -c"; elif command -v su >/dev/null 2>&1; then S="su -c"; else S="sh -c"; fi
x(){ $S "$1" 2>&1; }
sec(){ echo; echo "=== $1 ==="; }
W=$(x "wm size" | grep -o '[0-9]*x[0-9]*' | tail -1); SW=${W%x*}; SH=${W#*x}; : ${SW:=1080} ${SH:=2400}
MX=$((SW/2)); MY=$((SH*86/100)); TOP=$((SH*20/100))
{
echo "YTX OTOMATIK RAPOR $(date) | yetki: $S | $(getprop ro.product.model) Android $(getprop ro.build.version.release) | ekran ${SW}x${SH}"
x "logcat -c"
x "am force-stop $P:ytx" >/dev/null; x "am start -n $P/com.umutk.pulse.extras.ytx.YtxActivity" >/dev/null
echo "[1/6] YTX aciliyor"; sleep 6
x "dumpsys gfxinfo $P:ytx reset" >/dev/null
echo "[2/6] ana sayfa kaydirma"
for i in 1 2 3 4 5 6; do x "input swipe $MX $((SH*70/100)) $MX $((SH*30/100)) 180"; sleep 0.4; done
for i in 1 2 3; do x "input swipe $MX $((SH*30/100)) $MX $((SH*70/100)) 180"; sleep 0.4; done
echo "[3/6] video ac (ilk karta dokun), tam ac, mini'ye cek"
x "input tap $MX $((SH*30/100))"; sleep 5
x "input swipe $MX $TOP $MX $((SH*60/100)) 250"; sleep 1.5
echo "[4/6] mini oynaticiyi surukle/firlat"
for i in 1 2 3; do x "input swipe $MX $MY $((SW/5)) $((SH*60/100)) 120"; sleep 0.8; x "input swipe $((SW/5)) $((SH*60/100)) $((SW*4/5)) $MY 120"; sleep 0.8; done
echo "[5/6] mini'yi tam ac / kapat"
x "input tap $MX $MY"; sleep 2; x "input swipe $MX $TOP $MX $((SH*60/100)) 250"; sleep 1.5
echo "[6/6] olcum"
sec "OZET (jank)"; x "dumpsys gfxinfo $P:ytx" | grep -E "Total frames|Janky|50th|90th|95th|99th|Number (Missed|High|Slow)"
sec "Surecler (RSS KB, CPU)"; x "ps -A -o PID,PPID,RSS,%CPU,S,NAME | grep -E 'umutk|PID'"
sec "YTX thread CPU (en yogun 20)"; x "top -H -b -n 1 -m 20 -p \$(pidof $P:ytx | tr ' ' ',')"
sec "Pulse ana surec thread (en yogun 12)"; x "top -H -b -n 1 -m 12 -p \$(pidof $P | tr ' ' ',')"
sec "Bellek YTX"; x "dumpsys meminfo $P:ytx" | head -30
sec "Calisan servisler"; x "dumpsys activity services $P" | grep -E "ServiceRecord|isForeground|startRequested|app=" | head -60
sec "Wakelock"; x "dumpsys power" | grep -i -E "umutk|WAKE_LOCK" | head -20
sec "Alarmlar"; x "dumpsys alarm" | grep -i umutk | head -20
sec "JobScheduler"; x "dumpsys jobscheduler" | grep -i -A3 umutk | head -40
sec "Pil (batterystats)"; x "dumpsys batterystats --charged $P" | grep -i -E "cpu|wake|foreground|bg" | head -30
sec "Erisilebilirlik / klavye / ses"; x "settings get secure enabled_accessibility_services"; x "settings get secure default_input_method"; x "settings get secure voice_interaction_service"
sec "Cokmeler"; x "logcat -b crash -d -t 60"
sec "Log: kare atlama / GC / ANR"; x "logcat -d -t 600" | grep -i -E "Skipped [0-9]+ frames|ANR|GC_|OOM|ytx" | head -50
sec "YARGI"
J=$(x "dumpsys gfxinfo $P:ytx" | grep -o "Janky frames: [0-9]* ([0-9.]*%)" | head -1); echo "$J"
echo "Jank %15 ustu = kasma var; thread tablosunda ana thread (adi paket adi) %70+ ise arayuz, Codec/ExoPlayer thread ise video kaynakli."
echo "BITTI -> $R"
} 2>&1 | tee "$R"
