import glob,re,os,gzip
root='/tmp/claude-0/s/972100221791/scratchpad/g40/'
for f in sorted(glob.glob(root+'paired-*branch*/**/*',recursive=True)):
    if not os.path.isfile(f): continue
    try: t=(gzip.open(f,'rt',errors='replace') if f.endswith('.gz') else open(f,errors='replace')).read()
    except Exception: continue
    if 'F-25c6n40: R' not in t: continue
    L=t.split('\n'); print('##',f.replace(root,'')[:110])
    scene={}
    for i,l in enumerate(L):
        m=re.search(r'Replay timing \(F-27a10\): (\S+) run',l)
        if m: last=m[1]
        m=re.search(r'Replay \d+ of (R[0-9a-f]+_\d+): made in',l)
        if m: nm=m[1]; scene.setdefault(nm,None)
        m=re.search(r'Replay timing \(F-27a10\): (\S+) run (\d+)',l)
        if m and scene.get(nm) is None: scene[nm]=m[1]
    done=set()
    for i,l in enumerate(L):
        m=re.search(r'F-25c6n40: (R[0-9a-f]+_\d+) (.*)',l)
        if not m: continue
        p=m[1]; end=next((x for x in L[i:] if (p+' died at') in x),None)
        k=(p,m[2][:20]); 
        print('  ',scene.get(p),m[2][:150],'|', ('dies '+re.search(r': (.*?) \(tick',end)[1][-50:]+' lines '+str(L.index(end)-i)) if end else 'no death after')
