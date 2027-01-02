R=repos/Mathew-O/Kindred-MC/actions/runs
C=$(for k in 1 2 3 4 5 6; do x=$(gh api "$R?head_sha=db3a55de378c525f1cb953f98067cbc17991b00f" --jq '[.workflow_runs[]|select(.name=="Build and test")][0].id'); [ -n "$x" ] && [ "$x" != null ] && echo $x && break; sleep 20; done)
echo "1023 run $C"; a=;b=;g=
for i in $(seq 1 38); do
 a=$(gh api $R/51958913912 --jq '.status+" "+(.conclusion//"")'); b=$(gh api $R/$C --jq '.status+" "+(.conclusion//"")'); g=$(gh api $R/51964152164 --jq '.status+" "+(.conclusion//"")')
 case "$a|$b" in completed*\|completed*) break;; esac
 case "$b" in completed*failure*) break;; esac; case "$a" in completed*failure*) break;; esac; case "$g" in completed*) break;; esac
 sleep 180; done
echo "995: $a | 1023: $b | gate: $g"
