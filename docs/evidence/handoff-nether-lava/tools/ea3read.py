import re,glob,collections,sys
S='/tmp/claude-0/s/972100221791/scratchpad/runs/'
names=['Hungrygate','Fullgate','Gatelimit','Fedgate','Sated','Starveling','Forager','Provisioned']
crit=dict(Hungrygate='byday',Fullgate='withafullbar',Gatelimit='afterawholeday',Fedgate='withbreaditislet',Sated='wellfed',Starveling='nofoodtobehad',Forager='ananimalup',Provisioned='withfoodheld',Hungryhome='nothingtoeatitgoeshome',Fedtrip='withbreaditstays')
for side,g in (('change',['ea3c_a[0-9]*','ea3c_b[0-9]*']),('without',['ea3m_[0-9]*'])):
    fs=[f for x in g for f in glob.glob(S+x+'.log') if 'required tests' in open(f,errors='replace').read()]
    fail=collections.Counter(); at=collections.defaultdict(list); far=[]
    for f in fs:
        t=open(f,errors='replace').read()
        for n,k in crit.items():
            if re.search(r'\(Minecraft\)    - \S*'+k,t): fail[n]+=1
        for n in names:
            m=re.search(r'\(Kindred\) '+n+r': crossed at (-?\d+), food (-?\d+)',t)
            if m: at[n].append((int(m[1]),int(m[2])))
        for n in('Hungryhome','Hungryfar','Fedtrip'):
            m=re.search(r'Hungry-trip fixture: ([^:]*): '+n+r': (\d+) ticks',t)
            if m: at[n].append((m[1][:12],int(m[2])))
    print('==',side,len(fs),'runs'); 
    for n in list(crit)+['Hungryfar']: print('  ',n,'failed',fail[n],sorted(at[n],key=str)[:20])
