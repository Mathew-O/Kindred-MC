"""nether.py <folder with c20, c21>. Hand climbs in the Nether, e40c20 and e40c21: runs of 'climb away from here' / 'Climb to find another way' with a dig by hand, while the stage is a Nether one (Fortress, Blaze rods, home). First and highest place, how it left."""
import re,glob,sys
S=sys.argv[1]+'/'
G=re.compile(r'INFO\]: (\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)');T=re.compile(r'\(tick (\d{3,6})|at tick (\d{3,6})|, tick (\d{3,6})\)')
P=re.compile(r'INFO\]: F-25c4hg: (\w+) climbs by hand on its own blocks from (-?\d+), (-?\d+), (-?\d+): (.*) \(tick (\d+)\)')
for c in('c20','c21'):
    for f in sorted(glob.glob(S+c+'/*/*/latest.log')):
        seed=f.split('/')[-2];t=0;stage={};run={};out=[]
        for l in open(f,errors='replace'):
            for m in T.finditer(l):
                v=int(m[1] or m[2] or m[3])
                if t<=v<t+20000:t=v
            m=P.search(l)
            if m:
                w=m[1]
                if re.match(r'End: (Fortress|Blaze|Pearl|Ender)',stage.get(w,'')) and w not in run:
                    run[w]=dict(t0=t,at=tuple(map(int,m.group(2,3,4))),top=int(m[3]),last=t,lab=m[5][:45])
                continue
            m=G.search(l)
            if not m:continue
            w=m[1];stage[w]=m[5];p=tuple(map(int,m.group(2,3,4)));r=run.get(w)
            if r:
                r['top']=max(r['top'],p[1])
                if 'limb' in m[5] and 'by hand' in m[5]:r['last']=t;r['end']=p
                far=max(abs(p[0]-r['at'][0]),abs(p[2]-r['at'][2]))
                if far>=12 or p[1]<=r['at'][1]-6 or not m[5].startswith('End') or re.match(r'End: Prepare',m[5]):
                    out.append((w,r,t,p,m[5][:90]));run.pop(w)
        for w,r in run.items():out.append((w,r,t,None,'NEVER LEFT'))
        for w,r,t1,p,why in out:print(c,seed,w,'from',r['at'],'rise',r['top']-r['at'][1],'top',r['top'],'min',round((t1-r['t0'])/1200,1),'|',r['lab'],'| left at',p,why)
