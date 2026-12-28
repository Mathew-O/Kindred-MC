"""ways.py GAMES BATCH: every known way taken (F-25c6k50), how it ended, and what came of the errand"""
import sys,re,glob,collections
sys.dont_write_bytecode=True; sys.path.insert(0,__file__.rsplit('/',1)[0]+'/../f25c6k50')
from facts import read
E=collections.Counter()
for f in sorted(glob.glob(f'{sys.argv[1]}/{sys.argv[2]}/*/*/console.txt')):
    s=f.split('/')[-2]; L,tick=read(f); thr=collections.defaultdict(list); take={}
    for i,x in enumerate(L):
        m=re.match(r'(\w+) steps through the portal from overworld',x)
        if m: thr[m[1]].append(tick(i))
        m=re.match(r'(\w+) died at',x)
        if m: thr[m[1]].append(-tick(i))
    for i,x in enumerate(L):
        m=re.match(r'F-25c6k50: (\w+) at (.*?) takes the way it (\w+ \w+) to its portal at (.*?): (\d+) off at (.*?), (\d+) steps',x)
        if m: take[m[1]]=(tick(i),m[2],m[3],m[4],int(m[5]),m[6],int(m[7]))
        m=re.match(r'F-25c6k50: (\w+) at (.*?): its own way to its portal ends, (.*?) \(tick',x)
        if m:
            t=take.pop(m[1],None); why=re.sub(r'-?\d+, -?\d+, -?\d+','#',m[3]); why=re.sub(r'\d+','#',why); E[why]+=1
            n=next((u for u in thr[m[1]] if abs(u)>tick(i)),None)
            print(s,m[1],t and t[0],'at',t and t[1],t and t[2],'entry',t and (t[5],'%d off'%t[4],'%d steps'%t[6]),'-> ends',tick(i),'at',m[2],':',m[3],'| next:',('dies +%d'%(-n-tick(i)) if n and n<0 else 'through +%d'%(n-tick(i)) if n else 'never'))
    for p,t in take.items(): print(s,p,t,'NO END SAID'); E['no end said']+=1
print(E)
