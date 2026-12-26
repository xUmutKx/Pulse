gh api -X POST repos/xUmutKx/pulse/actions/workflows/420229085/dispatches -f ref=ccr-08391553-4zk6u9; sleep 8
I=$(gh api 'repos/xUmutKx/pulse/actions/workflows/420229085/runs?per_page=1' -q '.workflow_runs[0].id'); R=repos/xUmutKx/pulse/actions/runs/$I; echo $I
for i in $(seq 1 110); do s=$(gh api $R -q '.status+" "+(.conclusion//"")' 2>/dev/null); case "$s" in completed*) break;; esac; sleep 15; done; echo "$s"
j=$(gh api $R/jobs -q '.jobs[0].id'); gh api repos/xUmutKx/pulse/actions/jobs/$j/logs | grep -E "e: |\.kt:[0-9]+:[0-9]+ |BUILD [FS]" | grep -v "w: " | sed 's/.*com\/umutk\/pulse\///' | cut -c1-260 | sort -u | head -90
