import re,glob,collections,datetime
C=collections.Counter(); rows=[]
def sec(l):
    m=re.match(r'\[(\d+):(\d+):(\d+)\]',l); return int(m[1])*3600+int(m[2])*60+int(m[3]) if m else None
for f in sorted(glob.glob(S+'/c13/*console.txt') if (S:='/tmp/claude-0/s/972100221791/scratchpad') else []):
    seed=re.search(r'-(\d+)-console',f)[1]; L=open(f,errors='replace').read().split('\n')
    for i,l in enumerate(L):
        m=re.search(r'F-25c4eb: (\w+) cover refused at (-?\d+), (-?\d+), (-?\d+) \((.*?)\)',l)
        if not m: continue
        n=m[1]; c=tuple(map(int,m.groups()[1:4])); why=m[5]
        # its position: nearest own goal/fight line with coordinates before and after
        def pos(rng):
            for k in rng:
                g=re.search(rf'\b{n} goal at (-?\d+) (-?\d+) (-?\d+)',L[k])
                if g: return tuple(map(int,g.groups()))
        b=pos(range(i,max(0,i-400),-1)); a=pos(range(i,min(len(L),i+200)))
        task=next((re.search(r'\[(Take cover[^\]]*)\]',L[k])[1] for k in range(i,max(0,i-30),-1) if n in L[k] and 'BLOCKED' in L[k] and '[Take cover' in L[k]),'?')
        pre=[re.sub(r'.*passed over ','',L[k]) for k in range(max(0,i-60),i) if f'F-25c4eb: {n} passed over' in L[k]]
        t=sec(l); after=[]
        for k in range(i+1,min(len(L),i+400)):
            s=sec(L[k])
            if s and t and s-t>2: break
            if re.search(rf'\b{n}\b',L[k]):
                x=re.search(r'goal at [-\d ]+: (.*?)(?: \(tried|$)',L[k]); y=re.search(r'(native_\w+ \w+).*\[([^\]]*)\]',L[k]); z='DIED' if f'{n} died at' in L[k] else None
                v=z or (x and x[1].split(' - ')[-1]) or (y and y[1].replace('native_','')+' '+y[2])
                if v and (not after or after[-1]!=v): after.append(v)
        d=lambda p: p and tuple(c[j]-p[j] for j in range(3))
        rows.append((seed,n,l[1:9],c,d(b),d(a),task,why[:40],pre[-2:],after[:7]))
for r in rows: print(*r[:3],'cell',r[3],'off before',r[4],'after',r[5],'|',r[6],'|',r[8],'|',' > '.join(r[9])[:230])
print(len(rows))
print('=====')
def own(p): return p is not None and max(abs(p[0]),abs(p[2]))<=1 and (p[0],p[2])!=(0,0) and p[1] in(0,1)
def above(p): return p is not None and (p[0],p[2])==(0,0)
g=collections.Counter(); w=collections.Counter()
for r in rows:
    b,a=r[4],r[5]; diag=lambda p:own(p) and p[0]!=0 and p[2]!=0
    k='beside it, foot or head level' if own(b) or own(a) else 'its own column' if above(b) or above(a) else 'further off by its last logged place'
    g[k]+=1
    f=r[9]; txt=' > '.join(f)
    died='DIED' in txt
    rest=any(x.startswith(('Rest','End: Blaze rods: Rest','End: Blaze rods: heal')) or 'Rest' in x for x in f[:3])
    up=any('place COMPLETED Take cover' in x for x in f)
    w[('rested in the open' if rest else 'a block up within 2 s' if up else 'backed off, walked or fought, no block in 2 s')+(' (died within 2 s)' if died else '')]+=1
print(len(rows)); print(*g.items(),sep='\n'); print(*w.items(),sep='\n'); print(collections.Counter(r[6] for r in rows))
