import re,glob
from ep import load,SEEDS
n=k=0
for s in SEEDS:
    L,tick=load(glob.glob(f'zc21/{s}/*/console.txt')[0])
    for i,l in enumerate(L):
        m=re.match(r'(Kindred|Sol|Echo) died at ([-\d, ]+): (.*?) \(tick (\d+), (.*)',l)
        if not m: continue
        n+=1; p,t=m[1],int(m[4]); dim='?'
        for d in glob.glob(f'zc21/{s}/*/replays/world/{p}-*'):
            if abs(int(d.rsplit('-',1)[1])-t)<=3:
                q=re.search(r'"dimension"\s*:\s*"([^"]+)"',open(d+'/replay.json').read()); dim=q[1].split(':')[1] if q else '?'
        if dim!='overworld':
            k+=1; print(s,p,t,dim,m[2],'|',m[3][:70],'|',m[5][:170])
print(n,'deaths',k,'listed')
