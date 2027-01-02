# scenes 27140-a and -b: the same ground, record and rules; only where the player is set down (feet cell, at the takeoff cells its line named in e27b_6 and e27b_8)
import json,gzip,shutil,sys,os
R=sys.argv[1]+'/companion-server-adapter/src/corpus/'
N='diag-factions303-079bdc2-303-echo-27140'
j=R+'resources/data/kindred_corpus/gametest/corpus/'+N+'.json'; s=R+'structures/'+N+'.snbt.gz'
for tag,at in (('a',[4.5,8.0,22.5]),('b',[11.5,10.0,20.5])):
    d=json.load(open(j)); d['at']=at; d['staged']=d['corpus']['staged']=d['corpus'].get('staged','')+f'; STAGED for F-25c6n12: set down at {at}, by a gap it jumped in e27b'
    m=N[:-5]+('27141' if tag=='a' else '27142')
    json.dump(d,open(os.path.join(os.path.dirname(j),m+'.json'),'w'),indent=1); shutil.copy(s,R+'structures/'+m+'.snbt.gz')
    print(m)
