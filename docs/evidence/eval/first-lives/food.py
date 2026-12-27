"""Each first life's end in the Overworld: how long its bag had been empty, its bar and health on the way down, and whether anything could have fed it."""
import sys; sys.argv=['x','0','0']
exec(open(__file__.rsplit('/',1)[0]+'/tl.py').read().split("if __name__")[0])
n=0
for i,d in enumerate(D):
    O=own(d); T=int(d['tick']); start=T-int(d['ticks_of_trouble'])
    bag=[(t,int(re.search(r'bag: (\d+) points',l)[1])) for t,l in O if 'food in the bag' in l]
    at=lambda t:([v for u,v in bag if u<=t] or [None])[-1]
    empt=None
    for u,v in bag:
        if v==0 and empt is None: empt=u
        if v>0: empt=None
    pos=[(t,int(m[2]),m[4]) for t,l in O for m in [re.search(r'goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)] if m]
    below=None
    for t,y,g in pos:
        if t>start: break
        if y<50 and below is None: below=t
        if y>=58: below=None
    H=[(t,hp(l)) for t,l in O if hp(l) is not None and t<=start+2]; F=[(t,food(l)) for t,l in O if food(l) is not None and t<=start+2]
    lo=None
    for t,h in H:
        if h<14 and lo is None: lo=t
        if h>=14: lo=None
    b18=None
    for t,f in F:
        if f<18 and b18 is None: b18=t
        if f>=18: b18=None
    fl=[l for t,l in O if below and below-3000<=t<=below+200 and 'food floor' in l]
    print(i,d['batch'],d['seed'],d['player'],T,'Y',d['y'],'| at start: bag',at(start),'empty for',None if empt is None else round((start-empt)/1200,1),'min | bar',F[-1][1] if F else None,'under 18 for',None if b18 is None else round((start-b18)/1200,1),'| hp',H[-1][1] if H else None,'under 14 for',None if lo is None else round((start-lo)/1200,1),'| below for',None if below is None else round((start-below)/1200,1),'bag as it went down',None if below is None else at(below),'|',[g for t,y,g in pos if t<=start and 'fight back' not in g][-1][:70] if pos else '')
