import gzip,re,glob,json,bisect
TS=re.compile(r'^\[(\d\d):(\d\d):(\d\d)\]')
out=[]
for f in sorted(glob.glob('e40c10/e40c10-consoles/*console.txt.gz'))+sorted(glob.glob('e40c11/*console.txt.gz'))+sorted(glob.glob('e40c12/*console.txt.gz')):
    b,s=re.search(r'(e40c\d+)-\w+-(\d+)-console',f).groups()
    L=gzip.open(f,'rt',errors='replace').read().split('\n')
    # seconds monotonic + tick anchors
    secs=[];day=0;last=None;cur=0
    anch=[]
    for i,l in enumerate(L):
        m=TS.match(l)
        if m:
            t=int(m[1])*3600+int(m[2])*60+int(m[3])
            if last is not None and t<last-40000: day+=86400
            last=t;cur=t+day
        secs.append(cur)
        m=re.search(r'\((?:tick) (\d+),|WAITING \w+ at .*? tick (\d+),|asked again at tick (\d+)',l)
        if m: anch.append((cur,int(next(x for x in m.groups() if x))))
    anch.sort(); ax=[a for a,_ in anch]
    def tick(sec):
        k=bisect.bisect(ax,sec)
        if k==0: return anch[0][1] if anch else -1
        if k==len(anch): return anch[-1][1]
        (a,ta),(c,tc)=anch[k-1],anch[k]
        return int(ta if a==c else ta+(tc-ta)*(sec-a)/(c-a))
    for p in ('Kindred','Sol','Echo'):
        inN=None
        for i,l in enumerate(L):
            if p not in l: continue
            m=re.search(p+r' steps through the portal from (\S+): (.*)',l)
            if m:
                if 'overworld' in m[1]: inN=dict(batch=b,seed=s,p=p,i=i,t=tick(secs[i]),kit=m[2][:90],ev=[],minF=None)
                elif inN: inN['end']=('left through the portal',tick(secs[i]),i);out.append(inN);inN=None
                continue
            if not inN: continue
            g=re.search(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
            if g and inN.get('F'):
                x,y,z=map(int,g.groups()[:3]);fx,fy,fz=inN['F'];d=((x-fx)**2+(z-fz)**2)**.5
                if inN['minF'] is None or d<inN['minF'][0]: inN['minF']=(round(d),y-fy,tick(secs[i]),g[4][:70])
            m=re.search(p+r' sees a fortress at (-?\d+), (-?\d+), (-?\d+)',l)
            if m:
                inN['F']=tuple(map(int,m.groups()));inN['ev'].append(('FORTRESS SEEN',tick(secs[i]),i))
            if re.search(r'Close on the blaze|cover from blaze|Fight blaze|A blaze in sight|starts with blaze|sees blaze',l) and not inN.get('B'):
                inN['B']=(tick(secs[i]),i,l[11:170])
            m=re.search(p+r' died at (.*?) \(tick (\d+)(.*?);',l)
            if m: inN['end']=('died: '+m[1][:80],int(m[2]),i,m[3]);out.append(inN);inN=None
        if inN: inN['end']=('run ended in the Nether',tick(secs[-1]),len(L)-1);out.append(inN)
json.dump(out,open('funnel.json','w'))
for v in out:
    print(v['batch'],v['seed'],v['p'],'enter',v['t'],'|',v['kit'],'| F',v.get('F'),[e[1] for e in v['ev']],'min',v['minF'],'| B',v.get('B'),'| END',v['end'][0],v['end'][1],(v['end'][3] if len(v['end'])>3 else ''))
print(len(out))
