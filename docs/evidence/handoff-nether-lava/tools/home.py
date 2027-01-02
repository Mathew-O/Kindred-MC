# The way home for food, for each hurt-and-unfed death: when it last crossed, food then, last meal, when health and food first ruled out healing, when it turned for home, how far
import re,glob,sys
from ep import load
D='''c19 202 Echo 221392;c19 404 Echo 134986;c19 404 Sol 256929;c20 404 Kindred 205023;c20 404 Sol 275452;c20 505 Kindred 185342;c20 606 Echo 116203;c20 20261030 Sol 227959;c20 8675309 Sol 142605;c20 8675309 Echo 118688;c19 8675309 Kindred 119068;c18 8675309 Kindred 260534;c20 31102026 Kindred 180567'''
C={}
for a in D.split(';'):
    b,s,p,t=a.split();t=int(t)
    if (b,s) not in C: C[b,s]=load(glob.glob(f'z{b}/{s}/*/console.txt')[0])
    L,tick=C[b,s]; e=next(i for i,l in enumerate(L) if l.startswith(p+' died at') and f'(tick {t}' in l)
    bag=eat=cross=home=None; meals=0; low=[]
    for i in range(e,0,-1):
        l=L[i]; 
        if p not in l[:60]: continue
        T=tick(i)-t
        if re.search(p+' died at',l) and i<e: break
        if home is None and False: pass
        if 'Back through the portal for food' in l and 'goal at' in l:
            home=T if home is None or home-T<1500 else home; 
        if cross is None and re.search('food in the bag',l): bag=(T,re.search(r'bag: (.*?) \(',l)[1] if 'bag:' in l else l[:90]); 
        if 'native_eat COMPLETED' in l and cross is None: meals+=1; eat=eat or T
        if re.search(r'(entered|through|arriv|crosses|crossed).{0,40}(nether|portal)',l,re.I) and 'goal at' not in l and 'native_' not in l and cross is None: cross=(T,l[:110])
        q=re.search(r'low and can.t heal: health ([\d.]+), food (\d+), to eat (\d+), portal (\d+)',l)
        if q and (cross is None): low.append((T,)+q.groups())
        if bag and cross: break
    print(b,s,p,t,'\n   bag',bag,'| cross',cross,'| last meal',eat,'meals since',meals,'| home goal run from',home,'| low spells (last first)',low[:4])
