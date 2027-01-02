import re,sys,glob
seed,name,tick,n=sys.argv[1],sys.argv[2],int(sys.argv[3]),int(sys.argv[4])
f=glob.glob(f'/tmp/claude-0/s/972100221791/scratchpad/c13/*-{seed}-console.txt')[0]
L=open(f,errors='replace').read().split('\n')
i=next(i for i,l in enumerate(L) if re.search(rf'\b{name} died at .*\(tick {tick}',l))
out=[]; k=i
while k>0 and len(out)<n:
    l=L[k]
    if re.search(rf'\b{name}\b',l) and not re.search('asked again|out of its sight|F-22c135j|sees |memory forgotten|picked up|replay',l):
        out.append(f"{k} "+re.sub(r'^\[([\d:]+)\].*?INFO\]:? ?(\(\w+\) )?',r'\1 ',l)[:int(sys.argv[5]) if len(sys.argv)>5 else 300])
    k-=1
print('\n'.join(reversed(out)))
