"""Thinking-time test: one kept world on two builds in turn. run.py as it is, but its same-build guard for stage worlds is set aside here, on purpose:
this measures time, and claims nothing the players earn."""
import sys,json,importlib.util
from pathlib import Path
S=Path('/tmp/claude-0/s/532408999086/scratchpad'); sp=importlib.util.spec_from_file_location('r',S/'e40p/tools/eval/run.py'); r=importlib.util.module_from_spec(sp); sp.loader.exec_module(r)
import os
W=os.environ.get('TW_WORLD','8675309'); st=S/('tw/stage/stage-world' if W=='8675309' else 'tw/stage%s/stage-world'%os.environ.get('TW_STAGE',W)); want=r.digest(st/'world'); info={'seed':W,'line':'e40c11r-97a9e8f end of run','sha256':want}
KEEP=['--keep-world'] if os.environ.get('TW_KEEP') else []
r.stage_of=lambda given,sha:(st,info)
ticks=sys.argv[1]
import shutil
prepare=r.prepare
def with_note(folder,*a,**k):
    prepare(folder,*a,**k); shutil.copy2(S/'latenote/build/libs/late-note-1.jar',folder/'mods')
r.prepare=with_note
for name in sys.argv[2:]:
    jar=S/('tw/jar11' if name.startswith('old') else 'tw/jar12' if name.startswith('new') else 'tw/jarmain' if name.startswith('main') else 'tw/jarten' if name.startswith('tenR') else 'tw/jarjoint2' if name.startswith('joint2') else 'tw/jarlong' if name.startswith('long') else 'tw/jarall3' if name.startswith('all3') else 'tw/jarbase' if name.startswith('base') else 'tw/jarwater_f498' if name.startswith('f498') else 'tw/jarf35' if name.startswith('f35') else 'tw/jarwater' if name.startswith('water') else 'tw/jarheld' if name.startswith('held') else 'tw/jar'+name[1:3])/'kindred-mc-0.1.0-SNAPSHOT.jar'
    assert r.digest(st/'world')==want
    sys.argv=['run.py','--jar',str(jar),'--name',name+'-stage','--from-stage',str(st),*KEEP,'--timeout','5400','--out',str(S/'tw/out'),'--scenario','starters=Kindred,Sol,Echo; goal=dragon; edits=on; ticks=%s; sprint=on; strategist=off; voice=off; keep=none; lessons=on; atlas=on; rescue=on; advice=on'%ticks]
    r.main()
