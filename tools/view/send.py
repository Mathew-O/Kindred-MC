"""Exchange a root credential before starting a trusted main probe. Forward finalized segments only."""

import argparse, json, os, time, urllib.request
from pathlib import Path
from recording import identity, check, LIMIT


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args):
        return None


def post(path, data, token):
    url = os.environ["VIEW_URL"].rstrip("/")
    check(url.startswith("https://") or url == "http://127.0.0.1:8787")
    req = urllib.request.Request(
        url + path,
        data,
        {
            "Authorization": "Bearer " + token,
            "Content-Type": "application/octet-stream",
        },
    )
    with urllib.request.build_opener(NoRedirect()).open(req, timeout=4) as res:
        return json.loads(res.read(1024))


def main():
    p = argparse.ArgumentParser()
    p.add_argument("action", choices=["register", "follow"])
    p.add_argument("ticket", type=Path)
    p.add_argument("directory", type=Path, nargs="?")
    a = p.parse_args()
    if a.action == "register":
        meta = dict(
            run=os.environ["GITHUB_RUN_ID"],
            attempt=os.environ["GITHUB_RUN_ATTEMPT"],
            batch=os.environ["BUILD"],
            seed=os.environ["SEED"],
            sha=os.environ["GITHUB_SHA"],
        )
        key = identity(**meta)["id"]
        ticket = post("/register", json.dumps(meta).encode(), os.environ["VIEW_MASTER"])
        a.ticket.write_text(json.dumps([key, ticket["token"]]))
        a.ticket.chmod(0o600)
        return
    key, token = json.loads(a.ticket.read_text())
    a.ticket.unlink()
    last = -1
    backoff = 1
    while True:
        for f in sorted(
            a.directory.glob("*.json.gz"), key=lambda f: int(f.name.split(".")[0])
        ):
            n = int(f.name.split(".")[0])
            if n <= last or f.is_symlink() or f.stat().st_size > LIMIT:
                continue
            try:
                post("/append/" + key, f.read_bytes(), token)
            except Exception:
                time.sleep(backoff)
                backoff = min(30, backoff * 2)
                break
            backoff = 1
            last = n
        else:
            if a.ticket.with_suffix(".done").exists():
                return
        time.sleep(1)


if __name__ == "__main__":
    main()
