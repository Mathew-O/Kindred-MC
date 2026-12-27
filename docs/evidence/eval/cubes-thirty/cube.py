import sys,re,json,glob,collections,os,bisect,statistics as st
sys.argv=['x','.']+sys.argv[1:]; sys.path.insert(0,'.')
from tl import load
SEEDS=('101','202','20261030','303','31102026','404','505','606','707','8675309'); PL=('Kindred','Sol','Echo'); CUBE=('magma_cube','slime')
SEAL=re.compile('cobblestone|cobbled_deepslate|dirt|stone|granite|diorite|andesite|tuff|netherrack|blackstone|basalt|.*_planks|deepslate|end_stone|sandstone|calcite')
def world(b,s):
  """per player: events (t, kind, value): H health, D nearest cube (or None far), O others near, L lava, G ground, S surplus, X death"""
  L,tick=load('d',b,s); E={p:[] for p in PL}
  names={x['uuid']:x['name'] for x in json.load(open(f'../a/{b}/{s}/{s}/usercache.json'))}
  for f in glob.glob(f'../enc/{b}/{s}/*/*.jsonl'):
    q=f.split('/')[-2]; p=names.get(q)
    if not p: continue
    for l in open(f):
      if not l.startswith('{"tick"'): continue
      j=json.loads(l); t=j['tick']; me=j['self']; cu=[x['distance'] for x in j['seen'] if x['type'] in CUBE]; ot=[(x['type'],round(x['distance'],1)) for x in j['seen'] if x['type'] not in CUBE and x['afterMe'] and x['distance']<8]
      E[p].append((t,'H',me['health'],'f'))
      E[p].append((t,'D',min(cu) if cu else 99,'f'))
      if cu: E[p].append((t,'K',min(cu),'f'))
      E[p].append((t,'G',me['onGround'],'f'))
      if ot: E[p].append((t,'O',ot,'f'))
  for i,l in enumerate(L):
    m=re.match(r'(?:F-[\w]+: )?(Kindred|Sol|Echo)\b',l)
    if not m: continue
    p=m[1]; t=tick(i); e=E[p]
    h=re.search(r'health ([\d.]+)',l) or re.search(r'on ([\d.]+) health',l) or re.search(r'\(([\d.]+) health',l)
    if h and 'died' not in l: e.append((t,'H',float(h[1]),l[:60]))
    d=re.search(r'(?:sees|drop held:) (\w+) ([\d.]+) off',l)
    if d: e.append((t,'D' if d[1] in CUBE else 'O',float(d[2]) if d[1] in CUBE else [(d[1],float(d[2]))],l[:60]))
    if d and d[1] in CUBE: e.append((t,'K',float(d[2]),''))
    if 'hurt fast' in l and re.search(r'by [^;]*(magma_cube|slime)',l): e.append((t,'K',1.0,''))
    if 'hurt fast' in l and re.search(r'by [^;]*(magma_cube|slime)',l): e.append((t,'D',1.0,'hit'))
    w=re.search(r'mobs within 8 (\{.*?\}|none)',l)
    if w:
      if not re.search('magma_cube|slime',w[1]): e.append((t,'D',9.0,'none within 8'))
      o=[x for x in re.findall(r'(\w+)=\d',w[1]) if x not in CUBE]
      if o: e.append((t,'O',[(x,8) for x in o],'w8'))
    g=re.search(r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
    if g:
      e.append((t,'P',tuple(map(int,g.group(1,2,3))),g[4]))
      if 'Drop surplus' in g[4]: e.append((t,'D',6.1,'surplus begun')); e.append((t,'S',g[4],i))
      if re.search('(Fight|Back off from|Take cover from|Run from|Close in on) (magma_cube|slime)',g[4]): e.append((t,'C',g[4],''))
    if re.search(r'in lava at|native_lava_escape|swim in lava|out of the lava|alight',l): e.append((t,'L',l[:80],''))
    if ' died at' in l:
      q=re.search(r'\(tick (\d+)',l); e.append((int(q[1]),'X',l,''))
  for p in PL: E[p].sort(key=lambda x:(x[0],x[1]=='X'))
  return E
def t10(H,end):
  """first tick from which health is 10 or less, and stays under 12 to end"""
  a=None
  for t,h in H:
    if t>end: break
    if h>=12: a=None
    elif h<=10 and a is None: a=t
  return a
def stretch(ev,a,end):
  D=[(t,v,s) for t,k,v,s in ev if k=='D' and a<=t<=end]; near=[a]+[t for t,v,_ in D if v<=4]+[end]
  best=(0,a,a);shown=(0,a,a)
  for x,y in zip(near,near[1:]):
    if y-x>best[0]: best=(y-x,x,y)
    far=[t for t,v,_ in D if x<=t<=y and v>4]
    if far and far[-1]-far[0]>shown[0]: shown=(far[-1]-far[0],far[0],far[-1])
  return best,shown
def at(ev,k,t):
  v=None
  for x in ev:
    if x[0]>t: break
    if x[1]==k: v=x[2]
  return v
def pack(b,s,p,T):
  f=f'a/{b}/{s}/{s}/replays/world/{p}-{T}/replay.json'
  if not os.path.exists(f): return None
  j=json.load(open(f)); return sum(e['stack'].get('count',1) for e in j['inventory'] if SEAL.fullmatch(e['stack']['id'][10:]))
