import gzip,re,sys,glob
DEATH=re.compile(r'\]: (\w+) died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+), (day|night), ([^,]+), hunger (\d+), armour (\d+), holding ([^,]+), ([^;]+); doing "(.*?)" in "(.*?)"')
DIM=re.compile(r'(\w+)\b.*? in (the_nether|overworld|the_end)\b')
for f in sorted(glob.glob('e40c11-*-console.txt.gz')):
    s=f.split('-')[2]
    L=gzip.open(f,'rt',errors='replace').read().split('\n')
    for i,l in enumerate(L):
        m=DEATH.search(l)
        if not m: continue
        p=m[1]; dim='?'
        for k in range(i-1,max(0,i-20000),-1):
            if p in L[k]:
                d=re.search(r' in (the_nether|overworld|the_end)\b',L[k]) or re.search(r'dimension[= ](minecraft:)?(the_nether|overworld|the_end)',L[k])
                if d: dim=d.group(d.lastindex); break
        print(s,i,p,m[6],dim,'|',m[5],'|',m[10],m[11],'|',m[13],'|',m[14][:90],'|',m[2],m[3],m[4])
