import glob,re,gzip,sys
root='/tmp/claude-0/s/972100221791/scratchpad/g36/'
for s in ('e40a22-d2389c9-505-echo-129201','e40c14-7e487ea-606-sol-154437'):
    for side in ('branch','main'):
        F=glob.glob(f'{root}paired-alone-{side}-*/{s}.*.log.gz')+glob.glob(f'{root}paired-run-{side}-*/results-*.log.gz')
        for f in sorted(F):
            L=gzip.open(f,'rt',errors='replace').read().split('\n'); nm=p=None
            for l in L:
                m=re.search(r'Replay \d+ of (R[0-9a-f]+_\d+): made in',l)
                if m: nm=m[1]
                m=re.search(r'Replay timing \(F-27a10\): (\S+) run',l)
                if m and m[1]==s: p=nm
            P=[l for l in L if p and p in l]; d=next((l for l in P if ' died at' in l),None)
            cause=re.search(r'died at [-\d, ]+: (.*?) \(tick',d)[1].replace(p,'')[:42] if d else 'alive'
            t={k:sum(k in l for l in P) for k in ('F-25c6n36','F-25c6n34','F-25c6i28')}
            print(s[-15:],side,f.split('/')[-1].replace(s,'')[:14],cause.strip(),t if side=='branch' else '')
