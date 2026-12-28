"""veto.py <folder with the ten games>. Every pillar by hand in e40c20 that landed: what the player dug or did next. The block over its head up there dug, or open: the veto would have let it.
Another cell dug, or nothing dug for a minute of play: the veto may have stopped it (a console cannot say why it was not dug)."""
import re,glob,collections,sys
R=collections.Counter();odd=[];lines=0
G=re.compile(r'^\[(\S+)\].*INFO\]: (\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
def end(k,o,w,seed,g=''):
    R[k]+=1
    if k not in('dug next','pillar again, open over it'):odd.append((seed,w,o,k,g[-110:]))
for f in sorted(glob.glob(sys.argv[1]+'/e40-seed-*/*/latest.log')):
    seed=f.split('/')[-2];last={};up={}
    for l in open(f,errors='replace'):
        if 'F-25c4hg' in l and 'climbs by hand on its own blocks' in l:lines+=1
        m=G.search(l)
        if not m:continue
        w=m[2];p=tuple(map(int,m.group(3,4,5)));g=m[6];o=up.get(w)
        if o:
            c=re.search(r'clear (-?\d+), (-?\d+), (-?\d+)',g);n=(o[0],o[1]+3,o[2])
            if c:end('dug next' if tuple(map(int,c.groups()))==n else 'another cell dug',o,w,seed,g);up.pop(w)
            elif 'pillar up' in g and p[1]>o[1]:end('pillar again, open over it',o,w,seed);up.pop(w)
            elif max(abs(p[0]-o[0]),abs(p[2]-o[2]))>3 or abs(p[1]-o[1])>3:end('walked off',o,w,seed,g);up.pop(w)
        q=last.get(w)
        if q and p[1]>q[1] and p[0]==q[0] and p[2]==q[2]:
            if w not in up and not re.search('clear .*%d, %d, %d'%(q[0],q[1]+3,q[2]),g) and 'pillar up' not in g:up[w]=q
            else:
                c=re.search(r'clear (-?\d+), (-?\d+), (-?\d+)',g)
                if w not in up:end('dug next' if c else 'pillar again, open over it',q,w,seed)
            last.pop(w)
        elif q and 'pillar up by hand' not in g:last.pop(w)
        if 'pillar up by hand' in g:last[w]=p
    for w,o in up.items():end('nothing to the end',o,w,seed)
print('climb lines',lines,'pillars',sum(R.values()),dict(R))
for o in odd:print(*o)
