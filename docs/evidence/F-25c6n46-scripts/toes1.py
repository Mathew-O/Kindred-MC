import json,glob,re,sys,collections,bisect,pickle
sys.path.insert(0,'.'); from ep import load
E=[];need=collections.defaultdict(set)
for b in ('zc18','zc19','zc20'):
    for f in glob.glob(b+'/*/*/console.txt'):
        s=f.split('/')[1]; L,tick=load(f); G=collections.defaultdict(list); uid={}
        uid={e['uuid']:e['name'] for e in json.load(open(f.replace('console.txt','usercache.json')))}
        for i,l in enumerate(L):
            m=re.match(r'(Kindred|Sol|Echo) goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
            if m: G[m[1]].append((tick(i),m[5]))
        for g in glob.glob(f'{b}x/{s}/*/*.jsonl'):
            T=open(g,errors='replace').read().split('\n')
            try:h=json.loads(T[0])
            except: continue
            p=uid.get(h['player']) or uid.get(g.split('/')[2])
            fr=[json.loads(l) for l in T[1:] if l.startswith('{"tick"')]
            if not p or not fr: continue
            q=G[p]; k=bisect.bisect(q,(fr[0]['tick']+3,'~'))-1
            if k<0 or not re.match(r'End: (Fortress|Blaze rods|Return)',q[k][1]): continue
            F=[(r['tick'],r['self']['x'],r['self']['y'],r['self']['z'],r['self']['onGround'],round(r['self']['health'],1),r['decision'],any('hit-taken' in str(v) for v in r['events'])) for r in fr]
            E.append((b,s,p,g,h['outcome'],F))
            for r in F: need[s].add((int(r[1]//16),int(r[3]//16)))
pickle.dump((E,dict(need)),open('toes.pkl','wb'))
print(len(E),{s:len(v) for s,v in need.items()})
