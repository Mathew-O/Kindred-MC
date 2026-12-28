# Overworld deaths whose way out of the water ("Get out of the water: to dry ground") was cancelled for a fight
# ("A hostile mob is attacking; fight back first") three times or more in its last life (6,000 console lines at most).
# Run in this folder: python3 water.py <e40c18 run> <e40c19 run>, each <run>/<seed>/console.txt.
import sys,re,csv
def look(d,seed,nm,T):
    L=open(f"{d}/{seed}/console.txt",errors='replace').read().split('\n')
    di=next(i for i,l in enumerate(L) if f"]: {nm} died at" in l and f"(tick {T}," in l)
    prev=max([i for i in range(di) if f"]: {nm} died at" in L[i]],default=0)
    W=[l for l in L[max(prev,di-6000):di+1] if re.search(rf"\b{nm}\b",l[:100])]
    canc=sum('CANCELLED: A hostile mob is attacking; fight back first [Get out of the water' in l for l in W)
    out=sum('COMPLETED [Get out of the water' in l for l in W)
    return canc,out
for b,d,f in (('e40c18',sys.argv[1],'e40c18-deaths.csv'),('e40c19',sys.argv[2],'e40c19-deaths.csv')):
    n=nob=0
    for r in csv.DictReader(open(f)):
        if r['world']!='Overworld': continue
        c,o=look(d,r['seed'],r['player'],r['tick'])
        if c>=3:
            n+=1; nob+=not r['reached_by'] and not r['planned'].strip()
            print(b,r['seed'],r['player'],r['tick'],r['death'],'| cancelled',c,'got out',o,'| health',r['health_as_it_began'],'food',r['food_then'],'|',r['reached_by'],r['planned'])
    print(b,'deaths',n,'no row',nob)
