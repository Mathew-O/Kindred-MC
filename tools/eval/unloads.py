#!/usr/bin/env python3
"""How often a flushing save would hang a live server, read at every tick with no flush at all (F-22c158a). Test-only.

  ./gradlew -p tools/eval/unload-count build          (the reader, a small mod with a build of its own)
  tools/eval/unloads.py run --ref HEAD --name unloads --seeds 101 --scenario "...; sprint=off" [run.py's other arguments]
      run.py as it is, with the reader beside the mod. With --pack before the rest, the Factions pack's other mods (each
      checked against its SHA-512), its config and its view and simulation distances too.
  tools/eval/unloads.py report run/eval/<build>...    (each seed's counts, then all; exit 1 when a seed's are missing)

What is counted is docs/evidence/F-22c158a.md's, Amendment 2. Python 3 standard library only.
"""
import hashlib
import importlib.util
import json
import shutil
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
PACK = HERE.parents[1] / "packs" / "factions"
READER = HERE / "unload-count" / "build" / "libs" / "unload-count-1.jar"
KEPT = "unload-count.jsonl"
LOAD_KEYS = ("view-distance", "simulation-distance", "max-tick-time", "sync-chunk-writes")
LENGTHS = ((1, "1"), (20, "2-20"), (200, "21-200"), (1200, "201-1,200"), (None, "over 1,200"))


def runner():
    spec = importlib.util.spec_from_file_location("eval_run", HERE / "run.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def pack_mods(cache, fetch):
    """The pack's mods but Fabric API (run.py brings the pinned one), downloaded once and checked."""
    mods = []
    for entry in json.loads((PACK / "modrinth.index.json").read_text(encoding="utf-8"))["files"]:
        name = Path(entry["path"]).name
        if name.startswith("fabric-api-"):
            continue
        target = cache / "pack" / name
        if not target.is_file():
            target.parent.mkdir(parents=True, exist_ok=True)
            fetch(entry["downloads"][0], target)
        if hashlib.sha512(target.read_bytes()).hexdigest() != entry["hashes"]["sha512"]:
            target.unlink()
            sys.exit("%s is not the file the pack names (SHA-512)" % name)
        mods.append(target)
    return mods


def pack_load():
    """The pack's own settings that shape how chunks load, as server.properties lines."""
    lines = (PACK / "server.properties").read_text(encoding="utf-8").splitlines()
    return [line for line in lines if line.split("=", 1)[0] in LOAD_KEYS]


def run(arguments):
    pack = "--pack" in arguments
    arguments = [a for a in arguments if a != "--pack"]
    if not READER.is_file():
        sys.exit("No reader: ./gradlew -p tools/eval/unload-count build")
    module = runner()
    prepare, finish = module.prepare, module.finish

    def with_reader(folder, *rest, **named):
        prepare(folder, *rest, **named)
        extra = [READER] + (pack_mods(folder.parents[1] / "cache", module.fetch) if pack else [])
        for jar in extra:
            shutil.copy2(jar, folder / "mods" / jar.name)
        if pack:
            shutil.copytree(PACK / "config", folder / "config", dirs_exist_ok=True)
            with open(folder / "server.properties", "a", encoding="utf-8") as f:   # a key's last line is the one read
                f.write("\n".join(pack_load()) + "\n")
        (folder / "extra-mods.json").write_text(json.dumps([jar.name for jar in extra]) + "\n", encoding="utf-8")

    def without_reader(folder, *rest, **named):
        for name in json.loads((folder / "extra-mods.json").read_text(encoding="utf-8")):   # run.json names the first jar left
            (folder / "mods" / name).unlink(missing_ok=True)
        shutil.rmtree(folder / "backup", ignore_errors=True)   # Textile Backup's own, taken at the stop
        return finish(folder, *rest, **named)

    module.prepare, module.finish = with_reader, without_reader
    sys.argv = ["run.py"] + arguments
    module.main()


def read(folder):
    """One seed's counts: the last line of totals, and its episodes. None when the reader wrote no totals."""
    try:
        lines = [json.loads(line) for line in (folder / KEPT).read_text(encoding="utf-8").splitlines() if line.strip()]
    except (OSError, ValueError):
        return None
    totals = [line for line in lines if line["kind"] != "episode"]
    if not totals or not totals[-1]["ticks"]:
        return None
    try:
        info = json.loads((folder / "run.json").read_text(encoding="utf-8"))
    except (OSError, ValueError):
        info = {}
    return {"seed": folder.name, "whole": totals[-1]["kind"] == "stop", "stopHung": bool(info.get("stopHung")), **totals[-1],
            "sprinted": any(t["sprinting"] for t in totals), "held": [e for e in lines if e["kind"] == "episode" and e["held"]]}


def share(part, whole):
    return "%d (%.3f%%)" % (part, 100 * part / whole) if whole else "0"


def flush_of(c):
    """Ticks in the state on which a flush would run no chunk work first. The first reader did not write it: with no tick
    in the state at all it is 0 all the same, and otherwise not known."""
    return c.get("flush_hang", 0 if not c["hang"] else "not read")


def report(folders):
    places = [f.parent for build in folders for f in sorted(Path(build).glob("*/run.json"))]
    seeds = {place: read(place) for place in places}
    lines = ["| Seed | Ticks | Over 50 ms | No time left | **In the state a stop hangs on** | **of those, a flush would not wait first** | of those, no time left | of those, over 50 ms | "
             "of those, every such chunk accessible | Only a save unfinished | Unload tasks made | Episodes | Longest, ticks | Its own stop |", "| --- |" + " --- |" * 13]
    for place, c in seeds.items():
        if c is None:
            lines.append("| %s | MISSING |" % place.name + " - |" * 12)
            continue
        n = c["ticks"]
        lines.append("| %s | %s%s | %s | %s | **%s** | **%s** | %d | %d | %d | %d | %s | %d | %s | %s |" % (
            c["seed"], "{:,}".format(n), "" if c["whole"] else " (CUT SHORT)", share(c["late"], n), share(c["no_time"], n), share(c["hang"], n),
            flush_of(c), c["hang_no_time"], c["hang_late"], c["hang_accessible_only"], c["save_only"], "{:,}".format(c["made"]), len(c["held"]),
            max((e["held"] for e in c["held"]), default="-"), "hung" if c["stopHung"] else "ended"))
    good = [c for c in seeds.values() if c]
    held = [e for c in good for e in c["held"]]
    ticks, hang = sum(c["ticks"] for c in good), sum(c["hang"] for c in good)
    lines += ["", "**%s of %s ticks end in the state a stop hangs on,** in %d episodes over %d seeds. For a flush this counts too many." % (
        share(hang, ticks), "{:,}".format(ticks), len(held), len(good))]
    known = [flush_of(c) for c in good]
    if good and all(isinstance(k, int) for k in known):
        lines.append("**%s ticks end where a flush would meet that state without waiting first:** only there should a flush hang." % share(sum(known), ticks))
    if good:
        rates = sorted(100 * c["hang"] / c["ticks"] for c in good)
        lines.append("Each seed's own share: %.3f%% to %.3f%%. Neighbouring ticks are not independent: the seeds are." % (rates[0], rates[-1]))
    if held:
        below, parts = 0, []
        for top, name in LENGTHS:
            parts.append("%s: %d" % (name, sum(below < e["held"] and (top is None or e["held"] <= top) for e in held)))
            below = top or below
        lines.append("Episodes by length in ticks: %s." % "; ".join(parts))
        where = sorted({e["dimension"] for e in held})
        lines.append("By dimension: %s." % "; ".join("%s: %d" % (d, sum(e["dimension"] == d for e in held)) for d in where))
    if any(c["sprinted"] for c in good):
        lines.append("**A server sprinted in part: its ticks are not a live server's.**")
    if any(not c["made"] for c in good):
        lines.append("**A seed made no unload task at all: its count says nothing.**")
    print("\n".join(lines))
    return 1 if not good or not all(c["made"] for c in good) or len(good) < len(places) or not all(c["whole"] for c in good) else 0


if __name__ == "__main__":
    if len(sys.argv) > 2 and sys.argv[1] == "run":
        run(sys.argv[2:])
    elif len(sys.argv) > 2 and sys.argv[1] == "report":
        sys.exit(report(sys.argv[2:]))
    else:
        sys.exit(__doc__)
