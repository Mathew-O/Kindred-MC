import sys, os, datetime
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import dc_main as dc
for x in sys.argv[1:]:
    lines = dc.read_lines(dc.log_beside(x))
    kinds, rows = dc.actual(x, lines)
    for scene, rec, msg, n in rows:
        if not msg: continue
        k = dc.kind(msg)
        if k not in ('lava', 'fall', 'other'): continue
        player = msg.split()[0]
        # its death line
        di = next(i for i, l in enumerate(lines) if f"(Kindred) {player} died at" in l and msg in l)
        def t(l):
            try: return datetime.datetime.strptime(l[1:9], '%H:%M:%S')
            except ValueError: return end0
        end0 = datetime.datetime.strptime(lines[di][1:9], '%H:%M:%S'); end = end0; acts = []
        j = di
        while j > 0 and (end - t(lines[j-1])).total_seconds() <= 10:
            j -= 1
            l = lines[j]
            if player in l and (("(F-25c6h1)" in l) or ("(F-25c6h1c)" in l and "lava checks" not in l)):
                acts.append(l[1:9] + " " + l.split("(Kindred) ", 1)[1][:150])
        print(f"{os.path.basename(x)} {k:5} {scene} {player} acting={len(acts)}")
        for a in reversed(acts): print("     ", a)
