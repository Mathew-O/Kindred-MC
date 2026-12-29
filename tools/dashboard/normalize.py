"""Project untrusted evidence onto the public score vocabulary. Never extract archives."""

from collections import deque
import io, json, re, sys, tempfile, zipfile
from pathlib import Path, PurePosixPath
import jsonschema

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools/eval"))
import score, compare

PLAYERS = ("Kindred", "Sol", "Echo")
CAUSES = score.NOT_MOBS | set(
    "zombie_villager piglin husk blaze pillager slime panda drowned enderman zombie spider wither_skeleton piglin_brute witch zombified_piglin phantom hoglin magma_cube falling_stalactite warden stray ghast cave_spider creeper skeleton polar_bear wolf silverfish ender_dragon endermite bogged guardian ravager vex vindicator evoker".split()
)
PLAYER = "furthestIndex deaths stuckSpells stuckMinutes legLatchedMinutes rescues rescuesUnstuck rescueAsks rescueSpells rescueSpellsOut rescueRounds tokens bridgeBlocks chunkLoads blockedForReconciliation blockedMinutes".split()
METRICS = "done blocked cutShort worstRepeat resumedPct stuck recoveredPct walksInVain".split()
SCHEMA = json.loads(Path(__file__).with_name("schema.json").read_text())
validate = jsonschema.Draft202012Validator(SCHEMA).validate


def number(x):
    return type(x) in (float, int) and -1 <= x <= 10**13


def project(d, keys):
    return {k: d[k] for k in keys if number(d.get(k))}


def safe(s):
    return (
        s
        if re.fullmatch(r"[a-zA-Z0-9._/-]{1,80}", s)
        and not re.search(
            r"(?i)gh[pousr]_|github_pat|sk-|token|secret|password|[a-z0-9]{32,}", s
        )
        else "withheld"
    )


def scenario(s):
    out = []
    for item in s.split(";"):
        k, _, v = item.strip().partition("=")
        if k in "starters goal edits ticks sprint strategist voice keep lessons atlas rescue advice cap".split() and re.fullmatch(
            r"Kindred|Sol|Echo|(?:Kindred|Sol|Echo)(?:,(?:Kindred|Sol|Echo))+|dragon|nether|iron|survival|on|off|none|all|[0-9]{1,10}",
            v,
        ):
            out.append(k + "=" + v)
        else:
            out.append("?")
    return "; ".join(out)


# Only emit controlled words and numeric watchdog matches. Never serialize console lines.
ACTION = re.compile(
    r"\b(craft|mine|dig|fight|climb|walk|place|pick up|picked up|swim|attack|eat|rescue|smelt|flee|wait|pillar|bridge|jump|cast|clear|collect|blocked)\b",
    re.I,
)


def annotate(stream, record):
    windows = {name: deque(maxlen=score.STUCK_WINDOW) for name in PLAYERS}
    targets = {}
    for name, p in record.get("players", {}).items():
        if name not in windows:
            continue
        for e in p.get("stuck", []):
            e.pop("_context", None)
            targets.setdefault(tuple(e.get(k) for k in "xyz"), deque()).append(
                (name, e)
            )
    while raw := stream.readline(4096):
        body = raw.decode(errors="replace").partition("]: ")[2]
        name = body.partition(" ")[0]
        if name in windows:
            windows[name].append(body)
        match = score.STUCK_AT.search(body)
        if match:
            candidates = targets.get(tuple(int(v) for v in match.groups()))
            if not candidates:
                continue
            name, event = candidates.popleft()
            actions = [
                m[1].lower() for line in windows[name] if (m := ACTION.search(line))
            ]
            event["_context"] = (score.stuck_kind(windows[name]), actions[-5:])


def readzip(blob):
    if len(blob) > 64_000_000:
        raise ValueError("archive size")
    result = {}
    with zipfile.ZipFile(io.BytesIO(blob)) as z:
        if (
            len(z.infolist()) > 5000
            or sum(i.file_size for i in z.infolist()) > 512_000_000
        ):
            raise ValueError("archive expansion")
        for i in z.infolist():
            p = PurePosixPath(i.filename)
            if (
                p.is_absolute()
                or ".." in p.parts
                or "\\" in i.filename
                or ":" in i.filename
                or (i.external_attr >> 16) & 0o170000 == 0o120000
            ):
                raise ValueError("unsafe member")
            if p.name in (
                "summary.json",
                "summary.md",
                "hosts.md",
                "eval-result.json",
                "build.json",
                "commit.txt",
            ):
                key = p.name
                if key == "eval-result.json":
                    if not re.fullmatch(r"-?\d{1,20}(?:-r\d+)?", p.parent.name):
                        raise ValueError("record path")
                    key = p.parent.name + "/eval-result.json"
                if i.file_size > 8_000_000 or key in result:
                    raise ValueError("invalid evidence member")
                result[key] = z.read(i).decode()
        records = {}
        for key in list(result):
            if key.endswith("/eval-result.json"):
                records[key.split("/")[0]] = json.loads(result.pop(key))
        for member in z.infolist():
            path = PurePosixPath(member.filename)
            if (
                path.name == "console.txt"
                and path.parent.name in records
                and member.file_size <= 48_000_000
            ):
                with z.open(member) as stream:
                    annotate(stream, records[path.parent.name])
        if records:
            result["records"] = records
    return result


def raw_summary(raw, name):
    with tempfile.TemporaryDirectory() as tmp:
        for seed, d in raw.items():
            if not re.fullmatch("-?[0-9]{1,20}(?:-r[0-9]+)?", seed):
                raise ValueError("seed")
            path = Path(tmp) / seed
            path.mkdir()
            (path / "eval-result.json").write_text(json.dumps(d))
        s = score.score(Path(tmp), use_metrics=False)
        s["build"] = name
        return s


def events(p):
    out = []
    for kind in ["deaths", "stuck", "rescues"]:
        for e in p.get(kind, [])[:500]:
            if not number(e.get("tick")):
                continue
            item = {
                "tick": e["tick"],
                "kind": kind,
                **project(e, ["hunger", "light", "attempt"]),
            }
            if kind == "deaths":
                cause = score.cause_of(e["cause"])
                item["cause"] = cause if cause in CAUSES else "other"
                for key in ["stage", "task"]:
                    value = e.get(key, "").split(":")[0] if e.get(key) else ""
                    if (
                        value.lower()
                        in "iron wood stone diamond obsidian nether dragon food shelter portal blaze combat nothing mine walk craft attack escape".split()
                    ):
                        item[key] = value
            if kind == "stuck" and isinstance(e.get("_context"), tuple):
                item["category"], item["actions"] = e["_context"]
            out.append(item)
    return sorted(out, key=lambda e: e["tick"])


def normalize(files, name, raw=None):
    raw = raw or {}
    if "summary.json" in files:
        s = json.loads(files["summary.json"])
        fmt = "JSON"
    elif raw:
        s = raw_summary(raw, name)
        fmt = "records"
    else:
        s = compare.from_markdown(files["summary.md"], name)
        fmt = "Markdown"
    if not s["perSeed"]:
        raise ValueError("no scored worlds")
    kinds = s.get("kinds", [])
    kind = (
        "earned"
        if kinds == ["earned"]
        and not s.get("freeSwitches")
        and not s.get("stageBatch")
        and not json.loads(files.get("build.json", "{}")).get("stageBatch")
        and fmt != "records"
        else (
            "staged"
            if s.get("stageBatch")
            or s.get("freeSwitches")
            or any("stag" in x for x in kinds)
            else "unknown"
        )
    )
    hosts = {
        seed: dict(minutes=float(m), tps=float(t), cores=int(c))
        for seed, m, t, c in re.findall(
            r"^\| (-?\d+(?:-r\d+)?) \| ([\d.]+) \| ([\d.]+) \| (\d+) \|",
            files.get("hosts.md", ""),
            re.M,
        )
    }
    worlds = []
    for seed, w in s["perSeed"].items():
        players = {}
        for n, p in w["players"].items():
            if n not in PLAYERS:
                continue
            a = project(p, PLAYER)
            for key, keys in [
                ("metrics", METRICS),
                ("minutesTo", score.STAGES),
                ("stuckKinds", score.STUCK_KINDS + ["unmatched"]),
                ("deathKinds", score.DEATH_KINDS),
                ("causes", sorted(CAUSES)),
            ]:
                if isinstance(p.get(key), dict):
                    a[key] = project(p[key], keys)
            if seed in raw and raw[seed].get("ticksRun") == w["ticksRun"]:
                a["events"] = events(raw[seed]["players"].get(n, {}))
            players[n] = a
        worlds.append(
            dict(
                seed=seed,
                complete=w.get("complete"),
                players=players,
                **project(w, ["ticksRun", "teamFurthestIndex", "teamDeathsPerHour"]),
                **hosts.get(seed, {}),
            )
        )
    b = dict(
        name=safe(s.get("build") or name),
        kind=kind,
        format=fmt,
        scenario=" / ".join(map(scenario, s.get("scenarios", []))) or "?",
        worlds=worlds,
        incomplete=bool(
            s.get("missing")
            or s.get("short")
            or s.get("otherJars")
            or any(w["complete"] != True for w in worlds)
        ),
    )
    b["deathMedian"] = score.spread([w["teamDeathsPerHour"] for w in worlds])["median"]
    validate(b)
    return b
