# per player: ticks from "Allocated X" to "X: leaves the player list", server tick interpolated from "asked again at tick N" lines (global)
import re,sys,collections,statistics as st,bisect
def spans(f):
    L=open(f,errors='replace').read().split('\n'); I=[];K=[]
    for i,l in enumerate(L):
        m=re.search(r'asked again at tick (\d+)',l)
        if m and (not K or int(m[1])>=K[-1]): I.append(i);K.append(int(m[1]))
    def tick(i):
        j=bisect.bisect(I,i)
        if j==0: return K[0]
        if j==len(I): return K[-1]
        return K[j-1]+(K[j]-K[j-1])*(i-I[j-1])/(I[j]-I[j-1])
    a={};r={}
    for i,l in enumerate(L):
        m=re.search(r'Allocated (\S+) \(',l)
        if m: a.setdefault(m[1],i)
        m=re.search(r'\(Kindred\) (\S+): leaves the player list',l)
        if m and m[1] in a: r.setdefault(m[1],round(tick(i)-tick(a[m[1]])))
    return r
if __name__=='__main__':
    k=sys.argv.index('--'); A,B=[[spans(f) for f in x] for x in (sys.argv[1:k],sys.argv[k+1:])]
    names=sorted(set().union(*A,*B)); print(len(names),'players; change | main (ticks)')
    for n in names:
        x=[d[n] for d in A if n in d]; y=[d[n] for d in B if n in d]
        if not x or not y: print('ONE SIDE',n,x,y); continue
        q=st.median(x)/max(1,st.median(y))
        if q>=2 or q<=.5 or max(x)>=2*max(y): print(f'{q:.2f} {n} {x} | {y}')
