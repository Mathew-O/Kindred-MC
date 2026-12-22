"""How often the paired gate (paired.py) stops a branch that does no harm, and how much harm it catches (F-27a12). Run by hand; needs numpy.

usage: paired_power.py OUTCOMES.json [--trials N] [--seed N] [--runs N]
--runs: N runs a side at once and no topping up, as the weekly run makes them; without it, three and then three more.
OUTCOMES.json: a list of whole-corpus runs of one commit, each {scene: "pass" or how it failed} (paired.outcomes).

Each scene's chance of failing is drawn from its own runs (a beta posterior, the prior fitted to all scenes), and how it fails
from its own failures. With no harm both sides share it. Harm is added to the branch: failing scenes a run, spread over every
scene or in a tenth of them; deaths a run of one kind; or one scene that never failed failing with a given chance.
"""
import argparse
import collections
import functools
import json
import sys
from concurrent.futures import ProcessPoolExecutor
from math import comb, exp, lgamma
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent))
import paired as gate  # noqa: E402

WAYS = gate.KINDS + ["stuck"]


@functools.lru_cache(None)
def shares(runs, total, scenes):
    if scenes == 1:
        least, most = max(0, total - runs), min(runs, total)
        return np.array([comb(runs, k) * comb(runs, total - k) / comb(2 * runs, total) for k in range(least, most + 1)])
    half = shares(runs, total, scenes // 2)
    both = np.convolve(half, half)
    return np.convolve(both, shares(runs, total, 1)) if scenes % 2 else both


def stratified(b, m, runs):
    """paired.stratified, faster; checked against it below."""
    t = b + m
    use = (t > 0) & (t < 2 * runs)
    if not use.any():
        return 1.0
    dist, low = np.ones(1), 0
    for total, scenes in zip(*np.unique(t[use], return_counts=True)):
        dist, low = np.convolve(dist, shares(runs, int(total), int(scenes))), low + int(scenes) * max(0, int(total) - runs)
    return min(1.0, float(dist[int(b[use].sum()) - low:].sum()))


class Model:
    def __init__(self, runs):
        scenes = sorted(set.intersection(*[set(r) for r in runs]))
        self.runs = len(runs)
        self.ways = np.zeros((len(scenes), len(WAYS)))
        for i, s in enumerate(scenes):
            for r in runs:
                if r[s] != "pass":
                    self.ways[i, WAYS.index(r[s])] += 1
        self.failed = self.ways.sum(1).astype(int)
        seen = collections.Counter(self.failed.tolist())
        beta = lambda a, b: lgamma(a) + lgamma(b) - lgamma(a + b)
        grid = [exp(x) for x in np.linspace(-3.5, 1.5, 60)]
        self.prior = max(((a, b) for a in grid for b in grid),
                         key=lambda t: sum(n * (beta(t[0] + k, t[1] + self.runs - k) - beta(*t)) for k, n in seen.items()))
        whole = self.ways.sum(0) / self.ways.sum()
        self.how = (self.ways + 0.5 * whole) / (self.ways.sum(1, keepdims=True) + 0.5)

    def draw(self, rng, harm):
        p = rng.beta(self.prior[0] + self.failed, self.prior[1] + self.runs - self.failed)
        q, how, broken = p.copy(), self.how, -1
        what, size = harm[0], harm[1] if len(harm) > 1 else 0
        if what == "spread":
            w = p * (1 - p)
            q = np.minimum(1, p + w * size / w.sum())
        elif what == "tenth":
            i = rng.choice(len(p), len(p) // 10, False)
            q[i] += (1 - p[i]) * min(1, size / (1 - p[i]).sum())
        elif what == "kind":
            i, add = rng.choice(len(p), 60, False), np.zeros(len(p))
            add[i] = (1 - p[i]) * min(1, size / (1 - p[i]).sum())
            q = p + add
            how = (self.how * p[:, None] + add[:, None] * (np.array(WAYS) == harm[2])) / np.maximum(q[:, None], 1e-12)
        elif what == "scene":
            broken = rng.choice(np.nonzero(self.failed == 0)[0])
            p[broken], q[broken] = min(p[broken], 0.03), size
        return p, q, how, broken


def ways(rng, failed, how):
    out = np.zeros(how.shape, int)
    i = np.nonzero(failed)[0]
    out[i] = rng.multinomial(failed[i], how[i])
    return out


def trial(model, rng, harm, stages=(3, 6)):
    """(all p and kind p after three, after six, and each single scene's (excess, main, its runs alone) at three and six)"""
    p, q, how, broken = model.draw(rng, harm)
    b, m, bw, mw, out, made = 0, 0, 0, 0, [], 0
    alone = {}
    for runs in stages:
        x, y = rng.binomial(runs - made, q), rng.binomial(runs - made, p)
        made = runs
        b, m, bw, mw = b + x, m + y, bw + ways(rng, x, how), mw + ways(rng, y, model.how)
        seen = [k for k in range(len(gate.KINDS)) if bw[:, k].any() or mw[:, k].any()]
        kind = min((stratified(bw[:, k], mw[:, k], runs) for k in seen), default=1.0) * max(1, len(seen))
        scenes = []
        for i in np.nonzero((b - m >= gate.excess(runs)) & (m <= runs // 3))[0]:
            if i not in alone:
                alone[i] = gate.fisher(int(rng.binomial(gate.ALONE_RUNS, q[i])), int(rng.binomial(gate.ALONE_RUNS, p[i])), gate.ALONE_RUNS)
            scenes.append((int(b[i] - m[i]), alone[i], bool(i == broken)))
        out.append((stratified(b, m, runs), min(1.0, kind), scenes))
    return out


def trials(args):
    model, seed, harm, n, stages = args
    rng = np.random.default_rng(seed)
    return [trial(model, rng, harm, stages) for _ in range(n)]


def judged(t):
    """(stopped, topped up, scenes run alone, stopped by the broken scene, by all scenes, by a kind, by a single scene)"""
    up = len(t) > 1 and (t[0][0] <= gate.TOP_UP_ALL or t[0][1] <= gate.TOP_UP_KIND)
    whole, kind, scenes = t[1 if up else 0]
    a, k, s = whole <= gate.ALL_P, kind <= gate.KIND_P, any(p <= gate.ALONE_P for _, p, _ in scenes)
    return a or k or s, up, len(scenes), any(own and p <= gate.ALONE_P for _, p, own in scenes), a, k, s


HARMS = [("none",)] + [(w, x) for w in ("spread", "tenth") for x in (3, 4, 5, 7, 8, 9, 10, 12)] + \
        [("kind", x, k) for k in ("drowned", "zombie") for x in (4, 5, 6, 8)] + [("scene", x) for x in (0.5, 0.7, 0.9, 1.0)]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("outcomes", type=Path)
    parser.add_argument("--trials", type=int, default=2000)
    parser.add_argument("--seed", type=int, default=1)
    parser.add_argument("--runs", type=int)
    args = parser.parse_args()
    model = Model(json.loads(args.outcomes.read_text()))
    rng = np.random.default_rng(args.seed)
    for _ in range(20):
        runs = int(rng.integers(3, 7))
        b, m = rng.binomial(runs, 0.4, 60), rng.binomial(runs, 0.3, 60)
        assert abs(stratified(b, m, runs) - gate.stratified(b.tolist(), m.tolist(), runs)) < 1e-9
    jobs = [(model, args.seed * 1000 + 40 * i + j, h, args.trials * (5 if h[0] == "none" else 1) // 8, (args.runs,) if args.runs else (3, 6)) for i, h in enumerate(HARMS) for j in range(8)]
    with ProcessPoolExecutor() as pool:
        done = list(pool.map(trials, jobs, chunksize=1))
    print("harm: stopped | by all scenes, a kind, a single scene | topped up | scenes run alone")
    for i, h in enumerate(HARMS):
        r = [judged(t) for part in done[8 * i:8 * i + 8] for t in part]
        c = [sum(x) / len(r) for x in zip(*r)]
        print(f"{' '.join(map(str, h)):16} {c[0]:.3f} | {c[4]:.3f} {c[5]:.3f} {c[6]:.3f} | {c[1]:.2f} | {c[2]:.1f}" + (f" | the scene itself {c[3]:.2f}" if h[0] == "scene" else ""))


if __name__ == "__main__":
    main()
