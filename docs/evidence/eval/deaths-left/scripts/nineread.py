import re,glob,collections,sys,xml.etree.ElementTree as ET
sys.path.insert(0,'pj2'); import paired as P
R=collections.defaultdict(lambda:[0,0]);U=collections.defaultdict(lambda:[0,0]);C=collections.defaultdict(lambda:[collections.Counter(),collections.Counter()]);n=[0,0]
import own_lines
for k,side in(('with',0),('base',1)):
    for f in sorted(glob.glob(f'gc/nine.{k}.*.xml')):
        i=f.split('.')[-2]; n[side]+=1; log=open(f'gc/nine.{k}.{i}.log',errors='replace').read()
        for c in ET.parse(f).getroot().iter('testcase'):
            m=c.get('name')
            if 'spacer' in m: continue
            m=m.replace('corpus.nine-t74-',''); x=c.find('failure'); msg=x.get('message') if x is not None else ''
            R[m][side]+=' died again' in msg; C[m][side][re.sub(r'.*?: R\w+ (was )?|; died.*','',msg)[:32] if msg else 'lived']+=1
            U[m][side]+=len(re.findall(own_lines.player('nine-t74-'+m)+r'_1 hurt and out of food at .*F-25c4gh',log))>0
print(n)
for m in sorted(R): print(m.ljust(28),'died with/without',R[m],'line said in plays',U[m][0],dict(C[m][0]),'|',dict(C[m][1]))
a=[R[m][0] for m in sorted(R)];b=[R[m][1] for m in sorted(R)]; print(sum(a),sum(b),'fewer, one-sided p',P.stratified(b,a,n[0]) if n[0]==n[1] else '')
