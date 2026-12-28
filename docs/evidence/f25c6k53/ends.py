"""ends.py GAMES BATCH: ways ended for no walk to a cell of theirs: which cell was asked, how far the way's own far end lay, under the sky or not, and what followed"""
import sys,re,glob,collections
sys.dont_write_bytecode=True; sys.path.insert(0,__file__.rsplit('/',1)[0]+'/../f25c6k50')
from facts import read
I=lambda s:tuple(int(v) for v in s.split(', '))
D=lambda a,b:sum((p-q)**2 for p,q in zip(a,b))**.5
tot=collections.Counter()
for f in sorted(glob.glob(f'{sys.argv[1]}/{sys.argv[2]}/*/*/console.txt')):
    s=f.split('/')[-2]; L,tick=read(f); far={}; take={}; thr=collections.defaultdict(list)
    for i,x in enumerate(L):
        m=re.match(r'(\w+) steps through the portal from overworld',x)
        if m: thr[m[1]].append(tick(i))
    for i,x in enumerate(L):
        m=re.match(r'F-25c6k50: (\w+) keeps the way it (came|left) by to its portal at (.*?): (\d+) steps .*?, from (.*?) \(',x)
        if m: far[m[1],m[2],m[3]]=I(m[5])
        m=re.match(r'F-25c6k50: (\w+) at (.*?) takes the way it (came|left) by to its portal at (.*?): (\d+) off at (.*?), (\d+) steps',x)
        if m: take[m[1]]=(tick(i),I(m[2]),m[3],m[4],I(m[6]))
        m=re.match(r'F-25c6k50: (\w+) at (.*?): its own way to its portal ends, no walk to it at (.*?) \(tick',x)
        if m and m[1] in take:
            t=take[m[1]]; P=I(t[3]); c=[(D(I(k[2]),P),v) for k,v in far.items() if k[0]==m[1] and k[1]==t[2]]; e=min(c)[1]
            asked=t[4]==e or I(m[3])==e; d=D(t[1],e); kind='far end asked' if asked else 'far end not asked, within 64' if d<=64 else 'not asked, 64 to 128' if d<=128 else 'not asked, farther'
            n=next((u-tick(i) for u in thr[m[1]] if u>tick(i)),None)
            print(s,m[1],t[0],t[2],'at',t[1],'entry',t[4],'last asked',I(m[3]),'far end',e,'%.0f off'%d,'|',kind,'| took',tick(i)-t[0],'| through',n); tot[kind]+=1
print(tot)
