# e40c21's two re-reads: F-25c6p24 A (treed minutes with a baby hoglin, now said in the line; perch deaths, a death within
# 600 ticks of a spell's end) and F-25c4ia (hazard spells over 600 ticks). Run in the folder holding e40-seed-*/.
import re,glob
tot=0;baby=0;spells=0;bs=0;deaths=[];haz=[]
for c in sorted(glob.glob('e40-seed-*/*/console.txt')):
    seed=c.split('/')[0].split('-')[2]
    L=open(c,errors='replace').read().split('\n'); tick={}; open_={}; ends=[]; died=[]
    for l in L:
        m=re.search(r"\]: (?:F-\w+: )?(\w+) .*?(?:\(tick (\d+)\)|at tick (\d+))",l)
        if m: tick[m[1]]=int(m[2] or m[3])
        s=re.search(r"\]: (\w+) treed spell at .* in the_\w+: (.*)",l)
        if s and s[1] not in open_: open_[s[1]]=['baby hoglin' in s[2]]
        elif s and 'baby hoglin' in l: open_[s[1]][0]=True
        o=re.search(r"\]: (\w+) treed spell over at (-?\d+, -?\d+, -?\d+) after (\d+) ticks",l)
        if o:
            p=o[1]; b=(open_.pop(p,[False])[0]) or 'baby hoglin' in l
            spells+=1; tot+=int(o[3])
            if b: baby+=int(o[3]); bs+=1
            ends.append((p,tick.get(p,0),b))
        d=re.search(r"\]: (\w+) died at .*\(tick (\d+),",l)
        if d: died.append((d[1],int(d[2]),l.split(': ',2)[-1][:100]))
        h=re.search(r"\]: (\w+) hazard spell over at (.*?) after (\d+) ticks",l)
        if h and int(h[3])>600: haz.append((seed,h[1],h[2],int(h[3])))
    for p,t,dl in died:
        for q,e,b in ends:
            if q==p and 0<=t-e<=600: deaths.append((seed,p,t,'baby' if b else 'grown',dl)); break
print('spells',spells,'minutes',round(tot/1200,1),'baby spells',bs,'baby minutes',round(baby/1200,1),f'{100*baby/max(tot,1):.1f}%')
print('perch deaths (within 600 of a spell end):',len(deaths)); [print(' ',d) for d in deaths]
print('hazard spells over 600 ticks:',len(haz)); [print(' ',h) for h in haz]
