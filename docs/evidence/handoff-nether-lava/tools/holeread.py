import re,collections
T=collections.Counter(); H=[]
for x in 'abcdefghij':
    s=open(f'/tmp/claude-0/s/972100221791/scratchpad/runs/kho{x}1.log',errors='replace').read()
    for c in('STONE','IRON'):
        who=re.search(rf'CUBETRIAL {c} play (\d+) is (\w+):',s); n,w=who[1],who[2]
        B=re.findall(rf'CUBEBLOW {c} play {n} at (\d+): ([\d.]+) by (.*?), ([\d.]+) left, (\w+), ([\d.-]+) above its floor, (.*)',s)
        b=[(int(t),re.search(r'size (\d)',by) and int(re.search(r'size (\d)',by)[1]),re.search(r'feet ([\d.-]+)',by) and float(re.search(r'feet ([\d.-]+)',by)[1]),float(h),wh,g[:6]) for t,_,by,l,wh,h,g in B]
        big=[q for q in b if q[1] and q[1]>=2]; small=[q for q in b if q[1]==1]; H+=[q for q in big if q[4]!='out']
        e=re.search(rf'CUBEEND {c} play {n}: (.*)',s); d=re.search(rf'{w} died at .*?: (.*?) \(tick',s); l=re.search(rf'CUBELEFT {c} play {n} (.*)',s)
        A=re.findall(rf'CUBEAT {c} {n} (\d+) \S+ \S+ \S+ hp ([\d.]+) cubes (\d+)',s)
        res='DEAD' if d else e[1].split(' at')[0]; T[c,res]+=1; T['left']+=bool(l); T['struck by big/medium in hole']+=any(q[4]!='out' for q in big); T['so, on its feet']+=any(q[4]=='in' and q[3]<0.01 for q in big)
        print(c,n,res,(d[1][len(w):]+' at '+A[-1][0]) if d else e[1],'| big/medium blows',len(big),'in the air',sum(q[3]>=.01 for q in big),'small',len(small),'other',len(b)-len(big)-len(small),'| left',l and l[1],'| cubes at the end',A[-1][2],'| hp',A[-1][1])
print(T); print('blows by big/medium in the hole (size, its feet over, own height):',collections.Counter((q[1],q[2],q[3]) for q in H).most_common(30))
