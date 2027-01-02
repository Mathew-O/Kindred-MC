import glob,re,gzip,collections
root='/tmp/claude-0/s/972100221791/scratchpad/g45/'
R=collections.defaultdict(lambda:{'branch':[],'main':[]}); acted=set()
def play(L,p,scene,side):
    d=next((l for l in L if p+' died at' in l),None)
    R[scene][side].append(re.search(r': (.*?) \(tick',d.split(' died at')[1])[1].replace(p,'').strip()[:34] if d else '-')
for side in('branch','main'):
    for f in glob.glob(root+f'paired-run-{side}-*/results-*.log.gz')+glob.glob(root+f'paired-alone-{side}-*/*.log.gz'):
        L=gzip.open(f,'rt',errors='replace').read().split('\n'); nm=None; who={}
        for l in L:
            m=re.search(r'Replay \d+ of (R[0-9a-f]+_\d+): made in',l)
            if m: nm=m[1]
            m=re.search(r'Replay timing \(F-27a10\): (\S+) run',l)
            if m: who[nm]=m[1]
            m=re.search(r'F-25c6n4[45]: (R\S+)',l)
            if m and side=='branch': acted.add(who.get(m[1]))
        by=collections.defaultdict(list)
        for l in L:
            m=re.search(r'\) (R[0-9a-f]+_\d+) died at',l)
            if m: by[m[1]].append(l)
        for p,s in who.items(): play(by[p],p,s,side)
tb=tm=nb=nm_=0
for s in sorted(x for x in acted if x):
    b,m=R[s]['branch'],R[s]['main']; db=[x for x in b if x!='-']; dm=[x for x in m if x!='-']; tb+=len(db);tm+=len(dm);nb+=len(b);nm_+=len(m)
    print(f"{s:52} branch {len(db)}/{len(b)} main {len(dm)}/{len(m)} | {dict(collections.Counter(db))} | {dict(collections.Counter(dm))}")
print('all',tb,nb,tm,nm_)
