"""Collect public, compact evidence. A cache directory is only used for offline replay."""

import datetime as dt, hashlib, json, os, re, subprocess, sys, zipfile
from pathlib import Path
from normalize import ROOT, score, normalize, readzip, safe, validate
import jsonschema

REPO = "Mathew-O/Kindred-MC"
CACHE = os.getenv("REPLAY")
OUT = ROOT / "dashboard/public/data.json"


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


def getrun(r):
    run = workflow(r)
    i = r["id"]
    run["name"] = safe(r["name"].removeprefix("E-40 probe ").split(":")[0])
    run["jobs"] = []
    for j in pages(i, "jobs"):
        m = re.fullmatch(r"probe \((-?\d+)\)", j["name"])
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
        m = re.fullmatch(r"e40-seed-(-?\d+)-(\d+)", a["name"])
        if not m or a["expired"] or a["size_in_bytes"] > 64000000 or m[1] in raw:
            continue
        if CACHE and not (Path(CACHE) / (str(a["id"]) + ".zip")).exists():
            continue
        record = download(a).get("eval-result.json")
        if record:
            d = json.loads(record)
            if str(d.get("seed")) == m[1] and d.get("complete"):
                raw[m[1]] = d
    if not files and not raw:
        return run, None
    b = normalize(files, run["name"], raw)
    b.update(id=str(i), date=run["date"], source=f"actions/runs/{i}")
    b["incomplete"] |= run["status"] != "success" or len(b["worlds"]) != sum(
        bool(j["seed"]) for j in run["jobs"]
    )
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
                active[parts[1]] = parts[2][:65]
        m = re.match(r"^\s*- \[([ xX])\] ([A-Z]+-[\w.-]+)\s*(.*)", line)
        if m:
            fid = m[2]
            state = active.get(fid, "")
            features.append(
                dict(
                    id=fid,
                    line=num,
                    title=m[3].lstrip(" —")[:155],
                    section=section,
                    done=m[1] != " ",
                    state=state,
                )
            )
    return features


def main():
    old = json.loads(OUT.read_text()) if OUT.exists() else {}
    batches = {b["id"]: b for b in old.get("batches", [])}
    runs = {r["id"]: r for r in old.get("runs", [])}
    for b in history(batches):
        batches[b["id"]] = b
    for page in range(1, 101):
        rows = api(
            "runs" + str(page),
            f"actions/workflows/e40-probe.yml/runs?per_page=100&page={page}",
        )["workflow_runs"]
        for r in rows:
            i = r["id"]
            prev = runs.get(i, {})
            if (
                prev.get("attempt") == r["run_attempt"]
                and prev["status"] == r["conclusion"]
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
            elif r["conclusion"]:
                batches.pop(str(i), None)
        if len(rows) < 100:
            break
    ci = [
        workflow(r)
        for r in api("ci", "actions/runs?per_page=100")["workflow_runs"]
        if r["path"].endswith(("build.yml", "corpus-gate.yml"))
    ]
    prs = [
        dict(
            id=p["number"],
            title=p["title"][:110],
            date=p["merged_at"],
            sha=p["merge_commit_sha"],
        )
        for p in api("prs", "pulls?state=closed&per_page=100")
        if p["merged_at"]
    ]
    unique = {}
    for b in sorted(batches.values(), key=lambda b: b["date"], reverse=True):
        validate(b)
        key = b["id"] if b["id"].isdigit() else b["digest"]
        unique.setdefault(key, b)
    if not unique:
        raise RuntimeError("Empty dataset")
    data = dict(
        version=1,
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
