"""DIAGNOSIS ONLY (F-25c6v3), never for the players' code: the Nether's ground round every searching place, made offline from the seed.
terrain.py SERVER_JAR ROWS.json STEPS.json WORKDIR SEED ...   writes WORKDIR/SEED.bin (one byte a block, see Ground.java) and WORKDIR/SEED.txt (every 100th searching tick), and WORKDIR/meta.json."""
import collections, json, math, os, re, struct, subprocess, sys, threading, time
sys.dont_write_bytecode=True
sys.path[:0]=[os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../../../tools/corpus')]; import boxdump
JAR,ROWS,STEPS,B=sys.argv[1:5]; B=B.rstrip('/')+'/'; SEEDS=sys.argv[5:]

def chunks():
  D=json.load(open(STEPS)); C=collections.defaultdict(set)
  for d in D:
    for p in(d[6],d[7]):
      cx,cz=p[0]>>4,p[2]>>4
      for a in range(-4,5):
        for b in range(-4,5): C[d[1]].add((cx+a,cz+b))
  for s,v in C.items():
    xs=[c[0] for c in v]; zs=[c[1] for c in v]; print(s,len(v),min(xs),max(xs),min(zs),max(zs))
  json.dump({s:sorted(v) for s,v in C.items()},open(B+'chunks.json','w'))


def make():
  C=json.load(open(B+'chunks.json'))
  def full(d,c):
    try: k=boxdump.chunk(d+'/world/DIM-1/region',*c)
    except (OSError,Exception): return False
    return bool(k) and k.get('Status','').endswith('full')
  for s in SEEDS:
    d=B+s; os.makedirs(d,exist_ok=True); open(d+'/eula.txt','w').write('eula=true\n')
    open(d+'/server.properties','w').write('level-seed=%s\nserver-ip=127.0.0.1\nserver-port=%d\nonline-mode=false\nview-distance=2\nsimulation-distance=2\nmax-tick-time=-1\nspawn-monsters=false\n'%(s,25801+int(s)%97))
    p=subprocess.Popen(['java','-Xmx3G','-jar',JAR,'nogui'],cwd=d,stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True,bufsize=1)
    up=threading.Event()
    def rd():
      for l in p.stdout:
        if 'Done (' in l: up.set()
    threading.Thread(target=rd,daemon=True).start(); up.wait(300)
    say=lambda c:(p.stdin.write(c+'\n'),p.stdin.flush())
    say('gamerule randomTickSpeed 0'); say('gamerule doFireTick false')
    todo=[tuple(c) for c in C[s]]; t=time.time()
    while todo and time.time()-t<900:
      part=todo[:300]
      for x,z in part: say('execute in minecraft:the_nether run forceload add %d %d'%(x*16,z*16))
      for i in range(30):
        time.sleep(4); say('save-all flush'); time.sleep(2)
        left=[c for c in part if not full(d,c)]
        if not left: break
      say('execute in minecraft:the_nether run forceload remove all'); todo=left+todo[300:] if left else todo[300:]
    say('stop'); p.wait(120); print(s,len(C[s]),'missing',len(todo),round(time.time()-t),'s',flush=True)


def pack():
  C=json.load(open(B+'chunks.json')); names=collections.Counter()
  THIN={'crimson_fungus','warped_fungus','crimson_roots','warped_roots','nether_sprouts','weeping_vines','weeping_vines_plant','twisting_vines','twisting_vines_plant','brown_mushroom','red_mushroom','torch','redstone_torch','wall_torch','nether_wart'}
  def cls(n):
    n=n.split(':')[-1]; names[n]+=1
    if n in('air','cave_air','void_air'): return 0
    if n=='lava': return 2
    if n=='water': return 3
    if n=='magma_block': return 4
    if n in('fire','soul_fire'): return 5
    if n in THIN: return 6
    if n=='soul_sand': return 7
    return 1
  for s in SEEDS:
    out=[]; miss=0
    for cx,cz in C[s]:
      k=None
      try: k=boxdump.chunk(B+s+'/world/DIM-1/region',cx,cz)
      except OSError: pass
      if not k: miss+=1; continue
      b=bytearray(32768)
      for sec in k['sections']:
        y=sec['Y']
        if not 0<=y<8 or 'block_states' not in sec: continue
        bs=sec['block_states']; pal=[cls(p['Name']) for p in bs['palette']]; data=bs.get('data'); base=y<<12
        if not data:
          b[base:base+4096]=bytes([pal[0]])*4096; continue
        bits=max(4,(len(pal)-1).bit_length()); per=64//bits; m=(1<<bits)-1; i=0
        for v in data:
          v&=(1<<64)-1
          for _ in range(per):
            if i<4096: b[base+i]=pal[v&m]; v>>=bits; i+=1
      out.append(struct.pack('>ii',cx,cz)+bytes(b))
    open(B+'%s.bin'%s,'wb').write(struct.pack('>i',len(out))+b''.join(out)); print(s,len(out),'missing',miss)
  print([n for n,_ in names.most_common()])


def samples():
  D=json.load(open(STEPS)); R={(r['batch'],r['seed'],r['player'],r['began']):r for r in json.load(open(ROWS)) if not r['short']}
  DIR={'north':(0,-1),'east':(1,0),'south':(0,1),'west':(-1,0)}; EVERY=100
  P=collections.defaultdict(list); out=collections.defaultdict(list); meta={}
  for d in D: P[tuple(d[:4])].append(d)
  i=0
  for k,v in P.items():
    port=R[k]['portal'].split(); acc=EVERY//2; key='/'.join(map(str,k)); pts=sorted((u,p) for u,p in R[k]['path'])
    j=0
    for d in v:
      while j<len(pts) and pts[j][0]+k[3]<=d[4]: out[k[1]].append('P|%s|%d|%d|%d'%(key,*pts[j][1])); j+=1
      acc+=d[5]-d[4]
      while acc>=EVERY:
        acc-=EVERY; h=re.search(r'\b(north|east|south|west)\b',d[10]); h=h[1] if h else 'north'; i+=1
        out[k[1]].append('S|%d|%d|%d|%d|%d|%d|%s|%s'%(i,*d[6],*DIR[h],port[0],port[2])); meta[i]=(key,k[1],d[8],d[9],d[4],d[6])
  for s,l in out.items(): open(B+'%s.txt'%s,'w').write('\n'.join(l)+'\n')
  json.dump(meta,open(B+'meta.json','w')); print(len(meta),collections.Counter(m[2] for m in meta.values()))


for step in (chunks, make, pack, samples): step()
