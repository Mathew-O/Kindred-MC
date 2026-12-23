"""From each respawn to a shield in hand, or the next death, or the run's end. life.py <console>..."""
import sys
from gate import clock
from rod import *
C=Counter(); gone=[]; n=0; T=Counter(); hold=[]
for f in sys.argv[1:]:
    L=load(f); tk=clock(L)
    for w in('Kindred','Echo','Sol'):
        cuts=[i for i,l in enumerate(L) if f'{w} respawned at' in l]+[len(L)-1]
        for a,b in zip(cuts,cuts[1:]):
            n+=1; sh=ch=g=wv=x=None; food=False; isrun=b==len(L)-1
            for i in range(a,b+1):
                l=L[i]
                if w not in l: continue
                if g is None and re.search(w+r' goal at .*: End: Prepare',l): g=i
                if sh is None and re.search(w+r' (native_craft COMPLETED \[Craft shield|picked up \d+ minecraft:shield)',l): sh=i
                if ch is None and re.search(w+r' (native_craft COMPLETED \[Craft iron chestplate|picked up \d+ minecraft:iron_chestplate)',l): ch=i
                if wv is None and w+': its kit and food not had' in l: wv=i; what=l
                if x is None and w+' steps through the portal from overworld' in l: x=i
            C['lives']+=1; C['gate opened']+=g is not None
            if g:
                C['shield before gate']+=sh is not None and sh<g; C['shield after gate']+=sh is not None and sh>=g
                C['chest before gate']+=ch is not None and ch<g; C['chest after gate']+=ch is not None and ch>=g
            if wv: C['let go at the limit']+=1; C['.. without a shield']+='a shield' in what; C['.. food alone']+='a shield' not in what
            C['crossed']+=x is not None; C['.. let go first']+=x is not None and wv is not None and wv<x
            C['.. with a shield or chestplate got']+=x is not None and ((sh is not None and sh<x) or (ch is not None and ch<x))
            if sh is not None: hold.append(tk(sh)-tk(a)); k='shield back'
            elif isrun: k='run ended first'
            else: k='died first'; gone.append(tk(b)-tk(a))
            T[k]+=1
import statistics as S
print(dict(C)); print(dict(T),'shield back after, median',S.median(hold) if hold else None,'| died first after, median',S.median(gone),'within 6000:',sum(g<=6000 for g in gone),'within 24000:',sum(g<=24000 for g in gone))
