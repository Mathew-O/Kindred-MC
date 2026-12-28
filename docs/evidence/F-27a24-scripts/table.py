"""F-27a24: known reds in CI since 26 December 17:00 UTC, by sign: reds, plays, rate, row, mend; and how likely a run of the next train is green."""
import json,collections,math,sys,datetime as D,glob,re
sys.path.insert(0,'../sh6/tools/support-batch-01'); import support; from pathlib import Path
d=json.load(open('all.json')); plays=json.load(open('plays.json')); utc=lambda s:D.datetime.fromisoformat(s.replace('Z','+00:00'))
# test part, sign part, row, where the mend is: 'pr N', 'none'; or left out: 'main' mended on main, 'own' the branch's own
S=[('badlyhurtbyablaze','','F-25c6i3k','none'),('hiddenbehindawallwith','','F-25c6i21','none'),('badlyhurtwithnothingtoeatanditswayhome','','F-22c160','none'),
('badlyhurtbehindblazecover','','F-22c206, F-25c6i26','none'),('fromthenearside','','F-25c6k24e','pr 1199'),('fromtheothernear','','F-25c6k24e','pr 1199'),
('aflameatitsfeet','','F-25c6i33','pr 1196'),('aflamebetween','','F-25c6i33','pr 1196'),
('ahoglinkeptonit','','F-25c6n39','pr 1170'),('azombiekeptonit','isInLava','F-22c243','pr 1174'),('azombiekeptonit','Into the lava','F-25c6n38','main'),
('nearitsblocksedge','Died','F-22c189','none'),('nearitsblocksedge','No cover','F-22c225','none'),('withitsbucketinthebag','','F-22c225','none'),
('withnothingonastoneledge','','F-22c193','none'),('twozombiesdown','Hit by','F-25c4dc2','pr 1192'),('twozombiesdown','Its seal','F-22c254','pr 1192'),
('afloatbyashore','','no row','none'),('thefifthfault','','F-22c258','pr 1198'),
('overastep','','F-22c213b','main'),('strandedbelow','','F-25c6k33','main'),('onlyguessed','','F-22c214','main'),('hurtwithaghastafterititgetsout','','F-25c6i22','main'),('twoblazes','','F-25c6i23','main'),
('lowathome','','F-22c207','main'),('faroutinthewater','','F-22c210','main'),('withstoneinitsbag','','F-22c218','none'),('pushedupontothefence','','F-22c217','main'),
('walledinwithamob','','F-25c6k35','own'),
('itsminecancelledtheobsidian','','','own'),('brokenoffattwo','','F-22c134a1','none'),('thecostline','','F-22c208','main'),('toohurttohunt','','','own'),('toldwhereateammate','','no row','none'),
('standingoveritsbeds','','F-22c213a','main'),('nightfall','','F-22c216','main'),('acalfinthegateway','','F-22c217','main'),('alibrarianacross','','F-22c156a','none'),('withdrawingbadly','','no row','none'),
('thewatertakenback','','F-22c219','main'),('alibrarianthatsteps','','no row','none'),('atonehealthwithlava','','','own'),('itscartsitem','','F-22c223','main'),('byaseadeep','','F-22c227','none'),
('aplayerdisconnected','','F-22c224','main'),('belowgroundbyits','','F-25c4ea3','main'),('echo-73670','','listed, no row','none'),('anendermanfought','','listed, no row','none'),('abigcubessplit','','F-25c6n32','main'),
('diedonitsway','','','own'),('homefaroff','','','own'),('withtheairithas','','F-22c231','main'),('achestsetbyabuild','','F-22c230','main'),('hurtatdaybreak','','E-70a3','main'),('underalakeby','','F-22c234','main'),
('onmagmatooa','','no row','none'),('itseverymine','','no row','none'),('backfromadeath','','F-22c239','none'),('alibrarianthatwalks','','F-22c237','pr 1172'),('ablazebehindawall','','listed, no row','none'),
('itkeepsitscover','','F-22c241','none'),('anearmiss','','F-22c232','main'),('withnomoregrass','','M-01a2','none'),('fromanoldersave','','','own'),('inthenetherwithits','','','own'),('nowayismade','','','own'),
('onaledgeoverlava','','listed, no row','none'),('withitscowspenned','','F-22c250','none'),('outofashallowpit','','no row','none'),('withadoorwayplank','','F-22c252','none'),('twelveblocks','','listed, no row','none'),
('intheedgeofafire','','F-22c253','pr 1190'),('oreinviewfrom','','F-22c255','pr 1193'),('intheshutgatescell','','no row','none'),('itminestheobsidian','','no row','none')]
C=collections.OrderedDict(); un=[]
for r in d['reds']:
  for s in S:
    if s[0] in r['test'] and s[1] in r['msg']: C.setdefault((r['test'],)+s[1:],[]).append(r); break
  else: un.append(r)
assert not un,un
rows=[(len(v),len(plays[k[0]]),k[0],k[1],k[2],k[3],v) for k,v in C.items()]
cut=utc('2026-12-28T00:15:26Z')
if __name__=='__main__':
  print('reds',len(d['reds']),'| left out: mended on main',sum(n for n,_,_,_,_,m,_ in rows if m=='main'),'the branch\'s own',sum(n for n,_,_,_,_,m,_ in rows if m=='own'))
  L=[r for r in rows if r[5] not in('main','own')]; L.sort(key=lambda r:(-r[0],-r[0]/r[1])); print('kept: reds',sum(r[0] for r in L),'signs',len(L))
  for n,p,t,sg,row,m,v in L: print(f"| {t.split('.')[0]} {t.split('.')[-1][:38]} {sg} | {n} | {p} | {100*n/p:.1f} | {row} | {m} |")
  def groups(k): 
    pl=support.shard_plan(Path('../sh6'),k); return {support.simple_name(n):i for i,s in enumerate(pl) for n in s}
  def green(keep,k,extra=()):
    G=groups(k); g=[1.0]*k
    for n,p,t,_,_,m,_ in L:
      if keep(m): g[G.get(t.split('.')[0],0)]*=1-n/p
    a=math.prod(g); b=math.prod(x+(1-x)*x for x in g); return a,b,sum(n/p for n,p,_,_,_,m,_ in L if keep(m))
  for name,keep in(('every open mend in it',lambda m:m=='none'),('only train 88\'s mend',lambda m:m!='pr 1170'),('main as it is',lambda m:True)):
    for k in(5,6): a,b,e=green(keep,k); print(name,k,'groups: green at once',round(a,2),'after one re-run',round(b,2),'reds expected a run',round(e,2))
  # what happened: whole first tries
  runs={l.split('\t')[0]:l.rstrip('\n').split('\t') for l in open('runs.tsv')}; full=collections.defaultdict(set)
  for p in glob.glob('x/*/gametest-shard-*-1/gametest-results.xml'): full[p.split('/')[1]].add(p.split('/')[2])
  redr={r['run'] for r in d['reds'] if r['attempt']==1}
  for nm,f in(('all',lambda w:True),('before train 87',lambda w:w<cut),('since train 87',lambda w:w>=cut)):
    X=[r for r,s in full.items() if len(s)>=5 and f(utc(runs[r][6]))]; print(nm,'whole first tries',len(X),'green',sum(r not in redr for r in X))
  import itertools
  key={id(r):(k[0],k[1]) for k,v in C.items() for r in v}; by=collections.defaultdict(set); at=collections.defaultdict(set)
  for r in d['reds']: at[r['run'],r['attempt']].add(key[id(r)])
  print('-- runs (tries) red by that sign alone / with others')
  for n,p,t,sg,row,m,v in L[:16]:
    k=(t,sg); print(t.split('.')[-1][:36],sg,'| tries',sum(k in s for s in at.values()),'alone',sum(s=={k} for s in at.values()),'| last',max(r['when'] for r in v)[5:16])
