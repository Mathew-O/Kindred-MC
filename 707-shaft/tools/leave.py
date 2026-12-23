"""leave.py NAME...: when Sol gets over 5 blocks from the Nether portal (8, 33, 6) after crossing, its steps to and fro before that, and every later death."""
import re,sys
for n in sys.argv[1:]:
    t=0;k0=None;left=None;deaths=[];fro=0
    for l in open(f'tw/out/{n}-stage/707-r1/console.txt',errors='replace'):
        k=re.search(r'(?:asked again at|thinking at) tick (\d+)',l)
        if k: t=max(t,int(k[1]))
        if k0 is None and 'Sol has made the advancement [We Need to Go Deeper]' in l: k0=t
        if k0 is None: continue
        m=re.search(r'\]: Sol goal at (-?\d+) (-?\d+) (-?\d+): ',l)
        if m and left is None and max(abs(int(m[1])-8),abs(int(m[3])-6))>5: left=t
        if left is None and re.search(r'\]: Sol walks onto [89], 34, 5',l): fro+=1
        m=re.search(r'\]: Sol died at ([^:]*): (.*?) \(tick (\d+)',l)
        if m: deaths.append((int(m[3])-k0,None if left is None else int(m[3])-left,m[1],m[2]))
    print(n,'crossed',k0,'| left after',None if left is None or k0 is None else left-k0,'| to and fro',fro,'| deaths (after crossing, after leaving)',deaths)
