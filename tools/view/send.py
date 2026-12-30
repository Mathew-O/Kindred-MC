"""Exchange a root credential before starting a trusted main probe. Forward finalized segments only."""

import argparse, json, os, sys, time, urllib.error, urllib.request
from pathlib import Path
from recording import identity, check, LIMIT

PERMANENT_HTTP = {400, 401, 403, 404, 409, 413}


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args):
        return None


def post(path, data, token, timeout=8):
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
    with urllib.request.build_opener(NoRedirect()).open(req, timeout=timeout) as res:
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
    done_deadline = None
    while True:
        done = a.ticket.with_suffix(".done").exists()
        if done and done_deadline is None:
            done_deadline = time.monotonic() + 15.0
        for f in sorted(
            a.directory.glob("*.json.gz"), key=lambda f: int(f.name.split(".")[0])
        ):
            n = int(f.name.split(".")[0])
            if n <= last or f.is_symlink() or f.stat().st_size > LIMIT:
                continue
            try:
                post("/append/" + key, f.read_bytes(), token)
            except urllib.error.HTTPError as err:
                if err.code in PERMANENT_HTTP:
                    print(
                        f"view relay rejected segment {n} with HTTP {err.code}",
                        file=sys.stderr,
                    )
                    return
                if done and time.monotonic() >= done_deadline:
                    return
                time.sleep(min(backoff, max(0.5, done_deadline - time.monotonic())) if done else backoff)
                backoff = min(30, backoff * 2)
                break
            except Exception:
                if done and time.monotonic() >= done_deadline:
                    return
                time.sleep(min(backoff, max(0.5, done_deadline - time.monotonic())) if done else backoff)
                backoff = min(30, backoff * 2)
                break
            backoff = 1
            last = n
        else:
            if done:
                return
        time.sleep(1)


if __name__ == "__main__":
    main()
