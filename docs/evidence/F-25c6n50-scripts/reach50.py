import json,sys
w=sys.argv[1]; p=w+'/companion-server-adapter/src/gametest/resources/kindred_gametest/fixture-reach.json'; s=json.load(open('nw.reach.json')); N=[k for k in s if isinstance(s[k],dict) and any(x.startswith('nativenetherwayhome') for x in s[k])][0]
for spec in sys.argv[2:]:
    t,n,a,b=spec.split(',')
    for i in range(int(n)): s[N][f'reptmpgametests.{t.lower()}{i:02d}']=[int(a),int(b)]
json.dump(s,open(p,'w'),indent=1)
