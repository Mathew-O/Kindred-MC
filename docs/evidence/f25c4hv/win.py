"""Every kept line of one player in a window: tick from the clock."""
import sys,json,re,pickle,os
sys.path.insert(0,os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','..','..','tools','eval')); import missed_stuck as M
from pathlib import Path
R=os.environ.get('GAMES','games')+'/'
def L(b,s,_c={}):
    if (b,s) not in _c:
        f=f'full-{b}-{s}.p'
        if not os.path.exists(f):
            d=Path(f'{R}{b}/{s}/{s}'); r=json.load(open(d/'eval-result.json')); raw=list(M.lines(d)); at=M.clock(raw,r['ticksRun']); import collections
            n=collections.Counter(t for t,_ in raw);k=collections.Counter();o=[]
            for t,x in raw: o.append((round(at(t)+(at(t+1)-at(t))*k[t]/n[t]),x));k[t]+=1
            pickle.dump((o,r),open(f,'wb'))
        _c.clear();_c[b,s]=pickle.load(open(f,'rb'))
    return _c[b,s]
if __name__=='__main__':
    b,s,p,a,z=sys.argv[1:6]; skip=re.compile(sys.argv[6]) if len(sys.argv)>6 else None
    for t,x in L(b,s)[0]:
        if int(a)<=t<=int(z) and p in x and 'F-25c6j8' not in x and 'memory forgotten' not in x and not(skip and skip.search(x)): print(t-int(a),x[:230])
