import sys,re,glob,json,collections,math,csv
sys.path.insert(0,'docs/evidence/F-25c4ge-scripts'); 
import bisect
def load(f):
    L=[re.sub(r'^\[[\d:]+\] \[[^\]]*\]:? ?(\(\w+\) )?','',l) for l in open(f,errors='replace').read().split('\n')]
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
SEEDS=('101','202','20261030','303','31102026','404','505','606','707','8675309')
if __name__=='__main__':
  tot=collections.Counter()
  for b in ('c72','c73','c74'):
    for s in SEEDS:
      L,tick=load(f'{b}/{s}/{s}/console.txt'); st={}
      for i,l in enumerate(L):
        m=re.match(r'(Kindred|Sol|Echo) goal at (\S+) (\S+) (\S+): (.*)',l)
        if m: st[m[1]]=m[5]
        m=re.match(r'(Kindred|Sol|Echo) native_wait COMPLETED \[Wait for daylight',l)
        if m:
          g=st.get(m[1],'?'); tot[b,re.sub(r' \(tried.*','',re.sub(r'^(End: [^:]+|[^:]+):.*',r'\1',g))]+=80/1200
    print(b,{k[1]:round(v) for k,v in tot.items() if k[0]==b})
