import re,sys,pathlib,collections,statistics as st
T=re.compile(r"\(Minecraft\) \[[_+xX ]*\]\s*$")
def kind(l):
    l=re.sub(r'^.*? - ','',l) if ' - ' in l else re.sub(r'^\w+: ','',l)
    l=re.sub(r'-?\d+, -?\d+, -?\d+.*','',l); return l.strip()[:60]
def run(p):
    who=None;clock=0;t0=0;cur=None;tm=collections.Counter();br=0;brk=[];cells={};goals=[];pick=collections.Counter()
    for line in open(p,errors='replace'):
        if T.search(line):
            clock+=20
            if who and cur: tm[cur]+=20
            continue
        if not who:
            m=re.search(r"Replay 1 of (\S+): made in",line)
            if m: who=m[1];t0=clock
            continue
        if f'Replay 1 of {who}: ' in line and 'stuck spell' in line: break
        m=re.search(re.escape(who)+r' goal at (\S+) (\S+) (\S+): (.*)',line)
        if m:
            cur=kind(m[4]); c=tuple(map(int,m.groups()[:3])); cells.setdefault(c,clock-t0); goals.append((clock-t0,c,cur))
        if who+' native_break COMPLETED' in line: brk.append(clock-t0)
        m=re.search(re.escape(who)+r' picked up (\d+) (\S+)',line)
        if m: pick[m[2]]+=int(m[1])
    return dict(tm=tm,brk=brk,cells=cells,goals=goals,pick=pick)
for side in ('main','branch'):
    R=[run(p) for p in sorted(pathlib.Path(sys.argv[1],side).glob('*.log'),key=lambda f:int(re.findall(r'\d+',f.name)[0]))]
    tot=collections.Counter()
    for r in R: tot.update(r['tm'])
    print('==',side); 
    for k,v in tot.most_common(22): print('  %6.0f  %s'%(v/len(R),k))
    for a,b in((0,2200),(2200,3601)): print('  blocks broken in',a,b,'median',st.median(sum(a<=x<b for x in r['brk']) for r in R),'; new places in goal lines',st.median(sum(a<=x<b for x in r['cells'].values()) for r in R))
    p=collections.Counter()
    for r in R:p.update(r['pick'])
    print('  picked up a play',{k.split(':')[1]:round(v/len(R),1) for k,v in p.most_common(12)})
    if side=='branch': B=R
r=B[0]; print([ (t,c,k) for t,c,k in r['goals'] if t>2050][:90])
