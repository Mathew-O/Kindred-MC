"""Use F-26c on complete, scenario-matched runner batches only."""

from normalize import compare
from itertools import combinations


def reports(batches, cache):
    result = {}
    candidates = [
        b
        for b in batches
        if b["id"].isdigit()
        and b["kind"] == "earned"
        and not b["incomplete"]
        and "?" not in b["scenario"]
        and "/" not in b["scenario"]
    ]
    for b, a in combinations(candidates, 2):
        if (
            a["scenario"] != b["scenario"]
            or len({w["ticksRun"] for x in [a, b] for w in x["worlds"]}) != 1
        ):
            continue
        key = a["id"] + "-" + b["id"]
        if key in cache:
            result[key] = cache[key]
            continue
        x, y = [
            {"perSeed": {w["seed"]: w for w in batch["worlds"]}} for batch in (a, b)
        ]
        seeds = sorted(x["perSeed"].keys() & y["perSeed"].keys())
        if not seeds:
            continue
        measures = {}
        for metric, _, better in compare.PAIRED:
            if metric == "stuckMinutes" and not all(
                "stuckMinutes" in p
                for s in (x, y)
                for w in s["perSeed"].values()
                for p in w["players"].values()
            ):
                continue
            r = compare.paired(x, y, seeds, metric, better)
            if r:
                measures[metric] = r
        result[key] = measures
    return result
