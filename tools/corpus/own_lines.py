"""Deaths soon after one of a change's own log lines, in the same player (F-27a12): the old gate's by-step check, automated.

usage: own_lines.py BRANCH MAIN --runs XML ... [--out FILE]     (BRANCH and MAIN: commits in this checkout; each XML with its log beside it)

It asks whether the change was there when the player died, which no count of deaths can. A change's own lines are those holding
text that its main code prints and MAIN's never does, read from the diff. A death counts when such a line of the same player came
at most NEAR_TICKS before it. It is sent to be read when its kind is also over that kind's by-step line in the same run (OVER);
otherwise it is named and not sent: on 63 cleared gates every such death would have sent half of them (docs/evidence/F-27a12.md).
Under it each own text is listed with its count in every run, zeros too. Text is not only log lines: a step's label counts as well.
Never a refusal. A change that prints nothing of its own cannot be checked, and that is said: it is never "clear".

A log line carries its second, not its tick. Its tick is put between the nearest lines before and after it that name one.
"""
import argparse
import collections
import gzip
import re
import subprocess
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import death_count  # noqa: E402
import paired  # noqa: E402

NEAR_TICKS = 200
# A kind's deaths in one run over this are looked at by step; lava is a mean over the runs. From 63 of main's own runs on 498 scenes
# (trains 70 to 73), by the rule in own_limits.py: main against itself sends one gate in ten at most (F-27a20). Run that to refresh them.
OVER = {"zombie": 43, "skeleton": 30, "drowned": 15, "spider": 8, "creeper": 7, "fall": 3, "other": 15, "warden": 1, "witch": 2, "slime": 1}
LAVA_OVER = 14.0
# What they can't see: four more skeleton deaths a run are sent 22 times in 100, zombie deaths 52; the other common kinds 73 or more.
BLIND = ("A quiet check says nothing of a change to how players meet skeletons: four more such deaths a run are found 22 times in 100 "
         "(zombies: 52). It needs its own scenes.")
NAMED = 10  # deaths near an own line that are not sent, named on the verdict; past that their number
CODE = ["companion-core/src/main", "companion-model/src/main", "companion-persistence/src/main", "companion-scheduler/src/main",
        "companion-server-adapter/src/main"]
LITERAL = re.compile(r'"((?:[^"\\]|\\.)*)"|//.*')  # a comment after the code is passed over whole
PLAYER = re.compile(r"\bR[0-9a-f]{1,7}_\d+\b")
DIED = re.compile(r"\) (R[0-9a-f]{1,7}_\d+) died at \S+ \S+ \S+ (.*?) \(tick (\d+),")
TICK = re.compile(r"\(tick (\d+)[,)]|asked again at tick (\d+),| tick (\d+), spell ")


def git(*args):
    return subprocess.run(["git", *args], check=True, capture_output=True, text=True).stdout


def pieces(line):
    """What a source line would print: its string literals, cut at their placeholders, long enough to know again."""
    code = line.strip()
    if code.startswith(("*", "//", "/*")):
        return []
    found = []
    for text in LITERAL.findall(code):
        for part in re.split(r"\{\}|%[-+0-9.,]*[a-zA-Z]|\\.", text):
            if len(part.strip()) >= 10 and " " in part.strip():
                found.append(part.strip())
    return found


def own(branch, main):
    """The text only the branch's main code can print."""
    added = [l[1:] for l in git("diff", "-U0", main, branch, "--", *CODE).splitlines() if l.startswith("+") and not l.startswith("+++")]
    wanted = {p for l in added for p in pieces(l)}
    if not wanted:
        return []
    before = git("grep", "-h", "-F", "-e", "", main, "--", *(f"{c}/*.java" for c in CODE))
    return sorted(p for p in wanted if p not in before)


def lines(log):
    text = gzip.open(log, "rt", errors="replace") if str(log).endswith(".gz") else open(log, errors="replace")
    with text:
        return text.read().splitlines()


def ticks(log):
    """Each line's tick, between the nearest ones that name one. A line before the first or after the last has theirs."""
    marks = []
    for i, line in enumerate(log):
        m = TICK.search(line)
        if m:
            t = int(next(g for g in m.groups() if g))
            if not marks or t >= marks[-1][1]:
                marks.append((i, t))
    out, k = [], 0
    for i in range(len(log)):
        while k + 1 < len(marks) and marks[k + 1][0] <= i:
            k += 1
        if not marks or i <= marks[0][0]:
            out.append(marks[0][1] if marks else 0)
        elif k + 1 == len(marks):
            out.append(marks[k][1])
        else:
            (a, s), (b, e) = marks[k], marks[k + 1]
            out.append(s + (e - s) * (i - a) / (b - a))
    return out


def near(log, text):
    """(own lines, [(player, how it died, tick, ticks since the line, the line)]) of one run."""
    at, last, count, found = ticks(log), {}, 0, []
    printed = re.compile("|".join(re.escape(t) for t in text))
    for i, line in enumerate(log):
        died = DIED.search(line)
        if died:
            seen = last.pop(died[1], None)
            if seen and int(died[3]) - seen[0] <= NEAR_TICKS:
                found.append((died[1], died[2], int(died[3]), round(int(died[3]) - seen[0]), seen[1]))
            continue
        if printed.search(line):
            count += 1
            for name in set(PLAYER.findall(line)):
                last[name] = (at[i], line.split(") ", 1)[-1][:160])
    return count, found


BEGAN, ENDED = "Running test batch", re.compile(r"required tests (?:passed|failed)")


def whole(log):
    """Whether a run's log has its scenes' start and their end: of one cut short, or empty, a zero says nothing."""
    return any(BEGAN in line for line in log) and any(ENDED.search(line) for line in log)


def tally(text, runs):
    """How many lines of each run hold each own text, zeros too (F-27a18): "not reached" stands on the zeros, so each is shown,
    under what shows the run's log to be whole. A log that is not has "not checked" for every text it does not hold."""
    logs = [log for _, log in runs]
    complete = [whole(log) for log in logs]
    printed = re.compile("|".join(re.escape(t) for t in text))
    counts = [collections.Counter() for _ in logs]
    for count, log in zip(counts, logs):
        for line in log:
            if printed.search(line):
                count.update(t for t in text if t in line)
    said = lambda c, w, t: str(c[t]) if c[t] or w else "not checked"
    rows = [f"| {t.replace('|', chr(92) + '|')} | " + " | ".join(said(c, w, t) for c, w in zip(counts, complete)) + " |" for t in text]
    rows = ["| *Lines in the log* | " + " | ".join(str(len(log)) if w else f"{len(log)}, not whole" for log, w in zip(logs, complete)) + " |",
            "| *Scenes in its results* | " + " | ".join(str(len(out)) for out, _ in runs) + " |"] + rows
    return "\n".join([f"Each text only this change's code can print, and the lines holding it, by run. Text under ten letters, or that main prints too, is not listed ({sum(1 for t in text if not any(c[t] for c in counts))} of {len(text)} never):", "",
                      "| Text | " + " | ".join(f"Run {n + 1}" for n in range(len(logs))) + " |", "|---|" + "---|" * len(logs)] + rows) + "\n"


def player(scene):
    """The name a scene's player is made under, less its run number (ReplayGameTests.replayName)."""
    h = 0
    for c in scene:
        h = (31 * h + ord(c)) & 0xffffffff
    return f"R{h & 0xfffffff:x}"


def bar(kind):
    """The by-step line's kind: water is counted with drowned, and a kind with no line of its own with other, as the line was drawn."""
    return "drowned" if kind == "water" else kind if kind in OVER or kind == "lava" else "other"


def page(text, runs, over=None, lava_over=LAVA_OVER):
    """runs: each run's (outcomes by scene, log lines)."""
    over = over or OVER
    if not text:
        return "**The change's own lines: not checked,** so sent for a read. It prints none of its own.\n"
    results = [near(log, text) for _, log in runs]
    if not any(count for count, _ in results):
        return "**The change's own lines: not checked,** so sent for a read. None was printed in these runs, so it was not seen to act.\n\n" + tally(text, runs)
    counts = [collections.Counter(bar(o) for o in out.values() if o not in ("pass", "stuck")) for out, _ in runs]
    lava = sum(c["lava"] for c in counts) / len(runs)
    send, show, named = [], collections.Counter(), []
    for n, ((out, _), (_, found)) in enumerate(zip(runs, results)):
        scenes = {player(s): s for s in out}
        for name, how, tick, gap, line in found:
            scene = scenes.get(name.rsplit("_", 1)[0], name)
            kind = bar(death_count.kind(how))
            if (lava > lava_over) if kind == "lava" else counts[n][kind] > over[kind]:
                why = f"lava {lava:.1f} a run, over {lava_over}" if kind == "lava" else f"{counts[n][kind]} {kind} in run {n + 1}, over {over[kind]}"
                send.append(f"- To read: {scene}, run {n + 1}, tick {tick}: {how.replace(name, 'it')}, {gap} ticks after its line \"{line}\" ({why})")
            else:
                show[kind] += 1
                named.append(f"  - {scene}, run {n + 1}, tick {tick}: {how.replace(name, 'it')}, {gap} ticks after its line \"{line}\"")
    out = [f"**The change's own lines:** {', '.join(str(c) for c, _ in results)} by run."] + send
    if show:
        out.append(f"- Shown, not sent: {sum(show.values())} other death(s) within {NEAR_TICKS} ticks after one, the kind not over its line in that run "
                   f"({', '.join(f'{k} {v}' for k, v in show.most_common())}). No read is asked of these{f'; the first {NAMED}' if len(named) > NAMED else ''}:")
        out += named[:NAMED]
    if not send and not show:
        out.append(f"- No death within {NEAR_TICKS} ticks after one, in the same player.")
    out.append(f"- {BLIND}")
    return "\n".join(out) + "\n\n" + tally(text, runs)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("branch")
    parser.add_argument("main")
    parser.add_argument("--runs", nargs="+", type=Path, required=True)
    parser.add_argument("--out", type=Path)
    args = parser.parse_args()
    logs = [death_count.log_beside(str(r)) for r in args.runs]
    if None in logs:
        sys.exit("a run has no log beside it")
    text = page(own(args.branch, args.main), [(paired.outcomes(r), lines(l)) for r, l in zip(args.runs, logs)])
    print(text, end="")
    if args.out:
        args.out.write_text(text, encoding="utf-8")


if __name__ == "__main__":
    main()
