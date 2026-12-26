# F-25c4fq over a batch's consoles: python3 -I changeovers.py <console dir> <changes> <blocks, 0 for any> [q: totals only, the shield's own pairs left out]
import gzip,re,sys,glob,collections,bisect
N,W,HOLD,SP=int(sys.argv[2]),1200,2400,3600
NEAR=int(sys.argv[3]); QUIET=len(sys.argv)>4
STEP=re.compile(r"End: (Prepare|Provision): (Gather N |The Nether trip's kit: |A shield against|An iron sword|An iron helmet|Iron boots|Stone for a spare|A spare pickaxe|A sword|A boat|Planks for a boat)")
FALL=re.compile(r"no way on|no progress here|inventory full|waiting for|shelter|before daylight|[Gg]et out of the water|deep water|light the way|fight back|hurt|weapon first|take workstations|in view|while it is close|while animals|Food before|food for the work|floor|Wait for|wait for|on the way, for|enderman|blaze|Pick up|lava over|Out of food")
FOOD=r'beef|porkchop|mutton|chicken|rabbit|cod|salmon|bread|apple|berries|potato|carrot|rotten_flesh'
def wants(w):
    w=w.lower(); r=[]
    if re.search('shield|bucket|iron|chestplate|helmet|boots',w): r.append('raw_iron|iron_ingot')
    if re.search('shield|log|stick|pickaxe|sword|plank|wood|table|boat|axe',w): r.append('_log$|_planks')
    if 'food' in w or 'hunt' in w or 'animal' in w: r.append(FOOD)
    if 'water' in w: r.append('water_bucket')
    if 'flint' in w: r.append('flint$|gravel')
    if 'wool' in w: r.append('wool')
    if 'string' in w: r.append('string')
    if re.search('fuel|coal|smelt|torch',w): r.append('coal')
    if re.search('stone|furnace|block',w): r.append('cobble|stone$|dirt|andesite|diorite|granite|deepslate|tuff|netherrack')
    if 'gold' in w: r.append('gold')
    if 'obsidian' in w: r.append('obsidian')
    return re.compile('|'.join(r) or 'NOTHING')
rows=[];spells=[]
for f in sorted(glob.glob(sys.argv[1]+'/*console*.gz')):
    seed=f.split('-')[-2]; L=gzip.open(f,'rt',errors='replace').read().split('\n')
    pi=[];pt=[]
    for i,l in enumerate(L):
        m=re.search(r'asked again at tick (\d+)',l) or re.search(r'\(tick (\d+)\)',l) or re.search(r'WAITING .*? tick (\d+)',l)
        if m:
            t=int(m[1])
            if not pt or 0<=t-pt[-1]<4000: pi.append(i);pt.append(t)
    tick=lambda i:(lambda k: pt[k] if k+1>=len(pi) else pt[k]+(pt[k+1]-pt[k])*(i-pi[k])/(pi[k+1]-pi[k]))(max(0,bisect.bisect_right(pi,i)-1))
    sp=collections.defaultdict(list)
    for l in L:
        m=re.search(r'(Kindred|Echo|Sol) spell replay written to \S*?-(\d+) ',l)
        if m: sp[m[1]].append(int(m[2])); spells.append((seed,m[1],int(m[2])))
    for who in('Kindred','Echo','Sol'):
        prev=None; ch=collections.defaultdict(list); ep={}
        for i,l in enumerate(L):
            if who not in l: continue
            m=re.search(who+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
            if m:
                g=m[4].split(' - ')[0]; g=re.sub(r' \(tried elsewhere.*','',g); g=re.sub(r'-?\d+','N',g)
                if not STEP.match(g): continue
                pos=tuple(map(int,(m[1],m[2],m[3])))
                t=tick(i)
                if prev and prev!=g:
                    k=tuple(sorted((prev,g))); ch[k].append((t,pos)); ch[k]=[x for x in ch[k] if t-x[0]<=W and (not NEAR or max(abs(a-b) for a,b in zip(x[1],pos))<=NEAR)]
                    e=ep.get(k)
                    if e and t-e['last']<=W: e['last']=t;e['n']+=1
                    elif len(ch[k])>=N:
                        e=dict(seed=seed,who=who,start=ch[k][0][0],begin=t,last=t,n=len(ch[k]),pair=k,keep=g); ep[k]=e; rows.append(e)
                prev=g; continue
            m=re.search(who+r' picked up \d+ minecraft:(\w+)',l)
            it=m[1] if m else 'water_bucket' if re.search(who+r' native_\w+ COMPLETED \[(Fill|Scoop|Take).*water',l) else None
            cr=re.search(who+r' native_(craft|smelt) COMPLETED',l)
            if it or cr:
                for k in list(ch):
                    if cr or any(wants(x).search(it) for x in k): ch[k]=[]; ep.pop(k,None)
S=collections.defaultdict(list)
for s,w,t in spells: S[s,w].append(t)
if QUIET: rows=[e for e in rows if not all('shield' in x for x in e['pair'])]
for e in rows: e['sp']=next((t for t in S[e['seed'],e['who']] if t-SP<=e['last'] and e['begin']<=t),None)
sp={(e['seed'],e['who'],e['sp']) for e in rows if e['sp']}; out=[e for e in rows if not e['sp']]
left=sum(min(SP,e['sp']-e['begin'])/1200 for e in {(e['seed'],e['who'],e['sp']):e for e in sorted(rows,key=lambda e:-e['begin']) if e['sp']}.values())
same=lambda e: all('shield' in x for x in e['pair'])
long=[e for e in out if e['last']-e['start']>=1200]
print('changes %d near %d: spells %d (%d of them one shield under two names), minutes left %.1f; elsewhere %d (%d one shield), of these on for a minute or more with no gain %d, %.0f min in all'%(N,NEAR,len(sp),len({(e['seed'],e['who'],e['sp']) for e in rows if e['sp'] and same(e)}),left,len(out),sum(map(same,out)),len(long),sum(e['last']-e['start'] for e in long)/1200))
if not QUIET:
    for e in sorted(rows,key=lambda e:(not e['sp'],-e['n']))[:60]: print(' ','SPELL' if e['sp'] else '     ',e['seed'],e['who'],'%d-%d'%(e['start'],e['last']),e['n'],'changes |',e['keep'][5:50],'|',[x for x in e['pair'] if x!=e['keep']][0][5:50])
    print(collections.Counter(tuple(re.sub(r'.*: ','',x)[:24] for x in e['pair']) for e in out).most_common(12))
