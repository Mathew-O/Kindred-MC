from cond import *
RK=[('Blaze rods',8),('Fortress',7),('Nether:',6),('Prepare',5),('Cast|Obsidian|obsidian|Portal',4),('Iron',3),('Stone',2),('Wood',1)]
def rank(g):
    for k,v in RK:
        if re.search(k,g.split(' - ')[0]): return v
    return 0
C={}
for s in SEEDS:
    L,tick=load('../gc/d','c74',s); end=max(tick(len(L)-1),288000-1)
    for p in('Kindred','Sol','Echo'):
        ds=[r for r in R if r['s']==s and r['p']==p]
        G=[(tick(i),rank(m[1])) for i,l in enumerate(L) for m in [re.match(p+r' goal at -?\d+ -?\d+ -?\d+: (.*)',l)] if m]
        for r in ds:
            before=[k for t,k in G if r['life']<=t<=r['T']]; top=max(before,default=0)
            back=next((t for t,k in G if t>r['T']+200 and k>=top),None)
            C[key(r)]=((back if back else end)-r['T'],back is None,top)
        # a death before it got back there: the clock of the first runs on into the next, counted to the next death only
        for a,b in zip(ds,ds[1:]):
            if a['T']+C[key(a)][0]>b['T']: C[key(a)]=(b['T']-a['T'],True,C[key(a)][2])
if __name__=='__main__':
    print('=K'); print('hours after deaths till the same stage again, or the next death or the end',round(sum(v[0] for v in C.values())/72000,1),'not got back',sum(v[1] for v in C.values()))
    n=[r for r in R if not (set(conds(r))-{'hungry','water','blaze','fire lines','n24'})]
    print('none',len(n))
    for r in n:
        print(*key(r),re.sub(r'^\w+ (was )?','',r['cause'])[:30],'arm',re.search(r'armour (\d+)',r['info'])[1],re.search(r'holding ([\w ]+)',r['info'])[1],'hp',r['hp'],'f',r['food'],'near',nears(r),'y',r['pos'][1],r['info'].split(',')[0],'start',r['start'],'cost %.1fh%s'%(C[key(r)][0]/72000,'+' if C[key(r)][1] else ''),conds(r),r['work'][:75])
