# F-25c4hy (a): every spell on "Get out of the water: to dry ground" in the Overworld with a mob after the player, by its cuts
# ("A hostile mob is attacking; fight back first" on that walk), and how many ended in a death within 1,200 ticks.
# A spell: from the player's first goal line on it to its walk COMPLETED, its death, or 1,200 ticks with no line of it.
# A mob after it: a cut, a "fight back" goal or a fight begun in the spell. Ticks are the player's own last "at tick" line.
# Run: python3 spells.py <run> [<run> ...], each <run>/<seed>/console.txt; writes spells.json.
import re,sys,glob,json,collections
TICK=re.compile(r"\]: (?:F-\w+: )?(\w+) (?:asked again|thinking) at tick (\d+)")
DIED=re.compile(r"\]: (\w+) died at .*\(tick (\d+),")
PORT=re.compile(r"\]: (\w+) steps through the portal from (overworld|the_nether|the_end)")
OUTG=re.compile(r"\]: (\w+) goal at -?\d+ -?\d+ -?\d+: .*Get out of the water")
DONE=re.compile(r"\]: (\w+) native_goto COMPLETED \[Get out of the water")
CUT=re.compile(r"\]: (\w+) native_goto CANCELLED: A hostile mob is attacking; fight back first \[Get out of the water")
MOB=re.compile(r"\]: (\w+) (?:goal at -?\d+ -?\d+ -?\d+: .*fight back|fight starts with)")
GAP=1200
out=[]
for run in sys.argv[1:]:
    for c in sorted(glob.glob(f"{run}/*/console.txt")):
        seed=c.split('/')[-2]; last={}; dim={}; sp={}; deaths=collections.defaultdict(list)
        def close(p,why):
            s=sp.pop(p); s['end']=last.get(p,s['start']); s['why']=why; out.append(s)
        for l in open(c,errors='replace'):
            m=TICK.search(l)
            if m:
                p,t=m[1],int(m[2]); last[p]=t
                if p in sp and t-sp[p]['lastline']>GAP: close(p,'lapsed')
                continue
            m=DIED.search(l)
            if m:
                p,t=m[1],int(m[2]); last[p]=t; deaths[(run,seed,p)].append(t); dim[p]='o'
                if p in sp: close(p,'died')
                continue
            m=PORT.search(l)
            if m: dim[m[1]]='n' if m[2]=='overworld' else 'o'; continue
            m=OUTG.search(l)
            if m and dim.get(m[1],'o')=='o':
                p=m[1]; t=last.get(p,0)
                if p not in sp: sp[p]=dict(run=run,seed=seed,player=p,start=t,cuts=0,mob=False,lastline=t,first_cut=None)
                sp[p]['lastline']=t; continue
            m=CUT.search(l)
            if m and m[1] in sp:
                s=sp[m[1]]; s['cuts']+=1; s['mob']=True; s['lastline']=last.get(m[1],0)
                if s['first_cut'] is None: s['first_cut']=last.get(m[1],0)
                continue
            m=DONE.search(l)
            if m and m[1] in sp: close(m[1],'out'); continue
            m=MOB.search(l)
            if m and m[1] in sp: sp[m[1]]['mob']=True
        for p in list(sp): close(p,'game end')
        for s in out:
            if s['run']==run and s['seed']==seed:
                s['death']=next((t for t in deaths[(run,seed,s['player'])] if s['start']<=t<=s['end']+GAP),None)
json.dump(out,open('spells.json','w'),indent=0)
T=collections.defaultdict(lambda:[0,0])
for s in out:
    if not s['mob']: continue
    k='0' if s['cuts']==0 else '1-2' if s['cuts']<=2 else '3+'
    T[(s['run'].rstrip('/').split('/')[-1],k)][0]+=1; T[(s['run'].rstrip('/').split('/')[-1],k)][1]+=s['death'] is not None
    T[('both',k)][0]+=1; T[('both',k)][1]+=s['death'] is not None
for k,v in sorted(T.items()): print(k,'spells',v[0],'a death within 1,200 ticks',v[1],f"{100*v[1]/v[0]:.0f}%")
print('spells in all',len(out),'with a mob after it',sum(s['mob'] for s in out))
