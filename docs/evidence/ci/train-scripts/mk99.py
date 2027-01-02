import json,sys
S='/tmp/claude-0/s/969527828572/scratchpad/'
mem=[l.split(':') for l in open(S+'m99.txt').read().split()]; classes,cases,played,base,titles=sys.argv[1:6]
W=json.load(open(titles))
t=open(S+'pr98.md').read()
def cut(a,b,new):
    global t
    i=t.index(a); j=t.index(b,i); t=t[:i]+new+t[j:]
def r(a,b):
    global t
    assert t.count(a)==1,(a,t.count(a)); t=t.replace(a,b)
cut('Train 94:','**The rule for tests and docs,**',f"Train 95: {len(mem)} members on main {base}, after train 94 (#1258). Merge commits only. **Nine checks:** six GameTest groups. All docs but #{W['own']}, which is tests only: no game code changes.\n\n| PR | Head | What | Its own CI |\n|---|---|---|---|\n"+'\n'.join(f'| #{a} | {h} | {W[a][0]} | {W[a][1]} |' for a,h in mem)+'\n\n')
cut('**By hand:**','**Checked before the push:**','**By hand:** '+open(S+'hand99.txt').read().strip()+f"\n\n**Played before the push:** {played}\n\n")
i=t.index(' gametest classes, none twice'); j=t.rindex(' ',0,i)+1; t=t[:j]+classes+t[i:]
r('**Off the list since trains 81 to 93.** Red on any is a new fault:',"**Off the list since trains 81 to 94.** Red on any is a new fault: `NativeTableAlongGameTests` (Tablenone and its twin), the walk not cut as its pack is given (F-22c275, #1252); `NativeLowRoofElseGameTests.tooHurtToHuntItGetsAPearlsEnderman…` (Pearler), the enderman looked at for 100 ticks (F-25c6i17i, #1253); `NativeLavaSideWalkGameTests…cutOffAsItLinesUp…` (Interrupted), \"ended true, 6 ticks\" (F-22c272, #1254); Cubeopen's stray cubes (F-22c273, #1254);")
l=[x for x in t.split('\n') if x.startswith('- `NativeBringGameTests.givenUpWithTheCartDown')]; assert len(l)==1; t=t.replace(l[0]+'\n','')
cut('**Known failures this train mends.**',"**Known failures it doesn't fix",f"**Known failure this train mends.** Red on it is a new fault: `NativeBringGameTests.givenUpWithTheCartDown…`, \"no push was ever reached\" with both give-ups \"No rail line with room\" (F-22c276, #{W['own']}).\n\n")
open(S+'pr99.md','w').write(t); json.dump({'title':f'Train 95: {len(mem)} pull requests','head':'claude/train-1228-97','base':'main','body':t},open(S+'pj99.json','w')); print(len(mem),len(t))
