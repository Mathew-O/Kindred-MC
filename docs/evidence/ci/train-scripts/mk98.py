import json,sys
S='/tmp/claude-0/s/969527828572/scratchpad/'
mem=[l.split(':') for l in open(S+'m98.txt').read().split()]; M={a for a,_ in mem}; classes,cases,played,base=sys.argv[1:5]
W={'1245':("F-22c270: ground a test lays outside its plot is put back as it ends (tests only)",'9/9, twice, at `276869fe`; docs only since'),'1248':("F-25c4eo7: the opening it swam out by is shut, not swum again",'9/9'),'1249':("F-25c4ic: the hole a player digs away by stays open with the mob higher up",'9/9'),'1252':("F-22c275: a scene that cuts its player's step waits until there is one to cut (tests only)",'9/9'),'1253':("F-25c6i17i: a look at an enderman gives way to the blow",'9/9 on its one re-run'),'1254':("F-25c6n46: by its toes over a drop, a player steps only onto ground (with F-22c272, F-22c273)",'9/9'),'1251':("F-25c6v2: why 11 of thirty games never saw a fortress",'docs: `support` green')}
for a in sys.argv[5:]: k,v=a.split('=',1); W[k]=(v.split('|')[0],v.split('|')[1])
t=open(S+'pr97.md').read()
def cut(a,b,new):
    global t
    i=t.index(a); j=t.index(b,i); t=t[:i]+new+t[j:]
def r(a,b):
    global t
    assert t.count(a)==1,(a,t.count(a)); t=t.replace(a,b)
cut('Train 93:','**The rule for tests and docs,**',f"Train 94: {len(mem)} members on main {base}, after train 93 (#1250). Merge commits only. **Nine checks:** six GameTest groups.\n\n| PR | Head | What | Its own CI |\n|---|---|---|---|\n"+'\n'.join(f'| #{a} | {h} | {W[a][0]} | {W[a][1]} |' for a,h in mem)+'\n\n**#1245 reaches every test.** By the lead\'s word a red here that could be its doing takes it out of the train and goes to the lead first.\n\n')
cut('**By hand:**','**Checked before the push:**',f"**By hand:** @HAND@\n\n**The {cases} new or renamed cases, and every class the members change,** were played here twice with the members joined before the push: {played}.\n\n")
i=t.index(' gametest classes, none twice'); j=t.rindex(' ',0,i)+1; t=t[:j]+classes+t[i:]
r('**Off the list since trains 81 to 92.** Red on any is a new fault:',"**Off the list since trains 81 to 93.** Red on any is a new fault: `NativeCastMouldMendGameTests.aHoleUnderItsMould…` by any sign (F-22c266, #1241); `NativeDryStartGameTests.byASeaDeepToItsShore…`, \"STAGING: the shoreline its nearest dry cell\" (F-22c227, #1235); `NativeSealsOnceGameTests.theSameTwoZombies…`, \"STAGING: no seal of its own opened\" (F-22c267, #1237);")
cut('**Known failures this train mends.**',"**Known failures it doesn't fix",'**Known failures this train mends.** Red on any is a new fault: `NativeTableAlongGameTests` (Tablenone and its twin), the walk not cut as its pack is given (F-22c275, #1252); `NativeLowRoofElseGameTests.tooHurtToHuntItGetsAPearlsEnderman…` (Pearler), the enderman looked at for 100 ticks (F-25c6i17i, #1253); `NativeLavaSideWalkGameTests…cutOffAsItLinesUp…` (Interrupted), "ended true, 6 ticks" (F-22c272, #1254); Cubeopen\'s stray cubes (F-22c273, #1254).\n\n')
for s in ('- `NativeCastMouldMendGameTests.aHole','- `NativeTableAlongGameTests` (Tablenone)','- `NativeLowRoofElseGameTests.tooHurt','- `NativeLavaSideWalkGameTests'):
    l=[x for x in t.split('\n') if x.startswith(s)]; assert len(l)==1,(s,len(l)); t=t.replace(l[0]+'\n','')
r('- `NativeBringGameTests`: "keep went wrong','- `NativeBringGameTests.givenUpWithTheCartDown…`: "no push was ever reached" with both give-ups "No rail line with room" (F-22c276)\n- `NativeBringGameTests`: "keep went wrong')
t=t.replace('some twenty gravel broken without a flint and none left','all its gravel dug, no flint, none left')
t=t.replace('@HAND@',open(S+'hand98.txt').read().strip())
open(S+'pr98.md','w').write(t); json.dump({'title':f'Train 94: {len(mem)} pull requests','head':'claude/train-1228-96','base':'main','body':t},open(S+'pj98.json','w')); print(len(mem),len(t))
