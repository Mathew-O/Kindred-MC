import json,glob,re,collections,sys,os
D='/tmp/claude-0/s/138339408138/scratchpad/hg/'
SEAL={'minecraft:'+x for x in 'dirt cobblestone cobbled_deepslate stone andesite diorite granite tuff coarse_dirt netherrack'.split()}
C=[]
for con in sorted(glob.glob(D+'[AB]/*/*/console.txt')):
    arm,seed=con.split('/')[-4:-2];base=os.path.dirname(con)
    ev=json.load(open(glob.glob(base+'/eval-result.json')[0]))
    deaths={w:sorted(d['tick'] for d in p['deaths']) for w,p in ev['players'].items()};stuck={w:[s['tick'] for s in p['stuck']] for w,p in ev['players'].items()}
    bags=collections.defaultdict(list)
    for f in glob.glob(base+'/replays/world/*/replay.json'):
        j=json.load(open(f))
        if j['kind']=='respawn' and False: pass
        bags[j['player']].append((j['tick'],j['kind'],sum(i['stack'].get('count',1) for i in j['inventory'] if i['stack']['id'] in SEAL)))
    t=collections.defaultdict(int);cl={};cur={};mk={}
    def end(w,how):
        c=cl.pop(w,None)
        if c and c['steps']: c['how']=how;C.append(c)
    for l in open(con,errors='replace'):
        b=l.split(']: ',1)
        if len(b)<2: continue
        b=b[1].rstrip()
        m=re.search(r'\b(Kindred|Sol|Echo) (?:asked again|thinking) at tick (\d+)',b)
        if m: t[m[1]]=max(t[m[1]],int(m[2]));continue
        m=re.match(r'(Kindred|Sol|Echo) (died|was |drowned|tried to swim|suffocated|burned|blew|hit the|fell|starved|went up|froze)',b)
        if m: cur.pop(m[1],None);end(m[1],'death');continue
        m=re.match(r'F-25c6k3j: (\w+) Prepare makings → (\S+)\s+\((.*?)\) for (\w+)',b)
        if m: mk[m[1]]=(m[3],m[4]);continue
        m=re.match(r'(\w+) native_(break|goto) COMPLETED \[(Climb [^\]]*)\]',b)
        if m:
            w=m[1];c=cl.get(w)
            if not c or 'under the water' in m[3]: continue
            if m[2]=='break' and 'by hand' in m[3]: c['br']+=1
            if m[2]=='goto' and 'step up' in m[3]:
                if c['br']: c['steps'].append((c['br'],c['mi']))
                c['br']=0;c['mi']=0
            continue
        m=re.match(r'(\w+) goal at (\S+) (\S+) (\S+): (.*)',b)
        if not m: continue
        w,g=m[1],m[5]
        if w in cur and w in cl: cl[w]['mi']+=(t[w]-cur[w])/1200
        cur.pop(w,None)
        if re.search(r'Climb (toward|out|to find)',g):
            if w in cl and t[w]-cl[w]['e']>1200: end(w,'other')
            c=cl.setdefault(w,dict(a=arm,s=seed,w=w,b=t[w],e=t[w],y0=int(m[3]),br=0,mi=0,steps=[],lab=collections.Counter(),mk=collections.Counter(),back=0))
            c['e']=t[w];c['y1']=int(m[3]);lab=re.search(r'Climb [a-z ]+',g)[0].strip();c['lab'][lab]+=1
            if lab.endswith('logs'): c['mk'][mk.get(w,('?','?')) if ': Prepare' in g or 'Prepare:' in g else ('stage '+g.split(':')[0],'-')]+=1
            c['back']+='way it came' in g or 'way back' in g
            if 'by hand' in g and 'under the water' not in g: cur[w]=t[w]
    for w in list(cl): end(w,'end of game')
    for c in C:
        if c['a']!=arm or c['s']!=seed: continue
        w=c['w'];dl=[-1]+deaths[w]+[10**9]
        lo=max(d for d in dl if d<c['b'] or d==-1);hi=min(d for d in dl if d>=c['b'])
        c['died']=hi<=c['e']+100
        def pick(pre,post):
            q=[(abs(x[0]-c['b']),x) for x in bags[w] if c['b']-pre<=x[0]<=c['e']+post and lo<x[0]<=hi]
            return min(q)[1] if q else None
        c['bag']=pick(1200,1200);c['bagw']=pick(6000,6000)
        c['stuck']=any(s-3600<=c['e'] and c['b']<=s for s in stuck[w]);c['stw']=[(s-3600,s) for s in stuck[w]]
json.dump([{**c,'lab':dict(c['lab']),'mk':[(list(k),v) for k,v in c['mk'].items()]} for c in C],open(D+'climbs.json','w'))
