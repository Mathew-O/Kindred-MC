"""Bricks and blaze spawners of each folder r*/ of kept DIM-1 regions, to r*.pkl for onany.py: python3 -I fort.py. Diagnosis only."""
import sys,glob,os,pickle
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from mca import *
for d in sorted(glob.glob('r*')):
    br=set(); sp=[]
    for f in glob.glob(d+'/*.mca'):
        if os.path.getsize(f)<8192: continue
        for ch in chunks(f):
            for p,n in blocks(ch,lambda n:n in('minecraft:nether_bricks','minecraft:nether_brick_fence','minecraft:nether_brick_stairs')): br.add(p)
            for e in ch.get('block_entities',[]):
                if 'pawner' in e['id'] and 'blaze' in str(e): sp.append((e['x'],e['y'],e['z']))
    pickle.dump((br,sp,[]),open(d+'.pkl','wb')); print(d,len(br),'spawners',sp, [(min(p[i] for p in br),max(p[i] for p in br)) for i in range(3)] if br else '')
