import sys, os, collections, glob, json
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import dc_main as dc
root = sys.argv[1]
meta = {}
for l in open(sys.argv[2]):
    f = l.rstrip("\n").split("\t"); meta[f[0]] = f
out = []
for gid in sorted(os.listdir(root)):
    runs = sorted(glob.glob(f"{root}/{gid}/run-*/results-*.xml"))
    for x in runs:
        log = dc.log_beside(x)
        if not log: continue
        lines = dc.read_lines(log)
        # names per scene: rerun deaths_by_scene with names
        placements, logins, died = [], [], collections.defaultdict(list)
        for i, line in enumerate(lines):
            m = dc.PLACED.search(line)
            if m: placements.append((i, m.group(1), int(m.group(2)), int(m.group(4)))); continue
            m = dc.LOGIN.search(line)
            if m: logins.append((i, m.group(1), float(m.group(2)), float(m.group(4)))); continue
            m = dc.DIED.search(line)
            if m: died[m.group(1)].append((i, m.group(2)))
        first = {}
        for n, (i, scene, px, pz) in enumerate(placements):
            later = [p for p in placements[n+1:] if abs(p[2]-px) < dc.NEAR and abs(p[3]-pz) < dc.NEAR]
            until = later[0][0] if later else len(lines)
            names = {nm for (j, nm, lx, lz) in logins if i < j < until and abs(lx-px) < dc.NEAR and abs(lz-pz) < dc.NEAR}
            ds = sorted((j, nm, msg) for nm in names for (j, msg) in died[nm] if i < j < until)
            if ds: first[scene] = ds[0]
        rec = dc.recorded(x)
        nlava = 0
        for name, message, _ in rec:
            scene = name.split(".", 1)[1] if name.startswith("corpus.") else name
            if scene.startswith("spacer."): scene = scene[len("spacer."):]
            if scene in first and dc.kind(first[scene][2]) == "lava":
                nlava += 1
                out.append(dict(gate=gid, run=os.path.basename(x), scene=scene, player=first[scene][1], line=first[scene][0], msg=first[scene][2], rec=dc.kind(message)))
        out.append(dict(gate=gid, run=os.path.basename(x), total=nlava))
json.dump(out, open(sys.argv[3], "w"), indent=0)
