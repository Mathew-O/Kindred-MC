#!/usr/bin/env python3
"""Checks experience recordings (kindred.experience.v1) without Java.

    python3 tools/eval/experience.py <shard, run folder or archive extract>...

Every shard is checked by itself and every episode as a whole, by the rules of ExperienceValidator in companion-core.
Prints a summary as JSON and exits 1 if anything is wrong or nothing was found. Reads data only; standard library only.
"""
import argparse
import gzip
import hashlib
import json
import math
from pathlib import Path
import re
import sys

SCHEMA = "kindred.experience.v1"
MAX_LINE = 128 * 1024
MAX_SHARD = 256 * 1024 ** 2
MAX_VALUES, MAX_DEPTH, MAX_CANDIDATES, MAX_SKILLS, MAX_FLAGS = 128, 4, 32, 8, 16
MAX_PROBLEMS = 20
LONG_MAX = 2 ** 63 - 1

TOKEN = re.compile(r"[a-z0-9_]+(?::[a-z0-9_]+)?(?:[./][a-z0-9_]+)*")
LABEL = re.compile(r"[A-Za-z0-9][A-Za-z0-9._+-]{0,127}")
UUID_SHAPED = re.compile(r"[0-9a-fA-F]{8}[-_.]?(?:[0-9a-fA-F]{4}[-_.]?){3}[0-9a-fA-F]{12}")
SHORT_ID = re.compile(r"(?=[a-f]*[0-9])[0-9a-f]{8,}")
HASH = re.compile(r"[0-9a-f]{40}|[0-9a-f]{64}")
ACTOR = re.compile(r"a[1-9][0-9]{0,5}")
RESERVED = {"uuid", "name", "player_name", "display_name", "username", "chat", "message", "password", "secret", "credential",
            "api_key", "seed", "world_seed", "privileged"}

HEADER = {"type", "schema", "recorder", "episodeId", "shard", "worldSeed", "sourceWorld", "build", "policy", "runtime", "mode",
          "scenario", "provenance", "staged", "stagedFlags", "missing"}
HEADER_MAY_MISS = {"worldSeed", "sourceWorld", "build", "policy", "mode", "scenario", "staged"}
EVENT_MAY_MISS = {"dimension", "observation", "goal", "candidates", "intention", "executed", "result", "nextObservation",
                  "durationTicks", "skills", "failure", "recoveryOf", "outcomeOf", "truncation"}
EVENT = EVENT_MAY_MISS | {"type", "episodeId", "actorId", "sequence", "droppedBefore", "tick", "kind", "goalOrigin", "missing", "privileged"}
FOOTER = {"type", "episodeId", "shard", "end", "events", "dropped", "actors", "losses", "sha256", "missing"}
KINDS = {"decision", "action_start", "action_end", "outcome", "goal_change", "checkpoint", "episode_end"}
ORIGINS = {"assigned", "self_selected", "default", "unknown"}
RESULTS = {"completed", "blocked", "cancelled"}
PROVENANCE = {"native", "simulated", "demonstration", "fixture"}
ENDS = {"rotated", "closed", "size_cap", "truncated"}
LOSSES = {"queueFull", "refused", "sizeCap"}


class Wrong(ValueError):
    """What is wrong with a line; never quotes the line."""


def need(holds, what):
    if not holds:
        raise Wrong(what)


def is_token(value):
    return (isinstance(value, str) and len(value) <= 64 and TOKEN.fullmatch(value) is not None
            and not UUID_SHAPED.search(value) and not SHORT_ID.fullmatch(value))


def is_label(value):
    return (isinstance(value, str) and LABEL.fullmatch(value) is not None
            and (HASH.fullmatch(value) is not None or not UUID_SHAPED.search(value)))


def is_count(value):
    return type(value) is int and 0 <= value <= LONG_MAX


def is_one_of(value, known):
    return isinstance(value, str) and value in known


def tokens(value, most):
    return isinstance(value, list) and len(value) <= most and all(map(is_token, value))


def parse(raw):
    def pairs(items):
        result = dict(items)
        need(len(result) == len(items), "a repeated key")
        return result

    def constant(_):
        raise Wrong("not JSON")

    def whole(digits):
        value = int(digits) if len(digits) < 21 else None
        need(value is not None and -LONG_MAX - 1 <= value <= LONG_MAX, "a number out of range")
        return value

    def broken(digits):
        value = float(digits)
        need(math.isfinite(value), "a number out of range")
        return value
    try:
        value = json.loads(raw.decode("utf-8"), object_pairs_hook=pairs, parse_constant=constant,
                           parse_int=whole, parse_float=broken)
    except (UnicodeDecodeError, json.JSONDecodeError, RecursionError):
        raise Wrong("not JSON") from None
    need(isinstance(value, dict), "not an object")
    return value


def fields(value, expected, may_miss):
    need(set(value) == expected, "not the fields of this schema")
    nulls = {k for k, v in value.items() if v is None and k != "privileged"}
    need(nulls <= may_miss, "a field that may not be missing is")
    missing = value["missing"]
    need(isinstance(missing, list) and all(isinstance(m, str) for m in missing) and len(missing) == len(nulls) and set(missing) == nulls,
         "missing does not name exactly what is null")


def facts(value, depth=1):
    """How many values a bundle holds, each checked."""
    need(depth <= MAX_DEPTH, "facts nested too deep")
    size = 0
    for key, item in value.items():
        need(is_token(key) and key not in RESERVED, "a fact that may not be recorded")
        size += 1
        if isinstance(item, str):
            need(is_token(item), "a fact is not a code word")
        elif isinstance(item, dict):
            size += facts(item, depth + 1)
        elif isinstance(item, list):
            for inner in item:
                size += 1
                if isinstance(inner, dict):
                    size += facts(inner, depth + 1)
                else:
                    need(is_token(inner), "a list of something else in the facts")
    return size


def candidate(value):
    score = value.get("score") if isinstance(value, dict) else None
    return (isinstance(value, dict) and set(value) == {"action", "priority", "score"} and is_token(value["action"])
            and (value["priority"] is None or is_token(value["priority"]))
            and (score is None or type(score) in (int, float)))


class Shard:
    """One shard read and checked: its problems, its header and footer, and each actor's first and last events."""

    def __init__(self, path):
        self.path, self.problems, self.actors = Path(path), [], {}
        self.header = self.footer = None
        self.events = 0
        self.kinds, self.skills = {}, {}
        self.digest = hashlib.sha256()
        opened = gzip.open if self.path.name.endswith(".gz") else open
        total = 0
        try:
            with opened(self.path, "rb") as lines:
                number = 0
                while len(self.problems) < MAX_PROBLEMS and (raw := lines.readline(MAX_LINE + 1)):
                    number += 1
                    total += len(raw)
                    if len(raw) > MAX_LINE or total > MAX_SHARD:
                        self.problems.append("a line or a shard longer than it may be")
                        break
                    if not raw.endswith(b"\n"):
                        self.problems.append("its last line is cut short")
                        break
                    try:
                        self.accept(raw, number)
                    except Wrong as wrong:
                        self.problems.append(f"line {number}: {wrong}")
        except (OSError, EOFError) as broken:
            self.problems.append(f"unreadable: {type(broken).__name__}")
        if self.footer is None:
            self.problems.append("it was never closed")

    @property
    def dropped(self):
        return self.footer["dropped"] if self.footer else sum(a["dropped"] for a in self.actors.values())

    def accept(self, raw, number):
        line = parse(raw[:-1])
        need(self.footer is None, "something follows the footer")
        kind = line.get("type")
        need((number == 1) == (kind == "header"), "no header" if number == 1 else "a second header")
        if kind == "header":
            self.read_header(line)
            self.header = line
        elif kind == "event":
            need(self.header is not None, "an event with no header")
            self.read_event(line)
        elif kind == "footer":
            need(self.header is not None, "a footer with no header")
            self.read_footer(line)
            self.footer = line
        else:
            raise Wrong("an unknown type of line")
        self.digest.update(raw)

    def read_header(self, h):
        need(h.get("schema") == SCHEMA, "an unknown schema")
        fields(h, HEADER, HEADER_MAY_MISS)
        need(is_count(h["shard"]), "shard is not a count")
        for key in ("recorder", "episodeId", "sourceWorld", "build", "policy"):
            need(h[key] is None or is_label(h[key]), f"{key} is no version, hash or id")
        seed = h["worldSeed"]
        need(seed is None or isinstance(seed, str) and is_label(seed.removeprefix("-")), "worldSeed is no seed")
        for key in ("runtime", "mode", "scenario"):
            need(h[key] is None or is_token(h[key]), f"{key} is not a code word")
        need(is_one_of(h["provenance"], PROVENANCE), "an unknown provenance")
        need(h["staged"] is None or isinstance(h["staged"], bool), "staged is neither true nor false")
        need(tokens(h["stagedFlags"], MAX_FLAGS) and (h["staged"] is True) == bool(h["stagedFlags"]),
             "staged and stagedFlags disagree")
        need(h["provenance"] != "fixture" or h["staged"], "a fixture is staged")

    def read_event(self, e):
        fields(e, EVENT, EVENT_MAY_MISS)
        need(e["episodeId"] == self.header["episodeId"], "an event of another episode")
        actor, sequence, before = e["actorId"], e["sequence"], e["droppedBefore"]
        need(isinstance(actor, str) and ACTOR.fullmatch(actor), "actorId is no stand-in")
        for key in ("sequence", "droppedBefore", "tick"):
            need(is_count(e[key]), f"{key} is not a count")
        for key in ("dimension", "goal", "intention", "executed", "failure", "truncation"):
            need(e[key] is None or is_token(e[key]), f"{key} is not a code word")
        need(is_one_of(e["kind"], KINDS), "an unknown kind")
        need(is_one_of(e["goalOrigin"], ORIGINS), "an unknown goalOrigin")
        need(e["result"] is None or is_one_of(e["result"], RESULTS), "an unknown result")
        for key in ("observation", "privileged"):
            need(e[key] is None or isinstance(e[key], dict) and facts(e[key]) <= MAX_VALUES, f"{key} is not a bundle of facts, or too large")
        open_ = e["candidates"]
        need(open_ is None or isinstance(open_, list) and len(open_) <= MAX_CANDIDATES and all(map(candidate, open_)), "malformed candidates")
        need(e["skills"] is None or e["skills"] and tokens(e["skills"], MAX_SKILLS), "malformed skills")
        need(e["durationTicks"] is None or is_count(e["durationTicks"]), "durationTicks is not a count")
        for key in ("recoveryOf", "outcomeOf"):
            need(e[key] is None or is_count(e[key]) and 1 <= e[key] < sequence, f"{key} names no earlier event")
        need(e["nextObservation"] is None or is_count(e["nextObservation"]) and e["nextObservation"] == sequence and e["observation"] is not None,
             "nextObservation names no observation of this event")
        span = self.actors.get(actor)
        if span is None:
            need(sequence > before and (self.header["shard"] > 0 or sequence == before + 1), f"a gap in {actor}'s events that is not owned to")
            span = self.actors[actor] = {"first": sequence, "before": before, "events": 0, "dropped": 0}
        else:
            need(sequence == span["last"] + 1 + before, f"a gap in {actor}'s events that is not owned to, or one out of order")
            need(e["tick"] >= span["tick"], f"time runs backwards for {actor}")
        span.update(last=sequence, tick=e["tick"], events=span["events"] + 1, dropped=span["dropped"] + before)
        self.events += 1
        self.kinds[e["kind"]] = self.kinds.get(e["kind"], 0) + 1
        for skill in e["skills"] or ():
            self.skills[skill] = self.skills.get(skill, 0) + 1

    def read_footer(self, f):
        fields(f, FOOTER, {"losses"})
        need(f["episodeId"] == self.header["episodeId"] and is_count(f["shard"]) and f["shard"] == self.header["shard"], "the footer of another shard")
        need(is_one_of(f["end"], ENDS), "an unknown end")
        closed = f["end"] in ("closed", "size_cap")
        need(f["sha256"] == self.digest.hexdigest(), "the content is not what was hashed")
        actors = f["actors"]
        need(isinstance(actors, dict) and set(self.actors) <= set(actors), "the footer leaves out an actor")
        for actor, told in actors.items():
            need(ACTOR.fullmatch(actor) and isinstance(told, dict) and set(told) == {"first", "last", "events", "dropped"}
                 and is_count(told["events"]) and is_count(told["dropped"]), "the footer's count of an actor is malformed")
            need(all(told[k] is None or is_count(told[k]) for k in ("first", "last")), "the footer's count of an actor is malformed")
            span = self.actors.get(actor, {"first": None, "last": None, "events": 0, "dropped": 0})
            need(all(told[k] == span[k] for k in ("first", "last", "events")) and told["dropped"] >= span["dropped"]
                 and (closed or told["dropped"] == span["dropped"]), f"the footer's count of {actor} is not what the shard holds")
        need(is_count(f["events"]) and is_count(f["dropped"]) and f["events"] == self.events
             and f["dropped"] == sum(a["dropped"] for a in actors.values()), "the footer's totals are not what the shard holds")
        losses = f["losses"]
        need(closed == (losses is not None), "losses by cause are given when the episode ends, and only then")
        need(losses is None or isinstance(losses, dict) and set(losses) == LOSSES and all(map(is_count, losses.values())), "losses is malformed")


def episode_problems(shards):
    """What is wrong with an episode as a whole, its shards each being sound."""
    shards = sorted(shards, key=lambda s: s.header["shard"])
    problems, last = [], {}

    def same(shard):
        return {k: v for k, v in shard.header.items() if k != "shard"}
    for i, shard in enumerate(shards):
        if same(shard) != same(shards[0]):
            problems.append(f"shard {i} is of another episode")
        if shard.header["shard"] != i:
            problems.append(f"shard {i} is not there, or is there twice")
        rotated, final = shard.footer["end"] == "rotated", i == len(shards) - 1
        if rotated == final:
            problems.append("its last shard is not there" if final else f"shard {i} ends the episode and another follows")
        for actor, span in shard.actors.items():
            if span["first"] != last.get(actor, 0) + 1 + span["before"]:
                problems.append(f"shard {i} does not follow on for {actor}")
            last[actor] = span["last"]
    losses = shards[-1].footer["losses"]
    if losses is not None and sum(losses.values()) != sum(s.dropped for s in shards):
        problems.append("its losses by cause do not add up")
    return problems


def find(paths):
    """The shards under the paths, and the files left by a crash: unfinished or set aside."""
    shards, left = set(), set()
    for path in map(Path, paths):
        files = [path] if path.is_file() else [p for p in path.rglob("*") if p.is_file() and p.parent.name == "experience"] if path.is_dir() else None
        if files is None:
            raise FileNotFoundError(path)
        shards.update(p for p in files if p.name.endswith((".jsonl", ".jsonl.gz")))
        left.update(p for p in files if p.name.endswith((".jsonl.part", ".quarantine")))
    return sorted(shards), sorted(left)


def summary(paths):
    files, left = find(paths)
    found = [Shard(f) for f in files]
    problems = [{"file": str(s.path), "problem": p} for s in found for p in s.problems]
    episodes = {}
    for shard in found:
        if shard.header:
            # The same id in two folders is two copies, each to be whole.
            episodes.setdefault((str(shard.path.parent), shard.header["episodeId"]), []).append(shard)
    rows = []
    for (folder, episode_id), shards in sorted(episodes.items()):
        wrong = [] if any(s.problems for s in shards) else episode_problems(shards)
        problems += [{"file": folder, "episodeId": episode_id, "problem": p} for p in wrong]
        kinds, skills = {}, {}
        for shard in shards:
            for total, part in ((kinds, shard.kinds), (skills, shard.skills)):
                for key, count in part.items():
                    total[key] = total.get(key, 0) + count
        header = shards[0].header
        rows.append({"episodeId": episode_id, "folder": folder, "valid": not wrong and not any(s.problems for s in shards),
                     "provenance": header["provenance"], "staged": header["staged"], "scenario": header["scenario"],
                     "worldSeed": header["worldSeed"], "sourceWorld": header["sourceWorld"], "shards": len(shards),
                     "actors": len({a for s in shards for a in s.actors}), "events": sum(s.events for s in shards),
                     "dropped": sum(s.dropped for s in shards),
                     # After a crash the losses past the last whole line are not known: dropped is then the least it can be.
                     "truncated": any(s.footer and s.footer["end"] == "truncated" for s in shards), "kinds": kinds, "skills": skills})
    return {"schema": SCHEMA, "shards": len(found), "episodes": rows, "unfinishedOrSetAside": [str(p) for p in left], "problems": problems}


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("paths", nargs="+", help="a shard, or a folder with experience/ folders in it")
    args = parser.parse_args(argv)
    try:
        result = summary(args.paths)
    except FileNotFoundError as gone:
        parser.error(f"no such file or folder: {gone}")
    print(json.dumps(result, indent=2, sort_keys=True))
    return 0 if result["shards"] and not result["problems"] else 1


if __name__ == "__main__":
    sys.exit(main())
