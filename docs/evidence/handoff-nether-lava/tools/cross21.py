# Each crossing into the Nether of thirty games: food held, food, health; how the trip ended (dead there, home) and after how long; and the hurt-and-unfed deaths' own
import re,glob,collections,csv,io,json
from ep import load,SEEDS
exec(open('perch.py').read().split("C={}")[0])
dead={(b,s,p,t):g for b,s,p,t,g in D}
HOME={x for x in '''c19 202 Echo 221392;c19 404 Echo 134986;c19 404 Sol 256929;c20 404 Kindred 205023;c20 404 Sol 275452;c20 505 Kindred 185342;c20 606 Echo 116203;c20 20261030 Sol 227959;c20 8675309 Sol 142605;c20 8675309 Echo 118688'''.split(';')}
T=[]
for b in('c18','c19','c20','c21'):
    for s in SEEDS:
        L,tick=load(glob.glob(f'z{b}/{s}/*/console.txt')[0]); open_={}
        for i,l in enumerate(L):
            m=re.match(r'(Kindred|Sol|Echo) steps through the portal from (\w+): food (\d+), saturation ([\d.]+), food held (.*?) \(F-25c6j\), health ([\d.]+)',l)
            if m:
                p=m[1]
                if m[2]=='overworld': open_[p]=dict(b=b,s=s,p=p,t=tick(i),food=int(m[3]),held=m[5],hp=float(m[6]),end='game end',meals=0)
                elif p in open_:
                    r=open_.pop(p); r['end']='home'; r['dt']=tick(i)-r['t']; r['hpend']=float(m[6]); T.append(r)
                continue
            m=re.match(r'(Kindred|Sol|Echo) died at .*\(tick (\d+)',l)
            if m and m[1] in open_:
                r=open_.pop(m[1]); t=int(m[2]); r['end']='dead'; r['dt']=t-r['t']; r['dead']=t; r['began']=dead.get((b,s,m[1],t),'(not in the list)'); r['home']=f'{b} {s} {m[1]} {t}' in HOME; T.append(r)
            m=re.match(r'(Kindred|Sol|Echo) native_eat COMPLETED',l)
            if m and m[1] in open_: open_[m[1]]['meals']+=1
        T+=open_.values()
json.dump(T,open('cross21.json','w'))
def pts(h): return 0 if h=='none' else 1
c=collections.Counter()
for r in T: c['none' if r['held']=='none' else 'some',r['end']]+=1
print(len(T),c)
for r in T:
    if r.get('home'): print({k:v for k,v in r.items() if k not in('home','began','end')})
print(collections.Counter(r['held'] for r in T).most_common(12))
print(sorted(r['dt'] for r in T if r['end']=='dead' and r['held']=='none'))
print('crossed none, dead, by group',collections.Counter(r['began'] for r in T if r['end']=='dead' and r['held']=='none'))
print('crossed some, dead, by group',collections.Counter(r['began'] for r in T if r['end']=='dead' and r['held']!='none'))
