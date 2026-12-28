# The cuts in CI job logs (F-22c275): one file a gametests job in cuts/, its console lines; run beside it.
import glob,re,collections
C=collections.Counter()
for f in glob.glob('cuts/*'):
    t=open(f,errors='replace').read()
    for n in('Tablenone','Tablealong'):
        if 'Table along fixture '+n in t: C[n,'cut' if re.search(n+r' native_\w+ CANCELLED: STAGED',t) else 'none']+=1
    if 'POOL Roofed' in t: C['Roofed','cut' if re.search(r'Roofed native_\w+ CANCELLED: Put along',t) else 'none']+=1
    if 'F-25c4et Spent' in t: C['Spent','cut' if "swim's time gone" in t else 'none']+=1
    for l in t.split('\n'):
        if 'Unarmed-held fixture' in l: C['Unarmed','cut' if 'skeleton come on' in t else 'none','dig ran on' if 'Take cover from spider [native_break' in l else 'no dig']+=1
for k,v in sorted(C.items()): print(k,v)
print(len(glob.glob('cuts/*')))
