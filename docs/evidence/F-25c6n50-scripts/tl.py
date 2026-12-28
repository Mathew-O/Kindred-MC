import re,sys,bisect,collections
f,p,a,z=sys.argv[1],sys.argv[2],int(sys.argv[3]),int(sys.argv[4]); L=[re.sub(r'^\[[\d:]+\] \[[^\]]*\]:? ?(\(\w+\) )?','',l.rstrip('\n')) for l in open(f,errors='replace')];at=[];tk=[]
for i,l in enumerate(L):
    m=re.search(r'asked again at tick (\d+)',l)
    if m and (not tk or int(m[1])>=tk[-1]): at.append(i);tk.append(int(m[1]))
def tick(i):
    k=bisect.bisect(at,i); return tk[0] if k==0 else tk[-1] if k==len(at) else int(tk[k-1]+(tk[k]-tk[k-1])*(i-at[k-1])/max(1,at[k]-at[k-1]))
mode=sys.argv[5]
if mode=='grep':
    for i,l in enumerate(L):
        t=tick(i)
        if a<=t<=z and re.search(r'\b%s\b'%p,l[:70]) and re.search(sys.argv[6],l): print(t,l[:int(sys.argv[7]) if len(sys.argv)>7 else 200])
else:
    B=collections.OrderedDict()
    for i,l in enumerate(L):
        t=tick(i); m=re.search(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if m and a<=t<=z:
            k=(t//int(sys.argv[6]),re.sub(r'-?\d+','N',re.sub(r' \(tried.*','',m[4]))[:95]); B.setdefault(k,[0,(m[1],m[2],m[3])]); B[k][0]+=1
    for (b,x),(n,q) in B.items(): print(b*int(sys.argv[6]),n,','.join(q),x)
