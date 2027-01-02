#!/usr/bin/env python3
"""Archive native evaluation evidence to a private Hugging Face dataset.

Uses a trusted collector, never executes downloaded files. A GitHub artifact is
one immutable source; a staged artifact can contain multiple episodes.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path, PurePosixPath
import re
import shutil
import stat
import subprocess
import tempfile
import zipfile

import hand_overs
import sealed

REPO = "Mathew-O/Kindred-MC"
PREFIXES = ("e40-seed-", "e40-record-", "e40-trial-", "e40-summary-", "kindred-eval-")
EXACT = {"e40-plan", "episode-verification"}
FILES = {"build.json", "run.json", "episode.jsonl", "eval-result.json",
         "encounters.tar.gz", "rescue-recipes.json", "stage.json", "plan.json",
         "summary.json", "experience.jsonl", "experience.jsonl.gz"}
MAX_SELECTED = 2 * 1024**3
MAX_META = 8 * 1024**2
DEFAULT_CAP = 80_000_000_000
ROW_SCHEMA = "kindred.archive.episode.v2"
# What v2 changed. A relabel may alter these and nothing else in a row.
RELABELLED = {"schema", "kind", "reportedKind", "jarSha256"}
# Kept in a relabelled row beside the value that replaced it.
CORRECTED = ("kind", "jarSha256")


def digest(path):
    with path.open("rb") as f:
        return hashlib.file_digest(f, "sha256").hexdigest()


def is_candidate(a):
    name = a["name"]
    return name in EXACT or name.startswith(PREFIXES)


def safe_member(name):
    p = PurePosixPath(name)
    return (not p.is_absolute() and not {"..", "."}.intersection(name.split("/"))
            and not any(c in name for c in ("\\", "\x00", ":"))
            and not any(not part for part in name.split("/")))


def selected(name):
    p = PurePosixPath(name)
    parts = p.parts
    return (p.name in FILES
            or ("replays" in parts and p.suffix in {".json", ".snbt"})
            or ("experience" in parts and (p.suffix in {".jsonl", ".parquet"}
                                           or name.endswith(".jsonl.gz"))))


def json_member(z, name):
    if name not in z.NameToInfo:
        return {}
    if z.getinfo(name).file_size > MAX_META:
        raise ValueError(f"oversized metadata: {name}")
    data = json.loads(z.read(name))
    if not isinstance(data, dict):
        raise ValueError(f"metadata is not an object: {name}")
    return data


def nearest_build(z, root):
    for parent in (root, *root.parents):
        name = str(parent / "build.json")
        if name in z.NameToInfo:
            return json_member(z, name)
    return {}


def label(result, reported, stage_batch):
    """What a row may be called, as score.py calls a batch: a stage batch or free travel or items is never earned."""
    if stage_batch:
        return "stage batch, non-qualifying"
    policy = result.get("policy") or {}
    return "staged" if policy.get("teleport") or policy.get("freeItems") else reported


def episode_row(z, root, source, names):
    run_name = root.name
    rr = json_member(z, str(root / "run.json"))
    result = json_member(z, str(root / "eval-result.json"))
    old = json_member(z, str(root / "episode.jsonl"))
    build = nearest_build(z, root)
    stage = build.get("stageBatch") or {}
    world = old.get("worldSeed") or result.get("seed")
    source_world = old.get("sourceWorldSha256")
    for seed, meta in stage.get("worlds", {}).items():
        if run_name in meta.get("runs", []):
            world, source_world = seed, meta.get("sha256")
    if world is None and not stage and re.fullmatch(r"-?\d+", run_name):
        world = run_name
    exit_code = rr.get("exit")
    status = ("process_error" if exit_code is not None and exit_code != 0
              else "missing_result" if not result
              else "complete" if result.get("complete") is True else "incomplete")
    if not rr:
        status = "missing_run_metadata"
    evidence = sorted(n for n in names if PurePosixPath(n).is_relative_to(root))
    key = source["key"] + "/" + str(root)
    reported = result.get("kind") or old.get("kind")
    stage_batch = bool(stage or old.get("stageBatch"))
    jars = {x for x in (old.get("jarSha256"), rr.get("jarSha256")) if x}
    if len(jars) > 1:
        raise ValueError("run.json and episode.jsonl name different jars")
    return {
        "schema": ROW_SCHEMA,
        "episodeId": old.get("episodeId") or (f"gh-{source['artifactId']}-{run_name}" if source["kind"] == "github" else key),
        "sourceKey": key,
        "archiveSource": source["kind"],
        "run": run_name,
        "build": build.get("build") or old.get("build"),
        "worldSeed": str(world) if world is not None else None,
        "sourceWorldSha256": source_world,
        "stageBatch": stage_batch,
        "scenario": build.get("scenario") or old.get("scenario") or result.get("scenario"),
        "kind": label(result, reported, stage_batch),
        "reportedKind": reported,
        "jarSha256": jars.pop() if jars else None,
        "ticks": rr.get("ticksRun", result.get("ticksRun")),
        "exit": exit_code,
        "status": status,
        "complete": result.get("complete"),
        "playerCount": len(result["players"]) if isinstance(result.get("players"), dict) else None,
        "evidence": evidence,
        "trainingApproved": False,
    }


def with_hand_overs(z, root, row):
    """The row with each recorded hand-over checked against the run's console (F-26g); as it was when there is none.

    The console stays out of the bundle: what is kept of it is the item, who had it first by role, and the seconds."""
    name = str(root / "console.txt")
    if name not in z.NameToInfo:
        return row
    with z.open(name) as console:
        found = hand_overs.hand_overs(line.decode("utf-8", "replace") for line in console)
    return {**row, "handOvers": found}


def built(path):
    """The commit an e40-jar artifact was built from and its mod jar's digest. The probe refuses a jar of another commit."""
    with zipfile.ZipFile(path) as z:
        commit = z.read("commit.txt").decode("ascii").strip()
        jar, = [n for n in z.namelist() if PurePosixPath(n).name.startswith("kindred-mc-") and n.endswith(".jar")]
        if not re.fullmatch(r"[0-9a-f]{40}", commit):
            raise ValueError("not a commit")
        with z.open(jar) as f:
            return commit, hashlib.file_digest(f, "sha256").hexdigest()


class Builds:
    """What each workflow run played, read once a run from the jar it kept."""

    def __init__(self, work):
        self.work, self.known = work, {}

    def of(self, source):
        run = source.get("workflowRunId")
        if run is None:
            return None
        if run not in self.known:
            self.known[run] = None
            kept = [a for a in github_api(f"repos/{REPO}/actions/runs/{run}/artifacts?name=e40-jar&per_page=100")["artifacts"] if not a["expired"]]
            if kept:
                path = self.work / "jar.zip"
                try:
                    github_api(f"repos/{REPO}/actions/artifacts/{max(kept, key=lambda a: a['id'])['id']}/zip", path)
                    self.known[run] = built(path)
                except (OSError, ValueError, KeyError, zipfile.BadZipFile, subprocess.CalledProcessError) as exc:
                    print(f"No build read for run {run}: {type(exc).__name__}", flush=True)
                finally:
                    path.unlink(missing_ok=True)
        return self.known[run]


class Differs(Exception):
    """A rewrite that may only add would change something: the whole pass stops, nothing of it excused as one bad row."""


def with_commit(rows, build):
    """Each row with the commit it played, told only where its own jar is the one that commit made; else null."""
    return [r if r.get("commit") else {**r, "commit": build[0] if build and r["jarSha256"] == build[1] else None} for r in rows]


def checked(catalog, raw, build):
    """The catalog with its rows' commit, and hand-overs read from its source artifact where that holds a console."""
    source = catalog["source"]
    if digest(raw) != source["sourceSha256"]:
        raise ValueError("GitHub artifact digest mismatch")
    with zipfile.ZipFile(raw) as z:
        rows = [r if "handOvers" in r else with_hand_overs(z, PurePosixPath(r["sourceKey"][len(source["key"]) + 1:]), r)
                for r in catalog["episodes"]]
    rows = with_commit(rows, build)
    for old, new in zip(catalog["episodes"], rows, strict=True):
        if {k: v for k, v in new.items() if k in old} != old:
            raise Differs("a field already archived would change")
    return {**catalog, "episodes": rows}


def opened(raw, password):
    """Opens a record's sealed shards (sealed.py) in place: the archive is private and keeps them as they were written."""
    key, clear = sealed.private(password), raw.with_suffix(".clear")
    with zipfile.ZipFile(raw) as z, zipfile.ZipFile(clear, "w", zipfile.ZIP_DEFLATED) as out:
        for info in z.infolist():
            if info.is_dir():
                continue
            if not info.filename.endswith(sealed.SEALED) or not safe_member(info.filename) or info.file_size > MAX_SELECTED:
                raise ValueError("a record that is not sealed")
            out.writestr(info.filename.removesuffix(sealed.SEALED), sealed.unseal(z.read(info), key))
    clear.replace(raw)


def package(raw, bundle, catalog_file, source, build=None):
    """Copy allowlisted data and emit a catalog. Never extract to disk."""
    with zipfile.ZipFile(raw) as z:
        names = set()
        infos = []
        total = 0
        for info in z.infolist():
            if info.is_dir():
                continue
            if not safe_member(info.filename):
                raise ValueError("unsafe member name")
            if info.filename in names:
                raise ValueError("duplicate member")
            names.add(info.filename)
            if selected(info.filename):
                if stat.S_ISLNK(info.external_attr >> 16):
                    raise ValueError("symbolic link")
                infos.append(info)
                total += info.file_size
        if total > MAX_SELECTED:
            raise ValueError("selected evidence exceeds uncompressed size limit")
        keep = {i.filename for i in infos}
        roots = {PurePosixPath(n).parent for n in keep
                 if PurePosixPath(n).name in {"run.json", "eval-result.json", "episode.jsonl"}}
        rows, issues = [], []
        for root in sorted(roots):
            try:
                rows.append(with_hand_overs(z, root, episode_row(z, root, source, keep)))
            except (ValueError, TypeError, KeyError, AttributeError):
                issues.append({"path": str(root), "issue": "invalid episode metadata"})
        if not roots and source.get("expectsEpisodes"):
            issues.append({"issue": "no finalized run metadata"})
        catalog = {"schema": "kindred.archive.v1", "source": source,
                   "trainingApproved": False, "episodes": with_commit(rows, build), "issues": issues}
        hashes = {}
        with zipfile.ZipFile(bundle, "w", zipfile.ZIP_DEFLATED, compresslevel=3, allowZip64=True) as dest:
            for info in sorted(infos, key=lambda x: x.filename):
                with z.open(info) as data, dest.open("evidence/" + info.filename, "w", force_zip64=True) as out:
                    h = hashlib.sha256()
                    while chunk := data.read(1024 * 1024):
                        h.update(chunk)
                        out.write(chunk)
                    hashes[info.filename] = {"sha256": h.hexdigest(), "size": info.file_size}
        catalog["evidenceFiles"] = hashes
        catalog["bundleSha256"] = digest(bundle)
        catalog["bundleBytes"] = bundle.stat().st_size
        catalog_file.write_text(json.dumps(catalog, sort_keys=True, indent=2) + "\n", encoding="utf-8")
    return catalog


class Bundled:
    """An archived bundle read under the member names its source artifact had."""

    def __init__(self, z):
        self.z = z
        self.NameToInfo = {n[len("evidence/"):]: i for n, i in z.NameToInfo.items() if n.startswith("evidence/")}

    def getinfo(self, name):
        return self.NameToInfo[name]

    def read(self, name):
        return self.z.read(self.NameToInfo[name])


def relabelled(catalog, bundle):
    """The catalog with its rows rebuilt from its own bundle, or None when every row is current."""
    old = catalog["episodes"]
    if all(r.get("schema") == ROW_SCHEMA for r in old):
        return None
    if digest(bundle) != catalog["bundleSha256"]:
        raise ValueError("archived bundle does not match its catalog")
    source = catalog["source"]
    with zipfile.ZipFile(bundle) as z:
        view = Bundled(z)
        keep = set(view.NameToInfo)
        rows = []
        for row in old:
            root = PurePosixPath(row["sourceKey"][len(source["key"]) + 1:])
            new = episode_row(view, root, source, keep)
            if {k: v for k, v in new.items() if k not in RELABELLED} != {k: v for k, v in row.items() if k not in RELABELLED}:
                raise ValueError("rebuilt row differs beyond its labels")
            new.update({f + "V1": row.get(f) for f in CORRECTED if row.get(f) != new[f]})
            rows.append(new)
    return {**catalog, "episodes": rows}


def github_api(endpoint, target=None, paginate=False):
    # Keep the Hub credential separate from the API/CLI process.
    env = {k: v for k, v in os.environ.items() if k not in {"HF_TOKEN", "HUGGING_FACE_HUB_TOKEN", "HF_DATASET_REPO"}}
    cmd = ["gh", "api", endpoint]
    if paginate:
        cmd += ["--paginate", "--slurp"]
    if target:
        with target.open("wb") as f:
            subprocess.run(cmd, stdout=f, check=True, env=env)
        return None
    return json.loads(subprocess.check_output(cmd, env=env))


def artifact_source(a):
    sha = a.get("digest", "")
    if not re.fullmatch(r"sha256:[a-f0-9]{64}", sha or ""):
        raise ValueError("GitHub did not provide a SHA-256 digest")
    run = a["workflow_run"]
    return {
        "kind": "github",
        "key": f"gh-{a['id']}",
        "artifactId": a["id"],
        "artifactName": a["name"],
        "workflowRunId": run["id"],
        "workflowHeadSha": run.get("head_sha"),
        "workflowHeadBranch": run.get("head_branch"),
        "createdAt": a.get("created_at"),
        "expiresAt": a.get("expires_at"),
        "sourceSha256": sha[7:],
        "expectsEpisodes": not (a["name"] == "e40-plan" or a["name"].startswith(("e40-summary-", "e40-record-"))),
    }


def github_sources():
    repo = github_api(f"repos/{REPO}")
    pages = github_api(f"repos/{REPO}/actions/artifacts?per_page=100", paginate=True)
    artifacts = sorted((a for p in pages for a in p["artifacts"] if is_candidate(a)),
                       key=lambda a: (a.get("expires_at") or "", a["id"]))
    for a in artifacts:
        # Do not accept artifact names alone from forked workflows.
        wf = a.get("workflow_run") or {}
        if wf.get("repository_id") != repo["id"] or wf.get("head_repository_id") != repo["id"]:
            continue
        yield a


def remote_base(source):
    if source["kind"] == "github":
        aid = source["artifactId"]
        return f"github/{aid // 1000}/{aid}-{source['sourceSha256']}"
    return f"local/{source['sourceSha256'][:2]}/{source['sourceSha256']}"


def local_raw(build, path):
    """Collect finalized local run directories only, with a stable evidence hash."""
    build = build.resolve()
    names = []
    for folder in sorted(build.iterdir()):
        if not folder.is_dir() or folder.is_symlink() or not (folder / "episode.jsonl").is_file():
            continue
        names.extend(p for p in folder.rglob("*") if p.is_file() and selected(p.relative_to(build).as_posix()))
    if not names:
        raise ValueError("no finalized local episodes with episode.jsonl")
    names.extend(p for p in (build / "build.json", build / "summary.json") if p.is_file())
    with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED, compresslevel=3) as z:
        for p in sorted(set(names)):
            name = p.relative_to(build).as_posix()
            if not safe_member(name) or any(x.is_symlink() for x in (p, *p.parents) if x != build):
                raise ValueError("unsafe local evidence path")
            info = zipfile.ZipInfo(name)
            info.compress_type = zipfile.ZIP_DEFLATED
            with p.open("rb") as src, z.open(info, "w", force_zip64=True) as dst:
                shutil.copyfileobj(src, dst)
    h = digest(path)
    return {"kind": "local", "key": "local-" + h, "sourceSha256": h,
            "expectsEpisodes": True}


class Hub:
    def __init__(self, repo, token, cap):
        from huggingface_hub import HfApi
        self.repo = repo
        self.api = HfApi(token=token)
        self.cap = cap
        self.refresh()

    def refresh(self):
        info = self.api.repo_info(self.repo, repo_type="dataset")
        if info.private is not True:
            raise ValueError("destination is not a private dataset; refusing to archive")
        self.head = info.sha
        self.entries = {f.path: f for f in self.api.list_repo_tree(
            self.repo, repo_type="dataset", recursive=True, revision=self.head) if hasattr(f, "size")}
        self.files = {path: entry.size for path, entry in self.entries.items()}
        self.bytes = sum(self.files.values())

    def present(self, base):
        # Both files are committed together; a partial state needs review.
        states = [base + ext in self.files for ext in (".zip", ".json")]
        if any(states) and not all(states):
            raise ValueError("incomplete remote archive pair")
        return all(states)

    def verify(self, path, local):
        """The committed file at path holds the bytes of local."""
        if self.files.get(path) != local.stat().st_size:
            raise ValueError("remote archive verification failed")
        remote = self.entries[path]
        lfs = getattr(remote, "lfs", None)
        if lfs is not None:
            if lfs.sha256 != digest(local):
                raise ValueError("remote LFS digest mismatch")
        else:
            with local.open("rb") as f:
                h = hashlib.sha1(f"blob {local.stat().st_size}\0".encode())
                while chunk := f.read(1024 * 1024):
                    h.update(chunk)
            if getattr(remote, "blob_id", None) != h.hexdigest():
                raise ValueError("remote Git blob digest mismatch")

    def fetch(self, path, folder):
        from huggingface_hub import hf_hub_download
        return Path(hf_hub_download(self.repo, path, repo_type="dataset", revision=self.head,
                                    token=self.api.token, local_dir=folder))

    def replace(self, catalogs):
        """Rewrites catalogs already archived. Bundles are never touched; earlier revisions keep the old rows."""
        from huggingface_hub import CommitOperationAdd
        size = sum(p.stat().st_size - self.files[path] for path, p in catalogs)
        if self.bytes + size > self.cap:
            raise ValueError("archive storage ceiling reached; no upload attempted")
        self.api.create_commit(self.repo, repo_type="dataset",
                               operations=[CommitOperationAdd(path_in_repo=path, path_or_fileobj=p) for path, p in catalogs],
                               commit_message=f"Relabel {len(catalogs)} Kindred evidence catalogs",
                               parent_commit=self.head)
        self.refresh()
        for path, p in catalogs:
            self.verify(path, p)
        return len(catalogs)

    def commit(self, batch):
        from huggingface_hub import CommitOperationAdd
        self.refresh()
        batch = [item for item in batch if not self.present(item[0])]
        if not batch:
            return 0
        size = sum(p.stat().st_size for _, *paths in batch for p in paths)
        if self.bytes + size > self.cap:
            raise ValueError("archive storage ceiling reached; no upload attempted")
        ops = [CommitOperationAdd(path_in_repo=base + ext, path_or_fileobj=p)
               for base, z, j in batch for ext, p in ((".zip", z), (".json", j))]
        self.api.create_commit(self.repo, repo_type="dataset", operations=ops,
                               commit_message=f"Archive {len(batch)} Kindred evidence sources",
                               parent_commit=self.head)
        self.refresh()
        for base, z, j in batch:
            if not self.present(base):
                raise ValueError("remote archive verification failed")
            self.verify(base + ".zip", z)
            self.verify(base + ".json", j)
        return len(batch)


def relabel(hub, work):
    """Brings every archived catalog to the current row schema, reading only its own bundle."""
    stats = {"relabelled": 0, "alreadyCurrent": 0, "rows": 0, "failed": 0,
             **{f + "Changed": 0 for f in CORRECTED}, "revisionBefore": hub.head}
    batch = []

    def flush():
        if batch:
            stats["relabelled"] += hub.replace(batch)
            for _, p in batch:
                p.unlink()
            batch.clear()

    for path in sorted(p for p in hub.files if p.startswith(("github/", "local/")) and p.endswith(".json")):
        try:
            with tempfile.TemporaryDirectory(dir=work) as fetched:
                catalog = json.loads(hub.fetch(path, fetched).read_text(encoding="utf-8"))
                if all(r.get("schema") == ROW_SCHEMA for r in catalog["episodes"]):
                    stats["alreadyCurrent"] += 1
                    continue
                new = relabelled(catalog, hub.fetch(path[:-5] + ".zip", fetched))
            local = work / PurePosixPath(path).name
            local.write_text(json.dumps(new, sort_keys=True, indent=2) + "\n", encoding="utf-8")
            batch.append((path, local))
            stats["rows"] += len(new["episodes"])
            for f in CORRECTED:
                stats[f + "Changed"] += sum(f + "V1" in r for r in new["episodes"])
        except (OSError, ValueError, KeyError, TypeError, AttributeError, zipfile.BadZipFile) as exc:
            print(f"Could not relabel {path}: {type(exc).__name__}", flush=True)
            stats["failed"] += 1
        if len(batch) >= 100:
            flush()
    flush()
    stats["revisionAfter"] = hub.head
    return stats


def check_hand_overs(hub, work):
    """Adds the checked hand-overs to catalogs archived without them, while GitHub still keeps their artifacts."""
    stats = {"checked": 0, "alreadyChecked": 0, "artifactGone": 0, "failed": 0, "rows": 0, "rowsWithCommit": 0,
             "rowsWithConsole": 0,
             **hand_overs.tally([]), "revisionBefore": hub.head}
    sources = {a["id"]: a for a in github_sources()}
    builds = Builds(work)
    batch = []

    def flush():
        if batch:
            stats["checked"] += hub.replace(batch)
            for _, p in batch:
                p.unlink()
            batch.clear()

    for path in sorted(p for p in hub.files if p.startswith("github/") and p.endswith(".json")):
        try:
            with tempfile.TemporaryDirectory(dir=work) as fetched:
                catalog = json.loads(hub.fetch(path, fetched).read_text(encoding="utf-8"))
                if all("commit" in r for r in catalog["episodes"]):
                    stats["alreadyChecked"] += 1
                    continue
                artifact = sources.get(catalog["source"]["artifactId"])
                if artifact is None or artifact["expired"]:
                    stats["artifactGone"] += 1
                    continue
                raw = Path(fetched) / "source.zip"
                github_api(f"repos/{REPO}/actions/artifacts/{artifact['id']}/zip", raw)
                new = checked(catalog, raw, builds.of(catalog["source"]))
            local = work / PurePosixPath(path).name
            local.write_text(json.dumps(new, sort_keys=True, indent=2) + "\n", encoding="utf-8")
            batch.append((path, local))
            stats["rows"] += len(new["episodes"])
            stats["rowsWithCommit"] += sum(r["commit"] is not None for r in new["episodes"])
            stats["rowsWithConsole"] += sum("handOvers" in r for r in new["episodes"])
            for k, n in hand_overs.tally([h for r in new["episodes"] for h in r.get("handOvers", [])]).items():
                stats[k] += n
        except (OSError, ValueError, KeyError, TypeError, AttributeError, zipfile.BadZipFile, subprocess.CalledProcessError) as exc:
            print(f"Could not check {path}: {type(exc).__name__}", flush=True)
            stats["failed"] += 1
        if len(batch) >= 100:
            flush()
    flush()
    stats["revisionAfter"] = hub.head
    return stats


def report(title, stats):
    print(json.dumps(stats, indent=2), flush=True)
    if os.getenv("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as f:
            f.write(f"## {title}\n\n")
            for k, v in stats.items():
                f.write(f"- {k}: {v}\n")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--local-build", type=Path, help="archive one finalized local build instead of GitHub")
    parser.add_argument("--inventory-only", action="store_true", help="list eligible GitHub artifacts without Hub access")
    parser.add_argument("--relabel", action="store_true", help="rewrite archived catalogs to the current row schema")
    parser.add_argument("--check-hand-overs", action="store_true", help="add the commit played and checked hand-overs to catalogs archived without them")
    parser.add_argument("--cap-bytes", type=int, default=DEFAULT_CAP)
    args = parser.parse_args()
    if args.local_build and args.inventory_only:
        parser.error("choose local build or GitHub inventory")
    if args.inventory_only:
        all_sources = list(github_sources())
        print(json.dumps({"retained": sum(not a["expired"] for a in all_sources),
                          "expired": sum(a["expired"] for a in all_sources),
                          "retainedBytes": sum(a["size_in_bytes"] for a in all_sources if not a["expired"])}, indent=2))
        return
    repo, token = os.getenv("HF_DATASET_REPO"), os.getenv("HF_TOKEN")
    if not repo or not token:
        parser.error("set HF_DATASET_REPO and HF_TOKEN in the protected archive environment")
    if not (0 < args.cap_bytes <= DEFAULT_CAP):
        parser.error("cap must be positive and at most 80 GB")
    hub = Hub(repo, token, args.cap_bytes)
    if args.relabel or args.check_hand_overs:
        with tempfile.TemporaryDirectory() as temp:
            stats = (relabel if args.relabel else check_hand_overs)(hub, Path(temp))
        report("Private training evidence " + ("relabel" if args.relabel else "hand-overs"), stats)
        if stats["failed"]:
            raise SystemExit(1)
        return
    stats = {"archived": 0, "alreadyArchived": 0, "expiredMissing": 0, "failed": 0,
             "newEpisodes": 0, "newSourcesWithIssues": 0}
    with tempfile.TemporaryDirectory() as temp:
        work = Path(temp)
        batch = []
        builds = Builds(work)

        def flush():
            if batch:
                stats["archived"] += hub.commit(batch)
                for _, z, j in batch:
                    z.unlink()
                    j.unlink()
                batch.clear()

        raw = work / "source.zip"
        if args.local_build:
            sources = [(local_raw(args.local_build, raw), None)]
        else:
            sources = []
            for artifact in github_sources():
                try:
                    sources.append((artifact_source(artifact), artifact))
                except ValueError:
                    stats["expiredMissing" if artifact.get("expired") else "failed"] += 1
                    print(f"Missing digest for artifact {artifact['id']}", flush=True)
        for source, artifact in sources:
            base = remote_base(source)
            if hub.present(base):
                stats["alreadyArchived"] += 1
                continue
            if artifact and artifact["expired"]:
                stats["expiredMissing"] += 1
                continue
            z, j = work / (source["key"] + ".zip"), work / (source["key"] + ".json")
            try:
                if artifact:
                    if artifact["size_in_bytes"] > MAX_SELECTED:
                        raise ValueError("artifact too large")
                    github_api(f"repos/{REPO}/actions/artifacts/{artifact['id']}/zip", raw)
                    if digest(raw) != source["sourceSha256"]:
                        raise ValueError("GitHub artifact digest mismatch")
                    if artifact["name"].startswith("e40-record-"):
                        opened(raw, os.environ.get("RECORD_KEY", ""))
                catalog = package(raw, z, j, source, builds.of(source) if source["expectsEpisodes"] and artifact else None)
                stats["newEpisodes"] += len(catalog["episodes"])
                stats["newSourcesWithIssues"] += bool(catalog["issues"])
                batch.append((base, z, j))
            except (OSError, ValueError, RuntimeError, zipfile.BadZipFile, subprocess.CalledProcessError) as exc:
                print(f"Could not archive {source['key']}: {type(exc).__name__}", flush=True)
                stats["failed"] += 1
            finally:
                if artifact:
                    raw.unlink(missing_ok=True)
            if len(batch) >= 12 or sum(z.stat().st_size + j.stat().st_size for _, z, j in batch) >= 256 * 1024**2:
                flush()
        flush()
    hub.refresh()
    stats["hubBytes"] = hub.bytes
    report("Private training evidence archive", stats)
    if stats["failed"] or stats["newSourcesWithIssues"]:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
