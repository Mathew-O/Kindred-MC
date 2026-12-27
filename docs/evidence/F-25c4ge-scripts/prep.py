"""Waits for daylight by stage and by the line they stand under, and what the player did last before each spell of waiting."""
import re,sys,collections
sys.path.insert(0,sys.argv[1]); from tl import load
SEEDS=('101','202','20261030','303','31102026','404','505','606','707','8675309'); N=('Kindred','Sol','Echo')
st={b:collections.Counter() for b in('c72','c73','c74')}; ln=collections.Counter(); prev=collections.Counter(); ex={}; spells=[]
for b in st:
  for s in SEEDS:
    L,tick=load('../zom/d',b,s); cur={p:('','','') for p in N}; last={p:'' for p in N}; sp={}
    for i,l in enumerate(L):
        m=re.match(r'(Kindred|Sol|Echo) (.*)',l)
        if not m: continue
        p,q=m[1],m[2]
        g=re.match(r'goal at (-?\d+) (-?\d+) (-?\d+): ((?:End: )?[\w ]+?): (.*)',q)
        if g:
            stage,what=g[4],re.sub(r' \(tried.*','',g[5]); why,_,lab=what.rpartition(' - ')
            wait='aylight' in what
            nightly=wait or 'shelter for the night' in what or 'Seal the' in what or 'Dig in for the night' in what or 'closed' in what or re.search('fight back|outmatched|light the way|inventory full|Pick up|picked|Drop|Craft torch|heal',what)
            cur[p]=(stage,why or what,lab)
            if not nightly: last[p]=(stage,why or what,lab,tick(i),int(g[2]))
        if ' died at' in ' '+q: last[p]=('','died','',tick(i),0)
        if q.startswith('native_wait COMPLETED [Wait for daylight'):
            t=tick(i); stage,why,_=cur[p]; st[b][stage]+=1; 
            k=sp.get(p)
            if k is None or t-k['end']>1200:
                k=dict(b=b,s=s,p=p,start=t,end=t,n=0,stage=stage,why=why,last=last[p]); sp[p]=k; spells.append(k)
            k['end']=t;k['n']+=1
            if stage=='End: Prepare': ln[re.sub(r'\d+','#',why)[:70]]+=1; k['prep']=k.get('prep',0)+1
for b in st: print(b,{k:round(v/15) for k,v in st[b].most_common(9)})
print('Prepare, by its line:',[(k,round(v/15)) for k,v in ln.most_common(12)])
c=collections.Counter()
for k in spells:
    if k.get('prep',0)*2>k['n'] and k['last']: c[re.sub(r'\d+','#',k['last'][1])[:80]]+=k['prep']
print('last errand before a Prepare wait (minutes):'); [print('  ',round(v/15),k) for k,v in c.most_common(30)]
import pickle; pickle.dump(spells,open('spells.pkl','wb'))
