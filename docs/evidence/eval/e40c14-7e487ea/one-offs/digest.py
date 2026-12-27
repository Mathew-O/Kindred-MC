"""What each player did in the 3,900 ticks before each stuck spell, and the 1,200 after. usage: E40C14=<the data branch's e40c14/> digest.py spells.txt
The clock between two lines that name a tick is read off by their place in the log: good to some tens of ticks, not one."""
import gzip,re,sys,collections,bisect
import os
C=os.environ.get('E40C14','e40c14')+'/e40c14-7e487ea-%s-console.txt.gz'
def sec(t): h,m,s=map(int,t.split(':')); return h*3600+m*60+s
cache={}
def load(seed):
    if seed in cache: return cache[seed]
    L=[];A=[];day=0;last=None;tick=None
    for i,l in enumerate(gzip.open(C%seed,'rt',errors='replace')):
        m=re.match(r'\[(\d\d:\d\d:\d\d)\] \[[^\]]*\]:? ?(?:\(\w+\) )?:? ?(.*)',l)
        if not m: continue
        t=sec(m[1])
        if last is not None and t<last-43200: day+=86400
        last=t;t+=day;r=m[2]
        q=re.search(r'\(tick (\d+)',r) or re.search(r'replays/world/\w+?-(\d+)',r) or re.search(r' at tick (\d+)',r) or re.search(r' tick (\d+), spell',r)
        L.append((t,r))
        if q and int(q[1])<=289000: A.append((len(L)-1,int(q[1])))
    B=[];hi=-1
    for a in A:
        if a[1]>=hi and (hi<0 or a[1]-hi<30000): B.append(a);hi=a[1]
    cache[seed]=(L,B); return cache[seed]
def tickof(B,i):
    k=bisect.bisect([b[0] for b in B],i)
    if k==0: return B[0][1]
    if k==len(B): return B[-1][1]
    (a,x),(b,y)=B[k-1],B[k]
    return x+(y-x)*(i-a)/max(1,b-a)
def norm(s): return re.sub(r'-?\d+(\.\d+)?(, -?\d+(\.\d+)?)*','N',re.sub(r' \(tried elsewhere.*?\)','',s))
def main():
    for row in open(sys.argv[1]):
        g,seed,who,tk,at=row.split()[:5]; tk=int(tk); L,B=load(seed)
        idx=[b[0] for b in B];tks=[b[1] for b in B]
        a=idx[max(0,bisect.bisect_left(tks,tk-3900)-1)]; b=idx[min(len(idx)-1,bisect.bisect_right(tks,tk+1200))]; mid=idx[min(len(idx)-1,bisect.bisect_right(tks,tk))]
        print(f'\n##### {g} {seed} {who} {tk} {at}')
        pre=[(i,L[i][1]) for i in range(a,b) if re.search(r'\b%s\b'%who,L[i][1])]
        goals=[(i,re.match(r'%s goal at (-?\d+) (-?\d+) (-?\d+): (.*)'%who,r)) for i,r in pre]; goals=[(i,m) for i,m in goals if m]
        P=[tuple(int(m[k]) for k in(1,2,3)) for i,m in goals if i<mid]
        if P: print('box x %d..%d y %d..%d z %d..%d; first %s last %s; %d goal lines'%(min(p[0] for p in P),max(p[0] for p in P),min(p[1] for p in P),max(p[1] for p in P),min(p[2] for p in P),max(p[2] for p in P),P[0],P[-1],len(P)))
        c=collections.OrderedDict()
        for (i,m),(j,_) in zip(goals,goals[1:]+[(mid,None)]):
            if i>=mid: continue
            n=norm(m[4]); c.setdefault(n,[0,0]); c[n][0]+=1; c[n][1]+=max(0,tickof(B,min(j,mid))-tickof(B,i))
        for n,(k,t) in sorted(c.items(),key=lambda x:-x[1][1])[:9]: print('  G %4d x %5d t  %s'%(k,t,n[:150]))
        o=collections.Counter()
        for i,r in pre:
            if i>=mid or ' goal at ' in r: continue
            if re.search(r'COMPLETED|picked up|memory|served from|planned a way|asked again|record written|cost:|a waypoint reset|the answer kept',r): 
                if 'native_' in r and 'COMPLETED' in r: o['ok '+norm(re.sub(r'^\w+ native_','',r))[:90]]+=1
                continue
            o[norm(r)[:210]]+=1
        for r,k in o.most_common(13): print('  L %4d %s'%(k,r))
        print('  AFTER:',' > '.join(dict.fromkeys(norm(m[4])[:80] for i,m in goals if i>=mid)) [:420])


if __name__=='__main__': main()
