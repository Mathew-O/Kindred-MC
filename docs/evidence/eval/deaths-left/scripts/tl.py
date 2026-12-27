import re,sys,bisect
sys.path.insert(0,sys.argv[1]); from sel import sel
D=sys.argv[1]
THREAT=re.compile(r'fight back|hurt fast|A hostile mob is attacking|fight starts with|fight: |badly hurt|Take cover|[Bb]ack off|hole-up')
SKIP=re.compile(r'picked up|memory (kept|forgotten)|out of its sight|food floor|F-22c162|F-22c135|record written|walk toward|asked again|death replay|planned a way|futile|served from|F-25c6q6|digs \(diag|walks to the portal|heading turned|sets no table|F-25c6k16|way up:|collection ended|a log over|F-25c6i3a|lava checks|fight ends|badly hurt|drop held|weapon held again|crossing held|food in the bag|break at|no weapon: one|out of its hurt|F-32|found minecraft|COMPLETED|F-25c6k3j|was slain|was shot|steps to the middle')
def short(x,p):
    x=x.replace('minecraft:','')
    x=re.sub(r'^F-[\w-]+: ','',x); x=re.sub(r'\b'+p+r'\b ?','',x,count=1)
    m=re.match(r'hurt fast: ([\d.]+) in (\d+) ticks, (\d+) hit\(s\), by (.*?); health ([\d.]+), food (\d+).*?armour (\d+), weapon (\w+); mobs within 8 (.*?); light (\d+) at Y (-?\d+); sees (.*?); (\d) of 4',x)
    if m: return f'HURT {m[1]}/{m[2]}t by {m[4]} -> {m[5]}hp food{m[6]} arm{m[7]} {m[8]} near{m[9]} light{m[10]} Y{m[11]} sees{m[12]} shut{m[13]}'
    m=re.match(r'fight starts with (\w+): health ([\d.]+), food (\d+).*?armour (\d+), weapon (\w+); mobs within 8 (.*?); light (\d+) at Y (-?\d+); drawing (.*)',x)
    if m: return f'FIGHT {m[1]} {m[2]}hp food{m[3]} arm{m[4]} near{m[6]} light{m[7]} Y{m[8]} draws {m[9]}'
    m=re.match(r'goal at (-?\d+) (-?\d+) (-?\d+): (.*)',x)
    if m: return '@'+' '.join(m.groups()[:3])+' '+re.sub(r'^\w+: ','',re.sub(r'^End: ','',m[4]))[:85]
    x=re.sub(r"enters the unarmed hold's ([\w-]+) at ([\d.]+) health.*",r'unarmedhold \1 \2hp',x)
    x=re.sub(r'unarmed and held at ([\d.]+) health(, nothing in reach)?: ',r'unarmed \1hp: ',x)
    return x[:120]
def load(D,d,seed):
    L=[re.sub(r'^\[[\d:]+\] \[[^\]]*\]:? ?(\(\w+\) )?','',l) for l in open(f"{D}/{d}/{seed}.txt",errors='replace').read().split('\n')]
    at=[];tk=[]
    for i,l in enumerate(L):
        m=re.search(r'asked again at tick (\d+)',l) or re.search(r' died at .*\(tick (\d+)',l)
        if m and (not tk or int(m[1])>=tk[-1]): at.append(i);tk.append(int(m[1]))
    def tick(i):
        k=bisect.bisect(at,i)
        if k==0:return tk[0]
        if k==len(at):return tk[-1]
        return int(tk[k-1]+(tk[k]-tk[k-1])*(i-at[k-1])/max(1,at[k]-at[k-1]))
    return L,tick
if __name__=='__main__':
    f,d,lo,hi=sys.argv[2],sys.argv[3],int(sys.argv[4]),int(sys.argv[5]); cache={}
    for r,m in sel(D,f)[lo:hi]:
        s=r['seed']
        if s not in cache: cache={s:load(D,d,s)}
        L,tick=cache[s]; p=r['player']; T=int(r['tick'])
        n=next(i for i,l in enumerate(L) if l.startswith(p+' died at') and f"(tick {T}," in l)
        own=[(i,L[i]) for i in range(max(0,n-9000),n+3) if re.search(r'\b'+p+r'\b',L[i][:40]) and tick(i)>=T-6000]
        th=[i for i,l in own if THREAT.search(l)]
        st=th[-1] if th else n
        for i in reversed(th):
            if tick(st)-tick(i)>300: break
            st=i
        if T-tick(st)>2400: st=next(i for i,l in own if tick(i)>=T-2400)
        prev=[l for l in reversed(L[:n]) if l.startswith(p+' died at')][:1]
        print(f"\n### {s} {p} {T} tod{T%24000} spell {T-tick(st)}t; prev death {re.search(r'tick (\d+)',prev[0])[1] if prev else '-'}; met {m}")
        out=[];before=[]
        for i,l in own:
            if SKIP.search(l) and 'hurt fast' not in l: continue
            t=tick(i)-T; x=short(l,p)
            if i<st:
                if t>=tick(st)-T-1200 and ('@' in x[:1] or 'FIGHT' in x or 'HURT' in x): before.append((t,x))
                continue
            k=re.sub(r'-?\d+(\.\d+)?','#',x)
            if out and k in [q[2] for q in out[-4:]] and not x.startswith(('HURT','FIGHT')): out[-1][3]+=1;continue
            out.append([t,x,k,0])
        for t,x in before[-5:]: print('  ~',t,x)
        if len(out)>26: out=out[:7]+[['..','%d more'%(len(out)-25),'',0]]+out[-18:]
        for t,x,k,c in out: print('  ',t,x,'+%d'%c if c else '')
