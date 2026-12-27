exec(open('turning.py').read().split("import glob\ndef tot")[0])
# the rule acts at a step where the log gives no higher place for that player since its last death (its last 4,096 cells can't be told), a pickaxe held
def usable(x): return not(x.get('said',0)==0 and x['pk']==0)
T=[x for x in S if usable(x) and x['turn']>=6]; idx=collections.defaultdict(list)
for x in T: idx[x['b'],x['s'],x['p']].append(x)
res=[];src=collections.Counter()
for (b,s,p),xs in idx.items():
    L,tick=load('d',b,s); hi=-999;prev=None;dim='o'
    st={id(x):[0,0,0,0] for x in xs}; lastsrc=None
    for i,l in enumerate(L):
        if p not in l[:60]: continue
        if l.startswith(p+' died at'): hi=-999;prev=None;dim='o';continue
        m=re.search(p+r' steps through the portal from (\w+)',l)
        if m: dim='n' if m[1]=='overworld' else 'o'; hi=-999; prev=None
        if dim=='n': prev=None;continue
        m=re.match(p+r' way up: depth (\d+) from (.*?) at',l)
        if m: lastsrc=m[2]
        m=re.match(p+r' (?:goal at|way up: depth \d+ from .*? at) (-?\d+),? (-?\d+),? (-?\d+)',l)
        if not m: continue
        y=int(m[2]);t=tick(i)
        if prev:
            for x in xs:
                if x['t0']<=prev[0]<=x['t1']:
                    d=min(600,min(t,x['t1'])-prev[0]) if t>prev[0] else 0; e=st[id(x)]; e[0]+=d
                    act=prev[2]<=prev[1]
                    if act: e[1]+=d
                    if act and prev[3]=='its own sky': e[2]+=d
                    if prev[2]<=prev[1]+1: e[3]+=d
        prev=(t,y,hi,lastsrc); hi=max(hi,y)
    for x in xs: res.append((x,st[id(x)]))
print('==Z'); M=lambda k:sum(e[k] for _,e in res)/1200
print('turning climbs',len(res),'minutes',round(M(0),1),'| no higher place since its death',round(M(1),1),'of it under its own sky',round(M(2),1),'| with one block of slack',round(M(3),1))
print('climbs where it acts for half the time or more',sum(e[1]*2>=e[0]>0 for _,e in res),'at all',sum(e[1]>0 for _,e in res),'games',len({(x['b'],x['s']) for x,e in res if e[1]>0}))
for x,e in sorted(res,key=lambda q:-q[1][1])[:8]: print(x['b'],x['s'],x['p'],x['t0'],'min %.1f of %.1f'%(e[1]/1200,e[0]/1200),'y',x['y0'],x['y1'],'turns',x['turn'],x['lab'])
