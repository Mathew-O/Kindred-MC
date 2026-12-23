"""The paired gate's two looks, made at the start of the jobs that come next (F-27a15), and the check that all of them saw the same.

usage: paired_next.py first  --seen DIR --id RUN_ID --runs N --out FILE     in each of paired_more's six jobs
       paired_next.py look   --seen DIR --id RUN_ID --runs N --out FILE     in each of paired_alone's four
       paired_next.py agreed --seen DIR --id RUN_ID --runs N                in paired_verdict

DIR holds the gate's artifacts, each in a folder of its name: paired-run-SIDE-N-ID (a whole run), and the looks already written,
paired-first-SIDE-N-ID/first.json and paired-look-SIDE-PART-ID/look.json. The judging is paired.py's own; nothing here has a limit.

Each look was a job of its own, a few seconds long, that waited in the queue for up to two hours. Now each job makes the look for
itself. So:
- A look reads the runs it is told to, by number, never what happens to be there: a job that starts late may find its sibling's
  fourth run already up, and the first look is over three.
- It writes down the runs it read, each file's sha256, and what it chose. `look` refuses to go on unless paired_more's six first
  looks are there and say the same, and the same as its own reading of those files; `agreed` does so for paired_alone's four.
Exit 0 and the answer; 2 when a file is missing or two looks differ, and then nothing is judged.
"""
import argparse
import hashlib
import json
import os
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import paired  # noqa: E402

FIRST = 3                                 # whole runs a side before the first look
MORE = [4, 5, 6]                          # and those it may ask for
SIDES = ("branch", "main")
PARTS = ("1", "6")                        # paired_alone's two shares of the rounds, by the first of each


class Differs(Exception):
    pass


def report(seen, gate, side, number):
    """The one report of a side's run of that number."""
    found = sorted((seen / f"paired-run-{side}-{number}-{gate}").glob("*.xml"))
    if len(found) != 1:
        raise Differs(f"run {number} of {side}: {len(found)} reports, not one")
    return found[0]


def files(seen, gate, numbers):
    return {side: [report(seen, gate, side, n) for n in numbers] for side in SIDES}


def read(found):
    """What a look read: each report and its log, by the artifact's name and the file's, with its sha256."""
    out = {}
    for side in SIDES:
        for xml in found[side]:
            for f in sorted(p for p in xml.parent.iterdir() if p.suffix == ".xml" or p.name in (xml.stem + ".log.gz", xml.stem + ".log")):
                out[f"{f.parent.name}/{f.name}"] = hashlib.sha256(f.read_bytes()).hexdigest()
    return out


def sides(found):
    return paired.Sides(*([paired.outcomes(p) for p in found[side]] for side in SIDES))


def first(seen, gate, runs):
    """Whether three more a side are needed, over the runs at the start; only a gate of three a side may ask for more."""
    found = files(seen, gate, range(1, runs + 1))
    more, whole, kind, p = paired.first(sides(found))
    return {"more": more and runs == FIRST, "says": {"more": more, "all_p": round(whole, 4), "kind": kind, "kind_p": round(p, 4)}, "read": read(found)}


def same(looks, what):
    if any(look != looks[0] for look in looks):
        raise Differs(f"{what} do not all say the same: {json.dumps(looks)}")
    return looks[0]


def written(seen, names, file):
    missing = [n for n in names if not (seen / n / file).is_file()]
    if missing:
        raise Differs(f"no {file} from {', '.join(missing)}")
    return [json.loads((seen / n / file).read_text(encoding="utf-8")) for n in names]


def look(seen, gate, runs):
    """The scenes to run alone, over every run made: those at the start, and the three more when the first looks asked for them."""
    numbers = list(range(1, runs + 1))
    if runs == FIRST:
        said = same(written(seen, [f"paired-first-{s}-{n}-{gate}" for s in SIDES for n in MORE], "first.json"), "the first looks")
        own = first(seen, gate, runs)
        if said != own:
            raise Differs(f"the first looks read or chose otherwise than this one: {json.dumps(said)} and {json.dumps(own)}")
        if said["more"]:
            numbers += MORE
    found = files(seen, gate, numbers)
    extra = sorted(p.name for p in seen.glob(f"paired-run-*-{gate}") if p.name not in {f.parent.name for side in SIDES for f in found[side]})
    if extra:
        raise Differs(f"runs nobody asked for: {', '.join(extra)}")
    return {"runs": numbers, "scenes": sides(found).alone(), "read": read(found)}


def agreed(seen, gate, runs):
    said = same(written(seen, [f"paired-look-{s}-{part}-{gate}" for s in SIDES for part in PARTS], "look.json"), "the second looks")
    own = look(seen, gate, runs)
    if said != own:
        raise Differs(f"the second looks read or chose otherwise than the verdict does: {json.dumps(said)} and {json.dumps(own)}")
    return own


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("step", choices=["first", "look", "agreed"])
    parser.add_argument("--seen", type=Path, required=True)
    parser.add_argument("--id", required=True)
    parser.add_argument("--runs", type=int, required=True)
    parser.add_argument("--out", type=Path)
    args = parser.parse_args()
    try:
        got = {"first": first, "look": look, "agreed": agreed}[args.step](args.seen, args.id, args.runs)
    except (Differs, paired.Unjudged) as why:
        said = f"The gate cannot go on: {why}"
        print(said, file=sys.stderr)
        if os.environ.get("GITHUB_STEP_SUMMARY"):  # No verdict page is written then: the reason where a reader looks first.
            with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as f:
                f.write(f"**{said}**\n")
        sys.exit(2)
    if args.out:
        args.out.parent.mkdir(parents=True, exist_ok=True)
        args.out.write_text(json.dumps(got, indent=1, sort_keys=True) + "\n", encoding="utf-8")
    if args.step == "first":
        print(f"After {args.runs} a side: {json.dumps(got['says'])} Three more a side: {str(got['more']).lower()}")
        outputs = f"more={str(got['more']).lower()}\n"
    else:
        print(f"Over {len(got['runs'])} a side, to run alone: {json.dumps(got['scenes'])}")
        outputs = f"scenes={json.dumps(got['scenes'])}\n"
    if args.step != "agreed" and os.environ.get("GITHUB_OUTPUT"):
        with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as f:
            f.write(outputs)


if __name__ == "__main__":
    main()
