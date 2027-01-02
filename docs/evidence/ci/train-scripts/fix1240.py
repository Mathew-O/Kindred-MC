# in the stopped merge of #1240: its owner's row F-25c4hg whole, with the status its owner gave for the join
import subprocess,sys
S='/tmp/claude-0/s/969527828572/scratchpad/'
subprocess.run([sys.executable,'-I',S+'fixrows.py','F-25c4hg'],check=True)
p='docs/feature-spec.md'; L=open(p).read().split('\n'); i=[k for k,l in enumerate(L) if l.startswith('| F-25c4hg |')]; assert len(i)==1
c=L[i[0]].split(' | '); c[1]='In progress 2026-12-28 (merged, #1204; its mark met in e40c20, 13.3 minutes, but it walled 8675309 Kindred in for 156 minutes ([e40c20](evidence/eval/e40c20/notes.md)): a veto built and counted, every bar met; ten full games to come)'
L[i[0]]=' | '.join(c); open(p,'w').write('\n'.join(L))
