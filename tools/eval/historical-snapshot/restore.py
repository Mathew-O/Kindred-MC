#!/usr/bin/env python3
"""Recreate the verified historical private snapshot from pinned public CI artifacts.

The original recovery scripts are frozen for byte reproducibility. No archived
member is executed or extracted to the filesystem.
"""
import argparse
import concurrent.futures
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import time
import zipfile

HERE = Path(__file__).resolve().parent
REPO = "Mathew-O/Kindred-MC"
DATASET = "Mathew-K/Kindred-MC-experience"
NAME = "Kindred-Evidence.zip"
SELECTED = {"seed", "trial", "live", "summary", "plan", "view"}


def digest(p):
    with p.open("rb") as f:
        return hashlib.file_digest(f, "sha256").hexdigest()


def download(item, root):
    aid, name, size, workflow, expired, sha = item
    dest = root / (aid + ".zip")
    size = int(size)
    expected = sha.removeprefix("sha256:")
    for attempt in range(3):
        try:
            with dest.open("wb") as f:
                env = {k: v for k, v in os.environ.items() if k not in
                       {"HF_TOKEN", "HUGGING_FACE_HUB_TOKEN", "HF_DATASET_REPO"}}
                subprocess.run(["gh", "api", f"repos/{REPO}/actions/artifacts/{aid}/zip"],
                               stdout=f, stderr=subprocess.DEVNULL,
                               env=env, check=True, timeout=180)
            if dest.stat().st_size != size or digest(dest) != expected:
                raise ValueError("source digest or length mismatch")
            return
        except (OSError, ValueError, subprocess.SubprocessError):
            dest.unlink(missing_ok=True)
            if attempt == 2:
                raise RuntimeError(f"Missing or mismatched source artifact {aid}") from None
            time.sleep(2 ** attempt)


def verify(p, manifest):
    if p.stat().st_size != manifest["size"] or digest(p) != manifest["sha256"]:
        raise ValueError("ZIP differs from the original byte digest; refusing publication")
    with zipfile.ZipFile(p) as z:
        if len(z.infolist()) != manifest["members"] or z.testzip() is not None:
            raise ValueError("invalid archive")
        if len(z.read("episodes.jsonl").splitlines()) != manifest["episodes"]:
            raise ValueError("unexpected episode count")


def canonicalize(src, dst, manifest):
    """Restore original ZIP entry attributes, order and observed coverage serialization."""
    expected_coverage = (HERE / "coverage.json").read_bytes()
    metadata = [(tuple(date), attr) for count, date, attr in manifest["zipMetadataRuns"]
                for _ in range(count)]
    h = hashlib.sha256()
    with zipfile.ZipFile(src) as zin, zipfile.ZipFile(dst, "w", compression=8,
                                                    compresslevel=1) as zout:
        infos = zin.infolist()
        if len(infos) != len(metadata) or len(infos) != manifest["members"]:
            raise ValueError("member count mismatch")
        for info, (date, attr) in zip(infos, metadata):
            data = zin.read(info)
            if info.filename == "coverage.json":
                # The original Counter insertion order depended on Python set iteration.
                if json.loads(data) != json.loads(expected_coverage):
                    raise ValueError("coverage statistics differ")
                data = expected_coverage
            h.update(json.dumps([info.filename, len(data), hashlib.sha256(data).hexdigest()],
                                separators=(",", ":")).encode() + b"\n")
            restored = zipfile.ZipInfo(info.filename, date)
            restored.external_attr = attr
            restored.create_system = 3
            restored.compress_type = zipfile.ZIP_DEFLATED
            zout.writestr(restored, data, compresslevel=1)
    if h.hexdigest() != manifest["fingerprint"]:
        raise ValueError("ordered uncompressed member fingerprint differs")


def rebuild(output, manifest, raw_dir=None):
    items = [line.split("\t") for file in ("inventory.tsv", "live.tsv")
             for line in (HERE / file).read_text().splitlines()]
    items = [item for item in items if item[1].split("-")[1] in SELECTED]
    with tempfile.TemporaryDirectory() as temporary:
        work = Path(temporary)
        for file in ("inventory.tsv", "live.tsv", "pack.py", "recover.py"):
            shutil.copyfile(HERE / file, work / file)
        raw = work / "raw"
        if raw_dir is None:
            raw.mkdir()
            print(f"Restoring {len(items)} pinned artifacts", flush=True)
            with concurrent.futures.ThreadPoolExecutor(max_workers=6) as pool:
                list(pool.map(lambda item: download(item, raw), items))
        else:
            raw.symlink_to(raw_dir.resolve(), target_is_directory=True)
        subprocess.run([sys.executable, str(work / "pack.py")], cwd=work, check=True)
        canonicalize(work / NAME, output, manifest)
        verify(output, manifest)


def upload(output, manifest):
    from huggingface_hub import HfApi
    verify(output, manifest)
    token = os.environ["HF_TOKEN"]
    repo = os.environ.get("HF_DATASET_REPO", DATASET)
    api = HfApi(token=token)
    info = api.repo_info(repo, repo_type="dataset")
    if not info.private:
        raise ValueError("Refusing to send the snapshot to a public repo")

    def verified():
        entries = api.get_paths_info(repo, [NAME], repo_type="dataset")
        if not entries:
            return False
        f = entries[0]
        if (f.size != manifest["size"] or
                getattr(getattr(f, "lfs", None), "sha256", None) != manifest["sha256"]):
            raise ValueError("Existing remote snapshot differs; refusing overwrite")
        return True

    if not verified():
        api.upload_file(path_or_fileobj=str(output), path_in_repo=NAME,
                        repo_id=repo, repo_type="dataset",
                        commit_message="Restore verified 632-episode historical evidence snapshot")
        if not verified():
            raise RuntimeError("Unable to verify remote snapshot")
    print(f"Remote verified: {manifest['episodes']} episodes, {manifest['sha256']}", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, default=Path(NAME))
    parser.add_argument("--raw-dir", type=Path, help="Optional directory of previously downloaded artifact ZIPs")
    parser.add_argument("--upload-only", action="store_true", help="Verify and upload an existing exact ZIP")
    args = parser.parse_args()
    manifest = json.loads((HERE / "manifest.json").read_text())
    output = args.output.resolve()
    if args.upload_only:
        upload(output, manifest)
    else:
        if output.exists():
            verify(output, manifest)
        else:
            partial = output.with_name(output.name + ".partial")
            try:
                rebuild(partial, manifest, args.raw_dir)
                partial.replace(output)
            finally:
                partial.unlink(missing_ok=True)
        print(f"Verified exact snapshot: {manifest['episodes']} episodes, {manifest['sha256']}")


if __name__ == "__main__":
    main()
