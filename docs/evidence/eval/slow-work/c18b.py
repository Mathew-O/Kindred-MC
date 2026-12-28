import sys
from slow2 import *
import math
def show(s,p,a,b,n=26,b_='c18'):
    L,r=lines(b_,s); print(f'\n=== {s} {p} {a}-{b}'); last=None;c=0;st=None;k=0
    for t,x in L:
        if not a<=t<=b or not (x.startswith(p+' ') ) or re.search('asked again|picked up|memory forgotten|record written|way up|native_[a-z]+ COMPLETED',x): continue
        y=re.sub(r'-?\d+','#',x)[:60]
        if y==last: c+=1; continue
        if last and k<n: print(f'  x{c}',st); k+=1
        last=y;c=1;st=f'{round(t)} {x[:215]}'
for a in sys.argv[1:]:
    s,p,t,n=a.split(','); show(s,p,int(t),int(t)+3600,int(n))
