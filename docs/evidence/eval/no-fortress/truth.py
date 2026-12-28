"""DIAGNOSIS ONLY, never for the players' code: where a seed's Nether fortresses lie. truth.py SERVER_JAR WORKDIR OUT.json SEED ...
A vanilla 1.21.1 server at the seed, offline; `locate` from a grid of spots, then each start chunk's structure pieces read from its region file."""
import json, os, re, subprocess, sys, time
sys.dont_write_bytecode = True
H = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [H + "/../../../../tools/corpus"]
import boxdump
SPOTS = [(x, z) for x in range(-864, 865, 216) for z in range(-864, 865, 216)]


def seed(jar, work, s, port):
    d = os.path.join(work, str(s)); os.makedirs(d, exist_ok=True)
    open(d + "/eula.txt", "w").write("eula=true\n")
    open(d + "/server.properties", "w").write("level-seed=%s\nserver-ip=127.0.0.1\nserver-port=%d\nonline-mode=false\nview-distance=3\nsimulation-distance=3\nmax-tick-time=-1\nspawn-monsters=false\n" % (s, port))
    p = subprocess.Popen(["java", "-Xmx2G", "-jar", jar, "nogui"], cwd=d, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, bufsize=1)
    say = lambda c: (p.stdin.write(c + "\n"), p.stdin.flush())
    found, n = {}, 0
    for line in p.stdout:
        if "Done (" in line:
            for x, z in SPOTS: say("execute in minecraft:the_nether positioned %d 64 %d run locate structure minecraft:fortress" % (x, z))
        m = re.search(r"nearest minecraft:fortress is at \[(-?\d+), ~, (-?\d+)\]", line)
        if m or "Could not find" in line:
            n += 1
            if m: found[(int(m[1]), int(m[2]))] = 1
            if n == len(SPOTS):
                for x, z in found: say("execute in minecraft:the_nether run forceload add %d %d" % (x, z))
                time.sleep(20); say("save-all flush"); say("stop")
    p.wait(); out = []
    for x, z in sorted(found):
        c = boxdump.chunk(d + "/world/DIM-1/region", x >> 4, z >> 4); st = c["structures"]["starts"].get("minecraft:fortress") if c else None
        out.append(dict(start=[x, z], pieces=[k["BB"] for k in st["Children"]] if st and "Children" in st else None))
    return out


if __name__ == "__main__":
    jar, work, dst = sys.argv[1:4]; R = json.load(open(dst)) if os.path.exists(dst) else {}
    for i, s in enumerate(sys.argv[4:]):
        R[s] = seed(os.path.abspath(jar), work, s, 25701 + int(s) % 97); json.dump(R, open(dst, "w"))
        print(s, [(f["start"], f["pieces"] and len(f["pieces"])) for f in R[s]], flush=True)
