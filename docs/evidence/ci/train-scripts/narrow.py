import json,sys
p,*c=sys.argv[1:]; d=json.load(open(p)); 
k=d['entrypoints']['fabric-gametest']; full=['dev.kindred.fabric.'+x for x in c]; miss=[x for x in full if x not in k]; assert not miss,miss
d['entrypoints']['fabric-gametest']=full; json.dump(d,open(p,'w'),indent=2)
