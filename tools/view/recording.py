"""E-48 view v1. Only these fields may cross the public recording boundary."""

import gzip, io, json, re

PLAYERS = ("Kindred", "Sol", "Echo")
DIMS = ("overworld", "the_nether", "the_end")
STAGES = "wooden_tool stone_tools iron_ingot iron_pickaxe diamond obsidian portal_lit nether_entered blaze_rods eyes stronghold end dragon".split()
KINDS = (
    STAGES + "stuck rescue death blocked task_complete damage respawn dimension".split()
)
LIMIT = 2_000_000
STRIDES = {"diagnostic": 2, "standard": 5, "light": 10, "events": 20}


def check(condition):
    if not condition:
        raise ValueError("Invalid recording")


def fields(d, s):
    check(isinstance(d, dict) and set(d) == set(s.split()))


def num(n, minimum=0, maximum=10_000_000, integer=True):
    check(
        (type(n) == int or (not integer and type(n) == float))
        and minimum <= n <= maximum
    )


def position(p):
    for k in "xyz":
        num(p[k], -30000000, 30000000, False)


def token(s):
    check(
        isinstance(s, str)
        and re.fullmatch("[a-z][a-z0-9_]{0,62}", s)
        and not re.search(
            "token|secret|password|gh[pousr]_|github_pat|[a-z0-9]{28,}", s
        )
    )


def validate(s):
    fields(s, "version sequence profile goal budget palette frames complete")
    check(
        s["version"] == 1
        and type(s["complete"]) == bool
        and s["goal"] in ["DRAGON", "NETHER", "END", "NONE"]
    )
    stride = STRIDES[s["profile"]]
    num(s["sequence"], 0, 50000)
    num(s["budget"], 1)
    check(
        type(s["palette"]) == list
        and s["palette"][:2] == ["unknown", "air"]
        and len(s["palette"]) <= 2048
    )
    for key in s["palette"]:
        token(key)
    first = s["sequence"] * 200
    last = first - 1
    check(type(s["frames"]) == list and 1 <= len(s["frames"]) <= 101)
    bases = {}
    for f in s["frames"]:
        fields(f, "tick time dropped players events terrain")
        num(f["tick"], last + 1, min(first + 199, s["budget"]))
        last = f["tick"]
        num(f["dropped"])
        num(f["time"], 0, 10**13)
        check(
            type(f["players"]) == list
            and len(f["players"]) <= 3
            and type(f["events"]) == list
            and len(f["events"]) <= 64
        )
        seen = set()
        for p in f["players"]:
            if "intent" in p:
                task = p["intent"]
                fields(
                    task, "stage skill stuck" + (" target" if "target" in task else "")
                )
                token(task["stage"])
                token(task["skill"])
                num(task["stuck"])
                if "target" in task:
                    check(type(task["target"]) == list and len(task["target"]) == 3)
                    for x in task["target"]:
                        num(x, -30000000, 30000000)
            fields(
                p,
                "name dimension x y z eye yaw pitch health food armor xp day rain hand inventory nearby"
                + (" intent" if "intent" in p else ""),
            )
            check(
                p["name"] in PLAYERS
                and p["name"] not in seen
                and p["dimension"] in DIMS
                and type(p["rain"]) == bool
            )
            seen.add(p["name"])
            position(p)
            num(p["eye"], -4096, 4096, False)
            num(p["yaw"], -1e9, 1e9, False)
            num(p["pitch"], -90, 90, False)
            num(p["health"], 0, 2048, False)
            num(p["food"], 0, 20)
            num(p["armor"])
            num(p["xp"])
            num(p["day"], 0, 10**12)
            token(p["hand"])
            check(
                type(p["nearby"]) == list
                and len(p["nearby"]) <= 32
                and type(p["inventory"]) == list
                and len(p["inventory"]) <= 41
            )
            for item in p["inventory"]:
                fields(item, "type slot count")
                token(item["type"])
                num(item["slot"], 0, 40)
                num(item["count"], 1, 999)
            for mob in p["nearby"]:
                fields(mob, "type x y z")
                token(mob["type"])
                position(mob)
        for e in f["events"]:
            fields(e, "kind player tick")
            num(e["tick"], 0, last)
            check(e["player"] in PLAYERS and e["kind"] in KINDS)
        check(type(f["terrain"]) == dict and set(f["terrain"]).issubset(seen))
        for name, v in f["terrain"].items():
            if type(v) == list:
                check(name in bases and len(v) % 2 == 0 and len(v) <= 2 * bases[name])
                for j, x in enumerate(v):
                    num(x, 0, (bases[name] if not j % 2 else len(s["palette"])) - 1)
            else:
                fields(v, "dimension x y z size cells")
                check(v["dimension"] in DIMS)
                for k in "xyz":
                    num(v[k], -30000020, 30000020)
                num(v["size"], 1, 33)
                bases[name] = v["size"] ** 3
                check(
                    type(v["cells"]) == list
                    and len(v["cells"]) == bases[name]
                    and all(
                        type(x) == int and 0 <= x < len(s["palette"])
                        for x in v["cells"]
                    )
                )
    check(not s["complete"] or last == s["budget"])
    return s


def decode(blob):
    check(len(blob) <= LIMIT)
    with gzip.GzipFile(fileobj=io.BytesIO(blob)) as z:
        raw = z.read(12_000_001)
    check(len(raw) <= 12_000_000)
    return validate(json.loads(raw))


def encode(s):
    return gzip.compress(
        json.dumps(s, separators=(",", ":"), allow_nan=False).encode(),
        compresslevel=6,
        mtime=0,
    )


def identity(run, attempt, seed, batch, sha):
    check(
        re.fullmatch(r"[0-9]{1,18}", str(run))
        and re.fullmatch(r"[0-9]{1,5}", str(attempt))
        and re.fullmatch(r"-?[0-9]{1,19}(-r[0-9]{1,4})?", seed)
    )
    check(
        re.fullmatch("[a-zA-Z0-9._-]{1,80}", batch)
        and not re.search("(?i)token|secret|sk-|gh[pousr]_|github_pat", batch)
    )
    check(re.fullmatch("[a-f0-9]{40}", sha))
    return dict(
        id=f"{run}-{attempt}-{seed}",
        run=str(run),
        attempt=int(attempt),
        seed=seed,
        batch=batch,
        sha=sha,
    )


def extend(m, s, n):
    """Build a seek index without retaining any frames."""
    start, end = s["frames"][0], s["frames"][-1]
    if "parts" not in m:
        m.update(
            parts=[],
            events=[],
            players=[],
            version=1,
            profile=s["profile"],
            goal=s["goal"],
            budget=s["budget"],
            first=start["tick"],
            bytes=0,
            gaps=0,
            created=start["time"],
        )
    check(
        s["profile"] == m["profile"]
        and s["budget"] == m["budget"]
        and s["goal"] == m["goal"]
        and not m.get("complete")
    )
    check(not m["parts"] or s["sequence"] > m["parts"][-1][0])
    check(len(m["parts"]) < 5001 and m["bytes"] + n < 256_000_000)
    m["parts"].append([s["sequence"], start["tick"], end["tick"]])
    for f in s["frames"]:
        if f["tick"] - m.get("last", 0) > STRIDES[m["profile"]]:
            m["gaps"] += 1
        for p in f["players"]:
            if p["name"] not in m["players"]:
                m["players"].append(p["name"])
        for e in f["events"]:
            # Reserve space for later survival milestones even in a busy probe.
            limit = (
                1500
                if e["kind"] == "task_complete"
                else 3500 if e["kind"] == "blocked" else 5000
            )
            if len(m["events"]) < limit:
                m["events"].append(e)
            else:
                m["omittedEvents"] = m.get("omittedEvents", 0) + 1
        m["last"] = f["tick"]
    m.update(
        bytes=m["bytes"] + n,
        updated=end["time"],
        complete=s["complete"],
        dropped=end["dropped"],
    )


def summary(m):
    return {k: v for k, v in m.items() if k not in ("parts", "events")}


def save(path, data, mode=None):
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_suffix(".tmp")
    tmp.write_bytes(
        data
        if isinstance(data, bytes)
        else json.dumps(data, separators=(",", ":")).encode()
    )
    if mode is not None:
        tmp.chmod(mode)
    tmp.replace(path)


def export(dest, m, blobs):
    directory = dest / m["id"]
    for blob in blobs:
        s = decode(blob)
        clean = encode(s)
        extend(m, s, len(clean))
        save(directory / f"{s['sequence']}.json.gz", clean)
    if m.get("parts"):
        save(directory / "manifest.json", m)
        return summary(m)
