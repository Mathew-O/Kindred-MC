#!/usr/bin/env python3
"""Flushing saves sent to a live evaluation server, and whether any hangs it (F-22c158a). Test-only.

  tools/eval/flush.py run --ref HEAD --name flush --seeds 101 --scenario "..." [run.py's other arguments]
      run.py as it is, with RCON turned on in each run's own server.properties (a password made up for the run, never
      printed, taken out before anything is kept) and `save-all flush` sent every GAP seconds after the last one ended.
      Beside each seed's console: flushes.jsonl, one line a flush, and flush-stall/, the threads of any that was slow.
  tools/eval/flush.py report run/eval/<build>...     (counts from the logs; exit 1 on a hang or a count that disagrees)

Python 3 standard library only.
"""
import importlib.util
import json
import os
import random
import re
import secrets
import shutil
import socket
import struct
import subprocess
import sys
import threading
import time
from pathlib import Path

GAP = (10.0, 14.0)          # seconds from one flush's end to the next one's sending, drawn at random
DUMPS = (20, 35, 50)        # seconds into a flush at which its threads are dumped: before vanilla's 60 s watchdog
SLOW = 20
HANG = 600                  # seconds after which a flush no watchdog ended is hung, and the server killed
WATCHDOG = "A single server tick took"
STOPPING = "Stopping server"
SAVED_ALL = "ThreadedAnvilChunkStorage: All dimensions are saved"
A_MONTH = 240               # the pack's backup, every 3 hours for 30 days


class Rcon:
    """The Source RCON client the vanilla server speaks: a login, then one command and its answer at a time."""

    def __init__(self, port, password):
        self.sock = socket.create_connection(("127.0.0.1", port), timeout=10)
        self.number = 0
        self.held = b""
        self.send(3, password)
        if self.answer(10)[0] == -1:
            raise ConnectionError("RCON refused the login")

    def send(self, kind, text):
        self.number += 1
        body = struct.pack("<ii", self.number, kind) + text.encode("utf-8") + b"\0\0"
        self.sock.sendall(struct.pack("<i", len(body)) + body)

    def answer(self, timeout):
        """The next packet as (id, text); TimeoutError when none came in `timeout` seconds, what came of it kept."""
        end = time.monotonic() + timeout
        while True:
            if len(self.held) >= 4:
                size = struct.unpack("<i", self.held[:4])[0]
                if len(self.held) >= 4 + size:
                    body, self.held = self.held[4:4 + size], self.held[4 + size:]
                    return struct.unpack("<i", body[:4])[0], body[8:-2].decode("utf-8", "replace")
            left = end - time.monotonic()
            if left <= 0:
                raise TimeoutError
            self.sock.settimeout(left)
            try:
                got = self.sock.recv(4096)
            except socket.timeout:
                raise TimeoutError from None
            if not got:
                raise ConnectionError("RCON closed")
            self.held += got

    def close(self):
        self.sock.close()


def server_pid(folder):
    """The java process whose working directory is the run's folder (run.py starts it there), or None."""
    for proc in Path("/proc").glob("[0-9]*"):
        try:
            if os.readlink(proc / "cwd") == str(folder) and b"java" in (proc / "cmdline").read_bytes().split(b"\0")[0]:
                return int(proc.name)
        except OSError:
            continue
    return None


def dump(folder, number, seconds):
    out = folder / "flush-stall"
    out.mkdir(exist_ok=True)
    pid = server_pid(folder)
    with open(out / ("flush-%d-at-%ds.txt" % (number, seconds)), "w", encoding="utf-8") as f:
        if pid is None:
            f.write("no server process\n")
            return
        try:
            subprocess.run(["jstack", "-l", str(pid)], stdout=f, stderr=subprocess.STDOUT, timeout=10)
        except (OSError, subprocess.TimeoutExpired) as failure:
            f.write("no dump: %s\n" % failure)


def text_of(path):
    try:
        return path.read_text(encoding="utf-8", errors="replace")
    except OSError:
        return ""


def one_flush(rcon, folder, number, dumps=DUMPS, hang=HANG, dumper=dump):
    """Sends one flush and waits for its answer: its record, with outcome finished, hung, cut off or lost."""
    sent = time.monotonic()
    record = {"n": number, "at": time.strftime("%H:%M:%S", time.gmtime())}
    waits = list(dumps)
    try:
        rcon.send(2, "save-all flush")
        while True:
            passed = time.monotonic() - sent
            if passed >= hang:
                record["outcome"] = "hung"
                break
            try:
                text = rcon.answer(max(0.05, (waits[0] if waits else hang) - passed))[1]
                record["outcome"] = "finished" if "Saved the game" in text else "lost"
                if record["outcome"] == "lost":
                    record["answer"] = text[:200]
                break
            except TimeoutError:
                if waits:
                    dumper(folder, number, waits.pop(0))
    except OSError as closed:   # the server went away under it: its own stop, or a watchdog
        time.sleep(1)
        console = text_of(folder / "console.txt")
        record["outcome"] = "hung" if WATCHDOG in console else "cut off" if STOPPING in console else "lost"
        record["answer"] = str(closed)
    record["seconds"] = round(time.monotonic() - sent, 3)
    return record


def flusher(folder, port, password, ended):
    """Flushes one run's server from its RCON coming up until the server ends; `ended` is set when run.py finishes it."""
    console = folder / "console.txt"
    while "RCON running on" not in text_of(console):
        if ended.wait(2):
            return
    rcon, number = Rcon(port, password), 0
    with open(folder / "flushes.jsonl", "a", encoding="utf-8") as log:
        while not ended.wait(random.uniform(*GAP)) and STOPPING not in tail(console):
            number += 1
            record = one_flush(rcon, folder, number)
            log.write(json.dumps(record) + "\n")
            log.flush()
            if record["outcome"] != "finished":
                print("flush %d: %s after %.1f s" % (number, record["outcome"], record["seconds"]), flush=True)
                if record["outcome"] == "hung" and server_pid(folder):
                    os.kill(server_pid(folder), 9)
                break
    rcon.close()


def tail(path, size=65536):
    try:
        with open(path, "rb") as f:
            f.seek(0, os.SEEK_END)
            f.seek(max(0, f.tell() - size))
            return f.read().decode("utf-8", errors="replace")
    except OSError:
        return ""


def cleared(folder, password):
    """Takes the run's password out of every file kept; the number of files it was in."""
    hits = 0
    for path in folder.rglob("*"):
        if path.is_file() and password.encode() in (data := path.read_bytes()):
            path.write_bytes(data.replace(password.encode(), b"(removed)"))
            hits += 1
    return hits


def run(arguments):
    spec = importlib.util.spec_from_file_location("eval_run", Path(__file__).with_name("run.py"))
    runner = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(runner)
    live, prepare, finish = {}, runner.prepare, runner.finish

    def with_rcon(folder, *rest, **named):
        prepare(folder, *rest, **named)
        password, port = secrets.token_hex(16), runner.free_port()
        with open(folder / "server.properties", "a", encoding="utf-8") as f:
            f.write("server-ip=127.0.0.1\nenable-rcon=true\nrcon.port=%d\nrcon.password=%s\n" % (port, password))
        ended = threading.Event()
        thread = threading.Thread(target=flusher, args=(folder, port, password, ended), daemon=True)
        live[folder] = (password, ended, thread)
        thread.start()

    def without_password(folder, *rest, **named):
        password, ended, thread = live.pop(folder)
        ended.set()
        thread.join(HANG)
        if (folder / "crash-reports").is_dir():
            shutil.copytree(folder / "crash-reports", folder / "flush-stall" / "crash-reports", dirs_exist_ok=True)
        result = finish(folder, *rest, **named)
        cleared(folder, password)
        return result

    runner.prepare, runner.finish = with_rcon, without_password
    sys.argv = ["run.py"] + arguments
    runner.main()


def read(folder):
    """One seed's counts, from flushes.jsonl and, apart from it, from the server's own console."""
    records = [json.loads(line) for line in text_of(folder / "flushes.jsonl").splitlines() if line.strip()]
    console = text_of(folder / "console.txt")
    info = json.loads(text_of(folder / "run.json") or "{}")
    counts = {"seed": folder.name, "ticksRun": info.get("ticksRun"), "stopHung": bool(info.get("stopHung")), "sent": len(records)}
    for outcome in ("finished", "hung", "cut off", "lost"):
        counts[outcome] = sum(r["outcome"] == outcome for r in records)
    counts["slow"] = sum(r["outcome"] == "finished" and r["seconds"] >= SLOW for r in records)
    counts["seconds"] = [r["seconds"] for r in records if r["outcome"] == "finished"]
    # The console's own count. A stop saves every dimension once more; a flush cut off by it may have finished there too.
    before, stop, after = console.partition(STOPPING)
    counts["console"] = before.count(SAVED_ALL)
    counts["watchdog"] = WATCHDOG in console
    counts["agree"] = counts["finished"] <= counts["console"] <= counts["finished"] + counts["cut off"]
    return counts


def bound(hung, n, side=0.05):
    """The exact upper confidence bound (Clopper-Pearson) on a rate, `hung` of `n`, `side` the error left above it."""
    if n == 0 or hung >= n:
        return 1.0
    from math import exp, lgamma, log, log1p
    def at_most(p):
        return sum(exp(lgamma(n + 1) - lgamma(k + 1) - lgamma(n - k + 1) + k * log(p) + (n - k) * log1p(-p)) for k in range(hung + 1))
    low, high = 1e-12, 1 - 1e-12
    for _ in range(100):
        middle = (low + high) / 2
        low, high = (middle, high) if at_most(middle) > side else (low, middle)
    return high


def report(folders):
    seeds = [read(f.parent) for build in folders for f in sorted(Path(build).glob("*/run.json"))]
    lines = ["| Seed | Ticks run | Sent | Finished | Hung | Cut off by its stop | Lost | Slow (20 s or more) | Median s | Longest s | Console's count | Its own stop |",
             "| --- |" + " --- |" * 11]
    for c in seeds:
        s = sorted(c["seconds"])
        lines.append("| %s | %s | %d | %d | %d | %d | %d | %d | %s | %s | %d%s | %s |" % (
            c["seed"], c["ticksRun"], c["sent"], c["finished"], c["hung"], c["cut off"], c["lost"], c["slow"],
            "%.2f" % s[len(s) // 2] if s else "-", "%.2f" % s[-1] if s else "-", c["console"], "" if c["agree"] else " (DISAGREES)",
            "hung" if c["stopHung"] else "ended"))
    total = {k: sum(c[k] for c in seeds) for k in ("sent", "finished", "hung", "cut off", "lost", "slow")}
    n = total["finished"] + total["hung"]
    lines += ["", "**%d sent: %d finished, %d hung, %d cut off by the run's own stop, %d lost.** %d slow." % (
        total["sent"], total["finished"], total["hung"], total["cut off"], total["lost"], total["slow"])]
    if n:
        top = bound(total["hung"], n)
        lines.append("At most %.3f%% of flushes hang (95%%, one-sided, %d of %d), under these conditions; at that rate %.0f%% of months of %d flushes "
                     "would hang at least once." % (100 * top, total["hung"], n, 100 * (1 - (1 - top) ** A_MONTH), A_MONTH))
    lines.append("Own stops that hung: %d of %d." % (sum(c["stopHung"] for c in seeds), len(seeds)))
    print("\n".join(lines))
    return 1 if not seeds or total["hung"] or total["lost"] or not all(c["agree"] for c in seeds) else 0


if __name__ == "__main__":
    if len(sys.argv) > 2 and sys.argv[1] == "run":
        run(sys.argv[2:])
    elif len(sys.argv) > 2 and sys.argv[1] == "report":
        sys.exit(report(sys.argv[2:]))
    else:
        sys.exit(__doc__)
