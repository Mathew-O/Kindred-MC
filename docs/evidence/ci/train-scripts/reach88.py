import json,subprocess,sys
T='companion-server-adapter/src/gametest/resources/kindred_gametest/fixture-reach.json'
g=lambda r:json.loads(subprocess.run(['git','show',f'{r}:{T}'],capture_output=True,text=True).stdout)
def flat(o,p=()):
    out={}
    if isinstance(o,dict):
        for k,v in o.items(): out.update(flat(v,p+(k,)))
    elif isinstance(o,list) and o and all(isinstance(x,str) for x in o): out={p+(x,):1 for x in o}
    else: out[p]=json.dumps(o)
    return out
main=flat(g('origin/main')); h=flat(g('HEAD')); want=dict(main)
for l in open(sys.argv[1]):
    s=l.strip().split(':')[1]; b=subprocess.run(['git','merge-base','origin/main',s],capture_output=True,text=True).stdout.strip(); a=flat(g(b)); c=flat(g(s))
    for k in set(a)|set(c):
        if a.get(k)!=c.get(k):
            if c.get(k) is None: want.pop(k,None)
            else: want[k]=c[k]
print('reach table same',want==h)
