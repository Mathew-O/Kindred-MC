"""The eight at the cast: when the bag was empty and the bar under 18 at that work, was it day, how deep, how well, was the site chosen, and how long till the trouble. when.py"""
import sys; sys.argv=['x','0','0']
exec(open(__file__.rsplit('/',1)[0]+'/tl.py').read().split("if __name__")[0])
for i in (0,1,4,11,15,18,19,20):
    d=D[i]; O=own(d); T=int(d['tick']); st=T-int(d['ticks_of_trouble']); bag=bar=h=None; y=None; cast=False; first=None; ok=0; last=None; site=None; tot=0; labels=collections.Counter()
    for t,l in O:
        if t>st: break
        if last and cast and bag==0 and bar is not None and bar<18:
            dt=min(t-last,1200); tot+=dt
            if first is None: first=(t,y,h,bar,t%24000)
            if (h or 0)>=12 and t%24000<11000: ok+=dt
        last=t
        m=re.match(d['player']+r' food in the bag: (\d+) points',l)
        if m: bag=int(m[1])
        v=food(l); bar=v if v is not None else bar
        v=hp(l); h=v if v is not None else h
        m=re.match(d['player']+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if m:
            y=int(m[2])
            if not re.search('fight back|outmatched|light the way|inventory full|heal before|hurt and out|shelter|out of the water|stuck in|no way on|no progress',m[4]): cast='Cast the portal frame' in m[4]
            if cast: labels[re.sub(r'-?\d+','#',m[4].split(' - ')[-1])[:34]]+=1
        if 'frame site' in l.lower() or 'casts its frame' in l: site=t
    print(i,d['batch'],d['seed'],d['player'],'first at',None if not first else 'Y %s, health %s, bar %s, day-tick %s, %.1f min before the trouble'%(first[1],first[2],first[3],first[4],(st-first[0])/1200),'| such time %.1f min, by day at 12 health or more %.1f'%(tot/1200,ok/1200),'| site',site,labels.most_common(3))
print(collections.Counter((re.search(r'tick \d+, (\w+), (under \w+(?: \w+)?)',own(d)[-1][1] if ' died at' in own(d)[-1][1] else next(l for t,l in reversed(own(d)) if ' died at' in l)).groups()) for d in D))
print('Y<50',sum(int(d['y'])<50 for d in D),'armour 0',sum(d['armour']=='0' for d in D),'no shield',sum(d['shield']!='yes' for d in D),'bag 0',sum(d['eats_in_bag']=='0' for d in D))
