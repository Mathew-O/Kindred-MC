import sys
from errand import *
tl=tt=lives=0
for f in sys.argv[1:]:
    L=load(f); tk=clock(L); s=re.search(r'-(\d+)-console',f)[1]
    for w in ('Kindred','Echo','Sol'):
        cuts=[i for i,l in enumerate(L) if f'{w} respawned at' in l]+[len(L)-1]
        for k,(a,b) in enumerate(zip(cuts,cuts[1:]),1):
            g=next((i for i in range(a,b) if re.search(w+r' goal at .*: End: Prepare',L[i])),None)
            if g is None or not any(w in L[i] and 'F-25c6k7)' in L[i] and 'chestplate' in L[i] for i in range(g,b)): continue
            e=next((i for i in range(g,b) if w+': its kit and food not had' in L[i]),b)
            ld=[i for i in range(g,e) if re.search(w+r' native_smelt COMPLETED \[Load raw iron',L[i])]
            tkn=[i for i in range(g,e) if re.search(w+r' native_smelt COMPLETED \[Take smelted iron',L[i])]
            if not ld: continue
            lives+=1; tl+=len(ld); tt+=len(tkn)
            print(f'\n== {s} {w} {k}: loads {len(ld)} takes {len(tkn)}')
            i=ld[0]; nx=[]
            for j in range(i,min(e,i+6000)):
                if w in L[j] and re.search(r'goal at|picked up 1 minecraft:(furnace|crafting|raw_iron|iron_ingot)|native_\w+ (BLOCKED|CANCELLED)|made the adv',L[j]):
                    q=re.sub(r'^.*?INFO\]:? ','',L[j]).replace('End: Prepare: ','')
                    q=re.sub(r': (clear|step|back|to the wall|advance).*','',q); core=re.sub(r'goal at .*?: ','',q)
                    if not nx or nx[-1][1]!=core: nx.append((tk(j)-tk(i),core,q))
                if len(nx)>7: break
            for t,_,q in nx: print('   +%d %s'%(t,q[:150]))
print(lives,'lives loaded',tl,'took',tt)
