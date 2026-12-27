import sys,re,collections; sys.path[:0]=['wt-met/tools/eval','wt-met/docs/evidence/eval/e40c15']
import stuck_by_change as T, causes as C
from pathlib import Path
# F-25c6k33's rule on a console: walks "back the way it came" begun within 3 across, no higher, in 2,400 ticks, no pickaxe: held from the 2nd on
for r,s,w,a,b in (('gb80','8675309','Kindred',106240,288000),('ga80','505','Kindred',196040,288000),('gb80','505','Kindred',211280,281886)):
    p=T.players(Path(r)/s)[w]; G=[g for g in p.goals if a<=g[0]<=b]; beg=[]; held=None; prev=None; hold=[];n=0;npk=0
    for t,(x,y,z),g in G:
        if held:
            hx,hy,hz,since,hi,t0=held
            if y>hi: held[4]=y; held[3]=t
            if y>=hy+3 or t-held[3]>=1200 or max(abs(x-hx),abs(z-hz))>16: hold.append((round(t0),round(t),(hx,hy,hz),y-hy)); held=None; beg=[]
        c='back the way it came' in g
        if c and prev!='c':
            pick=C.Piece(p,t,min(t+600,b)).pick
            if pick: npk+=1
            else:
                n+=1
                m=[q for q in beg if t-q[3]<=2400 and y<=q[1] and max(abs(x-q[0]),abs(z-q[2]))<=3]
                if m and not held: held=[*m[0][:3],t,y,t]
                beg.append((x,y,z,t))
        prev='c' if c else 'o'
    print(r,s,'walks back begun, no pickaxe',n,'with',npk,'holds',len(hold),'ticks held',sum(h[1]-h[0] for h in hold)); print('  ',hold[:14])
