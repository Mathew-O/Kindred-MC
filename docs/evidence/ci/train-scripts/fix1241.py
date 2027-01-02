import subprocess,sys
S='/tmp/claude-0/s/969527828572/scratchpad/'; g=lambda r,p:subprocess.run(['git','show',r+':'+p],capture_output=True,text=True).stdout
p='docs/feature-spec.md'; row=lambda t:[l for l in t.split('\n') if l.startswith('| F-25c4ea9 |')][0]
o,t=row(g(':2',p)),row(g(':3',p))
subprocess.run([sys.executable,'-I',S+'fixrows.py','F-25c4ea9'],check=True)
L=open(p).read().split('\n')
i=[k for k,l in enumerate(L) if l.startswith('| F-25c4hz |')]; assert len(i)==1; r=L.pop(i[0])
j=[k for k,l in enumerate(L) if l.startswith('| F-25c4hy |')]; assert len(j)==1; L.insert(j[0]+1,r)
# F-25c4ea9 is LOOPS' since today: its row, with CI SPEED's read of e40c20 put in before the price.
a,b='**e40c20:** 20. ',' Remaining: the lead'; read=t[t.index(a):t.index(b)]; c='**Priced on e40c18'; assert o.count(c)==1
i=[k for k,l in enumerate(L) if l.startswith('| F-25c4ea9 |')][0]; L[i]=o.replace(c,read+' '+c); open(p,'w').write('\n'.join(L))
# The page: both added at its end; theirs first, it speaks of "the one above", and ours came after it.
q='docs/evidence/eval/food-into-the-nether/README.md'; base,O,T=(g(r,q) for r in (':1',':2',':3'))
assert O.startswith(base) and T.startswith(base); open(q,'w').write(T.rstrip('\n')+'\n\n---\n'+O[len(base):]); subprocess.run(['git','add',q],check=True); print('page both',len(base),len(O),len(T))
