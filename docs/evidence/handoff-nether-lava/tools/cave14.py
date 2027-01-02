# F-22c191: in e40c14's consoles, how often a player goes explore-the-cave -> branch mine -> ... >=4 returns within 1,200 ticks (60 s of game).
import re,glob,collections,sys
S='/tmp/claude-0/s/972100221791/scratchpad/c14/'
T=lambda s:sum(int(x)*k for x,k in zip(s.split(':'),(3600,60,1)))
tot=0; tw=0
for f in sorted(glob.glob(S+'*/*/console.txt')):
    seed=f.split('/')[-2]; ev=collections.defaultdict(list); tick=collections.defaultdict(list); day=0; last=0
    for l in open(f,errors='replace'):
        m=re.match(r'\[(\d\d:\d\d:\d\d)\] \[[^\]]*\]: (.*)',l)
        if not m: continue
        t=T(m[1])
        if t+day<last-3600: day+=86400
        t+=day; last=t; r=m[2]
        k=re.match(r'(\w+) native_\w+ (COMPLETED|FAILED\w*|CANCELL?ED) \[(.*?)\]',r)
        if k:
            n=k[3]; c='E' if n.startswith('Explore the cave') else 'B' if n.startswith('Branch mine') else 'O'
            ev[k[1]].append((t,c,n)); continue
        k=re.match(r'F-25c6j8: (\w+) asked again at tick (\d+)',r)
        if k: tick[k[1]].append((t,int(k[2])))
    for p,e in ev.items():
        # ticks a console second, from its own "asked again" lines
        tk=tick[p]; rate=(tk[-1][1]-tk[0][1])/max(1,tk[-1][0]-tk[0][0]) if len(tk)>1 else float('nan')
        w=1200/(rate if rate==rate else 20)
        s=[(t,c) for t,c,_ in e if c!='O']; turns=[]; seg=None
        for t,c in s:
            if c!=seg: turns.append((t,c)); seg=c
        # a return: B->E ; a spell is a chain of returns, any four inside w
        back=[t for t,c in turns if c=='E']; spells=[]
        i=0
        while i+4<len(back)+0:
            if back[i+4]-back[i]<=w:
                j=i+4
                while j+1<len(back) and back[j+1]-back[j-3]<=w: j+=1
                spells.append((back[i],back[j],j-i)); i=j+1
            else: i+=1
        ex=sum(1 for _,c,_ in e if c=='E'); br=sum(1 for _,c,_ in e if c=='B')
        # runs of cave walks with nothing dug or mined between: the red's own course
        run=best=0
        for _,c,_ in e:
            run=run+1 if c=='E' else 0; best=max(best,run)
        sec=sum(b-a for a,b,_ in spells)*(rate if rate==rate else 20)/20; tot+=sec
        print(f'{seed:9} {p:8} rate {rate:6.1f} t/s caves {ex:4} branch {br:5} turns {len(turns):4} spells {len(spells)} {sec:6.0f}s longest cave run {best} {spells[:3]}')
print('all spells, game seconds',round(tot))
