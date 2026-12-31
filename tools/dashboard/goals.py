"""Generate dashboard/public/goals.json from the canonical tracker, manifest and earned batches.

Never invents percentages, milestones or evidence. docs/feature-spec.md remains the single
authoritative checklist; tools/dashboard/goals_map.json only maps research categories to IDs.
"""

from __future__ import annotations

import argparse
import datetime as dt
import json
import re
import subprocess
from pathlib import Path

try:
    import jsonschema
except ImportError:  # pragma: no cover
    jsonschema = None

ROOT = Path(__file__).resolve().parents[2]
MAP_PATH = Path(__file__).resolve().parent / "goals_map.json"
SCHEMA_PATH = Path(__file__).resolve().parent / "goals.schema.json"
DEFAULT_OUT = ROOT / "dashboard/public/goals.json"

FEATURE_RE = re.compile(r"^\s*- \[([ xX])\] ([A-Z]+-[\w.-]+)\s*(.*)")
MD_LINK_RE = re.compile(r"\[([^\]]+)\]\(([^)]+)\)")
DATE_RE = re.compile(r"\b(20\d{2}-\d{2}-\d{2})\b")
REDACT_RE = re.compile(
    r"(?i)(?:gh[pousr]_|github_pat_|sk-|bearer |api.key[=:]|password[=:]|token[=:])\S+|[A-Za-z0-9+/]{40,}"
)


def redact(text: str) -> str:
    return REDACT_RE.sub("[redacted]", text)


def clean_title(text: str, limit: int = 175) -> str:
    text = MD_LINK_RE.sub(lambda m: m.group(1), text)
    text = re.sub(r"[;,\s]+evidence(?:\s+and\s+limits)?\.?$", ".", text, flags=re.IGNORECASE)
    text = re.sub(r"\s+", " ", text).lstrip(" —-–").strip()
    text = redact(text)
    if len(text) > limit:
        text = text[: limit - 1].rstrip() + "…"
    return text


def parse_tracker(path: Path) -> tuple[dict[str, dict], dict[str, str]]:
    """Parse checkboxes and Active work states from docs/feature-spec.md."""
    if not path.exists():
        return {}, {}
    lines = path.read_text(encoding="utf-8").splitlines()
    features: dict[str, dict] = {}
    active: dict[str, str] = {}
    section = ""
    for num, line in enumerate(lines, 1):
        if line.startswith("#"):
            section = line.strip("# ").strip()
            continue
        if section == "Active work" and line.startswith("|"):
            parts = [x.strip() for x in line.split("|")]
            if len(parts) > 4 and re.fullmatch(r"[A-Z]+-[\w.-]+", parts[1]):
                active[parts[1]] = redact(parts[2])[:80]
        m = FEATURE_RE.match(line)
        if not m:
            continue
        fid = m.group(2)
        if fid in features:
            continue
        raw_title = m.group(3)
        links = []
        for label, target in MD_LINK_RE.findall(raw_title):
            if target.startswith(("http://", "https://", "#")):
                continue
            target_clean = target.split("#", 1)[0].lstrip("./")
            links.append((label.strip(), target_clean))
        dates = DATE_RE.findall(raw_title)
        features[fid] = {
            "id": fid,
            "done": m.group(1) != " ",
            "line": num,
            "raw": raw_title,
            "title": clean_title(raw_title),
            "links": links,
            "latestDate": max(dates) if dates else None,
            "state": active.get(fid, ""),
        }
    for fid, info in features.items():
        if not info["state"]:
            info["state"] = active.get(fid, "")
    return features, active


def tracker_updated_at(path: Path) -> str:
    if path.exists():
        try:
            out = subprocess.check_output(
                ["git", "log", "-1", "--format=%cI", "--", str(path.relative_to(ROOT))],
                cwd=ROOT,
                text=True,
                stderr=subprocess.DEVNULL,
            ).strip()
            if out:
                return out
        except (OSError, ValueError, subprocess.CalledProcessError):
            pass
        return dt.datetime.fromtimestamp(
            path.stat().st_mtime, tz=dt.timezone.utc
        ).isoformat()
    return dt.datetime.now(dt.timezone.utc).isoformat()


def load_manifest(path: Path) -> dict:
    if not path.exists():
        return {}
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError):
        return {}


def load_earned_batches(data_path: Path) -> list[dict]:
    if not data_path.exists():
        return []
    try:
        data = json.loads(data_path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError):
        return []
    eligible = []
    for b in data.get("batches", []):
        worlds = b.get("worlds") or []
        if (
            b.get("kind") == "earned"
            and not b.get("archived")
            and not b.get("incomplete")
            and worlds
            and all(w.get("complete") is True and (w.get("ticksRun") or 0) > 0 for w in worlds)
        ):
            eligible.append(b)
    eligible.sort(key=lambda x: x.get("date", ""), reverse=True)
    return eligible


def stage_reach_for_batch(batch: dict, stage: str) -> tuple[int, int, float | None]:
    hits = 0
    n = 0
    for w in batch.get("worlds", []):
        players = w.get("players") or {}
        if not players or not all(isinstance(p.get("minutesTo"), dict) for p in players.values()):
            continue
        n += 1
        if any(stage in p["minutesTo"] for p in players.values()):
            hits += 1
    rate = round((100.0 * hits) / n, 1) if n > 0 else None
    return hits, n, rate


def resolve_evidence(root: Path, feature_rows: list[dict]) -> list[dict]:
    seen = set()
    out = []
    for f in feature_rows:
        f_key = f"blob/main/docs/feature-spec.md#L{f['line']}"
        if f_key not in seen and len(out) < 6:
            seen.add(f_key)
            out.append(
                {
                    "label": f"{f['id']} (tracker)",
                    "path": f_key,
                    "kind": "tracker",
                }
            )
    for f in feature_rows:
        for label, target in f["links"]:
            candidate = (root / "docs" / target).resolve()
            try:
                rel = candidate.relative_to(root.resolve())
            except ValueError:
                continue
            if not candidate.is_file():
                continue
            repo_path = "blob/main/" + rel.as_posix()
            if repo_path in seen:
                continue
            seen.add(repo_path)
            kind = "evidence" if rel.parts[:2] == ("docs", "evidence") else "doc"
            out.append({"label": label[:48] or rel.name, "path": repo_path, "kind": kind})
            if len(out) >= 12:
                return out
    return out


def infer_evidence_level(
    obj: dict,
    feature_rows: list[dict],
    evidence: list[dict],
    data_metric: dict | None,
    manifest: dict,
) -> str:
    if obj.get("externalRef") and not feature_rows:
        return "planned"
    if not feature_rows and not data_metric:
        return "insufficient_evidence"
    if data_metric:
        if data_metric["batchesWithHits"] >= 2 or data_metric["hits"] >= 2:
            return "repeated_runs_verified"
        if data_metric["hits"] == 1:
            return "live_minecraft_verified"
        # 0 hits in earned batches: check if native fixtures exist
        blob = " ".join(f["raw"].lower() for f in feature_rows)
        if any(k in blob for k in ("fixture", "gametest", "simulator", "replay")):
            return "simulation_verified"
        return "insufficient_evidence"

    gates = manifest.get("liveAcceptanceGatesPassed") or []
    blob = " ".join((f["raw"] + " " + f["state"]).lower() for f in feature_rows)
    if any(g.lower() in blob for g in gates) or "live qualified" in blob:
        return "live_minecraft_verified"
    if obj.get("insufficientEvidence") and not any(f["done"] for f in feature_rows):
        return "insufficient_evidence"
    has_evidence_doc = any(e["kind"] == "evidence" for e in evidence)
    if has_evidence_doc or any(
        k in blob for k in ("fixture", "gametest", "simulator", "replay", "native ")
    ):
        if any(f["done"] for f in feature_rows) or any(
            k in blob for k in ("fixture done", "passed", "completed", "testable")
        ):
            return "simulation_verified"
    if any(k in blob for k in ("unit test", "pure test", "junit")):
        return "unit_tested"
    if any(f["done"] for f in feature_rows) or any(
        k in blob for k in ("in progress:", "in progress;", "in progress.", "fixture done", "implemented:", "implemented;")
    ):
        return "implemented"
    return "planned"


def infer_status(
    obj: dict,
    feature_rows: list[dict],
    evidence: list[dict],
    evidence_level: str,
    data_metric: dict | None,
) -> str:
    if obj.get("externalRef") and not feature_rows:
        return "planned"
    if not feature_rows:
        return "insufficient_evidence"
    done_count = sum(1 for f in feature_rows if f["done"])
    total = len(feature_rows)
    blob = " ".join((f["raw"] + " " + f["state"]).lower() for f in feature_rows)
    has_evidence_doc = any(e["kind"] == "evidence" for e in evidence)

    if obj.get("insufficientEvidence") and done_count == 0:
        return "insufficient_evidence"
    if (
        done_count == total
        and has_evidence_doc
        and not obj.get("requireLiveForVerification")
    ):
        return "verified"
    if data_metric and data_metric["hits"] == 0 and data_metric["n"] > 0:
        return "blocked" if "reopen" in blob or "disabled" in (obj.get("challengeNote") or "").lower() else "in_progress"
    if done_count < total and any(
        k in blob for k in ("reopened", "blocked", "disabled until")
    ):
        return "blocked"
    if done_count > 0 or any(
        k in blob for k in ("in progress:", "in progress;", "in progress.", "fixture done", "testable (", "testable:", "working")
    ):
        return "in_progress"
    if data_metric and data_metric["hits"] > 0:
        return "in_progress"
    return "planned"


def pick_latest_achievement(
    feature_rows: list[dict], data_metric: dict | None
) -> str | None:
    if data_metric and data_metric["n"] > 0 and data_metric["hits"] > 0:
        return (
            f"Recorded in {data_metric['hits']} of {data_metric['n']} worlds "
            f"in {data_metric['batch']} ({data_metric['date'][:10]})."
        )
    done = [f for f in feature_rows if f["done"]]
    if done:
        done.sort(key=lambda f: f["latestDate"] or "", reverse=True)
        top = done[0]
        when = f" ({top['latestDate']})" if top["latestDate"] else ""
        return f"{top['id']}{when}: {top['title']}"
    return None


def pick_next_milestone(feature_rows: list[dict], obj: dict) -> str | None:
    for f in feature_rows:
        if not f["done"]:
            return f"{f['id']}: {f['title']}"
    if obj.get("externalRef"):
        return obj["externalRef"]["statusNote"]
    if obj.get("requireLiveForVerification"):
        return "Qualify across independent live Minecraft runs."
    return None


def summarize_counts(objectives: list[dict], tracked_features: dict[str, bool]) -> dict:
    tracked = len(tracked_features)
    checked = sum(1 for v in tracked_features.values() if v)
    return {
        "totalObjectives": len(objectives),
        "verified": sum(1 for o in objectives if o["status"] == "verified"),
        "inProgress": sum(1 for o in objectives if o["status"] == "in_progress"),
        "blocked": sum(1 for o in objectives if o["status"] == "blocked"),
        "planned": sum(1 for o in objectives if o["status"] == "planned"),
        "insufficientEvidence": sum(
            1 for o in objectives if o["status"] == "insufficient_evidence"
        ),
        "trackedFeatures": tracked,
        "checkedFeatures": checked,
        "milestoneCompletionPct": round((100 * checked) / tracked) if tracked else None,
    }


def category_status(objectives: list[dict]) -> str:
    statuses = [o["status"] for o in objectives]
    if all(s == "verified" for s in statuses):
        return "verified"
    if all(s == "insufficient_evidence" for s in statuses):
        return "insufficient_evidence"
    if any(s == "blocked" for s in statuses) and not any(
        s == "in_progress" for s in statuses
    ):
        return "blocked"
    if any(s in ("in_progress", "verified", "blocked") for s in statuses):
        return "in_progress"
    return "planned"


def build_goals(
    root: Path = ROOT,
    map_path: Path = MAP_PATH,
    tracker_path: Path | None = None,
    manifest_path: Path | None = None,
    data_path: Path | None = None,
) -> dict:
    tracker_path = tracker_path or root / "docs/feature-spec.md"
    manifest_path = manifest_path or root / "release-manifest.json"
    data_path = data_path or root / "dashboard/public/data.json"

    mapping = json.loads(map_path.read_text(encoding="utf-8"))
    tracker, _ = parse_tracker(tracker_path)
    manifest = load_manifest(manifest_path)
    earned_batches = load_earned_batches(data_path)
    latest_earned = earned_batches[0] if earned_batches else None

    all_objectives = []
    beh_objectives = []
    eng_objectives = []
    all_features: dict[str, bool] = {}
    beh_features: dict[str, bool] = {}
    eng_features: dict[str, bool] = {}
    categories_out = []

    for cat in mapping["categories"]:
        cat_features: dict[str, bool] = {}
        objs_out = []
        for obj in cat["objectives"]:
            feature_rows = [tracker[fid] for fid in obj["featureIds"] if fid in tracker]
            obj_features_map = {f["id"]: f["done"] for f in feature_rows}
            cat_features.update(obj_features_map)
            all_features.update(obj_features_map)
            if cat["domain"] == "engineering":
                eng_features.update(obj_features_map)
            else:
                beh_features.update(obj_features_map)

            data_metric = None
            stage = obj.get("dataStage")
            if stage and latest_earned:
                hits, n, rate = stage_reach_for_batch(latest_earned, stage)
                batches_with_hits = sum(
                    1 for b in earned_batches if stage_reach_for_batch(b, stage)[0] > 0
                )
                data_metric = {
                    "stage": stage,
                    "hits": hits,
                    "n": n,
                    "rate": rate,
                    "batch": latest_earned["name"],
                    "date": latest_earned["date"],
                    "source": latest_earned["source"],
                    "batchesWithHits": batches_with_hits,
                    "batchesEvaluated": len(earned_batches),
                }

            evidence = resolve_evidence(root, feature_rows)
            ev_level = infer_evidence_level(
                obj, feature_rows, evidence, data_metric, manifest
            )
            status = infer_status(obj, feature_rows, evidence, ev_level, data_metric)
            tracked_n = len(feature_rows)
            checked_n = sum(1 for f in feature_rows if f["done"])
            pct = round((100 * checked_n) / tracked_n) if tracked_n else None

            out_obj = {
                "id": obj["id"],
                "title": obj["title"],
                "description": obj["description"],
                "status": status,
                "evidenceLevel": ev_level,
                "trackedCount": tracked_n,
                "checkedCount": checked_n,
                "completionPct": pct,
                "latestAchievement": pick_latest_achievement(feature_rows, data_metric),
                "challenges": obj.get("challengeNote"),
                "nextMilestone": pick_next_milestone(feature_rows, obj),
                "dataMetric": data_metric,
                "externalRef": obj.get("externalRef"),
                "features": [
                    {
                        "id": f["id"],
                        "title": f["title"],
                        "done": f["done"],
                        "line": f["line"],
                        "state": f["state"],
                    }
                    for f in feature_rows
                ],
                "evidence": evidence,
            }
            objs_out.append(out_obj)
            all_objectives.append(out_obj)
            if cat["domain"] == "engineering":
                eng_objectives.append(out_obj)
            else:
                beh_objectives.append(out_obj)

        cat_tracked = len(cat_features)
        cat_checked = sum(1 for v in cat_features.values() if v)
        cat_latest = next(
            (o["latestAchievement"] for o in objs_out if o["latestAchievement"]), None
        )
        cat_challenge = next((o["challenges"] for o in objs_out if o["challenges"]), None)
        cat_next = next((o["nextMilestone"] for o in objs_out if o["nextMilestone"]), None)
        categories_out.append(
            {
                "id": cat["id"],
                "code": cat["code"],
                "title": cat["title"],
                "icon": cat["icon"],
                "domain": cat["domain"],
                "summary": cat["summary"],
                "subordinateNote": cat.get("subordinateNote"),
                "status": category_status(objs_out),
                "trackedCount": cat_tracked,
                "checkedCount": cat_checked,
                "completionPct": round((100 * cat_checked) / cat_tracked)
                if cat_tracked
                else None,
                "objectivesVerified": sum(1 for o in objs_out if o["status"] == "verified"),
                "objectivesInProgress": sum(
                    1 for o in objs_out if o["status"] == "in_progress"
                ),
                "objectivesBlocked": sum(1 for o in objs_out if o["status"] == "blocked"),
                "objectivesPlanned": sum(1 for o in objs_out if o["status"] == "planned"),
                "objectivesInsufficient": sum(
                    1 for o in objs_out if o["status"] == "insufficient_evidence"
                ),
                "latestAchievement": cat_latest,
                "remainingChallenges": cat_challenge,
                "nextMilestone": cat_next,
                "objectives": objs_out,
            }
        )

    earned_meta = (
        {
            "id": str(latest_earned["id"]),
            "name": latest_earned["name"],
            "date": latest_earned["date"],
            "worlds": len(latest_earned["worlds"]),
            "source": latest_earned["source"],
        }
        if latest_earned
        else None
    )

    result = {
        "version": 1,
        "generatedAt": dt.datetime.now(dt.timezone.utc).isoformat(),
        "trackerUpdatedAt": tracker_updated_at(tracker_path),
        "stage": manifest.get("stage", "Development status unavailable"),
        "calculationNote": (
            "Milestone completion counts unique checked items ([x]) divided by total mapped "
            "checklist items in docs/feature-spec.md. It measures tracked checklist completion, "
            "not human-like autonomy. Behavioral objectives (01–08) are reported separately "
            "from engineering foundations (09)."
        ),
        "earnedBatch": earned_meta,
        "summary": summarize_counts(all_objectives, all_features),
        "behavioral": summarize_counts(beh_objectives, beh_features),
        "engineering": summarize_counts(eng_objectives, eng_features),
        "categories": categories_out,
    }
    if jsonschema is not None and SCHEMA_PATH.exists():
        schema = json.loads(SCHEMA_PATH.read_text(encoding="utf-8"))
        jsonschema.validate(result, schema)
    return result


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, default=DEFAULT_OUT)
    parser.add_argument("--data", type=Path, default=ROOT / "dashboard/public/data.json")
    args = parser.parse_args()
    result = build_goals(data_path=args.data)
    args.out.parent.mkdir(parents=True, exist_ok=True)
    tmp = args.out.with_suffix(".tmp")
    tmp.write_text(json.dumps(result, separators=(",", ":"), allow_nan=False), encoding="utf-8")
    tmp.replace(args.out)
    s = result["summary"]
    print(
        f"goals.json: {s['totalObjectives']} objectives, "
        f"{s['checkedFeatures']}/{s['trackedFeatures']} mapped tracker items "
        f"({s['milestoneCompletionPct']}%)"
    )


if __name__ == "__main__":
    main()
