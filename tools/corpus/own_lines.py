"""Deaths soon after one of a change's own log lines, in the same player (F-27a12): sent to be read, never a refusal.

usage: own_lines.py BRANCH MAIN --runs XML ... [--out FILE]     (BRANCH and MAIN: commits in this checkout; each XML with its log beside it)

It asks whether the change was there when the player died, which no count of deaths can. A change's own lines are those holding
text that its main code prints and MAIN's never does, read from the diff. A death counts when such a line of the same player came
at most NEAR_TICKS before it. A change that prints nothing of its own cannot be checked, and that is said: it is never "clear".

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

NEAR_TICKS = 200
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


def page(text, runs):
    if not text:
        return "No line of its own: the change's own lines were not checked.\n"
    results = [near(lines(r), text) for r in runs]
    if not any(count for count, _ in results):
        return "Its own lines were never printed in these runs: not checked, as it was not seen to act.\n"
    out = [f"The change's own lines: {', '.join(str(c) for c, _ in results)} by run."]
    deaths = [(n, *d) for n, (_, found) in enumerate(results, 1) for d in found]
    out += [f"- To read: run {n}, {how}, tick {tick}, {gap} ticks after \"{line}\"" for n, _, how, tick, gap, line in deaths]
    if not deaths:
        out.append(f"No death within {NEAR_TICKS} ticks after one, in the same player.")
    return "\n".join(out) + "\n"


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
    text = page(own(args.branch, args.main), logs)
    print(text, end="")
    if args.out:
        args.out.write_text(text, encoding="utf-8")


if __name__ == "__main__":
    main()
