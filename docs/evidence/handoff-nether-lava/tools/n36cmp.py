import glob,re,gzip
root='/tmp/claude-0/s/972100221791/scratchpad/g36/'
S=['e40c12-6927f5d-303-sol-106935','e40a22-d2389c9-707-kindred-51330','e40a17-7bc5b42-707-echo-36256','factions-e40a16seeds-b7b4bec-101-kindred-71684','e40a22-d2389c9-505-echo-129201','e40c14-7e487ea-606-sol-154437']
for side in('branch','main'):
    for r in (1,2,3):
        f=glob.glob(f'{root}paired-run-{side}-{r}-*/results-{r}.log.gz')[0]; L=gzip.open(f,'rt',errors='replace').read().split('\n')
        nm=None; who={}
        for l in L:
            m=re.search(r'Replay \d+ of (R[0-9a-f]+_\d+): made in',l)
            if m: nm=m[1]
            m=re.search(r'Replay timing \(F-27a10\): (\S+) run',l)
            if m and m[1] in S: who[m[1]]=nm
        for s in S:
            p=who.get(s); d=next((l for l in L if p and p+' died at' in l),None); inl=sum(1 for l in L if p and p in l and 'by lava' in l)
            print(side,r,s[-30:],'DIED '+re.search(r': (.*?) \(tick',d.split(' died at')[1])[1][12:60] if d else 'alive')
