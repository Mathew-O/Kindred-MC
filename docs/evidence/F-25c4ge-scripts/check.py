import csv,glob,json,re,sys,collections
sys.path.insert(0,sys.argv[1]); from tl import load
R=list(csv.DictReader(open('nights.csv'))); bad=collections.Counter();n=0;first={}
for (b,s) in sorted({(r['batch'],r['seed']) for r in R}):
    z=[]  # the moments the clock stands at nought
    X=[r for r in R if r['batch']==b and r['seed']==s]
    z=[int(r['dusk'])-12542 for r in X]+[int(X[-1]['end'])+ (0 if X[-1]['slept']=='True' else 540)]
    for f in glob.glob(f'r_{b}/a{s}/{s}/replays/*/*/replay.json'):
        o=json.load(open(f)); t=o['tick']; k=max((x for x in z if x<=t),default=0); d=(t-k-o['timeOfDay'])%24000; d=min(d,24000-d); n+=1
        if d>150: bad[b,s]+=1; first.setdefault((b,s),[]).append((t,d))
print(n,'moments; off by more than 150 ticks:',{k:(v,sorted(first[k])[:2]) for k,v in bad.items()})
