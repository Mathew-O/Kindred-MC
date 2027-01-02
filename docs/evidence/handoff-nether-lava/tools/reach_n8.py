import json,re,sys
p=sys.argv[1]+'/companion-server-adapter/src/gametest/resources/kindred_gametest/fixture-reach.json'
raw=open(p).read(); d=json.loads(raw); ind=len(re.search(r'\n( +)"',raw)[1])
w="F-25c6n8: Nether stand for a pre-staged crossing, Bend's bridge, 51 by 52 as built, and ten more across as for the class's other case, whose crossing helper keeps ground that far out"
for t in('thespawnerroundthebridgesbendisfoundandheld','fromthegroundbesidethebridgeitgetsupandfindsthespawner'):
    k='nativefortressleashgametests.'+t; d['nether'][k]=[51,62]; d['reasons'][k]=w
d['nether']=dict(sorted(d['nether'].items())); d['reasons']=dict(sorted(d['reasons'].items()))
open(p,'w').write(json.dumps(d,indent=ind,ensure_ascii='\\u' in raw)+('\n' if raw.endswith('\n') else ''))
