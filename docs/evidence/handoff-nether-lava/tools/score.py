import sys,re,glob,collections
c=collections.Counter()
for f in sorted(glob.glob(sys.argv[1])):
    for l in open(f,errors='replace'):
        m=re.search(r'Magma cube \((\w+)\): died (\w+), (\d+) ticks in lava.*?fights begun (\d+) \((\d+) on a cube.*?cubes killed (\d+)',l)
        if not m: continue
        n,d,lv,fb,ch,k=m.groups()
        why=[]
        if d=='true': why.append('died')
        if lv!='0': why.append('lava')
        if n=='Cubesplit' and ch!='0': why.append('chased')
        if n=='Cubefull' and k=='0': why.append('nokill')
        c[(n,'FAIL '+','.join(why) if why else 'pass')]+=1
for k,v in sorted(c.items()): print(v,*k)
