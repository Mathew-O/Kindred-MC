"""Consoles to compact events: per game and player (tick, kind of line, text, place), pickled."""
import sys,re,json,pickle,glob,os
from multiprocessing import Pool
sys.path.insert(0,'tools/eval')
import missed_stuck as M
R=os.environ.get('GAMES','games/')
EV=os.environ.get('EVENTS','events')
KEEP=re.compile(r'^(\w+) (goal at|native_\w+ [A-Z]+|picked up|hunt|ate|crafted|drowned|was |fell|tried to|died|burned|blew|starved|went up)|F-25c4fp|F-25c4ft|F-25c6k48|F-25c4gb|no progress|entered|(tick \d+)|health')
def one(a):
    b,s=a; d=f'{R}{b}/{s}/{s}'; raw=[]
    from pathlib import Path
    r=json.load(open(d+'/eval-result.json')); L=list(M.lines(Path(d))); at=M.clock(L,r['ticksRun'])
    import collections
    n=collections.Counter(t for t,_ in L);k=collections.Counter();ev=[]
    for t,x in L:
        tk=at(t)+(at(t+1)-at(t))*k[t]/n[t];k[t]+=1
        if KEEP.search(x): ev.append((round(tk),x[:260]))
    pickle.dump((ev,r),open(f'{EV}/{b}-{s}.p','wb')); return b,s,len(ev)
if __name__=='__main__':
    os.makedirs(EV,exist_ok=True)
    J=[(b,s) for b in('c16a','c16b','c17','c18') for s in sorted(os.listdir(R+b)) if s!='z' and os.path.isdir(f'{R}{b}/{s}/{s}')]
    with Pool(2) as p:
        for x in p.imap_unordered(one,J): print(*x,flush=True)
