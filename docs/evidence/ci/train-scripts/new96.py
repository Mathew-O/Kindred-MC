import json,subprocess,re
S='/tmp/claude-0/s/969527828572/scratchpad/'
o=subprocess.run('git diff -U3 origin/main HEAD -- *GameTests.java',shell=True,capture_output=True,text=True,cwd=S+'wt-t96').stdout
cur=None;new=[]
ls=o.split('\n')
for i,l in enumerate(ls):
    m=re.match(r'\+\+\+ b/.*/(\w+)\.java',l)
    if m: cur=m[1]
    if re.match(r'^\+\s*@GameTest',l):
        for k in ls[i+1:i+8]:
            m=re.match(r'^[+ ]\s*public (?:static )?void (\w+)\(',k)
            if m: new.append((cur+'.'+m[1])); break
        m=re.match(r'^\+.*public void (\w+)\(',l)
        if m: new.append(cur+'.'+m[1])
new=sorted(set(new)); open(S+'new89.txt','w').write('\n'.join(new)+'\n')
d=json.load(open(S+'cost-union.json')); print(len(new),'new; runs',len(d),d[-1]['created'],d[0]['created'])
zero=0
for t in new:
    k=t.lower();p=0;f=[]
    for x in d:
        for s in x['shards']:
            p+=sum(k in r.lower() for r in s.get('ran',[])); f+=[(x['id'],x['created'][:16],x['branch'],x['sha'][:8],m[:160]) for r,m in s['fails'] if k in r.lower()]
    if f: print(t,p,len(f)); [print('   ',*z) for z in f]
