import sys, re, gzip, datetime
lg, sc, pl = sys.argv[1:4]
lines = gzip.open(lg,'rt',errors='replace').read().splitlines()
i0 = next(i for i,l in enumerate(lines) if f"Corpus scene {sc} placed" in l)
mine=[]; 
for l in lines[i0:i0+20000]:
    if pl in l or sc in l:
        mine.append(l)
        if f"{pl} died at" in l: break
t=lambda l: datetime.datetime.strptime(l[1:9],'%H:%M:%S')
end=t(mine[-1])
for l in mine:
    if (end-t(l)).total_seconds()<=10: print(l[:9], l[l.find(')',20)+2:][:300])
