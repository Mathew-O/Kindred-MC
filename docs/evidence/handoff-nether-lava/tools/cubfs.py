import re,sys,glob,collections
S='/tmp/claude-0/s/972100221791/scratchpad/runs/'
R=[]
for tag in sys.argv[1:] or ['kcm','kcw']:
    for i,x in enumerate('abcdefghij',1):
        f=glob.glob(f'{S}{tag}{x}1.log')
        if not f: continue
        L=[re.sub(r'^\[[\d:]+\] \[[^\]]*\]:? ?(\(\w+\) )?','',l) for l in open(f[0],errors='replace').read().split('\n')]
        cur=None
        for l in L:
            m=re.match(r'CUBETRIAL (\w+) play (\d+) is (\w+):.*?health ([\d.]+), room to stand (\w+)',l)
            if m: cur=dict(tag=tag,case=m[1],n=int(m[2]),who=m[3],t=0,keep=[],goals=[],at=[],dead=None,room=m[5],hits=[]); R.append(cur); continue
            if not cur: continue
            m=re.match(r'CUBEAT (\w+) (\d+) (\d+) (\S+) (\S+) (\S+) hp ([\d.]+) cubes (\d+) near (\S+) size (\d+) seen (\w+)',l)
            if m and m[1]==cur['case']:
                hp=float(m[7]); 
                if cur['at'] and hp<cur['at'][-1][1]-0.7: cur['hits'].append((int(m[3]),round(cur['at'][-1][1]-hp,1)))
                cur['t']=int(m[3]); cur['at'].append((cur['t'],hp,int(m[8]),None if m[9]=='-' else float(m[9]),int(m[10]),m[11]=='true',(float(m[4]),float(m[5]),float(m[6])))); continue
            if not cur['who'] in l[:60]: continue
            if 'keeps away from' in l: cur['keep'].append((cur['t'],'stands' if 'so it stands' in l else 'off',float(re.search(r'nearest ([\d.]+)',l)[1])))
            m=re.match(cur['who']+r' goal at \S+ \S+ \S+: (.*)',l)
            if m: cur['goals'].append((cur['t'],m[1]))
            m=re.match(cur['who']+r' died at .*?: (.*?) \(tick',l)
            if m and cur['dead'] is None: cur['dead']=(cur['t'],m[1].replace(cur['who'],'').strip())
for r in R:
    k=r['keep']; sp=[]
    for q in k:
        if sp and q[0]-sp[-1][-1]<=80: sp[-1].append(q[0])
        else: sp.append([q[0]])
    r['spells']=[(s[0],s[-1]) for s in sp]
    print(r['tag'],r['case'],r['n'],'DEAD '+str(r['dead'][0])+' '+r['dead'][1] if r['dead'] else f"alive {r['at'][-1][1] if r['at'] else '?'} at {r['t']}",'| min',min((a[1] for a in r['at']),default=None),'| keeps',len(k),'spells',r['spells'][:8],'late' if any(q[0]>=3400 for q in k) else '','| hits',r['hits'][:9])
if __name__=='__main__':
    C=collections.Counter((r['tag'],r['case'],'dead' if r['dead'] else 'alive') for r in R); print(sorted(C.items()))
