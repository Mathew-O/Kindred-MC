import gzip,re,glob,os,sys,collections,xml.etree.ElementTree as E
ROOT='/home/user/pn11/companion-server-adapter/src/corpus'
fl="diag-factions303-079bdc2-303-sol-102920 diag-holepit-079bdc2-31102026-sol-126580 diag-holepit-079bdc2-404-echo-72860 e40a14-80b7150-8675309-kindred-124229 e40a16-922f4fd-101-echo-57638 e40a17-7bc5b42-303-kindred-121775 e40a20-79a9aad-8675309-kindred-109060 e40c14-7e487ea-707-echo-257523 factions-e40a16seeds-b7b4bec-707-kindred-88286".split()
P=re.compile(r'(soul_sand|farmland|dirt_path|minecraft:mud(?=["{,])|honey_block|minecraft:chest|trapped_chest|ender_chest|cactus|layers[:=]"?8)')
st={}
for r,_,fs in os.walk(ROOT):
    for f in fs:
        if f.endswith(('.snbt.gz','.snbt')): st[f.split('.snbt')[0]]=os.path.join(r,f)
print('structures',len(st))
def kinds(n):
    p=st.get(n)
    if not p: return None
    t=(gzip.open(p,'rt',errors='replace') if p.endswith('.gz') else open(p,errors='replace')).read()
    c=collections.Counter(P.findall(t)); return dict(c)
print('== flagged')
for n in fl: print(n,kinds(n))
def lava(side):
    D=collections.defaultdict(list)
    for f in sorted(glob.glob(f'paired-run-{side}-*/results-?.xml')):
        for c in E.parse(f).getroot().iter('testcase'):
            x=c.find('failure'); x=x if x is not None else c.find('error')
            if x is None: continue
            m=(x.get('message') or '')+(x.text or '')
            D[(c.get('name') or c.get('classname')).replace('corpus.','')].append(m[:0])
    return D
# lava deaths by log
def bylog(side):
    C=collections.Counter()
    for f in sorted(glob.glob(f'paired-run-{side}-*/*.log.gz')):
        cur={}
        for l in gzip.open(f,'rt',errors='replace'):
            m=re.search(r' (R[0-9a-f]{5,8}_\d+) died at [^:]*: (.*?) \(tick',l)
            if m and re.search('lava|floor was|danger zone',m[2]): C[m[1]]+=1
    return C
B,M=bylog('branch'),bylog('main'); print('lava/magma deaths by body, branch',sum(B.values()),'main',sum(M.values()))
for b in sorted(set(B)|set(M),key=lambda b:M[b]-B[b]): 
    if B[b]!=M[b]: print(b,'b',B[b],'m',M[b])
