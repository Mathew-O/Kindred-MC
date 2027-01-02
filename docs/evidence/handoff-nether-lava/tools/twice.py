# For each play of the fight cases: how often the ask for the fight was refused after the mob was put down, and whether the play was red.
import re,sys,glob,collections
P={'ArmsReach':'Armcreeper Armgap Armover Armshield Armsix Armzombie','EdgeStrike':'Edgecube Edgezombie','FightHop':'Creeperstep Pillarhop Portalhop Wallhop','NearFoe':'Nearalone Nearcreeper Nearcubes Nearedge Nearone Nearpiglin','OffTheDrop':'Closehop Stephop','TossLength':'Hogcost Hogopen Hogtoss Zedtoss','LavaFooting':'Ledge Frame Cubeopen Cubecost','ByItsToes':'Toeland Toeshut Toestair Toeblock Toeflat'}
C={n:c for c,ns in P.items() for n in ns.split()}
REJ=re.compile(r'\(Minecraft\) (Nothing to fight|Connect and resume a reconciled, idle native player|Native player unavailable)')
def plays(f):
    cur=None; out=[]
    for l in open(f,errors='replace'):
        m=re.search(r'Allocated (\w+) \(',l)
        if m: cur=None
        if m and m[1] in C: cur=dict(n=m[1],rej=0,why=collections.Counter(),open=True,near=0,died=False); out.append(cur); continue
        if not cur: continue
        if cur['open']:
            r=REJ.search(l)
            if r: cur['rej']+=1; cur['why'][r[1][:20]]+=1
            if 'Requested native_fight' in l: cur['open']=False
        q=re.search(cur['n']+r' .*mobs within 8 \{([^}]*)\}',l)
        if q: cur['near']=max([cur['near']]+[int(x) for x in re.findall(r'=(\d+)',q[1])])
        if cur['n']+' died at' in l: cur['died']=True
    return out
if __name__=='__main__':
    T=collections.defaultdict(lambda:[0,0,0,0]); W=[]
    for f in sys.argv[1:]:
        try: ps=plays(f)
        except Exception as e: continue
        for p in ps:
            t=T[C[p['n']],p['n']]; t[0]+=1; t[1]+=p['rej']>0; t[2]=max(t[2],p['rej']); t[3]=max(t[3],p['near'])
            if p['rej']>0: W.append((p['n'],p['rej'],p['near'],p['died'],f.split('/')[-1]))
    for k,v in sorted(T.items()): print(f'{k[0]:12}{k[1]:12} plays {v[0]:5}  asked twice or more {v[1]:4}  most refusals {v[2]:4}  most of one mob within 8: {v[3]}')
    print(len(W)); 
    for w in W[-60:]: print('  ',w)
