#!/usr/bin/env python3
"""Run one build of Kindred MC unattended on many seeds (F-26).

Each seed gets a fresh Fabric server in run/eval/<build>/<seed>/ with the build's jar and the pinned Fabric API, its
world made from the seed, and KINDRED_EVAL set to the scenario. The mod plays the scenario on its own and stops the
server; this script waits, keeps the server's whole console (console.txt), logs/latest.log, logs/eval-result.json and
the jar's name (run.json), and removes the world.

Python 3 standard library only. Usage:
  tools/eval/run.py --ref HEAD --seeds 1,2,3 --scenario "goal=nether; ticks=144000" --parallel 2
  tools/eval/run.py --jar path/to/kindred-mc.jar --name mybuild --seed-file seeds.txt
Stage batches (E-40s, never qualifying: diagnosis of a late stage without playing up to it each time):
  tools/eval/run.py --jar k.jar --name x --seeds 1,2 --stop-on "<console line, a regular expression>"
  tools/eval/run.py --jar k.jar --name y --from-stage run/eval/x-stage/1 run/eval/x-stage/2 --repeat 4
Keys for the optional model players pass from your environment to a server only when its scenario says
strategist=on or voice=on; they are never written to a file.
"""
import argparse
import hashlib
import json
import os
import re
import shutil
import signal
import socket
import subprocess
import sys
import tarfile
import time
import urllib.request
import uuid
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import memory_arms  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
# The optional model players' key and settings: passed to a server only when its scenario asks for them.
MODEL_NAMES = ("ANTHROPIC_API_KEY", "OPENAI_API_KEY")
MODEL_PREFIX = "KINDRED_STRATEGIST"
# The voice's and the Chronicle's own daily token caps (StrategistBridge), named one by one, never by a prefix: a run
# sets them (KINDRED_CHRONICLE_DAILY_TOKENS=0 keeps the pages plain) only where the model is passed at all (F-34h1).
MODEL_CAPS = ("KINDRED_VOICE_DAILY_TOKENS", "KINDRED_VOICE_PLAYER_DAILY_TOKENS",
              "KINDRED_CHRONICLE_DAILY_TOKENS", "KINDRED_CHRONICLE_PLAYER_DAILY_TOKENS")


def properties(path):
    values = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if line and not line.startswith("#") and "=" in line:
            key, value = line.split("=", 1)
            values[key.strip()] = value.strip()
    return values


def pinned():
    gradle = properties(ROOT / "gradle.properties")
    return gradle["minecraft_version"], gradle["loader_version"], gradle["fabric_version"]


def gradle_home():
    return Path(os.environ.get("GRADLE_USER_HOME", Path.home() / ".gradle"))


def fabric_api_jar(version):
    base = gradle_home() / "caches/modules-2/files-2.1/net.fabricmc.fabric-api/fabric-api" / version
    for jar in sorted(base.glob("*/fabric-api-%s.jar" % version)):
        return jar
    sys.exit("The pinned Fabric API %s is not in the Gradle cache; run ./gradlew build once first" % version)


def fetch(url, target):
    target.parent.mkdir(parents=True, exist_ok=True)
    partial = target.with_suffix(target.suffix + ".partial")
    with urllib.request.urlopen(url, timeout=120) as response, open(partial, "wb") as out:
        shutil.copyfileobj(response, out)
    partial.replace(target)


def launcher(cache, minecraft, loader):
    """The Fabric server launcher at the pinned loader, fetched once."""
    found = sorted(cache.glob("fabric-server-%s-%s-*.jar" % (minecraft, loader)))
    if found:
        return found[-1]
    with urllib.request.urlopen("https://meta.fabricmc.net/v2/versions/installer", timeout=60) as response:
        installer = next(v["version"] for v in json.load(response) if v.get("stable"))
    target = cache / ("fabric-server-%s-%s-%s.jar" % (minecraft, loader, installer))
    fetch("https://meta.fabricmc.net/v2/versions/loader/%s/%s/%s/server/jar" % (minecraft, loader, installer), target)
    return target


def vanilla_server(cache, minecraft):
    """The vanilla server jar: Loom's copy if it has one, else Mojang's, fetched once."""
    loom = gradle_home() / "caches/fabric-loom" / minecraft / "minecraft-server.jar"
    if loom.is_file():
        return loom
    target = cache / ("minecraft-server-%s.jar" % minecraft)
    if not target.is_file():
        with urllib.request.urlopen("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json", timeout=60) as response:
            manifest = json.load(response)
        entry = next(v for v in manifest["versions"] if v["id"] == minecraft)
        with urllib.request.urlopen(entry["url"], timeout=60) as response:
            version = json.load(response)
        fetch(version["downloads"]["server"]["url"], target)
    return target


def build_ref(ref, out):
    """Builds a git ref in a worktree of its own and returns (name, jar)."""
    sha = subprocess.run(["git", "rev-parse", "--short=10", ref], cwd=ROOT, check=True, capture_output=True, text=True).stdout.strip()
    tree = out / "src" / sha
    if not tree.is_dir():
        subprocess.run(["git", "worktree", "add", "--detach", str(tree), sha], cwd=ROOT, check=True)
    subprocess.run(["./gradlew", "--no-daemon", "-q", ":companion-server-adapter:remapJar"], cwd=tree, check=True)
    return sha, mod_jar(tree / "companion-server-adapter/build/libs")


def mod_jar(libs):
    jars = [j for j in sorted(libs.glob("kindred-mc-*.jar")) if not j.name.endswith(("-sources.jar", "-dev.jar"))]
    if not jars:
        sys.exit("No built jar in %s" % libs)
    return jars[-1]


def free_port():
    """A port no one listens on now: two servers at once on the default one, the second could not bind and stopped."""
    with socket.socket() as probe:
        probe.bind(("", 0))
        return probe.getsockname()[1]


# The Factions mode's settings (FactionSettings.properties(), config/kindred/factions.properties), each a whole number: the
# keys an operator may set, in the file's order (F-34h). A run may set any of them; one not named keeps the rulebook's
# default. The server refuses an unknown key or a bad value by falling back to every default with one error line, so an
# unknown key is refused here, and the run's result says whether the server read them (`factionsSettings`).
FACTION_KEYS = ("maxMembers", "startPower", "maxPower", "deathLoss", "regenSeconds", "claimCap", "pairCooldownSeconds",
                "newAccountSeconds", "spawnExclusion", "claimCost", "startCoins", "newFactionShieldHours", "raidShieldMinutes",
                "border", "auctionSalePercent", "auctionListingFee", "auctionListings", "auctionHours", "safeRadius")
FACTIONS_UNREAD = "Factions settings could not be read"


def factions_settings(lines):
    """`--factions KEY=VALUE` lines as {key: value}, in the order given; an unknown key, a value that is not a whole
    number or a key given twice is refused."""
    settings = {}
    for line in lines or ():
        if "=" not in line:
            raise ValueError("Not a factions setting: %r" % line)
        key, value = (part.strip() for part in line.split("=", 1))
        if key not in FACTION_KEYS:
            raise ValueError("Unknown factions setting %r (one of %s)" % (key, ", ".join(FACTION_KEYS)))
        if key in settings:
            raise ValueError("Factions setting given twice: %r" % key)
        if not value.lstrip("-").isdigit():
            raise ValueError("Factions setting %s is not a whole number: %r" % (key, value))
        settings[key] = int(value)
    return settings


def write_factions(folder, settings):
    """The run's config/kindred/factions.properties, as an operator writes it: only the keys given, the rest the defaults."""
    if not settings:
        return None
    path = folder / "config" / "kindred" / "factions.properties"
    path.parent.mkdir(parents=True, exist_ok=True)
    text = "# The evaluation run's factions settings (tools/eval/run.py --factions): a staged condition of the run.\n"
    text += "".join("%s=%d\n" % (k, v) for k, v in settings.items())
    path.write_text(text, encoding="utf-8")
    return path


def factions_read(console_text, settings):
    """Whether the server read the run's factions settings: "refused" when it fell back to the defaults, "read" when the
    run set some and it did not, None when the run set none."""
    if not settings:
        return None
    return "refused" if FACTIONS_UNREAD in console_text else "read"


DIFFICULTIES = ("peaceful", "easy", "normal", "hard")


def prepare(folder, seed, jar, api, vanilla, recipes=None, policy=(), factions=None, difficulty=None):
    if folder.exists():
        shutil.rmtree(folder)
    (folder / "mods").mkdir(parents=True)
    shutil.copy2(jar, folder / "mods" / jar.name)
    shutil.copy2(api, folder / "mods" / api.name)
    (folder / "eula.txt").write_text("eula=true\n", encoding="utf-8")
    (folder / "fabric-server-launcher.properties").write_text("serverJar=%s\n" % vanilla, encoding="utf-8")
    (folder / "server.properties").write_text("\n".join([
        "level-seed=%s" % seed, "level-name=world", "server-port=%d" % free_port(), "online-mode=false", "view-distance=8", "simulation-distance=8",
        "spawn-protection=0", "max-players=16", "motd=Kindred evaluation", "enable-command-block=false", "sync-chunk-writes=false",
        # The world's rules, only when the run asks; unsaid, the server's own default (easy).
        *(["difficulty=%s" % difficulty] if difficulty else []), ""]),
        encoding="utf-8")
    # A server's rescue recipes carried over from another run (F-29d): the new world starts with them.
    if recipes:
        (folder / "world" / "kindred").mkdir(parents=True, exist_ok=True)
        shutil.copy2(recipes, folder / "world" / "kindred" / "rescue-recipes.json")
    # The server's own policy lines the run asks for (maxNativePlayers=8 for a larger faction world), as its operator
    # would write them; the run's edits setting is written beside them at its start, and keeps them.
    if policy:
        for line in policy:
            if "=" not in line or not line.split("=", 1)[0].strip().isidentifier():
                sys.exit("Not a policy line: %r" % line)
        (folder / "world" / "kindred").mkdir(parents=True, exist_ok=True)
        (folder / "world" / "kindred" / "edits.properties").write_text("\n".join(policy) + "\n", encoding="utf-8")
    # The Factions mode's settings the run asks for (F-34h): written before the server starts, as its operator would.
    write_factions(folder, factions)


def environment(scenario, experience=False):
    """The server's environment: yours less every KINDRED_ setting and model key, then the scenario; the strategist's
    key and settings, and the voice's and the Chronicle's named daily caps (MODEL_CAPS), only when the scenario says
    strategist=on or voice=on (the voice speaks through the strategist's connection). With voice=on and strategist=off
    the server asks no stance, question or rescue of the model (E-20d): the key is passed for the voice's lines alone."""
    env = {k: v for k, v in os.environ.items() if k not in MODEL_NAMES and k != "VIEW_MASTER" and not k.startswith("KINDRED_")}
    wants_model = any(part.replace(" ", "").lower() in ("strategist=on", "voice=on") for part in scenario.split(";"))
    if wants_model:
        for name, value in os.environ.items():
            if name in MODEL_NAMES or name in MODEL_CAPS or name.startswith(MODEL_PREFIX):
                env[name] = value
    env["KINDRED_EVAL"] = scenario
    if experience:  # F-26e: off unless the run asks; no KINDRED_ setting of yours reaches the server by itself.
        env["KINDRED_EXPERIENCE"] = "on"
    return env


def run_player_ids(folder):
    """The save ids of the players the run's result names, from the server's usercache.json; None if either file is
    missing or unreadable."""
    try:
        names = set(json.loads((folder / "eval-result.json").read_text(encoding="utf-8"))["players"])
        cache = json.loads((folder / "usercache.json").read_text(encoding="utf-8"))
    except (OSError, ValueError, KeyError, TypeError):
        return None
    return {entry["uuid"] for entry in cache if isinstance(entry, dict) and entry.get("name") in names and "uuid" in entry}


FIGHTS = "encounters.tar.gz"


def keep_fights(folder):
    """The game's own fight records (E-41a), health and blows tick by tick, packed beside the console before the server's files go (F-27a16):
    <player's id>/<fight>.jsonl, the newest fifty a player, which is all the game keeps. Called once the server has stopped. A copy that fails
    costs the run nothing: one warning, and no half-written file. Returns how many were kept, or None for none."""
    source, target = folder / "kindred" / "encounters", folder / FIGHTS
    try:
        files = sorted(source.glob("*/*.jsonl")) if source.is_dir() else []
        if not files:
            return None
        with tarfile.open(target, "w:gz") as packed:
            for path in files:
                packed.add(path, arcname=path.relative_to(source).as_posix())
        return len(files)
    except Exception as wrong:  # noqa: BLE001 - whatever it is, the run counts without them.
        print("warning: the fight records of %s were not kept: %s" % (folder.name, wrong), flush=True)
        try:
            target.unlink(missing_ok=True)
        except OSError:
            pass
        return None


def finish(folder, process, started, keep_world=False, factions=None, recorder=False):
    """Keeps the log and the result beside the run, and removes the world and the server's own files."""
    logs = folder / "logs"
    for name in ("latest.log", "eval-result.json"):
        if (logs / name).is_file():
            shutil.copy2(logs / name, folder / name)
    # Its deaths' replays (F-27), when it kept them: kept beside the result, as candidates for the suite.
    replays = folder / "kindred" / "replays"
    if replays.is_dir():
        shutil.copytree(replays, folder / "replays", dirs_exist_ok=True)
    keep_fights(folder)
    # The server's rescue recipes (F-29d), every player's, as the run left them: candidates for the starter set, each
    # with the stuck replay of the scene it was learned in.
    for recipes in sorted(folder.glob("*/kindred/rescue-recipes.json"))[:1]:
        shutil.copy2(recipes, folder / "rescue-recipes.json")
    # The jar it ran, kept with the seed: a seed run again on another jar is said so in its build's summary.
    jars = sorted(p.name for p in (folder / "mods").glob("*.jar") if not p.name.startswith("fabric-api")) if (folder / "mods").is_dir() else []
    # With --keep-world, the world's blocks as the run left them, for reproducing a stuck place from its own ground
    # (diagnosis only: nothing the players see is read from it).
    if keep_world and (folder / "world").is_dir():
        for part in ("region", "DIM-1/region", "DIM1/region"):
            if (folder / "world" / part).is_dir():
                shutil.copytree(folder / "world" / part, folder / "world-kept" / part, dirs_exist_ok=True)
        # And the companion database (the World Record and the ledgers) with its WAL, for measuring what it holds.
        for db in sorted((folder / "world" / "kindred").glob("companions.sqlite*")) if (folder / "world" / "kindred").is_dir() else []:
            (folder / "world-kept" / "kindred").mkdir(parents=True, exist_ok=True)
            shutil.copy2(db, folder / "world-kept" / "kindred" / db.name)
        # And what a restart of the world needs beside them (M-06k8): its level.dat (world time, gamerules, spawn), the
        # world's saved data, and Kindred's memory files and its mode and edit settings, so a kept world can be started
        # again as the server left it, not only read.
        for name in ("level.dat", "data", "kindred/memory", "kindred/mode.properties", "kindred/edits.properties"):
            source = folder / "world" / name
            target = folder / "world-kept" / name
            if source.is_dir():
                shutil.copytree(source, target, dirs_exist_ok=True)
            elif source.is_file():
                target.parent.mkdir(parents=True, exist_ok=True)
                shutil.copy2(source, target)
        # And the run's players' own saves (F-26d): inventory, health and place as the run left them, so a stuck place
        # can be staged with what its player really carried. Only the players the result names, by the ids the
        # server's usercache.json gives their names; every save there is, if either file is missing.
        saves = folder / "world" / "playerdata"
        ids = run_player_ids(folder)
        for save in sorted(saves.glob("*.dat")) if saves.is_dir() else []:
            if ids is None or save.stem in ids:
                (folder / "world-kept" / "playerdata").mkdir(parents=True, exist_ok=True)
                shutil.copy2(save, folder / "world-kept" / "playerdata" / save.name)
    # spark's saved profiles (M-06k's read, --extra-mod): kept beside the run before the server's config goes.
    for profile in sorted((folder / "config" / "spark").glob("*.sparkprofile")) if (folder / "config" / "spark").is_dir() else []:
        (folder / "spark").mkdir(exist_ok=True)
        shutil.copy2(profile, folder / "spark" / profile.name)
    for name in ("world", "libraries", ".fabric", "mods", "logs", "versions", "config", "kindred"):
        path = folder / name
        if path.is_dir():
            shutil.rmtree(path, ignore_errors=True)
    result = folder / "eval-result.json"
    ticks = json.loads(result.read_text(encoding="utf-8")).get("ticksRun") if result.is_file() else None
    info = {"exit": process.returncode, "seconds": round(time.time() - started), "result": result.is_file(), "ticksRun": ticks,
            "jar": jars[0] if jars else None,
            "recorder": recorder}  # Whether the players' record (F-26e) was on, so that games with and without aren't mixed.
    # The run's factions settings, its staged condition, and whether the server read them (F-34h).
    if factions:
        console = folder / "console.txt"
        info["factions"] = factions
        info["factionsSettings"] = factions_read(console.read_text(encoding="utf-8", errors="replace") if console.is_file() else "", factions)
    (folder / "run.json").write_text(json.dumps(info) + "\n", encoding="utf-8")
    return result.is_file(), ticks


def recipes_for(given, seed):
    """The recipe file a seed's world starts with: the file given, or the file kept by that seed in the run folder given."""
    if not given:
        return None
    path = Path(given)
    if path.is_dir():
        kept = path / str(seed) / "rescue-recipes.json"
        return kept if kept.is_file() else None
    return path if path.is_file() else None


# A stop that hangs (M-06k4a): twice an evaluation run's own stop logged "Saving worlds" and never saved (M-06k4's walk,
# 20 minutes, and M-06i2c5's comparison, until --timeout), vanilla's shutdown waiting on a chunk that never unloaded.
# Where the console has stood at "Saving worlds" STALL seconds with no "All dimensions are saved", the server's threads
# are dumped and the world's file times noted, in the seed's stall/ folder (kept with its log); at STALL_KILL it is
# killed, its result already written.
STALL = 120
STALL_KILL = 600
SAVING, SAVED = "Saving worlds", "All dimensions are saved"


def stall_action(console_text, since, now):
    """What a server's stop calls for, from its console so far: (action, since), action one of "none" (not stopping, or
    saved), "watch" (stopping, not yet STALL), "dump" (STALL reached) or "kill" (STALL_KILL reached); `since` is when
    "Saving worlds" was first seen (None before), carried from one call to the next."""
    if SAVING not in console_text or SAVED in console_text:
        return "none", None
    since = now if since is None else since
    if now - since >= STALL_KILL:
        return "kill", since
    if now - since >= STALL:
        return "dump", since
    return "watch", since


def note_stall(folder, killed_after):
    """Adds to the seed's run.json that its stop stood at "Saving worlds" (`stopHung`): killed after `killed_after` seconds
    there, or None where it saved in the end; the dumps in stall/."""
    path = folder / "run.json"
    info = json.loads(path.read_text(encoding="utf-8")) if path.is_file() else {}
    info["stopHung"] = {"killedAfter": killed_after, "dumps": "stall/"}
    path.write_text(json.dumps(info) + "\n", encoding="utf-8")


def tail(path, size=65536):
    """The last `size` bytes of a file as text; empty if it cannot be read."""
    try:
        with open(path, "rb") as f:
            f.seek(0, os.SEEK_END)
            f.seek(max(0, f.tell() - size))
            return f.read().decode("utf-8", errors="replace")
    except OSError:
        return ""


def dump_stall(folder, process, dumps=3, apart=10):
    """Three thread dumps of the stuck server, `apart` seconds apart, and the world's file times, into folder/stall/."""
    stall = folder / "stall"
    stall.mkdir(exist_ok=True)
    tool = ["jstack", "-l", str(process.pid)] if shutil.which("jstack") else ["jcmd", str(process.pid), "Thread.print", "-l"]
    for i in range(1, dumps + 1):
        with open(stall / ("threads-%d.txt" % i), "w", encoding="utf-8") as out:
            try:
                subprocess.run(tool, stdout=out, stderr=subprocess.STDOUT, timeout=60)
            except (OSError, subprocess.TimeoutExpired) as failure:
                out.write("no dump: %s\n" % failure)
        if i < dumps:
            time.sleep(apart)
    lines = []
    world = folder / "world"
    for pattern in ("level.dat", "level.dat_old", "session.lock", "region/*.mca", "DIM-1/region/*.mca", "DIM1/region/*.mca",
                    "kindred/companions.sqlite*"):
        for path in sorted(world.glob(pattern)):
            st = path.stat()
            lines.append("%s %d %s" % (time.strftime("%Y-%m-%dT%H:%M:%S", time.gmtime(st.st_mtime)), st.st_size, path.relative_to(world)))
    (stall / "world-files.txt").write_text("\n".join(lines) + "\n", encoding="utf-8")


# Stage batches (E-40s). A run given --stop-on is stopped when a console line matches it, the server's own stop saving
# the world, and that whole world is kept (stage-world/); --from-stage starts runs from copies of it, on the same jar (another's only with --other-build). The
# world is never copied while its server runs, and one whose stop hung is thrown away. Nothing in it is edited: its files'
# digest is taken as it is kept and checked before each start. Such runs count toward no rung and no exit batch.
STAGE_DIR = "stage-world"
STAGE_LABEL = "stage batch, non-qualifying"
# What a start from a kept world does not have back: said in every batch's build.json and summary.
RESTART_LOSES = ("held only in memory and lost by the restart: each player's goal (set again by the eval at its start) and its "
                 "campaign's working state (the plan, its steps set aside and given up, its clocks and counts); saved and kept: "
                 "the world with its mobs and items, the players' inventories, health and places, their records and memory files")


class ConsoleSend:
    """A command sent once to a server's console when a line of it first matches (--console-on REGEX=>COMMAND)."""

    def __init__(self, path, rule):
        pattern, sep, self.command = rule.partition("=>")
        if not sep or not self.command.strip():
            raise SystemExit("--console-on takes REGEX=>COMMAND, not %r" % rule)
        self.watch, self.sent = LineWatch(path, pattern), False

    def look(self, process):
        if self.sent or self.watch.look() is None:
            return
        self.sent = True
        try:
            process.stdin.write((self.command.strip() + "\n").encode("utf-8"))
            process.stdin.flush()
            print("console: sent %r" % self.command.strip(), flush=True)
        except (OSError, ValueError) as failed:
            print("console: %r not sent: %s" % (self.command.strip(), failed), flush=True)


class LineWatch:
    """The first line of a growing file that matches a pattern, each byte read once and a line only when whole."""

    def __init__(self, path, pattern):
        self.path, self.pattern, self.offset, self.rest = path, re.compile(pattern), 0, b""

    def look(self):
        """The matching line, or None so far."""
        try:
            with open(self.path, "rb") as f:
                f.seek(self.offset)
                data = f.read()
        except OSError:
            return None
        self.offset += len(data)
        lines = (self.rest + data).split(b"\n")
        self.rest = lines.pop()
        for line in lines:
            text = line.decode("utf-8", errors="replace").rstrip("\r")
            if self.pattern.search(text):
                return text
        return None


def digest(folder, but=()):
    """One sha256 over every file under `folder` (its path and bytes), in order; the world's lock file left out, and the
    files `but` names."""
    whole = hashlib.sha256()
    for path in sorted(p for p in folder.rglob("*") if p.is_file() and p.name != "session.lock" and p.relative_to(folder).as_posix() not in but):
        whole.update(str(path.relative_to(folder)).encode("utf-8") + b"\0")
        with open(path, "rb") as f:
            whole.update(hashlib.sha256(f.read()).digest())
    return whole.hexdigest()


def saved_cleanly(console_text, hung, exit_code):
    """Whether a server's stop saved its world: it reached both lines, never stood at the first long enough to be dumped,
    and ended by itself (one ended by a signal may not have closed its database)."""
    return not hung and exit_code == 0 and SAVING in console_text and SAVED in console_text.split(SAVING, 1)[1]


def tell_to_stop(process):
    """The server's own `stop`, the one command ever typed into its console (open only for --stop-on). Not SIGTERM: that
    ends the server's log before its save, so whether the world was saved whole could not be read."""
    try:
        process.stdin.write(b"stop\n")
        process.stdin.close()
    except OSError:
        pass  # it has just ended by itself: its console and exit code say how


def keep_stage(folder, seed, jar_sha, line, seconds, scenario):
    """Moves the stopped server's whole world into stage-world/, with what it is; before finish() removes the world."""
    stage = folder / STAGE_DIR
    stage.mkdir()
    shutil.move(str(folder / "world"), str(stage / "world"))
    if (folder / "usercache.json").is_file():
        shutil.copy2(folder / "usercache.json", stage / "usercache.json")
    info = {"seed": seed, "jarSha256": jar_sha, "line": line, "secondsIn": round(seconds), "scenario": scenario, "sha256": digest(stage / "world")}
    (stage / "stage.json").write_text(json.dumps(info, indent=1) + "\n", encoding="utf-8")


def note_stage(folder, outcome, reached):
    """Adds to the seed's run.json how its --stop-on ended (`stage`): "kept", "not reached", "ended before its stop", or
    "stop hung or not saved" (no world kept but for the first), with the line and the seconds it came at."""
    path = folder / "run.json"
    info = json.loads(path.read_text(encoding="utf-8")) if path.is_file() else {}
    info["stage"] = {"outcome": outcome, "line": reached[0] if reached else None, "secondsIn": round(reached[1]) if reached else None}
    path.write_text(json.dumps(info) + "\n", encoding="utf-8")


def start_memory(folder, stage, written):
    """Puts an arm's memory files into a copied world, and shows that they are all that differs: the sha256 of every other file
    the copy starts with (its blocks, bodies, inventories, records), which must be the kept world's own. No server starts else."""
    memory_arms.put(written, folder / "world" / "kindred")
    but = {"kindred/" + name for name in written}
    rest = digest(folder / "world", but)
    if rest != digest(stage / "world", but):
        sys.exit("%s: its world is not the kept one outside its memory files: not run" % folder.name)
    return rest


def note_memory(folder, arm, rest):
    """Adds to a run's run.json its memory arm, the sha256 of all else it started with (the same in every arm of a world), and
    how many sightings its players said they recalled at the start."""
    path = folder / "run.json"
    info = json.loads(path.read_text(encoding="utf-8")) if path.is_file() else {}
    info["memory"] = {"arm": arm, "startedWithSha256": rest, "recalled": memory_arms.recalled((folder / "console.txt").read_text(encoding="utf-8", errors="replace"))}
    path.write_text(json.dumps(info) + "\n", encoding="utf-8")


def stage_of(given, jar_sha, other_build=False):
    """A kept stage world's own record, refused unless it is as it was kept and was made by the same jar, or by another with
    --other-build (two builds compared on the same worlds; the summary says which jar made each)."""
    stage = Path(given).resolve()
    stage = stage if stage.name == STAGE_DIR else stage / STAGE_DIR
    if not (stage / "stage.json").is_file():
        sys.exit("No stage world in %s (stage.json)" % given)
    info = json.loads((stage / "stage.json").read_text(encoding="utf-8"))
    if info["jarSha256"] != jar_sha and not other_build:
        sys.exit("%s was made by another build (jar sha256 %s, this one %s): a stage world is run by the build whose players earned it, or by another only with --other-build"
                 % (given, info["jarSha256"][:12], jar_sha[:12]))
    if digest(stage / "world") != info["sha256"]:
        sys.exit("%s is not as it was kept (its files' sha256 differs): not run" % given)
    return stage, info


def start_from(folder, stage):
    """The kept world, copied whole into a prepared seed folder as the world its server starts with."""
    shutil.copytree(stage / "world", folder / "world", ignore=shutil.ignore_patterns("session.lock"))
    if (stage / "usercache.json").is_file():
        shutil.copy2(stage / "usercache.json", folder / "usercache.json")


# A stopped run must stop its servers: a server left behind keeps playing, and with a model key keeps spending.
STOP_WAIT = 60  # seconds a server is given to stop cleanly after SIGTERM before it is killed


class Stopped(Exception):
    """run.py was sent SIGTERM or SIGINT."""

    def __init__(self, signum):
        super().__init__(signal.Signals(signum).name)
        self.signum = signum


def on_signal(signum, frame):
    raise Stopped(signum)


def stop_servers(running, why, wait=None):
    """Stops every server still running: SIGTERM, a wait of `wait` seconds (STOP_WAIT), then a kill. One line for each."""
    wait = STOP_WAIT if wait is None else wait
    for sig in (signal.SIGTERM, signal.SIGINT):
        signal.signal(sig, signal.SIG_IGN)  # the stop is bounded; a second signal must not cut it short
    for seed, folder, process, console, started in running:
        if process.poll() is None:
            process.terminate()
            try:
                process.wait(wait)
                how = "stopped"
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait()
                how = "killed after %d s" % wait
            print("seed %s: server %s (pid %d) on %s" % (seed, how, process.pid, why), flush=True)
        console.close()


def index_episode(folder, seed, scenario, jar_sha, staged, source=None):
    """Inventory evidence after finalization. Completion is not a reward."""
    run = json.loads((folder / "run.json").read_text(encoding="utf-8"))
    result = json.loads((folder / "eval-result.json").read_text(encoding="utf-8")) if run["result"] else {}
    status = ("process_error" if run["exit"] != 0 else "missing_result" if not run["result"]
              else "complete" if result.get("complete") is True else "incomplete")
    row = {
        "schema": "kindred.native-eval.v1", "episodeId": str(uuid.uuid4()),
        "build": folder.parent.name, "jarSha256": jar_sha, "run": folder.name,
        "workflowRun": os.getenv("GITHUB_RUN_ID"), "attempt": os.getenv("GITHUB_RUN_ATTEMPT"),
        "worldSeed": str(source["seed"] if source else seed),
        "stageBatch": staged, "sourceWorldSha256": source["sha256"] if source else None,
        "scenario": scenario, "kind": result.get("kind"), "status": status,
        "exit": run["exit"], "ticks": run["ticksRun"], "complete": result.get("complete"),
        "playerCount": len(result["players"]) if isinstance(result.get("players"), dict) else None,
        "evidence": [p for p in ("run.json", "eval-result.json", FIGHTS, "replays", "rescue-recipes.json")
                     if (folder / p).exists()],
        "trainingApproved": False,
    }
    (folder / "episode.jsonl").write_text(json.dumps(row, sort_keys=True) + "\n", encoding="utf-8")


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    source = parser.add_mutually_exclusive_group(required=True)
    source.add_argument("--ref", help="a git ref to build first, in a worktree of its own")
    source.add_argument("--jar", help="a built jar (companion-server-adapter/build/libs/kindred-mc-*.jar)")
    parser.add_argument("--view", choices=["off", "events", "light", "standard", "diagnostic"], default="off",
                        help="optional E-48 spectator sampling, written to each seed's view/ folder")
    parser.add_argument("--name", help="the build's name for its folder (default: the ref's short hash or the jar's hash)")
    seeds = parser.add_mutually_exclusive_group(required=True)
    seeds.add_argument("--seeds", help="comma-separated seeds")
    seeds.add_argument("--seed-file", help="a file of seeds, one a line")
    seeds.add_argument("--from-stage", nargs="+", metavar="SEED_FOLDER", help="start from the worlds a --stop-on run kept (its seed "
                       "folders), on the same jar, instead of from seeds: a stage batch, never qualifying")
    parser.add_argument("--other-build", action="store_true", help="with --from-stage: run worlds another jar made, to compare two builds on "
                        "the same worlds; the record and the summary say so")
    parser.add_argument("--repeat", type=int, default=1, help="with --from-stage: runs from each world (named <seed>-r1, -r2, ...)")
    parser.add_argument("--memory-arm", action="append", default=[], metavar="NAME=WHAT", help="with --from-stage: run each world once more for "
                        "this arm, its copy's memory files taken out and own:atlas, empty:atlas or a folder's put back (memory_arms.py); repeatable")
    parser.add_argument("--stop-on", metavar="REGEX", help="stop a seed's server when a console line matches, and keep its whole world "
                        "(stage-world/) for --from-stage; never qualifying")
    parser.add_argument("--stop-wait", type=float, default=0, metavar="SECONDS", help="with --stop-on: seconds between the line and "
                        "the stop, for what the player has just learnt to be written to its memory")
    parser.add_argument("--scenario", default="goal=nether; ticks=144000", help="the KINDRED_EVAL scenario")
    parser.add_argument("--parallel", type=int, choices=(1, 2, 3), default=1, help="servers at once (each needs about 3 GB and a core)")
    parser.add_argument("--memory", default="3G", help="each server's heap")
    parser.add_argument("--memory-start", help="each server's starting heap (-Xms), as the pack sets it beside -Xmx")
    parser.add_argument("--extra-mod", action="append", default=[], metavar="JAR", help="another mod's jar put in each server's mods (a "
                        "profiler, M-06k's read); never a gameplay mod")
    parser.add_argument("--console-on", action="append", default=[], metavar="REGEX=>COMMAND",
                        help="send COMMAND to the server's console once, when a console line first matches REGEX (a profiler's "
                             "start and stop); repeatable, each sent once")
    parser.add_argument("--timeout", type=int, default=6 * 3600, help="seconds a server may run before it is stopped")
    parser.add_argument("--out", default=str(ROOT / "run/eval"), help="where the runs go")
    parser.add_argument("--recipes", help="F-29d: a rescue-recipes.json each world starts with, or a run folder whose seeds' kept files "
                        "each world of the same seed starts with")
    parser.add_argument("--experience", action="store_true", help="record the players' fights and recoveries under experience/ (F-26e)")
    parser.add_argument("--keep-world", action="store_true", help="keep each run's region files, companion database and its players' saves (world-kept/) for diagnosis")
    parser.add_argument("--policy", action="append", default=[], metavar="KEY=VALUE",
                        help="a line of the server's own policy (world/kindred/edits.properties), e.g. maxNativePlayers=8; repeatable")
    parser.add_argument("--factions", action="append", default=[], metavar="KEY=VALUE",
                        help="a Factions mode setting (config/kindred/factions.properties), e.g. border=400; repeatable; "
                             "a staged condition of the run (F-34h)")
    parser.add_argument("--difficulty", choices=DIFFICULTIES, help="the world's difficulty in server.properties (the server's default is easy); "
                        "it changes the world's rules, not the player")
    args = parser.parse_args()
    try:
        args.factions_settings = factions_settings(args.factions)
    except ValueError as refused:
        parser.error(str(refused))

    if args.other_build and not args.from_stage:
        parser.error("--other-build is only with --from-stage")
    if args.repeat < 1 or (args.repeat > 1 and not args.from_stage):
        parser.error("--repeat is 1 or more, and only with --from-stage")
    if args.from_stage and (args.policy or args.recipes or args.factions):
        parser.error("--from-stage runs the kept world as it was left: no --policy, --recipes or --factions")
    try:
        args.arms = memory_arms.parse(args.memory_arm)
    except ValueError as refused:
        parser.error(str(refused))
    if args.arms and not args.from_stage:
        parser.error("--memory-arm is only with --from-stage")
    if args.stop_wait < 0 or (args.stop_wait and not args.stop_on):
        parser.error("--stop-wait is 0 or more, and only with --stop-on")
    if args.stop_on:
        try:
            re.compile(args.stop_on)
        except re.error as wrong:
            parser.error("--stop-on is not a regular expression: %s" % wrong)

    out = Path(args.out).resolve()
    cache = out / "cache"
    minecraft, loader, fabric = pinned()
    if args.ref:
        name, jar = build_ref(args.ref, out)
    else:
        jar = Path(args.jar).resolve()
        name = hashlib.sha256(jar.read_bytes()).hexdigest()[:10]
    name = args.name or name
    args.jar_sha = hashlib.sha256(jar.read_bytes()).hexdigest()
    args.stages, args.memories = {}, {}
    stage_batch = None
    if args.stop_on or args.from_stage:
        name = name if "stage" in name else name + "-stage"
        stage_batch = {"label": STAGE_LABEL, "stopOn": args.stop_on, "stopWait": args.stop_wait, "worlds": {}, "restartLoses": RESTART_LOSES if args.from_stage else None}
    for given in args.from_stage or []:
        stage, info = stage_of(given, args.jar_sha, args.other_build)
        if info["seed"] in stage_batch["worlds"]:
            sys.exit("Two stage worlds of seed %s" % info["seed"])
        named = memory_arms.runs(info["seed"], args.repeat, args.arms)
        runs = list(named)
        stage_batch["worlds"][info["seed"]] = {"line": info["line"], "sha256": info["sha256"], "runs": runs,
                                                   "madeBy": info["jarSha256"], "sameBuild": info["jarSha256"] == args.jar_sha}
        args.stages.update({run: (stage, info) for run in runs})
        if args.arms:
            try:
                sets = memory_arms.plan(info["seed"], args.arms, stage / "world" / "kindred")
            except ValueError as refused:
                sys.exit("%s: %s" % (given, refused))
            args.memories.update({run: (arm, sets[arm]) for run, arm in named.items()})
            stage_batch["worlds"][info["seed"]]["memoryArms"] = memory_arms.said(args.arms, sets)
    seed_list = (list(args.stages) if args.stages else [s.strip() for s in args.seeds.split(",") if s.strip()] if args.seeds
                 else [s.strip() for s in Path(args.seed_file).read_text().splitlines() if s.strip() and not s.startswith("#")])
    start = launcher(cache, minecraft, loader)
    api = fabric_api_jar(fabric)
    vanilla = vanilla_server(cache, minecraft)
    (out / name).mkdir(parents=True, exist_ok=True)
    (out / name / "build.json").write_text(json.dumps({"build": name, "jar": jar.name, "scenario": args.scenario, "minecraft": minecraft,
                                                       "loader": loader, "fabricApi": fabric, "launcher": start.name, "policy": args.policy,
                                                       "factions": args.factions_settings,
                                                       # A run with a profiler beside the game, or another heap, is said to be one: its
                                                       # timings are never read beside a plain run's (E-74).
                                                       "memory": {"max": args.memory, "start": args.memory_start},
                                                       "extraMods": [{"name": Path(extra).name, "sha256": hashlib.sha256(Path(extra).read_bytes()).hexdigest()}
                                                                     for extra in args.extra_mod],
                                                       "consoleSends": list(args.console_on),
                                                       **({"difficulty": args.difficulty} if args.difficulty else {}),
                                                       **({"stageBatch": stage_batch} if stage_batch else {})}, indent=1) + "\n", encoding="utf-8")
    print("build %s, %d seeds, scenario: %s, parallel %d" % (name, len(seed_list), args.scenario, args.parallel), flush=True)
    pending, running = list(seed_list), []
    for sig in (signal.SIGTERM, signal.SIGINT):
        signal.signal(sig, on_signal)
    why = "run.py's exit"
    try:
        run_seeds(args, out, name, jar, api, vanilla, start, pending, running)
    except Stopped as stopped:
        why = "run.py's " + str(stopped)
        sys.exit(128 + stopped.signum)
    finally:
        stop_servers(running, why)
    print("done: %s" % (out / name), flush=True)


def run_seeds(args, out, name, jar, api, vanilla, start, pending, running):
    """Starts the seeds' servers, parallel at a time, and finishes each as it ends; `running` holds those not ended."""
    stalls, watches, reached, told, asked, sends, shown = {}, {}, {}, set(), {}, {}, {}
    while pending or running:
        while pending and len(running) < args.parallel:
            seed = pending.pop(0)
            folder = out / name / seed
            stage, stage_info = args.stages.get(seed, (None, None))
            prepare(folder, stage_info["seed"] if stage else seed, jar, api, vanilla, recipes_for(args.recipes, seed), args.policy, args.factions_settings,
                    args.difficulty)
            if stage:
                start_from(folder, stage)
            if seed in args.memories:
                shown[seed] = start_memory(folder, stage, args.memories[seed][1])
            console = open(folder / "console.txt", "w", encoding="utf-8")
            env = environment(args.scenario, args.experience)
            if getattr(args, "view", "off") != "off":
                env["KINDRED_VIEW"] = args.view
            for extra in args.extra_mod:
                shutil.copy2(extra, folder / "mods" / Path(extra).name)
            heap = ["-Xmx" + args.memory] + (["-Xms" + args.memory_start] if args.memory_start else [])
            process = subprocess.Popen(["java", *heap, "-jar", str(start), "nogui"], cwd=folder, env=env,
                                       stdin=subprocess.PIPE if args.stop_on or args.console_on else subprocess.DEVNULL, stdout=console,
                                       stderr=subprocess.STDOUT)
            if args.console_on:
                sends[seed] = [ConsoleSend(folder / "console.txt", rule) for rule in args.console_on]
            running.append((seed, folder, process, console, time.time()))
            stalls[seed] = [None, False, None]
            if args.stop_on:
                watches[seed] = LineWatch(folder / "console.txt", args.stop_on)
            print("seed %s started" % seed, flush=True)
        time.sleep(1 if watches else 5)
        for item in list(running):
            seed, folder, process, console, started = item
            if process.poll() is None:
                console.flush()
                for send in sends.get(seed, []):
                    send.look(process)
                line = watches[seed].look() if seed in watches and seed not in reached else None
                if line is not None:
                    reached[seed] = (line, time.time() - started)
                    print("seed %s: reached its line: %s" % (seed, line), flush=True)
                if seed in reached and seed not in told and time.time() - started >= reached[seed][1] + args.stop_wait:
                    told.add(seed)
                    print("seed %s: stopped %.0f s after its line" % (seed, time.time() - started - reached[seed][1]), flush=True)
                    tell_to_stop(process)
                    asked[seed] = time.time()
                if seed in asked and time.time() - asked[seed] >= STOP_WAIT and SAVING not in tail(folder / "console.txt"):
                    print("seed %s: did not take its stop in %d s; sent SIGTERM" % (seed, STOP_WAIT), flush=True)
                    asked.pop(seed)
                    process.terminate()
                action, stalls[seed][0] = stall_action(tail(folder / "console.txt"), stalls[seed][0], time.time())
                if action in ("dump", "kill") and not stalls[seed][1]:
                    stalls[seed][1] = True
                    print("seed %s: its stop has stood at \"%s\" %d s; threads dumped to %s" % (seed, SAVING, time.time() - stalls[seed][0],
                                                                                         folder / "stall"), flush=True)
                    dump_stall(folder, process)
                if action == "kill":
                    print("seed %s: its stop hung %d s at \"%s\"; killed" % (seed, time.time() - stalls[seed][0], SAVING), flush=True)
                    stalls[seed][2] = round(time.time() - stalls[seed][0])
                    process.kill()
                    process.wait()
            if process.poll() is None and time.time() - started > args.timeout:
                process.terminate()
                try:
                    process.wait(120)
                except subprocess.TimeoutExpired:
                    process.kill()
            if process.poll() is None:
                continue
            console.close()
            outcome = None
            if seed in watches:
                text = (folder / "console.txt").read_text(encoding="utf-8", errors="replace")
                outcome = ("not reached" if seed not in reached else "ended before its stop" if seed not in told
                           else "kept" if saved_cleanly(text, stalls[seed][1], process.returncode) else "stop hung or not saved")
                if seed not in told:
                    print("seed %s: %s; no world kept" % (seed, "ended before it was stopped" if seed in reached else "never reached its line"),
                          flush=True)
                elif outcome == "kept":
                    keep_stage(folder, seed, args.jar_sha, reached[seed][0], reached[seed][1], args.scenario)
                    print("seed %s: its world kept in %s" % (seed, folder / STAGE_DIR), flush=True)
                else:
                    print("seed %s: its stop hung or did not save; its world thrown away" % seed, flush=True)
            ok, ticks = finish(folder, process, started, args.keep_world, args.factions_settings, args.experience)
            if stalls[seed][1]:
                # Counted, not silent: the run's own record says its stop hung, for the summary and the census (M-06k4a).
                note_stall(folder, stalls[seed][2])
            if outcome:
                note_stage(folder, outcome, reached.get(seed))
            if seed in args.memories:
                note_memory(folder, args.memories[seed][0], shown[seed])
            try:
                index_episode(folder, seed, args.scenario, args.jar_sha, bool(args.stop_on or args.from_stage),
                              args.stages.get(seed, (None, None))[1])
            except (OSError, ValueError, KeyError, TypeError) as error:
                print("WARNING: seed %s episode index failed: %s" % (seed, error), file=sys.stderr)
            print("seed %s ended: exit %s, result %s, ticks run %s, %d s" % (seed, process.returncode, "kept" if ok else "MISSING", ticks,
                                                                             time.time() - started), flush=True)
            running.remove(item)


if __name__ == "__main__":
    main()
