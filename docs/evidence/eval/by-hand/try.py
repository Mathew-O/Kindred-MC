"""Throwaway: real moments with no makings into WORKTREE's corpus as slate scenes. usage: try.py WORKTREE"""
import json,glob,gzip,sys,pathlib,re
sys.argv=[sys.argv[0],sys.argv[1]]; wt=pathlib.Path(sys.argv[1]); base=wt/'companion-server-adapter/src/corpus'; ids=[]
W=[('c76','202','Sol',180680,1),('c76','202','Sol',260980,1),('c15','31102026','Sol',273340,0),('c74','31102026','Echo',186580,0),('c76','303','Sol',None,0),('c15','505','Echo',None,0),('c15','31102026','Kindred',None,0),('c72','303','Sol',None,0)]
for run,s,p,t,strip in W:
  c=[]
  for r in glob.glob(f'gc/a/{run}/{s}/{s}/replays/*/{p}-*/replay.json'):
    k=json.load(open(r))
    if k['kind']=='spell' and k.get('dimension','').endswith('nether') and not any('pickaxe' in e['stack']['id'] for e in k['inventory']) and (t is None or k['tick']==t): c.append((k['tick'],r,k))
  T,r,k=max(c,key=lambda x:x[0]); k['ticks']=6000
  if strip: k['inventory']=[e for e in k['inventory'] if not re.search('stick|plank|log|stem|crafting_table',e['stack']['id'])]
  k['corpus']={'run':'slate','seed':s,'build':'','replay':'','source':r,'class':'stuck','staged':'x'}
  i=f'slate-{run}-{s}-{p.lower()}-{T}-kept'; ids.append(i)
  (base/f'resources/data/kindred_corpus/gametest/corpus/{i}.json').write_text(json.dumps(k))
  gzip.open(base/f'structures/{i}.snbt.gz','wb').write(open(r.replace('.json','.snbt'),'rb').read())
open('slate/try.ids','w').write(','.join(ids)); print('\n'.join(ids))
