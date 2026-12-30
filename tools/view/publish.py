"""Bounded Pages library. The root manifest lists small summaries only."""

import sys, json, io, zipfile, re, datetime, shutil, zlib
from pathlib import Path, PurePosixPath
from recording import (
    encode,
    export,
    save,
    check,
    num,
    token,
    position,
    summary,
    DIMS,
    PLAYERS,
    identity,
    LIMIT,
)

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools/dashboard"))
from collect import api, pages

DEST = ROOT / "dashboard/public/view"
ERRORS = (
    KeyError,
    TypeError,
    ValueError,
    OverflowError,
    AttributeError,
    IndexError,
    RecursionError,
    zipfile.BadZipFile,
    EOFError,
    zlib.error,
    NotImplementedError,
    OSError,
)


def snapshot(dest, meta, d, text):
    # F-27 keeps an incident scene, not the preceding game. No inventory NBT,
    # saved memory, task text, chat or log lines are included.
    name = d["player"]
    dim = d["dimension"].removeprefix("minecraft:")
    tick = d["tick"]
    num(tick)
    check(
        name in PLAYERS
        and dim in DIMS
        and d["kind"] in ("death", "spell")
        and d["size"] == [33, 17, 33]
    )
    x, y, z = d["origin"]
    for value in (x, y, z):
        num(value, -30000000, 30000000)
    colors = {"unknown": 0, "air": 1}
    cells = [0] * 33**3
    for a, b, c, state in re.findall(
        r'\{pos: \[(\d{1,2}), (\d{1,2}), (\d{1,2})\], state: "minecraft:([a-z0-9_]+)(?=["\[])',
        text,
    ):
        i, j, k = map(int, (a, b, c))
        check(i < 33 and j < 17 and k < 33)
        token(state)
        cells[i + 33 * (k + 33 * j)] = colors.setdefault(state, len(colors))
    check(2 < len(colors) <= 2048)
    px, py, pz = d["at"]
    p = dict(
        name=name,
        dimension=dim,
        x=x + px,
        y=y + py,
        z=z + pz,
        yaw=d["yaw"],
        pitch=d["pitch"],
        health=d["health"],
        food=d["food"],
        day=d["timeOfDay"],
        rain=d["raining"],
    )
    position(p)
    for k in ("yaw", "pitch", "health", "food", "day"):
        num(p[k], -1e9, 1e12, False)
    check(type(p["rain"]) == bool)
    e = dict(player=name, kind="stuck" if d["kind"] == "spell" else "death", tick=tick)
    volume = dict(dimension=dim, x=x, y=y, z=z, size=33, cells=cells)
    frame = dict(
        tick=tick,
        players=[p],
        terrain={name: volume},
        events=[e],
        dropped=0,
        time=meta["created"],
    )
    body = encode(dict(version=1, sequence=0, palette=list(colors), frames=[frame]))
    m = {
        **meta,
        "id": meta["id"] + "-" + name + "-" + str(tick),
        "profile": "snapshot",
        "version": 1,
        "first": tick,
        "last": tick,
        "updated": meta["created"],
        "parts": [[0, tick, tick]],
        "events": [e],
        "players": [name],
        "incident": e["kind"],
        "bytes": len(body),
        "complete": False,
        "gaps": 0,
        "dropped": 0,
    }
    save(dest / m["id"] / "0.json.gz", body)
    save(dest / m["id"] / "manifest.json", m)
    return summary(m)


def read_member(z, info, limit=LIMIT):
    with z.open(info) as f:
        data = f.read(limit + 1)
    check(len(data) <= limit)
    return data


def members(z):
    items = z.infolist()
    check(len(items) <= 5000 and sum(i.file_size for i in items) <= 512_000_000)
    for i in items:
        p = PurePosixPath(i.filename)
        check(
            not (i.flag_bits & 1)
            and not p.is_absolute()
            and ".." not in p.parts
            and not re.search(r"[:\\]", i.filename)
            and (i.external_attr >> 16) & 0o170000 != 0o120000
            and (i.compress_size == 0 or i.file_size <= max(65536, i.compress_size * 1000))
        )
    return items


def archive(dest, meta, blob):
    with zipfile.ZipFile(io.BytesIO(blob)) as z:
        groups = {}
        for i in members(z):
            if i.is_dir():
                continue
            m = re.fullmatch(
                r"(-?\d{1,19}(?:-r\d{1,4})?)/(\d{1,5})\.json\.gz", i.filename
            )
            check(m and m[1].split("-r")[0] == meta["seed"] and i.file_size <= LIMIT)
            seqs = groups.setdefault(m[1], {})
            check(int(m[2]) not in seqs)
            seqs[int(m[2])] = i
        for seed, seqs in groups.items():
            m = {**meta, "id": meta["id"] + seed[len(meta["seed"]) :], "seed": seed}
            result = export(dest, m, (read_member(z, seqs[k]) for k in sorted(seqs)))
            if result:
                yield result


def incidents(dest, meta, blob):
    with zipfile.ZipFile(io.BytesIO(blob)) as z:
        files = {x.filename: x for x in members(z) if x.file_size <= LIMIT}
        for key in files:
            if not key.startswith(meta["seed"] + "/replays/") or not key.endswith(
                "/replay.json"
            ):
                continue
            try:
                yield snapshot(
                    dest,
                    meta,
                    json.loads(read_member(z, files[key])),
                    read_member(z, files[key[:-4] + "snbt"]).decode(),
                )
            except ERRORS:
                continue


def stamp(s):
    return int(datetime.datetime.fromisoformat(s).timestamp() * 1000)


def build(data, remote=True):
    out = []
    # Never include expired, orphaned, or previously generated files.
    if DEST.exists():
        shutil.rmtree(DEST)
    used = set()
    for b in data["batches"]:
        if (
            not b["id"].startswith("docs/evidence/")
            or not re.fullmatch("[a-zA-Z0-9._/-]+", b["id"])
            or ".." in b["id"]
        ):
            continue
        for f in sorted((ROOT / b["id"]).parent.glob("*/replays/*/*/replay.json")):
            seed = f.parents[3].name
            if not re.fullmatch("-?[0-9]{1,19}", seed):
                continue
            meta = dict(
                id="evidence-" + str(len(out)),
                run=b["id"],
                batch=b["name"],
                seed=seed,
                created=stamp(b["date"]),
            )
            try:
                out.append(
                    snapshot(
                        DEST,
                        meta,
                        json.loads(f.read_bytes()),
                        f.with_suffix(".snbt").read_text(),
                    )
                )
            except ERRORS:
                continue
    if remote:
        # Only trust workflow provenance, never metadata or paths supplied in ZIPs.
        remaining = 160_000_000
        for j, r in enumerate(data["runs"][:30]):
            if not r.get("buildSha") or remaining <= 0:
                continue
            # Prefer full playbacks to incidental snapshots under the transfer ceiling.
            for a in sorted(
                pages(r["id"], "artifacts"),
                key=lambda item: not item["name"].startswith("e40-view-"),
            ):
                if a["expired"] or a["size_in_bytes"] > min(remaining, 64000000):
                    continue
                match = re.fullmatch(r"e40-(view|seed)-(-?\d+)-(\d+)", a["name"])
                if (
                    not match
                    or int(match[3]) != r["attempt"]
                    or (match[1] == "seed" and j != 0)
                ):
                    continue
                try:
                    m = identity(
                        r["id"], r["attempt"], match[2], r["name"], r["buildSha"]
                    )
                    m.update(created=stamp(r["date"]), status=r["status"])
                    filename = str(a["id"]) + ".zip"
                    cache = ROOT / "run/view-public-cache" / str(a["id"])
                    used.add(cache)
                    remaining -= a["size_in_bytes"]
                    if not (cache / "index.json").exists():
                        fn = incidents if match[1] == "seed" else archive
                        blob = api(filename, f"actions/artifacts/{a['id']}/zip", True)
                        entries = list(fn(cache, m, blob))
                        save(cache / "index.json", entries)
                    for item in json.loads((cache / "index.json").read_text()):
                        check(re.fullmatch("[a-zA-Z0-9_-]+", item["id"]))
                        shutil.copytree(
                            cache / item["id"], DEST / item["id"], dirs_exist_ok=True
                        )
                        out.append(item)
                except ERRORS:
                    print("Skipped invalid view artifact", a["id"])
        for directory in (ROOT / "run/view-public-cache").glob("*"):
            if directory not in used and directory.is_dir():
                shutil.rmtree(directory)
    save(DEST / "index.json", sorted(out, key=lambda m: m["created"], reverse=True))
    print(len(out), "view entries")


if __name__ == "__main__":
    build(
        json.loads((DEST.parent / "data.json").read_bytes()),
        "--offline" not in sys.argv,
    )
