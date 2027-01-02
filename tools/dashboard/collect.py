"""Collect public, compact evidence. A cache directory is only used for offline replay."""

from aggregate import reports
from experiments import enrich

import datetime as dt, hashlib, json, os, re, subprocess, sys, zipfile
from pathlib import Path
from normalize import ROOT, score, normalize, readzip, safe, validate
import jsonschema

REPO = "Mathew-O/Kindred-MC"
CACHE = os.getenv("REPLAY")
OUT = ROOT / "dashboard/public/data.json"
SETS = Path(__file__).with_name("sets.json")


def api(key, path, binary=False):
    if CACHE:
        data = (Path(CACHE) / key).read_bytes()
    else:
        with subprocess.Popen(
            ["gh", "api", "repos/" + REPO + "/" + path],
            stdout=subprocess.PIPE,
            stderr=subprocess.DEVNULL,
        ) as proc:
            data = proc.stdout.read(64_000_001)
            if len(data) > 64_000_000:
                proc.kill()
                raise ValueError("response too large")
            if proc.wait():
                raise RuntimeError("GitHub request failed for " + key)
    return data if binary else json.loads(data)


def duration(a, b):
    if a and b:
        return round(
            (
                dt.datetime.fromisoformat(b) - dt.datetime.fromisoformat(a)
            ).total_seconds()
            / 60,
            2,
        )


def workflow(r):
    return dict(
        id=r["id"],
        attempt=r["run_attempt"],
        date=r["run_started_at"] or r["created_at"],
        status=r["conclusion"] or r["status"],
        branch=safe(r["head_branch"] or "-"),
        sha=r["head_sha"],
        minutes=(
            duration(r["run_started_at"], r["updated_at"]) if r["conclusion"] else None
        ),
        path=r["path"].split("/")[-1],
    )


def pages(i, key):
    for page in range(1, 101):
        rows = api(
            str(i) + key + ("" if page == 1 else str(page)),
            f"actions/runs/{i}/{key}?per_page=100&page={page}",
        )[key]
        yield from rows
        if len(rows) < 100:
            break


def named(r):
    return safe(r["name"].removeprefix("E-40 probe ").split(":")[0])


def held(rows, sets):
    """{batch name: its set} for the planned sets that aren't whole: their figures are not collected at all.

    A set is whole when each of its batches has a run that succeeded, or one played again that ended either way. Taking
    a set out of sets.json publishes what there is of it.
    """
    out = {}
    for planned in sets:
        names = {n: o for o in planned["batches"] for n in (o, o + "-again")}
        mine = [(named(r), r["conclusion"]) for r in rows if named(r) in names]
        done = {
            names[n] for n, end in mine if end == "success" or end and n != names[n]
        }
        if done != set(planned["batches"]) or not all(end for _, end in mine):
            out.update(dict.fromkeys(names, planned["set"]))
    return out


def getrun(r):
    run = workflow(r)
    i = r["id"]
    run["name"] = named(r)
    run["jobs"] = []
    for j in pages(i, "jobs"):
        m = re.fullmatch(r"probe \((-?\d+(?:-r\d+)?)\)", j["name"])
        run["jobs"].append(
            dict(
                seed=m[1] if m else None,
                status=j["conclusion"] or j["status"],
                date=j["started_at"],
                minutes=duration(j["started_at"], j["completed_at"]),
            )
        )
    if not r["conclusion"]:
        return run, None
    artifacts = sorted(pages(i, "artifacts"), key=lambda a: a["id"], reverse=True)
    run["artifacts"] = len(artifacts)
    run["expiry"] = max((x["expires_at"] for x in artifacts), default=None)

    def download(a):
        return readzip(
            api(str(a["id"]) + ".zip", f"actions/artifacts/{a['id']}/zip", True)
        )

    for a in artifacts:
        if (
            a["name"] == "e40-jar"
            and not a["expired"]
            and a["size_in_bytes"] <= 64000000
            and (not CACHE or (Path(CACHE) / (str(a["id"]) + ".zip")).exists())
        ):
            sha = download(a).get("commit.txt", "").strip()
            if re.fullmatch("[0-9a-f]{40}", sha):
                run["buildSha"] = sha
            break
    files = {}
    raw = {}
    for a in artifacts:
        if a["expired"] or a["size_in_bytes"] > 64000000:
            continue
        if a["name"] == f"e40-summary-{r['run_attempt']}":
            files = download(a)
            run["artifact"] = a["id"]
            break
    for a in artifacts:
        m = re.fullmatch(r"e40-seed-(-?\d+(?:-r\d+)?)-(\d+)", a["name"])
        if not m or a["expired"] or a["size_in_bytes"] > 64000000 or m[1] in raw:
            continue
        if CACHE and not (Path(CACHE) / (str(a["id"]) + ".zip")).exists():
            continue
        for trial, d in download(a).get("records", {}).items():
            seed = m[1].split("-r")[0]
            if (
                trial.split("-r")[0] == seed
                and str(d.get("seed")) == seed
                and d.get("complete")
            ):
                raw.setdefault(trial, d)
    if not files and not raw:
        return run, None
    b = normalize(files, run["name"], raw)
    b.update(id=str(i), date=run["date"], source=f"actions/runs/{i}")
    b["incomplete"] |= run["status"] != "success" or {
        w["seed"].split("-r")[0] for w in b["worlds"]
    } != {j["seed"] for j in run["jobs"] if j["seed"]}
    run["enriched"] = not CACHE or len(raw) == len(b["worlds"])
    return run, b


def history(old):
    for p in sorted((ROOT / "docs/evidence").rglob("summary.*")):
        if p.suffix not in [".json", ".md"] or (
            p.suffix == ".md" and p.with_suffix(".json").exists()
        ):
            continue
        rel = str(p.relative_to(ROOT))
        digest = hashlib.sha256(p.read_bytes()).hexdigest()
        if rel in old and old[rel].get("digest") == digest:
            yield old[rel]
            continue
        try:
            raw = {
                f.parent.name: json.loads(f.read_text())
                for f in p.parent.glob("*/eval-result.json")
            }
            b = normalize(
                {p.name: p.read_text()},
                p.parent.name,
                raw if p.suffix == ".json" else {},
            )
        except (ValueError, KeyError, jsonschema.ValidationError, IndexError) as e:
            print("Unsupported evidence", rel, type(e).__name__)
            continue
        date = subprocess.check_output(
            ["git", "log", "-1", "--format=%cI", "--", rel], cwd=ROOT, text=True
        ).strip()
        yield dict(**b, id=rel, digest=digest, date=date, source="blob/main/" + rel)


def archived(old):
    """Read summary blobs from reachable history. Never check out or execute other branches."""
    log = subprocess.check_output(
        [
            "git",
            "log",
            "--all",
            "--no-merges",
            "--diff-filter=A",
            "--format=@%H %cI",
            "--name-only",
            "--",
            "docs/evidence/**/summary.json",
        ],
        cwd=ROOT,
        text=True,
    )
    seen = set()
    for rel in log.splitlines():
        if rel.startswith("@"):
            sha, date = rel[1:].split()
        elif (
            re.fullmatch(r"docs/evidence/[A-Za-z0-9_./-]+/summary.json", rel)
            and rel not in seen
        ):
            seen.add(rel)
            if rel in old or (ROOT / rel).exists() or ".." in rel:
                continue
            key = "archive/" + rel
            if key in old:
                continue
            ref = sha + ":" + rel
            if (
                int(subprocess.check_output(["git", "cat-file", "-s", ref], cwd=ROOT))
                > 8000000
            ):
                continue
            blob = subprocess.check_output(["git", "show", ref], cwd=ROOT)
            try:
                b = normalize({"summary.json": blob}, "archive")
            except (
                ValueError,
                KeyError,
                TypeError,
                AttributeError,
                IndexError,
                jsonschema.ValidationError,
            ):
                continue
            yield dict(
                **b,
                id=key,
                digest=hashlib.sha256(blob).hexdigest(),
                date=date,
                source="blob/" + sha + "/" + rel,
                archived=True,
            )


def redact(s):
    return re.sub(
        r"(?i)(?:gh[pousr]_|github_pat_|sk-|bearer |api.key[=:]|password[=:]|token[=:])\S+|[A-Za-z0-9+/]{40,}",
        "[redacted]",
        s,
    )


def tracker():
    lines = (ROOT / "docs/feature-spec.md").read_text().splitlines()
    features = []
    active = {}
    section = ""
    for num, line in enumerate(lines, 1):
        if line.startswith("#"):
            section = line.strip("# ")
        if section == "Active work" and line.startswith("|"):
            parts = [x.strip() for x in line.split("|")]
            if len(parts) > 4:
                active[parts[1]] = redact(parts[2])[:65]
        m = re.match(r"^\s*- \[([ xX])\] ([A-Z]+-[\w.-]+)\s*(.*)", line)
        if m:
            fid = m[2]
            state = active.get(fid, "")
            features.append(
                dict(
                    id=fid,
                    line=num,
                    title=redact(m[3]).lstrip(" —")[:155],
                    section=section,
                    done=m[1] != " ",
                    state=state,
                )
            )
    return features


def main():
    OUT.parent.mkdir(exist_ok=True)
    old = json.loads(OUT.read_text()) if OUT.exists() else {}
    if old and old.get("version") != 1:
        raise ValueError("Unsupported history version")
    batches = {b["id"]: b for b in old.get("batches", [])}
    runs = {r["id"]: r for r in old.get("runs", [])}
    for b in history(batches):
        batches[b["id"]] = b
    for b in archived(batches):
        batches[b["id"]] = b
    listed = []
    for page in range(1, 101):
        rows = api(
            "runs" + str(page),
            f"actions/workflows/e40-probe.yml/runs?per_page=100&page={page}",
        )["workflow_runs"]
        listed += rows
        if len(rows) < 100:
            break
    waiting = held(listed, json.loads(SETS.read_text()))
    for r in listed:
        i = r["id"]
        prev = runs.get(i, {})
        if named(r) in waiting:
            # Nothing of it is read: no artifact is opened, and with no buildSha its recordings stay out too.
            runs[i] = dict(
                workflow(r), name=named(r), jobs=[], held=waiting[named(r)]
            )
            batches.pop(str(i), None)
            continue
        if (
            prev.get("attempt") == r["run_attempt"]
            and prev["status"] == r["conclusion"]
            and (CACHE or prev.get("enriched", True))
            and prev.get("name") != "Rejected evidence"
            and not prev.get("held")
        ):
            continue
        try:
            run, b = getrun(r)
        except (
            ValueError,
            KeyError,
            TypeError,
            AttributeError,
            IndexError,
            zipfile.BadZipFile,
            jsonschema.ValidationError,
        ) as exc:
            print("Rejected artifact", i, type(exc).__name__)
            if str(i) in batches:
                raise
            run, b = workflow(r), None
            run.update(name="Rejected evidence", jobs=[])
        runs[i] = run
        if b:
            batches[str(i)] = b
        elif r["conclusion"] and str(i) in batches:
            # Retain the prior scored attempt if its replacement has no evidence.
            runs[i]["priorAttempt"] = prev.get("priorAttempt", prev.get("attempt"))
            batches[str(i)]["incomplete"] = True
    recent = api("ci", "actions/runs?per_page=100")["workflow_runs"]
    ci = [
        workflow(r)
        for r in recent
        if r["path"].endswith(("build.yml", "corpus-gate.yml"))
    ]
    prs = [
        dict(
            id=p["number"],
            title=redact(p["title"])[:110],
            date=p["merged_at"],
            sha=p["merge_commit_sha"],
        )
        for p in api("prs", "pulls?state=closed&per_page=100")
        if p["merged_at"]
    ]
    unique = {}
    for b in sorted(batches.values(), key=lambda b: b["date"], reverse=True):
        key = b["id"] if b["id"].isdigit() else b["digest"]
        unique.setdefault(key, b)
    if not unique:
        raise RuntimeError("Empty dataset")
    enrich(unique.values(), runs, redact)
    for b in unique.values():
        validate(b)
    changed = {
        str(r["id"])
        for r in old.get("runs", [])
        if r.get("artifact") != runs[r["id"]].get("artifact")
    }
    cache = {
        k: v
        for k, v in old.get("reports", {}).items()
        if not changed.intersection(k.split("-"))
    }
    data = dict(
        version=1,
        workload={
            k: sum(r["path"].endswith(k) for r in recent)
            for k in ["build.yml", "corpus-gate.yml", "e40-probe.yml"]
        },
        reports=reports(list(unique.values()), cache),
        updated=dt.datetime.now(dt.timezone.utc).isoformat(),
        stages=score.STAGES,
        batches=list(unique.values()),
        runs=sorted(runs.values(), key=lambda r: r["date"], reverse=True),
        ci=ci,
        prs=prs,
        features=tracker(),
        stage=json.loads((ROOT / "release-manifest.json").read_text())["stage"],
    )
    path = OUT.with_suffix(".tmp")
    path.write_text(json.dumps(data, separators=(",", ":"), allow_nan=False))
    path.replace(OUT)
    print(len(unique), "batches", len(runs), "runs", len(data["features"]), "features")


if __name__ == "__main__":
    main()
