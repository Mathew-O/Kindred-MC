# reps.sh <wt> <tag> <n>
cd $1; for i in $(seq 1 $3); do rm -rf companion-server-adapter/build/gametest/world companion-server-adapter/build/gametest-results.xml; ./gradlew --offline --no-daemon --max-workers=1 :companion-server-adapter:runGametest > $OUT/$2-$i.log 2>&1; python3 -I - $2-$i <<'P' >> $OUT/$2.out
import re,sys
t=open('companion-server-adapter/build/gametest-results.xml').read()
for m in re.finditer(r'<testcase [^>]*name="([^"]+)"[^>]*?(/>|>(.*?)</testcase>)',t,re.S): print(sys.argv[1],'FAIL' if m[3] else 'pass',m[1].split('.')[-1][:60],re.sub('<[^>]*>|\s+',' ',m[3] or '')[:160], "t="+(re.search(r"time=\"([^\"]*)",m[0]) or [0,"?"])[1], (re.search(r'message="([^"]*)',m[0]) or [0,''])[1][:200])
P
rm -f companion-server-adapter/build/gametest-results.xml; done
