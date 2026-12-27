"""Throwaway: puts each player's last kept moment into WORKTREE's corpus twice, as kept and with its memory left out, and patches the replay to
play the whole time and say where the player is each second.  usage: make.py WORKTREE RUN(c76|c15)"""
import json,gzip,glob,sys,shutil,pathlib
wt,run=pathlib.Path(sys.argv[1]),sys.argv[2]
who=[(a,b,c,r) for a,b,c,n,ce,k,r in json.load(open('slate/who.json')) if a==run]
NAMED={'c76':['20261030 Sol','404 Kindred','31102026 Sol'],'c15':['101 Kindred','404 Sol']}[run]
for s,p in (x.split() for x in NAMED):
  best=max((r for r in glob.glob(f'gc/a/{run}/{s}/{s}/replays/*/{p}-*/replay.json') if json.load(open(r))['kind']=='spell'),key=lambda r:json.load(open(r))['tick'])
  who.append((run,s,p,best))
base=wt/'companion-server-adapter/src/corpus'; ids=[]
ids=[]
for r,s,p,path in who:
  k=json.load(open(path))
  for arm in ('clean','kept'):
    d=dict(k); d['ticks']=6000
    if arm=='clean': d['memory']={a:b for a,b in (k.get('memory') or {'version':1}).items() if a in ('version','known','home','leg','portalSite')}
    d['corpus']={'run':'slate','seed':s,'build':'','replay':'','source':path,'class':'stuck','staged':'the kept ground and state'}
    i=f'slate-{run}-{s}-{p.lower()}-{k["tick"]}-{arm}'; ids.append(i)
    (base/f'resources/data/kindred_corpus/gametest/corpus/{i}.json').write_text(json.dumps(d))
    (base/'structures').mkdir(exist_ok=True)
    with gzip.open(base/f'structures/{i}.snbt.gz','wb') as o: o.write(open(path.replace('replay.json','replay.snbt'),'rb').read())
open(f'slate/{run}.ids','w').write(','.join(ids)); print(run,len(who),'players',len(ids),'scenes')
c=base/'java/dev/kindred/fabric/CorpusGameTests.java'; t=c.read_text()
a='''                    tests.add(new TestFunction(batch, "corpus." + id, "kindred_corpus:corpus/" + id,'''
assert t.count(a)==1 or 'slate' in t
if 'slate' not in t:
  t=t.replace(a,'''                    if (id.startsWith("slate-")) {
                        for (int n = 1; n <= 3; n++) {
                            int run = n;
                            tests.add(new TestFunction("slate_" + id + "_" + n, "corpus." + id + "_" + n, "kindred_corpus:corpus/" + id,
                                    BlockRotation.NONE, ticks + 600, 0L, true, false, 1, 1, true, context -> ReplayGameTests.play(context, scene, id, run, ticks)));
                            tests.add(spacer("slate_" + id + "_" + n, id + "_" + n));
                        }
                        continue;
                    }
'''+a); c.write_text(t)
r=wt/'companion-server-adapter/src/gametest/java/dev/kindred/fabric/ReplayGameTests.java'; t=r.read_text()
if 'SLATE' not in t:
  a='''                    if (spell) {
                        // Its goal's own progress: something gained since the scene began.'''
  assert t.count(a)==1
  t=t.replace(a,'''                    if (scene != null && scene.startsWith("slate-")) {
                        long since = context.getTick() - began[0];
                        if (since % 20 == 0) {
                            var p = body.getPos().subtract(Vec3d.of(boxOrigin));
                            var c = runtime.campaignForTest(id[0]);
                            KindredMod.LOGGER.info("SLATE {} {} {} {} {} {} {} {} {} {} | {}", scene, run, since, String.format("%.1f", p.x), String.format("%.1f", p.y),
                                    String.format("%.1f", p.z), body.getHealth(), body.getHungerManager().getFoodLevel(), runtime.goalProgressTick(id[0]) > 0 ? 1 : 0,
                                    body.getServerWorld().getRegistryKey().getValue().getPath(), c == null ? "-" : String.valueOf(c.stage()));
                        }
                        context.assertTrue(since >= ticks, "Still running");
                        runtime.stop();
                        return;
                    }
'''+a)
  r.write_text(t)
