import gzip,re,json,glob,collections
V=json.load(open('funnel.json'));cache={}
def load(b,s):
    if (b,s) not in cache:
        f=glob.glob(f'{b}/**/{b}-*-{s}-console.txt.gz',recursive=True)[0]
        cache[(b,s)]=gzip.open(f,'rt',errors='replace').read().split('\n')
    return cache[(b,s)]
known={}
for v in V:
    L=load(v['batch'],v['seed']);p=v['p'];a,e=v['i'],v['end'][2]
    k=(v['batch'],v['seed'],p)
    carried=k in known and not v.get('F')
    F=v.get('F') or known.get(k)
    if v.get('F'): known[k]=v['F']
    fi=v['ev'][0][2] if v['ev'] else None
    best=None;goals=collections.Counter();hp=None;stage=collections.Counter()
    h_at=None;w_at=None
    for i in range(a,e+1):
        l=L[i]
        if p not in l: continue
        g=re.search(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if g:
            x,y,z=map(int,g.groups()[:3])
            t=re.sub(r'-?\d+','#',g[4]); t=re.sub(r' \(tried.*','',t); goals[t[:75]]+=1
            if F:
                d=((x-F[0])**2+(z-F[2])**2)**.5
                if best is None or d<best[0]: best=(round(d),y-F[1],i)
        m=re.search(r'health:? ([\d.]+)|([\d.]+) health|on ([\d.]+) health',l)
        if m:
            hp=next(x for x in m.groups() if x)
            if fi and i>=fi and h_at is None: h_at=('after',hp,L[i][1:9])
            if fi and i<fi: h_b=(hp,L[i][1:9])
        m=re.search(r'weapon (\w+)',l)
    print('##',*k,'enter',v['t'],'dur',v['end'][1]-v['t'],'F',F,'carried' if carried else '', 'seen@',L[fi][1:9] if fi else '-','near',best and (best[0],best[1],L[best[2]][1:9]),'| hp first after seeing',h_at,'| END',v['end'][0][:60],L[e][1:9])
    print('    ',goals.most_common(5))
