import re,glob
S='/tmp/claude-0/s/972100221791/scratchpad/gate5d/'
SC='''factions-110-d5057a4-110-kindred-190720 e40c1-eed2dc5-8675309-echo-173225 e40a15-dbf4e5c-707-sol-10569 e40a20-79a9aad-505-echo-52752 e40c1-eed2dc5-20261030-sol-222246 e40c4-b23acc0-303-kindred-207782 f29e-on-202-echo-124223 f29e-on-4h-8675309-sol-222846 factions-e40a16seeds-b7b4bec-20261030-echo-43234 factions-e40a16seeds-b7b4bec-606-kindred-127222'''.split()
import xml.etree.ElementTree as ET
def go(f,x,scs):
    L=open(f,errors='replace').read().split('\n')
    res={c.get('name')[7:]:(c.find('failure').get('message')[:90].split(') ')[-1] if c.find('failure') is not None else 'pass') for c in ET.parse(x).getroot().iter('testcase')}
    for s in scs:
        q=[re.search(re.escape(s)+r' placed at (-?\d+), (-?\d+), (-?\d+)',l) for l in L]; q=[a for a in q if a]
        if not q: continue
        X,Z=int(q[0][1]),int(q[0][3]); ids={}
        for i,l in enumerate(L):
            m=re.search(r'(R[0-9a-f]+_\d)\[Kindred native player\] logged in with entity id \d+ at \((-?[\d.E]+), (-?[\d.E]+), (-?[\d.E]+)\)',l)
            if m:
                d=max(abs(float(m[2])-X-16),abs(float(m[4])-Z-16)); ids.setdefault(m[1],(i,d))
        c=sorted((d,i,n) for n,(i,d) in ids.items())[:1]
        n=c[0][2]; me=[l for l in L if re.search(r'\b'+n+r'\b',l)]
        b=[l for l in me if re.search(r'alight|fire ticks|burn|flame|\bfire\b|F-25c6n5|hazard spell at',l,re.I)]
        dead=[l for l in me if ' died at ' in l]
        if res.get(s)=='pass': continue
        ea=[l for l in me if re.search(r'native_eat|native_place|Take cover|Hole up|cover',l)]
        hz=[l for l in me if 'hazard spell at' in l and 'alight' in l]
        al=[l for l in me if re.search(r'\balight\b|fire ticks|F-25c6n5|fire at its feet|on fire',l)]
        eat=[l for l in ea if 'native_eat' in l]; cov=[l for l in ea if re.search(r'\[Take cover|- Take cover|Hole up',l)]
        print(f.split('/')[-1][:-4],s[-24:],'| fire lines',len(hz)+len(al),'| eat',len(eat),'cover/hole',len(cov),'|',(dead[0][44:] if (dead:=[l for l in me if ' died at ' in l]) else 'no death')[:0]+(re.search(r': (\S+ .*?) \(tick',dead[0])[1] if dead else 'no death'))
for r in (1,2,3): go(f'{S}corpus-run-{r}-51195526028-1/results-{r}.log',f'{S}corpus-run-{r}-51195526028-1/results-{r}.xml',SC)
for r in (1,2,3):
    for k,s in ((1,SC[1]),(2,SC[0])): go(f'{S}corpus-confirm-branch-{r}-51195526028-1/confirm-branch-{r}.{k}.log',f'{S}corpus-confirm-branch-{r}-51195526028-1/confirm-branch-{r}.{k}.xml',[s])
