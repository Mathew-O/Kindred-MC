"""e40c14's 1,077 stuck minutes (official 1,010.6 and one missed stay, 66.6) by cause. Starts from cut14.py's groups; each spell is 3 minutes."""
import re,subprocess
from collections import Counter,defaultdict
rows=[l.split(' pick ') for l in subprocess.run(['python3','-I','cut14.py'],capture_output=True,text=True).stdout.splitlines() if ' pick ' in l and re.match(r'[A-Z?]+ \d+ \w+ \d+ pick',l)]
out={}
for l in open('out.txt'):
    if l.startswith((' ','LATCHED')): continue
    w=l.split(); out[w[0],w[1],int(w[2])]=l
M=defaultdict(Counter)
def add(c,s,p,m): M[c][s+' '+p]+=m
for a,b in rows:
    g,s,p,t=a.split(); t=int(t); f=out.get((s,p,t),''); y=int(re.search(r'\(-?\d+, (-?\d+), -?\d+\)',b)[1]); wait=re.search(r'^\S+ \S+ \S+ \([^)]*\) *(\d+)% [^|]*waiting for a feasible step',f); w=int(wait[1])>=48 if wait else 'tried elsewhere' in b and 'waiting for a feasible' in b
    if g=='FLOOD': c='flood' if s in('505','101') else 'flood-first'
    elif g=='WALK' and (s,p)==('303','Sol'): c='gravel'
    elif (s,p) in(('8675309','Sol'),) and g=='WALK': c='deep water'
    elif g=='WALK': c='walk'
    elif g=='FAR': c='deep water' if (s,p)==('404','Sol') else 'surface, no pickaxe' if y>=60 and not (s,p)==('20261030','Echo') else 'no pickaxe below'
    elif g=='BARE': c='bare over portal'
    elif g=='BACK': c='home refused'
    elif g=='WAYIN': c='way in'
    elif g=='FORT':
        c='cover, hoglin' if 'behind cover from blaze' in f or ((s,p)==('202','Sol') and t in(241260,261220)) else 'hoglin' if re.search(r"^\S+ \S+ \S+ \([^)]*\) *\d+% [^|]*hoglin's reach",f) or (s,p)==('505','Echo') or (s,p)==('404','Sol') else '202 Sol, idle by the fortress' if (s,p)==('202','Sol') else '202 Echo, no way on' if (s,p)==('202','Echo') else 'fortress, others'
    elif g=='PREP': c='food wanted, no task' if w or (s,p,t)==('606','Sol',93280) else 'logs and iron by turns' if (s,p)==('404','Sol') and t<141000 else 'prepare, others'
    elif g=='IRON': c='202 Kindred, iron, idle' if (s,p)==('202','Kindred') else 'iron, others'
    elif g=='CAST': c='cast'
    elif g=='WOOD': c='wood'
    else: c='others'
    add(c,s,p,3)
LAT={('505','Echo'):('flood',122.4),('505','Sol'):('flood',22.4),('101','Echo'):('flood',26.8),('303','Sol'):('gravel',85.0),('505','Kindred'):('walk',4.8),('20261030','Echo'):('no pickaxe below',47.8),('404','Sol'):('deep water',16.7),('202','Sol'):('no pickaxe below',12.2),('202','Kindred'):('no pickaxe below',5.9),('303','Kindred'):('bare over portal',34.0),('101','Kindred'):('food wanted, no task',14.9),('707','Sol'):('food wanted, no task',12.9),('8675309','Sol'):('deep water',26.1),('404','Kindred'):('others',5.3),('101','Sol'):('others',4.3),('404','Echo'):('others',4.0),('606','Kindred'):('others',2.7),('31102026','Echo'):('others',1.4)}
for (s,p),(c,m) in LAT.items(): add(c,s,p,m)
add('deep water','606','Kindred',66.6)
add('deep water','505','Sol',89.4) # ticks 151,351 to 258,574 of its latched 111.8 min: in a pool, not over the flooded cave (LOOPS)
T=sum(sum(c.values()) for c in M.values()); print('total %.1f'%T)
for c,w in sorted(M.items(),key=lambda x:-sum(x[1].values())): print('%6.1f  %-30s %s'%(sum(w.values()),c,', '.join(f'{k} {v:.0f}' for k,v in w.most_common(8))))
def left(fixed):
    S=Counter()
    for c,w in M.items():
        if c not in fixed:
            for k,v in w.items(): S[k.split()[0]]+=v
    return S
O='101 202 20261030 303 31102026 404 505 606 707 8675309'.split()
A={'no pickaxe below'}; B=A|{'gravel'}; C=B|{'home refused','way in','flood-first'}; D=C|{'flood','deep water'}
for n,f in(('now',set()),('train 64 sure (#841) and F-25c4ew',B),('and #895 to #897',C),('and F-25c6k24, STRONGHOLD water',D)): S=left(f); print(n,'%.0f'%sum(S.values()),{s:round(S[s]) for s in O},'under 24:',sum(S[s]<24 for s in O))
