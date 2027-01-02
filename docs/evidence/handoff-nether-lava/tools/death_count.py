#!/usr/bin/env python3
"""Deaths by kind in corpus results XMLs: one per testcase whose failure reads 'died again, as it did (<msg>)'.
Lava first; else the mob named after 'by' or 'escape' (Cave Spider counts as spider, Drowned as drowned); plain
'drowned' is drowned; a fall with no mob is fall; a death message with nothing else known is its first words."""
import sys, re, collections, xml.etree.ElementTree as E
MOBS = {'zombie':'zombie','skeleton':'skeleton','spider':'spider','cave spider':'spider','drowned':'drowned','creeper':'creeper',
        'warden':'warden','witch':'witch'}
def kind(msg):
    m = msg.lower()
    if 'lava' in m: return 'lava'
    who = re.search(r'(?:by|escape) ([a-z ]+?)(?: using.*)?$', m)
    if who:
        mob = who.group(1).strip()
        return MOBS.get(mob, 'other' if mob in ('husk',) else mob)
    if m.endswith(' drowned'): return 'drowned'
    if 'fell' in m or 'hit the ground' in m: return 'fall'
    return 'other'
def count(path):
    c = collections.Counter(); scenes = collections.defaultdict(list)
    for tc in E.parse(path).iter('testcase'):
        f = tc.find('failure')
        if f is None: continue
        mm = re.search(r'died again, as it did \((.*?)\)', (f.get('message') or '') + (f.text or ''))
        if mm and not mm.group(1).startswith('no progress'):
            k = kind(mm.group(1)); c[k] += 1; scenes[k].append(tc.get('name').split(' ')[0])
    return c, scenes
if __name__ == '__main__':
    for p in sys.argv[1:]:
        c, _ = count(p); print(p, sum(c.values()), dict(c.most_common()))
