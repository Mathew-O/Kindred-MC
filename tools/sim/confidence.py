#!/usr/bin/env python3
"""Offline advisory confidence & reliability evaluation for Kindred-MC's Java simulator.

Uses strictly prediction-time scene features (NO native outcome, NO future observations,
NO scene identifiers, NO historical failure labels) to assign each scene an advisory tier:
  - high_confidence
  - uncertain
  - unsupported_or_ood

Computes precision, recall, FPR, FNR, balanced accuracy, Wilson 95% confidence intervals,
breakdown by scenario family / environment, and coverage vs error when abstaining.
This tool is advisory only and never replaces native Minecraft release validation.
"""
from __future__ import annotations

import argparse
import json
import math
import pathlib
from collections import Counter, defaultdict


def wilson_95(k: int, n: int) -> tuple[float, float]:
    if n == 0:
        return (0.0, 0.0)
    z = 1.959963984540054
    p = k / n
    denom = 1.0 + z * z / n
    center = (p + z * z / (2.0 * n)) / denom
    half = z * math.sqrt((p * (1.0 - p) + z * z / (4.0 * n)) / n) / denom
    return (round(max(0.0, center - half), 4), round(min(1.0, center + half), 4))


def prediction_time_features(sc: dict) -> dict[str, bool]:
    """Strictly prediction-time features available before running native replay."""
    hp = float(sc.get("health", 20.0))
    air = int(sc.get("air", 300))
    tod = int(sc.get("timeOfDay", 0)) % 24000
    is_day = tod < 12000 or tod > 23000
    kind = str(sc.get("kind", ""))
    return {
        "low_hp_staging_clamp": hp < 1.0,
        "low_air_submerged": air < 150,
        "daylight_window": is_day,
        "spell_kind": kind == "spell",
        "very_low_hp": 1.0 <= hp <= 4.0,
    }


def classify_tier(feat: dict[str, bool]) -> tuple[str, list[str]]:
    reasons: list[str] = []
    if feat["low_hp_staging_clamp"]:
        reasons.append("start_hp_below_native_clamp_1.0")
        return ("unsupported_or_ood", reasons)
    if feat["low_air_submerged"]:
        reasons.append("submerged_low_air")
    if feat["daylight_window"]:
        reasons.append("daylight_undead_burn_gap")
    if feat["spell_kind"]:
        reasons.append("spell_timeout_dependency")
    if feat["very_low_hp"]:
        reasons.append("low_hp_margin")
    if reasons:
        return ("uncertain", reasons)
    return ("high_confidence", ["no_known_gap_trigger"])


def binary_metrics(rows: list[dict]) -> dict:
    tp = fp = tn = fn = 0
    for r in rows:
        g, sp = r["game"], r["sim_pass"]
        if g == "pass" and sp:
            tp += 1
        elif g == "fail" and sp:
            fp += 1
        elif g == "fail" and not sp:
            tn += 1
        elif g == "pass" and not sp:
            fn += 1
    n = tp + fp + tn + fn
    agree = tp + tn
    prec = tp / (tp + fp) if (tp + fp) else 0.0
    rec = tp / (tp + fn) if (tp + fn) else 0.0
    spec = tn / (tn + fp) if (tn + fp) else 0.0
    fpr = fp / (fp + tn) if (fp + tn) else 0.0
    fnr = fn / (fn + tp) if (fn + tp) else 0.0
    bal = 0.5 * (rec + spec) if (tp + fn) and (tn + fp) else (agree / n if n else 0.0)
    actual_pos = tp + fn
    actual_neg = tn + fp
    majority_baseline = max(actual_pos, actual_neg) / n if n else 0.0
    return {
        "n": n,
        "agree": agree,
        "agreement_rate": round(agree / n, 4) if n else 0.0,
        "agreement_wilson_95": list(wilson_95(agree, n)),
        "majority_class_baseline": round(majority_baseline, 4),
        "error_rate": round(1.0 - agree / n, 4) if n else 0.0,
        "tp": tp,
        "fp": fp,
        "tn": tn,
        "fn": fn,
        "precision": round(prec, 4),
        "recall": round(rec, 4),
        "specificity": round(spec, 4),
        "native_failure_detection_rate": round(spec, 4),
        "fpr": round(fpr, 4),
        "fnr": round(fnr, 4),
        "balanced_accuracy": round(bal, 4),
    }


def evaluate_split(rows: list[dict]) -> dict:
    by_tier: dict[str, list[dict]] = defaultdict(list)
    by_kind: dict[str, list[dict]] = defaultdict(list)
    by_env: dict[str, list[dict]] = defaultdict(list)
    for r in rows:
        by_tier[r["tier"]].append(r)
        by_kind[r["kind"]].append(r)
        by_env["daylight" if r["features"]["daylight_window"] else "night"].append(r)
        if r["features"]["low_air_submerged"]:
            by_env["low_air_lt_150"].append(r)
        if r["features"]["low_hp_staging_clamp"]:
            by_env["hp_lt_1_0_clamp"].append(r)

    total = len(rows)
    hc = by_tier["high_confidence"]
    hc_unc = hc + by_tier["uncertain"]
    return {
        "overall": binary_metrics(rows),
        "by_tier": {k: binary_metrics(by_tier[k]) for k in ("high_confidence", "uncertain", "unsupported_or_ood")},
        "by_kind": {k: binary_metrics(v) for k, v in sorted(by_kind.items())},
        "by_condition": {k: binary_metrics(v) for k, v in sorted(by_env.items())},
        "abstention_curve": [
            {
                "keep": "all_tiers",
                "coverage": round(len(rows) / total, 4) if total else 0.0,
                "metrics": binary_metrics(rows),
            },
            {
                "keep": "exclude_unsupported_or_ood",
                "coverage": round(len(hc_unc) / total, 4) if total else 0.0,
                "metrics": binary_metrics(hc_unc),
            },
            {
                "keep": "high_confidence_only",
                "coverage": round(len(hc) / total, 4) if total else 0.0,
                "metrics": binary_metrics(hc),
            },
        ],
    }


def main() -> None:
    ap = argparse.ArgumentParser(description="Offline simulation confidence evaluation")
    ap.add_argument("--report", required=True, help="Path to sim report.json")
    ap.add_argument("--corpus", default="companion-server-adapter/src/corpus/resources/data/kindred_corpus/gametest/corpus")
    ap.add_argument("--holdout", default="docs/simulation-fidelity/phase2-holdout.json")
    ap.add_argument("--out", help="Optional JSON output path")
    args = ap.parse_args()

    rep = json.loads(pathlib.Path(args.report).read_text())["scenes"]
    corpus_dir = pathlib.Path(args.corpus)
    hold = json.loads(pathlib.Path(args.holdout).read_text())
    dev_set = set(hold["dev"])
    val_set = set(hold["holdout"])

    rows_all: list[dict] = []
    for sid, s in sorted(rep.items()):
        g = s.get("game")
        if g not in ("pass", "fail"):
            continue
        sc = json.loads((corpus_dir / f"{sid}.json").read_text())
        feat = prediction_time_features(sc)
        tier, reasons = classify_tier(feat)
        rows_all.append({
            "scene": sid,
            "split": "dev" if sid in dev_set else ("val" if sid in val_set else "other"),
            "kind": str(s.get("kind", "unknown")),
            "game": g,
            "sim_pass": bool(s.get("survivalPass")),
            "features": feat,
            "tier": tier,
            "reasons": reasons,
        })

    result = {
        "schema": "kindred.fidelity.confidence_eval",
        "version": 1,
        "advisory_only": True,
        "note": "Prediction-time features only; no native outcome, future observation, scene ID, or historical label is used to assign tiers. Fresh untouched test data is still required before claiming calibrated confidence.",
        "all_comparable": evaluate_split(rows_all),
        "dev": evaluate_split([r for r in rows_all if r["split"] == "dev"]),
        "val": evaluate_split([r for r in rows_all if r["split"] == "val"]),
    }

    text = json.dumps(result, indent=2) + "\n"
    if args.out:
        pathlib.Path(args.out).write_text(text)
    print(f"Confidence eval ({result['all_comparable']['overall']['n']} comparable scenes):")
    for split_name in ("all_comparable", "dev", "val"):
        sp = result[split_name]
        print(f"  [{split_name}] overall={sp['overall']['agree']}/{sp['overall']['n']} ({100*sp['overall']['agreement_rate']:.1f}%) bal_acc={sp['overall']['balanced_accuracy']:.3f} fp={sp['overall']['fp']} fn={sp['overall']['fn']}")
        for tier in ("high_confidence", "uncertain", "unsupported_or_ood"):
            tm = sp["by_tier"][tier]
            print(f"    {tier:18s}: {tm['agree']:3d}/{tm['n']:3d} ({100*tm['agreement_rate']:5.1f}%) CI95={tm['agreement_wilson_95']} fp={tm['fp']:2d} fn={tm['fn']:2d}")


if __name__ == "__main__":
    main()
