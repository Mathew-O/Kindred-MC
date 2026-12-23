"""starts.py NAME...: REFACTOR's sign that Sol's dig-down starts were spent (F-25c4fu): walks back up its own stairs refused, then "no dry ground 40" and "56"."""
import re,sys
for n in sys.argv[1:]:
    t=0;up=[];dry=[];still=[]
    try: f=open(f'tw/out/{n}-stage/707-r1/console.txt',errors='replace')
    except OSError: continue
    for l in f:
        k=re.search(r'(?:asked again at|thinking at) tick (\d+)',l)
        if k: t=max(t,int(k[1]))
        if re.search(r'\]: Sol .*No walkable route toward .*\[Back up its own stairs',l): up.append(t)
        m=re.search(r'\]: Sol .*no dry ground (\d+)',l)
        if m: dry.append((t,int(m[1])))
        if re.search(r'\]: Sol leg still without headway',l): still.append(t)
    spent=any(a[1]==40 and b[1]==56 and b[0]-a[0]<=300 for a,b in zip(dry,dry[1:])) and bool(up)
    print(n,'SIGN' if spent else '-','| stairs refused',up,'| no dry ground',dry,'| still without headway',still)
