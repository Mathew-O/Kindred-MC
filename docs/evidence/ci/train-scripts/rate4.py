import json,re,sys
d=json.load(open('/tmp/claude-0/s/969527828572/scratchpad/cost-union.json'))
for k in sys.argv[1:]:
    p=0;f=[]
    for x in d:
        for s in x['shards']:
            p+=sum(k in t.lower() for t in s.get('ran',[]))
            f+=[(x['id'],x['created'][:16],x['branch'],m[:150]) for t,m in s['fails'] if k in t.lower()]
    print(k,p,len(f)); [print('   ',*z) for z in f]
print(d[-1]['created'],d[0]['created'])
