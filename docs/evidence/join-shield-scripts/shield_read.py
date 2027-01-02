"""The join shield's count, read as docs/simulation-fidelity/join-shield.md says: labels with and without the wait.

    python3 shield_read.py RESULTS_DIR [REPO]     # RESULTS_DIR holds js-without-1 .. js-with-6, each with results.xml
"""
import collections
import json
import math
import sys
import xml.etree.ElementTree as ET
from pathlib import Path


def label(passes):
    return "pass" if passes == 6 else "fail" if passes == 0 else "intermittent"


def sign_test(up, down):
    n, k = up + down, min(up, down)
    return min(1.0, 2 * sum(math.comb(n, i) for i in range(k + 1)) / 2 ** n) if n else 1.0


def read(results):
    """{scene: passed} of one run."""
    out = {}
    for case in ET.parse(results).iter("testcase"):
        name = case.get("name")
        if name.startswith("corpus.") and not name.startswith("corpus.spacer."):
            out[name[len("corpus."):]] = case.find("failure") is None and case.find("error") is None
    return out


def compare(title, ids, a, b):
    """Labels of a against b, each {scene: passes of six}, or b a stored label set."""
    moves = collections.Counter((a[i], b[i]) for i in ids)
    differ = {m: n for m, n in sorted(moves.items()) if m[0] != m[1]}
    print(f"  {title}: {sum(differ.values())} of {len(ids)} labels differ;", ", ".join(f"{x} to {y} {n}" for (x, y), n in differ.items()) or "none")
    print(f"    always passes to always dies {moves['pass', 'fail']}, always dies to always passes {moves['fail', 'pass']};"
          f" passes less surely {sum(moves[m] for m in (('pass', 'intermittent'), ('intermittent', 'fail')))},"
          f" more surely {sum(moves[m] for m in (('fail', 'intermittent'), ('intermittent', 'pass')))}")


def main():
    base, repo = Path(sys.argv[1]), Path(sys.argv[2] if len(sys.argv) > 2 else ".")
    sample = json.loads((repo / "docs/simulation-fidelity/join-shield-sample.json").read_text())
    stored = json.loads((repo / "tools/corpus/labels-main-a7ef2cc3d.json").read_text())["scenes"]
    passes, seen, hashes = {}, {}, set()
    for side in ("without", "with"):
        passes[side], seen[side] = collections.Counter(), collections.Counter()
        for run in range(1, 7):
            d = base / f"js-{side}-{run}"
            hashes.add((d / "classes.sha256").read_text().split()[0])
            for scene, ok in read(d / "results.xml").items():
                seen[side][scene] += 1
                passes[side][scene] += ok
    print("builds:", len(hashes))
    whole = [i for i in sample["scenes"] if seen["without"][i] == seen["with"][i] == 6]
    print("left out, without six results a side:", [i for i in sample["scenes"] if i not in whole] or "none")
    blow = set(sample["byABlow"])
    labels = {side: {i: label(passes[side][i]) for i in whole} for side in passes}
    for title, ids in (("all", whole), ("killed by a blow", [i for i in whole if i in blow]), ("the rest", [i for i in whole if i not in blow])):
        print(f"{title}, {len(ids)} scenes")
        compare("without to with", ids, labels["without"], labels["with"])
        compare("28 December's to without (chance)", ids, stored, labels["without"])
        down = sum(passes["with"][i] < passes["without"][i] for i in ids)
        up = sum(passes["with"][i] > passes["without"][i] for i in ids)
        print(f"  passes: without {sum(passes['without'][i] for i in ids)}, with {sum(passes['with'][i] for i in ids)}, of {6 * len(ids)};"
              f" scenes down {down}, up {up}, same {len(ids) - down - up}; sign test p = {sign_test(up, down):.4f}")
    for i in whole:
        if labels["without"][i] != labels["with"][i]:
            print("   ", i, passes["without"][i], "to", passes["with"][i], "of 6; stored", stored[i])


if __name__ == "__main__":
    main()
