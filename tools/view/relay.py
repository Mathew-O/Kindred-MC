"""Single process outbound-only ingestion. Put behind a TLS reverse proxy in production."""

import copy, hashlib, hmac, json, os, re, secrets, shutil, threading, time
from collections import deque
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from recording import LIMIT, check, decode, encode, extend, identity, save, summary

ROOT = Path(os.getenv("VIEW_STORE", "run/view-relay"))
HOURS = int(os.getenv("VIEW_RETENTION_HOURS", "72"))
EMPTY_SESSION_SECONDS = 2 * 3600
LOCK = threading.RLock()
KEY = os.getenv("VIEW_MASTER", "")
QUOTA = int(os.getenv("VIEW_MAX_BYTES", "2000000000"))
MAX_SESSIONS = 256
MAX_REGISTER_BYTES = 1024
SESSIONS = {}

SESSION_RE = re.compile(r"[0-9]{1,18}-[0-9]{1,5}--?[0-9]{1,19}(?:-r[0-9]{1,4})?")
GET_RE = re.compile(
    r"/(" + SESSION_RE.pattern + r")/(manifest\.json|\d{1,5}\.json\.gz)"
)
APPEND_RE = re.compile(r"/append/(" + SESSION_RE.pattern + r")")

# Simple bounded sliding-window rate limiter to protect a single-process relay.
_RATE_LOCK = threading.Lock()
_RATE_BUCKETS = {}
_RATE_MAX_KEYS = 4096
_INFLIGHT = threading.BoundedSemaphore(64)


class RelayError(ValueError):
    def __init__(self, status, message="invalid"):
        super().__init__(message)
        self.status = status


def _rate_ok(ip, kind, limit, window=60.0):
    now = time.monotonic()
    key = (kind, ip)
    with _RATE_LOCK:
        if len(_RATE_BUCKETS) > _RATE_MAX_KEYS:
            cutoff = now - window
            for k in list(_RATE_BUCKETS):
                q = _RATE_BUCKETS[k]
                while q and q[0] < cutoff:
                    q.popleft()
                if not q:
                    del _RATE_BUCKETS[k]
            if len(_RATE_BUCKETS) > _RATE_MAX_KEYS:
                _RATE_BUCKETS.clear()
        q = _RATE_BUCKETS.setdefault(key, deque())
        cutoff = now - window
        while q and q[0] < cutoff:
            q.popleft()
        if len(q) >= limit:
            return False
        q.append(now)
        return True


def _session_expired(m, now):
    ttl = HOURS * 3600 if "parts" in m else min(HOURS * 3600, EMPTY_SESSION_SECONDS)
    return m.get("received", 0) < now - ttl


def clean():
    now = time.time()
    with LOCK:
        for key, m in list(SESSIONS.items()):
            if _session_expired(m, now):
                del SESSIONS[key]
                shutil.rmtree(ROOT / key, ignore_errors=True)


def refresh():
    ROOT.mkdir(exist_ok=True, parents=True)
    now = time.time()
    with LOCK:
        for tmp in ROOT.rglob("*.tmp"):
            try:
                if tmp.is_file() and tmp.stat().st_mtime < now - 3600:
                    tmp.unlink(missing_ok=True)
            except OSError:
                pass
        for entry in list(ROOT.iterdir()):
            if not entry.is_dir() or not SESSION_RE.fullmatch(entry.name):
                continue
            manifest = entry / "manifest.json"
            if not manifest.exists():
                try:
                    if entry.stat().st_mtime < now - 3600:
                        shutil.rmtree(entry, ignore_errors=True)
                except OSError:
                    pass
                continue
            try:
                m = json.loads(manifest.read_bytes())
                if isinstance(m, dict) and m.get("id") == entry.name:
                    SESSIONS[m["id"]] = m
            except (OSError, ValueError, TypeError):
                continue
        clean()


def _verify_session_token(key, token):
    if not token:
        raise RelayError(401, "unauthorized")
    auth_file = ROOT / key / "auth"
    try:
        stored = auth_file.read_text().strip()
    except OSError:
        raise RelayError(401, "unauthorized")
    digest = hashlib.sha256(token.encode()).hexdigest()
    if not hmac.compare_digest(stored, digest):
        raise RelayError(401, "unauthorized")


def issue(m):
    info = identity(**m)
    key = info["id"]
    with LOCK:
        clean()
        check(key not in SESSIONS and len(SESSIONS) < MAX_SESSIONS)
        token = secrets.token_urlsafe(36)
        save(
            ROOT / key / "auth",
            hashlib.sha256(token.encode()).hexdigest().encode(),
            mode=0o600,
        )
        info.update(received=time.time(), live=True)
        save(ROOT / key / "manifest.json", info)
        SESSIONS[key] = info
        return token


def push(key, token, body):
    with LOCK:
        if key not in SESSIONS:
            raise RelayError(404, "unknown session")
        old = SESSIONS[key]
        _verify_session_token(key, token)
        check(time.time() < old["received"] + 7 * 3600 and old["live"])
        s = decode(body)
        clean_data = encode(s)
        path = ROOT / key / f"{s['sequence']}.json.gz"
        if path.exists():
            check(path.read_bytes() == clean_data)
            return
        if sum(m.get("bytes", 0) for m in SESSIONS.values()) + len(clean_data) > QUOTA:
            raise RelayError(429, "quota exceeded")
        m = copy.deepcopy(old)
        extend(m, s, len(clean_data))
        m.update(received=time.time(), live=not s["complete"])
        save(path, clean_data)
        save(ROOT / key / "manifest.json", m)
        SESSIONS[key] = m


class Handler(BaseHTTPRequestHandler):
    def setup(self):
        super().setup()
        self.connection.settimeout(10)

    def log_message(self, *args):
        pass

    def _client_ip(self):
        xff = self.headers.get("X-Forwarded-For", "")
        if xff:
            parts = [p.strip() for p in xff.split(",") if p.strip()]
            if parts:
                return parts[-1]
        return self.client_address[0] if self.client_address else "unknown"

    def reply(self, data, status=200, head_only=False):
        binary = isinstance(data, bytes)
        body = data if binary else json.dumps(data, separators=(",", ":")).encode()
        self.send_response(status)
        self.send_header(
            "Content-Type", "application/octet-stream" if binary else "application/json"
        )
        self.send_header(
            "Cache-Control", "public, max-age=3600" if binary else "no-store"
        )
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Cross-Origin-Resource-Policy", "cross-origin")
        self.send_header("Referrer-Policy", "no-referrer")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        if not head_only:
            self.wfile.write(body)

    def _serve_get(self, head_only=False):
        if not _INFLIGHT.acquire(blocking=False):
            return self.reply({}, 503, head_only=head_only)
        try:
            if not _rate_ok(self._client_ip(), "get", 300):
                return self.reply({}, 429, head_only=head_only)
            path = self.path.split("?", 1)[0]
            with LOCK:
                if path == "/healthz":
                    data = {
                        "ok": True,
                        "sessions": len(SESSIONS),
                        "bytes": sum(m.get("bytes", 0) for m in SESSIONS.values()),
                        "quota": QUOTA,
                    }
                elif path == "/index.json":
                    data = [summary(m) for m in SESSIONS.values() if "parts" in m]
                else:
                    match = GET_RE.fullmatch(path)
                    if not match or match[1] not in SESSIONS:
                        return self.reply({}, 404, head_only=head_only)
                    if match[2] == "manifest.json":
                        data = SESSIONS[match[1]]
                    else:
                        try:
                            data = (ROOT / match[1] / match[2]).read_bytes()
                        except OSError:
                            return self.reply({}, 404, head_only=head_only)
            self.reply(data, head_only=head_only)
        finally:
            _INFLIGHT.release()

    def do_GET(self):
        self._serve_get(head_only=False)

    def do_HEAD(self):
        self._serve_get(head_only=True)

    def do_POST(self):
        if not _INFLIGHT.acquire(blocking=False):
            self.close_connection = True
            return self.reply({}, 503)
        try:
            if not _rate_ok(self._client_ip(), "post", 120):
                self.close_connection = True
                return self.reply({}, 429)
            path = self.path.split("?", 1)[0]
            auth = self.headers.get("Authorization", "")
            if not auth.startswith("Bearer "):
                raise RelayError(401, "unauthorized")
            token = auth[7:]
            try:
                n = int(self.headers.get("Content-Length", "0"))
            except ValueError:
                raise RelayError(400, "bad content-length")
            if n <= 0:
                raise RelayError(400, "empty body")

            if path == "/register":
                if n > MAX_REGISTER_BYTES:
                    raise RelayError(413, "payload too large")
                if len(KEY) < 32 or not hmac.compare_digest(token, KEY):
                    raise RelayError(401, "unauthorized")
                body = self.rfile.read(n)
                if len(body) != n:
                    raise RelayError(400, "truncated body")
                out = {"token": issue(json.loads(body))}
            else:
                if n > LIMIT:
                    raise RelayError(413, "payload too large")
                match = APPEND_RE.fullmatch(path)
                if match is None:
                    raise RelayError(404, "not found")
                key = match[1]
                # Verify session existence, liveness, and scoped token BEFORE reading up to 2 MB.
                with LOCK:
                    if key not in SESSIONS:
                        raise RelayError(404, "unknown session")
                    old = SESSIONS[key]
                    _verify_session_token(key, token)
                    if not (time.time() < old["received"] + 7 * 3600 and old["live"]):
                        raise RelayError(409, "session closed")
                body = self.rfile.read(n)
                if len(body) != n:
                    raise RelayError(400, "truncated body")
                push(key, token, body)
                out = {}
        except RelayError as err:
            self.close_connection = True
            return self.reply({}, err.status)
        except Exception:
            self.close_connection = True
            return self.reply({}, 400)
        finally:
            _INFLIGHT.release()
        self.reply(out)


if __name__ == "__main__":
    check(len(KEY) >= 32 and 0 < HOURS <= 720)
    refresh()
    server = ThreadingHTTPServer((os.getenv("VIEW_BIND", "127.0.0.1"), 8787), Handler)
    server.daemon_threads = True
    server.timeout = 10
    while True:
        server.handle_request()
        clean()
