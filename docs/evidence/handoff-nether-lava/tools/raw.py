import sys,re,glob
from ep import load
a,s,p,T,x,y=sys.argv[1],sys.argv[2],sys.argv[3],*map(int,sys.argv[4:7])
L,tick=load(glob.glob(f'z{a}/{s}/*/console.txt')[0])
for i,l in enumerate(L):
    if p in l[:40] and x<=tick(i)-T<=y and not re.search('asked again|food floor|record written|food in the bag|searches on|lava checks|route toward|leaves [0-9]|replay',l): print(tick(i)-T,l[:int(sys.argv[7]) if len(sys.argv)>7 else 420])
