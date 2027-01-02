import re,glob,sys
sys.path.insert(0,'.')
rx=re.compile(r'\[(\d\d):(\d\d):(\d\d)\]')
for f in sorted(glob.glob('zc18/*/*/console.txt')):
    seed=f.split('/')[1]; L=open(f,errors='replace').read().split('\n')
    last={}
    for i,l in enumerate(L):
        m=re.search(r'(Kindred|Sol|Echo) hazard spell at (-?\d+), (-?\d+), (-?\d+) in the_nether.*saw (.*?); feet (\w+)',l)
        if not m or 'lava at its feet' not in m[5] and m[6]!='lava': continue
        p=m[1]; ctx=[]
        for j in range(i-1,max(0,i-160),-1):
            if p in L[j] and len(ctx)<60: ctx.append(L[j])
        hop=[c for c in ctx[:25] if 'F-25c6n35' in c]
        task=next((re.sub(r'.*goal at ','',c)[:75] for c in ctx if ' goal at ' in c),'')
        fight=sum('native_fight' in c for c in ctx[:25])
        after=[c for c in L[i:i+80] if p in c]
        died=any(re.search(p+r' (tried to swim|was burned|burned|was )',c) for c in L[i:i+60])
        cut=sum('native_fight CANCELLED' in c for c in after)
        canc=next((re.sub(r'.*'+p+' ','',c)[:60] for c in after if 'CANCELLED' in c),'')
        print(seed,p,m[2],m[3],m[4],'| n35hop',len(hop),'| fightlines',fight,'| cuts after',cut,'| died',died,'|',task,'|',canc)
