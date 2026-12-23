import sys
from rod import *
def deaths(f):
    L=load(f); vs=visits(f); tk=vs[0]['tkf'] if vs else None; s=re.search(r'-(\d+)-console',f)[1]
    out=[]; last={}
    for i,l in enumerate(L):
        m=re.search(P+r' died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+), (.*?)\)?$',l)
        if not m: continue
        w=m[1]; t=int(m[6]); neth=any(v['who']==w and v['line']<=i<=v['endline'] for v in vs)
        # health at start of last fight & last health reading
        fs=None; hp=[]
        for j in range(i,max(0,i-40000),-1):
            if w not in L[j]: continue
            if f'{w} respawned at' in L[j] or (f'{w} died at' in L[j] and j<i): break
            x=re.search(w+r' fight starts with (\w[\w ]*?): health ([\d.]+), food (\d+).*?armour (\d+)',L[j])
            if x and not fs: fs=(x[1],float(x[2]),int(x[4]),j)
        out.append(dict(seed=s,w=w,t=t,at=(int(m[2]),int(m[3]),int(m[4])),msg=re.sub(r'\b(Kindred|Echo|Sol) ','',m[5]),rest=m[7],neth=neth,gap=t-last[w] if w in last else None,fs=fs,i=i)); last[w]=t
    return L,vs,out
if __name__=='__main__':
    for f in sys.argv[1:]:
        L,vs,D=deaths(f)
        for d in D:
            r=d['rest']; g=lambda p:(re.search(p,r) or [None,'?'])[1]
            print(d['seed'],d['w'],d['t'],'NETHER' if d['neth'] else 'over','Y%d'%d['at'][1],d['msg'],'| gap',d['gap'],'|',r[:r.find(', focus')][:250],'| fight',d['fs'][:3] if d['fs'] else None)
