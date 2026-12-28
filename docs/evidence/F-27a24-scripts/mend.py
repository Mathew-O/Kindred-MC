import subprocess,json,collections,datetime as D,glob,re,xml.etree.ElementTree as ET
def git(*a): return subprocess.run(['git','-C','../jg',*a],capture_output=True,text=True).stdout.strip()
FP=[l.split(' ',1) for l in git('log','--first-parent','--reverse','--format=%H %cI','--since=2026-12-25','origin/main').splitlines()]
def onmain(sha):
    for h,t in FP:
        if subprocess.run(['git','-C','../jg','merge-base','--is-ancestor',sha,h]).returncode==0: return D.datetime.fromisoformat(t).astimezone(D.timezone.utc)
d=json.load(open('all.json')); runs={l.split('\t')[0]:l.rstrip('\n').split('\t') for l in open('runs.tsv')}
when=lambda r: D.datetime.fromisoformat(runs[r][6].replace('Z','+00:00'))
pl=collections.defaultdict(list)
for p in glob.glob('x/*/gametest-shard-*/gametest-results.xml'):
    run=p.split('/')[1]
    for t in ET.parse(p).getroot().iter('testcase'): pl[t.get('name')].append(when(run))
json.dump({k:[w.isoformat() for w in v] for k,v in pl.items()},open('plays.json','w'))
M={'overastepithasdug':'118412719','strandedbelowitshome':'729d68742','withitswayhomeonlyguessed':'f56b9474a','hurtwithaghastafterit':'c5e785bde','twoblazesarefought':'a6453e828','lowathomewitharod':'e2bb061a0','faroutinthewaterthemove':'5f81b63b0','withstoneinitsbag':'cd90c5c9a','pushedupontothefence':'545153c00','twozombiesdownadark':None,'walledinwithamob':None}
for k,s in M.items():
    t=next(n for n in pl if k in n); R=sorted((when(r['run']),r['attempt'],r['branch']) for r in d['reds'] if r['test']==t); m=onmain(s) if s else None
    print(t.split('.')[1][:50],'| mend on main',m and m.strftime('%d %H:%M'),'| reds',[w.strftime('%d %H:%M') for w,_,_ in R],'| after it: plays',sum(w>=m for w in pl[t]) if m else '-','reds',sum(w>=m for w,_,_ in R) if m else '-')
