"""Minutes on "Look for food before going through" at its portal, and the stuck windows mostly on it: waits_for_food.py RUN ...   (RUN/SEED/{console.txt,eval-result.json})"""
import json,re,sys,collections,os
for run in sys.argv[1:]:
    tot=0;W=0;by=collections.Counter();wby=collections.Counter();allw=0;long=[]
    for s in '101 202 20261030 303 31102026 404 505 606 707 8675309'.split():
        d=run+'/'+s+'/'; r=json.load(open(d+'eval-result.json'))
        sw={p:[x['tick'] for x in v['stuck']] for p,v in r['players'].items()}; allw+=sum(map(len,sw.values()))
        t=0;cur={};iv=collections.defaultdict(list)
        for l in open(d+'console.txt',errors='replace'):
            m=re.search(r'again at tick (\d+)',l)
            if m:t=max(t,int(m[1]))
            m=re.search(r'\]: (Kindred|Sol|Echo) (goal at (\S+) (\S+) (\S+): (.*)|died at)',l)
            if m:
                p=m[1]
                if p in cur: iv[p].append((cur.pop(p),t))
                if m[6] and 'Look for food before going through' in m[6]: cur[p]=t
        for p in cur: iv[p].append((cur[p],288000))
        for p,v in iv.items():
            x=sum(b-a for a,b in v)/1200; tot+=x; by[s,p]+=x
            for a,b in v:
                if b-a>=600: long.append((s,p,a,b-a))
            for w in sw[p]:
                o=sum(max(0,min(b,w)-max(a,w-3600)) for a,b in v)
                if o>=1800: W+=1; wby[s,p]+=1
    print(run,'minutes on it %.1f'%tot,'windows mostly on it',W,'of',allw,dict(wby)); print('   stands >=600:',len(long),[(k,round(v)) for k,v in by.most_common(12)]); print('   ',long[:6])
