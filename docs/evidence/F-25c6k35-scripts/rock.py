"""F-25c6k41's lines, and what came after each: usage: rock.py DIR ...   (DIR/SEED/SEED/console.txt)
For each: how far the nearest was, health then and the lowest told in 400 ticks, whether it was shut in within 300, and a death within 1,200."""
import glob, re, sys
from spells import lines
for d in sys.argv[1:]:
    for f in sorted(glob.glob(d + "/*/*/console.txt")):
        L, tick = lines(f)
        for i, l in enumerate(L):
            m = re.match(r"F-25c6k41: (\w+) is outmatched at .*?: (.*?), health ([\d.]+) \(tick (\d+)\)", l)
            if not m: continue
            p, t, low, died, shut = m[1], int(m[4]), float(m[3]), None, None
            for k in range(i, len(L)):
                at = tick(k) - t
                if at > 1200: break
                if L[k].startswith(p + " died"): died = at; break
                if at <= 300 and shut is None and re.match(p + r" goal at .*Hole up: (recover|wait|seal)", L[k]): shut = at
                h = re.search(rf"\b{p}\b.*?health ([\d.]+)", L[k])
                if h and at <= 400: low = min(low, float(h[1]))
            print(f.split("/")[-2], p, t, "|", m[2], "| health", m[3], "lowest", low, "| shut in after", shut, "| died after", died)
