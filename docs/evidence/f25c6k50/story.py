import os,sys,re,collections
sys.dont_write_bytecode=True; sys.path.insert(0,os.environ['GE1'])
from sleep import games
run,seed,p,a,b,step=sys.argv[1:7]; a,b,step=int(a),int(b),int(step)
for r,s,L,tick in games([run]):
    if s!=seed: continue
    cur=None;c=collections.OrderedDict();pos=None
    def out():
        if cur is not None: print(cur*step,'@',pos,'|',' ; '.join('%s x%d'%(k,v) for k,v in sorted(c.items(),key=lambda z:-z[1])[:4]))
    for i,x in enumerate(L):
        m=re.match(p+r' goal at (-?\d+ -?\d+ -?\d+): (.*)',x)
        if not m: continue
        t=tick(i)
        if not a<=t<=b: continue
        if t//step!=cur: out(); cur=t//step; c=collections.OrderedDict()
        pos=m[1]; q=re.sub(r'-?\d+, ?-?\d+, ?-?\d+','@',m[2]).split(' - ')[-1][:70]; c[q]=c.get(q,0)+1
    out()
