import csv,re,random,sys,collections
sys.path.insert(0,sys.argv[1]); from tl import load
B=('c72','c73','c74'); SEEDS=('101','202','20261030','303','31102026','404','505','606','707','8675309'); UP=re.compile('Climb|own way back|to the wall')
R=list(csv.DictReader(open('z.csv')))
def test(name,c):
    V=[[sum(1 for r in R if r['batch']==b and r['seed']==s and c(r)) for b in B] for s in SEEDS]; o=[sum(v[k] for v in V) for k in range(3)]; g=random.Random(1);n=100000;h=0;a=0
    for _ in range(n):
        x=[0]*3
        for v in V:
            w=v[:];g.shuffle(w)
            for k in range(3):x[k]+=w[k]
        h+=x[2]>=o[2];a+=max(x)>=o[2]
    print(name,o,'games',[sum(v[k]>0 for v in V) for k in range(3)],'c74 this high',h/n,'any',a/n,'by game c74',[v[2] for v in V])
hung=lambda r:'hurt and out of food' in r['errand']; up=lambda r:bool(UP.search(r['errand']))
test('climb',up);test('not climb',lambda r:not up(r));test('hungry',hung);test('not hungry',lambda r:not hung(r));test('hungry or climb',lambda r:hung(r) or up(r)); test('climb, not hungry',lambda r:up(r) and not hung(r))
test('multi under cover',lambda r:int(r['near'])>=2 and 'cover' in r['cover']);test('the rest',lambda r:not(int(r['near'])>=2 and 'cover' in r['cover']))
# every death on a climb, any killer, and what the climb's steps are, batch by batch
for b in B:
    d=collections.Counter();st=collections.Counter()
    for s in SEEDS:
        L,_=load('d',b,s);e={}
        for l in L:
            m=re.match(r'(Kindred|Sol|Echo) goal at -?\d+ -?\d+ -?\d+: (.*)',l)
            if m:
                if not re.search('fight back|Take cover|[Bb]ack off|outmatched|Run from',m[2]): e[m[1]]=m[2]
                if UP.search(m[2]): st[re.sub(r'-?\d+','#',re.sub(r' \(tried.*','',m[2].split(' - ')[-1]))[:60]]+=1
            m=re.match(r'(Kindred|Sol|Echo) died at.*?: (.*?) \(tick',l)
            if m and UP.search(e.get(m[1],'')): d[re.sub(r'^\w+ (was )?','',m[2])[:24]]+=1
    print(b,sum(d.values()),dict(d)); print('   ',st.most_common(9))
