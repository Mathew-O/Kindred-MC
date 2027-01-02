import pickle,re,math
res=pickle.load(open('crhop.pkl','rb')); INF=1e9
PASS=re.compile(r'air$|torch|grass$|fern|flower|sapling|dead_bush|vine|glow_lichen|carpet|snow$|rail|sign|dandelion|poppy|_tulip|bluet|orchid|cornflower|lily|rose|mushroom$|sugar_cane|roots|sprouts|hanging|spore|pressure|lever|button|redstone_wire|string|tripwire|azalea$|tall_|short_|seagrass|kelp|portal$|fire$|web')
def load(b):
    s=open(b[4]).read(); o=b[2]; W={}
    for x,y,z,n in re.findall(r'pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:([a-z_]+)',s): W[int(x)+o[0],int(y)+o[1],int(z)+o[2]]=n
    return W
def look(W,x,y,z,yaw,reach=3.7,width=.6):
    fl=math.floor
    lava=lambda c:W.get(c)=='lava'
    def ps(c): n=W.get(c); return n is None or bool(PASS.search(n)) or n=='water'
    clear=lambda c:ps(c) and ps((c[0],c[1]+1,c[2]))
    into=lambda x,y,z:lava((fl(x),y,fl(z))) or clear((fl(x),y,fl(z)))
    dn=lambda c,k:(c[0],c[1]-k,c[2])
    loaded=lambda c:c in W
    def under(c,first):
        if lava(c): return True
        if first and not clear(c): return False
        for k in range(1,5):
            if lava(dn(c,k)): return True
            if not ps(dn(c,k)) : return False
            if W.get(dn(c,k))=='water': return False
        return loaded(dn(c,4))
    def thrown(x,y,z):
        r0=math.radians(yaw); sx,sz=-math.sin(r0),math.cos(r0); fy=fl(y+.2); r=.6; st=.6
        while r<=reach+.01:
            nx,nz=x+sx*st,z+sz*st
            if not into(nx,fy,nz):
                ax,az=into(nx,fy,z),into(x,fy,nz)
                if not ax and not az: return False
                if ax: nz=z
                else: nx=x
            x,z=nx,nz
            if under((fl(x),fy,fl(z)),False): return True
            r+=.5; st=.5
        return False
    h=width/2-.02; near=width/2+.3
    for a in(-1,0,1):
        for b in(-1,0,1):
            if under((fl(x+a*near),fl(y+.2),fl(z+b*near)),True): return False
            for up in(0,1):
                if thrown(x+a*h,y+up,z+b*h): return False
    return True
def step(W,x,y,z,yaw):
    r=math.radians(yaw); c=(math.floor(x-math.sin(r)*.8),math.floor(y+.2),math.floor(z+math.cos(r)*.8)); n=W.get(c); return n is not None and not(PASS.search(n) or n in('water','lava'))
ref=st=0
for h,b in res:
    W=load(b); g,t,x,y,z,low,d,v,m=h; away=math.degrees(math.atan2(-(-m['dx']),-m['dz'])) if m.get('dx') is not None else math.degrees(math.atan2(-v[0],v[1]))
    turns=[0,35,-35,70,-70,105,-105,140,-140]; go=[(q,look(W,x,y,z,away+q),step(W,x,y,z,away+q)) for q in turns]
    first=math.degrees(math.atan2(-v[0],v[1])); ok=look(W,x,y,z,first); alt=[q for q,s,k in go if s or not k]
    ref+=not ok; st+=(not ok and not alt)
    print(g,t,'gap',abs(b[0]-t),'landed',low,'its hop','safe' if ok else 'REFUSED','other ways' if alt else 'STANDS')
print(len(res),'refused',ref,'would stand',st)
