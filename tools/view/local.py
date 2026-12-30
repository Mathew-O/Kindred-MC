"""Add a completed local run to the development library without publishing it."""

import argparse, hashlib, json, re
from pathlib import Path
from recording import export, check, save, LIMIT

DEST = Path(__file__).resolve().parents[2] / "dashboard/public/view"


def add(batch, dest):
    check(re.fullmatch(r"[a-zA-Z0-9._-]{1,80}", batch.name))
    index = dest / "index.json"
    entries = (
        {item["id"]: item for item in json.loads(index.read_bytes())}
        if index.exists()
        else {}
    )
    sessions = []
    for directory in batch.glob("*/view"):
        seed = directory.parent.name
        if not re.fullmatch(r"-?[0-9]{1,19}(-r[0-9]+)?", seed):
            continue
        files = sorted(
            (
                f
                for f in directory.glob("*.json.gz")
                if re.fullmatch(r"[0-9]{1,5}\.json\.gz", f.name)
            ),
            key=lambda f: int(f.name.split(".")[0]),
        )
        if not files:
            continue
        check(all(not f.is_symlink() and f.stat().st_size <= LIMIT for f in files))
        key = (
            "local-" + hashlib.sha256(batch.name.encode()).hexdigest()[:16] + "-" + seed
        )
        meta = dict(id=key, run="local", batch=batch.name, seed=seed, status="local")
        entries[key] = export(dest, meta, (f.read_bytes() for f in files))
        sessions.append(key)
    check(sessions)
    save(index, sorted(entries.values(), key=lambda row: row["created"], reverse=True))
    return sessions


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("batch", type=Path)
    for key in add(parser.parse_args().batch, DEST):
        print("#/view-mode?session=" + key)
