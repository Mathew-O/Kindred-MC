import sys,re,json,glob,os,xml.etree.ElementTree as ET,collections
scen={os.path.basename(p)[:-5]:json.load(open(p)) for p in glob.glob(sys.argv[1]+'/*.json')}
for side in sys.argv[2:]:
    xml,log=side+'.xml',side+'.log'
    k=collections.Counter()
    for tc in ET.parse(xml).getroot().iter('testcase'):
        if tc.find('failure') is None and tc.find('error') is None: continue
        sid=re.search(r'corpus/([^.]+)',tc.get('classname','')+' '+tc.get('name',''))
        s=scen.get(sid.group(1),{}) if sid else {}
        kind=s.get('kind','fixture' if 'fixture' in s else 'death'); k['stuck' if kind in('stuck','spell') else kind]+=1
    t=open(log,errors='replace').read()
    st=[int(x) for x in re.findall(r'out of its stuck spell, its goal gained something after (\d+) ticks',t)]
    blk=len(re.findall(r'out of its stuck spell, out of its \d+ blocks',t))
    print(os.path.basename(side), 'failed by kind',dict(k),'| stuck spells left by goal gain',len(st),'=',round(sum(st)/1200,1),'min | left by moving',blk,
          '| hazard spells',len(re.findall('hazard spell over',t)),'| lava deaths',len(re.findall('tried to swim in lava',t)),
          '| all deaths',len(re.findall(r'(was slain|was shot|tried to swim in lava|fell from|hit the ground|burned to death|drowned|suffocated|blew up|was blown up|went up in flames|experienced kinetic|starved)',t)))
