import re,sys,glob,collections,os
# per fight: E-07e2 lines (one a second) and how it ended
tot=collections.Counter(); ex=[]
for f in sys.argv[1:]:
    cur={}
    for l in open(f,errors='replace'):
        m=re.search(r'\(Kindred\) (?:\[[^\]]*\] )?(\w+) (no jump for a critical on (\w+)|fight starts with (\w+)|fight ends (\w+)[^:]*: health ([\d.]+)|fight: (\d+) hits)',l)
        if not m: continue
        n=m.group(1)
        if 'fight starts' in m.group(2): cur[n]=[m.group(4),0,0,re.search(r'health ([\d.]+)',l).group(1) if re.search(r'health ([\d.]+)',l) else '?']
        elif 'no jump' in m.group(2): cur.setdefault(n,['?',0,0,'?'])[1]+=1
        elif m.group(7): cur.setdefault(n,['?',0,0,'?'])[2]=int(m.group(7))
        else:
            c=cur.pop(n,None)
            if c:
                tot['fights']+=1
                if c[1]: tot['with no-jump']+=1
                if c[1]>=2: tot['no-jump >=2 s']+=1; ex.append((c[1],c[2],c[0],c[3],m.group(6),m.group(5),n,os.path.basename(f)))
print(dict(tot)); print("no-jump lines, hits, mob, health start, end, how, who, log")
for e in sorted(ex,reverse=True)[:25]: print(e)
