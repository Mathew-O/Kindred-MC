"""Players with three or more watchdog spells within 8 blocks of one place, and the last moment kept there.  usage: who.py RUNS_DIR..."""
import json,glob,math,re,sys
SPELL=re.compile(r'Goal made no progress for (\d+) ticks near (-?\d+), (-?\d+), (-?\d+)(.*)')
WHO=re.compile(r'\]: (Kindred|Sol|Echo) goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
rows=[]
for d in sys.argv[1:]:
  for con in sorted(glob.glob(d+'/*/*/console.txt')):
    seed=con.split('/')[-2]; lines=open(con,errors='replace').read().split('\n'); sp=[]; un=0
    for i,l in enumerate(lines):
      m=SPELL.search(l)
      if not m: continue
      at=tuple(map(int,m.groups()[1:4])); who=None
      for j in list(range(i+1,min(i+6,len(lines))))+list(range(i-1,max(0,i-6),-1)):
        w=WHO.search(lines[j])
        if w and math.dist(at,tuple(map(int,w.groups()[1:4])))<=2: who=w.group(1); break
      if who is None: un+=1; continue
      sp.append((who,at,i))
    for p in ('Kindred','Sol','Echo'):
      mine=[s for s in sp if s[0]==p]; best=[]
      for s in mine:
        c=[t for t in mine if math.dist(t[1],s[1])<=8]
        if len(c)>len(best): best=c; centre=s[1]
      if len(best)<3: continue
      kept=[]
      for r in glob.glob(con.rsplit('/',1)[0]+'/replays/*/'+p+'-*/replay.json'):
        k=json.load(open(r))
        if k['kind']!='spell': continue
        a=[k['origin'][n]+k['at'][n] for n in range(3)]
        if math.dist(a,centre)<=9: kept.append((k['tick'],r,k))
      kept.sort(key=lambda x:x[0]); last=kept[-1] if kept else None
      rows.append((d.split('/')[-1],seed,p,len(best),centre,len(kept),last))
      k=last[2] if last else {}
      print(d.split('/')[-1],seed,p,'spells',len(best),'of',len(mine),'at',centre,'kept',len(kept),'last',last and last[0],k.get('dimension','')[10:],k.get('health'),k.get('food'),'|',(k.get('stage')or'')[:110])
    if un: print(' ',d.split('/')[-1],seed,'spells with no name found',un)
json.dump([(a,b,c,n,ce,k,l and l[1]) for a,b,c,n,ce,k,l in rows],open('slate/who.json','w'),indent=1)
