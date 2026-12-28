# The last lines of one death: python3 last.py <run> <seed> <player> <tick> <lines>.
import sys,re
d,seed,nm,T,n=sys.argv[1],sys.argv[2],sys.argv[3],sys.argv[4],int(sys.argv[5])
L=open(f"{d}/{seed}/console.txt",errors='replace').read().split('\n')
di=next(i for i,l in enumerate(L) if f"]: {nm} died at" in l and f"(tick {T}," in l)
W=[l for l in L[max(0,di-4000):di+1] if re.search(rf"\b{nm}\b",l[:100]) and 'asked again' not in l and 'picked up' not in l]
for l in W[-n:]: print(l[11:250].replace('[Server thread/INFO]: ',''))
