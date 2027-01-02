import re,os,sys
S='/tmp/claude-0/s/972100221791/scratchpad/runs/'
def load(f):
    o=None; P=[]; N=[]; out=None; t=None
    for l in open(S+f+'.log',errors='replace'):
        m=re.search(r'Corpus scene \S+ placed at (-?\d+), (-?\d+), (-?\d+)',l)
        if m: o=tuple(map(int,m.groups()))
        m=re.search(r'(\d\d):(\d\d):(\d\d)',l); s=int(m[1])*3600+int(m[2])*60+int(m[3]) if m else 0
        m=re.search(r'asked again at tick (\d+)',l)
        if m: t=int(m[1])
        m=re.search(r'\(Kindred\) R[0-9a-f]+_\d goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if m and o: P.append((s,t,int(m[1])-o[0],int(m[2])-o[1],int(m[3])-o[2],m[4][-45:].strip()))
        m=re.search(r'(sets aside its jump|jumps) by a deep drop, (-?\d+), (-?\d+), (-?\d+) to (-?\d+), (-?\d+), (-?\d+): (.{0,60})',l)
        if m and o:
            a=[int(x) for x in m.groups()[1:7]]; N.append((len(P),s,t,'REFUSED' if 'aside' in m[1] else 'JUMPED',(a[0]-o[0],a[1]-o[1],a[2]-o[2]),(a[3]-o[0],a[4]-o[1],a[5]-o[2]),m[8]))
        m=re.search(r'stuck spell.{0,12}(out of its 8 blocks[^)"\n]{0,60})',l) or re.search(r'(out of its 8 blocks[^)"\n]{0,60})',l)
        if m: out=m[1]
    x=S+f+'.xml'
    if os.path.exists(x):
        m=re.search(r'(still in its stuck spell[^"\n]{0,120})',open(x,errors='replace').read())
        if m: out='FAIL '+m[1]
    return o,P,N,out
if __name__=='__main__':
    groups=[('first count, with',[f'e27b_{i}' for i in range(1,11)]),('first count, main',[f'e27m_{i}' for i in range(1,11)]),
      ('cell a, with',[f'r27ca{i}' for i in range(1,6)]+[f'r27cc{i}' for i in range(1,6)]),('cell a, main',[f'r27ma{i}' for i in range(1,6)]+[f'r27mc{i}' for i in range(1,6)]),
      ('cell b, with',[f'r27cd{i}' for i in range(1,11)]),('cell b, main',[f'r27md{i}' for i in range(1,11)])]
    for g,fs in groups:
        print('##',g)
        for f in fs:
            o,P,N,out=load(f); print(f,'|',(out or '')[:110],'| goals',len(P))
            for k,s,t,w,a,b,why in N:
                print('    ',w,a,'->',b,why[:46],'| before',P[k-1][2:5] if k else None,'| after',' '.join('%s+%ds'%(p[2:5],p[0]-s) for p in P[k:k+5]))
