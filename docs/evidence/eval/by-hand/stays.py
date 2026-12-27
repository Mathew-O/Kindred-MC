"""F-25c6n25's size: stays in the Nether with no pickaxe, by the consoles and the moments the watchdog kept.  usage: stays.py GAMES_DIR...
A stay: from 3,600 ticks before a kept spell till its player's goal line is more than 8 blocks from that place, stays that overlap taken as one.
Makings (F-25c6n24's): 3 cobblestone or the like, and wood for 2 sticks, and a table or wood for one."""
import glob,json,math,re,sys
from collections import defaultdict
STONE={'cobblestone','cobbled_deepslate','blackstone'}
def made(inv):
  stone=sum(n for i,n in inv.items() if i in STONE); planks=sum(n for i,n in inv.items() if i.endswith('_planks')); logs=sum(n for i,n in inv.items() if re.search(r'(_log|_wood|_stem|_hyphae)$',i)); sticks=inv.get('stick',0); table=inv.get('crafting_table',0)
  wood=planks+4*logs-(0 if sticks>=2 else 2)
  return stone>=3 and wood>=(0 if table else 4)
