import sys,glob,statistics as st
S='/tmp/claude-0/s/972100221791/scratchpad/'; sys.path.insert(0,S); from spans import spans
D={}
for t in sys.argv[1:3]:
    for f in glob.glob(S+f'runs/{t}[0-9]*.log'):
        try: r=spans(f)
        except Exception as e: print('no ticks in',f.split('/')[-1],repr(e)); continue
        for n,v in r.items(): D.setdefault(n,{}).setdefault(t,[]).append(v)
for n,d in sorted(D.items()):
    a,b=[sorted(d.get(t,[])) for t in sys.argv[1:3]]; print(n,'change',a,'med',st.median(a or [0]),'| base',b,'med',st.median(b or [0]))
