# same player, same step (words and place), ended again within the same or next second, >=10 times a second: how long and how often
import re,sys,collections
P=re.compile(r'^\[(\d\d):(\d\d):(\d\d)\] \[[^\]]*\]: (\w+) (native_\w+) (COMPLETED|BLOCKED)(.*)$')
for r in sys.argv[1:]:
    per=collections.defaultdict(collections.Counter)
    t0=None
    for l in open(r+'/latest.log',errors='replace'):
        m=P.match(l.rstrip())
        if not m: continue
        h,mi,s,who,sk,res,rest=m.groups(); t=int(h)*3600+int(mi)*60+int(s)
        per[(who,sk+' '+res+rest)][t]+=1
    print('==',r); lost=collections.Counter()
    for (who,k),c in per.items():
        sec=sum(1 for v in c.values() if v>=8)
        if sec>=30: lost[who]+=sec; print('  ',who,sum(c.values()),'times,',sec,'s at 8 or more a second:',k[:120])
    print('   seconds by player',dict(lost))
