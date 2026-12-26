"""Beds lost with a player who died in the Nether: where it woke, how far from its portal, how long till it was back, and its drops."""
import re,sys,csv,collections,math,statistics as st
sys.path.insert(0,sys.argv[1]); from tl import load
B=list(csv.reader(open('beds.csv')))[1:]; rows=[]
for k in sorted({(r[0],r[1]) for r in B if r[4]=='died holding'}):
    L,tick=load('../zom/d',*k); dead={(r[2],int(r[3])) for r in B if (r[0],r[1])==k and r[4]=='died holding'}
    neth={};gate={};here={};fresh={}
    for i,l in enumerate(L):
        m=re.match(r'(Kindred|Sol|Echo) goal at (-?\d+) (-?\d+) (-?\d+):',l)
        if m:
            here[m[1]]=tuple(map(int,m.groups()[1:]))
            if fresh.pop(m[1],None): gate[m[1],'there']=here[m[1]]
            continue
        m=re.match(r'(Kindred|Sol|Echo) steps through the portal from (\w+)',l)
        if m:
            neth[m[1]]=m[2]=='overworld'
            if m[2]=='overworld': gate[m[1],'overworld']=here.get(m[1]); fresh[m[1]]=1
            continue
        m=re.match(r'(Kindred|Sol|Echo) died at (-?\d+), (-?\d+), (-?\d+).*\(tick (\d+)',l)
        if not m: continue
        p=m[1]; n=neth.get(p); neth[p]=False
        if not n or (p,tick(i)) not in dead: continue
        at=tuple(map(int,m.groups()[1:4])); T=int(m[5]); woke=None;back=None;again=None
        for j in range(i,len(L)):
            x=L[j]
            if not x.startswith(p+' '): continue
            q=re.search(r'respawned at (-?\d+), (-?\d+), (-?\d+)',x)
            if q and woke is None: woke=tuple(map(int,q.groups()))
            if j>i and ' died at ' in x and again is None: again=tick(j)-T
            if 'steps through the portal from overworld' in x: back=tick(j)-T; break
        g=gate.get((p,'overworld')); h=gate.get((p,'the_nether'))
        rows.append((*k,p,T,'woke',woke,'portal',g,'off',round(math.dist(woke,g)) if woke and g else None,'back in the Nether after',back,'died again after',again,'death from its portal there',round(math.dist(at,gate[p,'there'])) if (p,'there') in gate else None,re.sub(r'^\S+ (was )?','',re.search(r'\d+: (.*?) \(tick',l)[1])[:30]))
for r in rows: print(*r)
d=[r[9] for r in rows if r[9] is not None]; b=[r[11] for r in rows if r[11]]; print(len(rows),'deaths; off its portal median',st.median(d) if d else None,sorted(d)); print('back: ',len(b),'of',len(rows),'median ticks',st.median(b) if b else None,sorted(b)); print('back within 6,000:',sum(x<=6000 for x in b),'died again first',sum(1 for r in rows if r[13] and (not r[11] or r[13]<r[11])))

d=[r[15] for r in rows if r[15] is not None]; print('death to its portal there: median',st.median(d),sorted(d)); print('lava or fire:',sum(bool(re.search('lava|fire|burn|flame|floor',r[16])) for r in rows))
