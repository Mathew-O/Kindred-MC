"""E-40 consoles: "Badly hurt" break-offs within 6 s of a completed back-off, and of those with a
"heading turned for ground: back off" line (F-25c4dh5, #532) in the 8 s before. Per iteration directory of console .txt.
Usage: python3 -I badly_hurt_after_backoff.py DIR [DIR ...]  (REFACTOR, 2026-12-16, iteration 31 vs 32 read)"""
import re,sys,glob
def sec(l):
    m=re.match(r'\[(\d\d):(\d\d):(\d\d)\]',l); return int(m[1])*3600+int(m[2])*60+int(m[3]) if m else None
for d in sys.argv[1:]:
    tot=aft=turn=bo=0
    for f in sorted(glob.glob(d+'/*.txt')):
        L=open(f,errors='replace').read().splitlines()
        lastbo={}; lastturn={}
        for l in L:
            m=re.search(r'\]: (\w+) native_goto COMPLETED \[Back off',l)
            if m: lastbo[m[1]]=sec(l); bo+=1; continue
            m=re.search(r'\]: (\w+) heading turned for ground: back off',l)
            if m: lastturn[m[1]]=sec(l); continue
            m=re.search(r'\]: (\w+) native_fight CANCELLED: Badly hurt',l)
            if m:
                tot+=1; t=sec(l)
                if m[1] in lastbo and 0<=t-lastbo[m[1]]<=6:
                    aft+=1
                    if m[1] in lastturn and 0<=t-lastturn[m[1]]<=8: turn+=1
    print(d.rsplit('/',1)[-1],f'back-offs completed {bo}; break-offs {tot}, within 6 s of a completed back-off {aft}, of which with a turned heading in the 8 s before {turn}')
