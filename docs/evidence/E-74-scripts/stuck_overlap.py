import re,sys,collections,json
P=re.compile(r'^\[(\d\d):(\d\d):(\d\d)\] \[[^\]]*\]: (\w+) (native_\w+) (COMPLETED|BLOCKED)(.*)$')
T=re.compile(r'^\[(\d\d):(\d\d):(\d\d)\].*?\b(?:asked again at tick|until tick) (\d+)')
import bisect
for r in sys.argv[1:]:
    per=collections.defaultdict(collections.Counter); clock=[]; lines=open(r+'/latest.log',errors='replace').read().splitlines(); pk=collections.defaultdict(list)
    for l in lines:
        m=P.match(l)
        if m: h,a,s,w,sk,res,rest=m.groups(); per[(w,sk+' '+res+rest)][int(h)*3600+int(a)*60+int(s)]+=1
        m=re.match(r'^\[(\d\d):(\d\d):(\d\d)\].* asked again at tick (\d+)',l)
        if m: h,a,s,t=m.groups(); clock.append((int(h)*3600+int(a)*60+int(s),int(t)))
    clock.sort(); xs=[c[0] for c in clock]
    off=clock[0][1]  # server tick; result's ticks count from the run's start
    st=json.load(open(r+'/eval-result.json'))['players']
    def tick(t): i=min(max(bisect.bisect_left(xs,t),0),len(xs)-1); return clock[i][1]+ (t-clock[i][0])*20
    for (w,k),c in per.items():
        secs=[t for t,v in c.items() if v>=8]
        if len(secs)<30: continue
        spells=[s['tick'] for s in st[w]['stuck']]
        inside=sum(any(s-3600<=tick(t)<=s for s in spells) for t in secs)
        print(r,w,len(secs),'s; inside a counted stuck window',inside,'; spells',len(spells),'+',st[w]['stuckNotListed'],'|',k[:60],'| ticks',tick(min(secs)),'to',tick(max(secs)))
