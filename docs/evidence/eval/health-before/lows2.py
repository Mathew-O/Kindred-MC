import json,re,collections
exec(open('food.py').read().split("if __name__=='__main__'")[0])
rows=json.load(open('lows.json'))
K={(r['b'],r['s'],r['p'],r['T']):r for r in rows}
det=collections.defaultdict(list)
for (b,s,p,n),v in V.items():
    if not v['dead'] or (b,s,p,v['t1']) not in K: continue
    r=K[(b,s,p,v['t1'])]
    for t,l in v['ev']:
        if r['t_hi']<t<=r['start'] and l.startswith(p+' hurt fast'):
            m=re.search(r'hurt fast: ([\d.]+) in \d+ ticks, \d+ hit\(s\), by (.*?); health ([\d.]+).*?mobs within 8 (\{[^}]*\}|none).*?light (\d+) at Y (-?\d+)',l)
            if not m: continue
            near=sum(map(int,re.findall(r'=(\d+)',m[4]))) if m[4]!='none' else 0
            step=[w for u,w in v['W'] if u<=t]
            for part in m[2].split(', '):
                q=re.match(r"(.*) ([\d.]+)$",part.strip())
                if q: det[(r['dim'],q[1])].append((float(q[2]),int(m[6]),near,(step[-1] if step else '')[:60],b,s,p,r['T']))
for key in [('overworld','zombie'),('overworld',"skeleton's arrow"),('overworld','creeper'),('overworld','fall'),('the_nether','onFire'),('the_nether','lava'),('the_nether',"blaze's small_fireball"),('the_nether',"ghast's fireball"),('the_nether','inFire'),('the_nether','hotFloor')]:
    X=det.get(key,[])
    if not X: print(key,'none'); continue
    lives={x[4:] for x in X}
    below=sum(x[0] for x in X if x[1]<50); two=sum(x[0] for x in X if x[2]>=2)
    print(f"{key}: {sum(x[0] for x in X):.1f} lost in {len(lives)} lives; below Y 50 {below:.1f}; with 2+ mobs within 8 {two:.1f}")
    steps=collections.Counter(re.sub(r'\(tried.*','',x[3]).split(' - ')[-1][:40] for x in X)
    print('    steps:',steps.most_common(5))
