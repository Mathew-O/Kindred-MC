"""Whether a paired corpus gate has two sides to compare (F-27a12): refused before any run when it has not.

usage: paired_sides.py BRANCH MAIN [--same-replay]     (commits; run in a checkout that has both)

Refused, exit 2, saying which:
- the same commit on both sides: a branch already merged is its own merge-base with main (#786's first trial, 79 minutes
  spent on 5f9b7e2a against itself, and passed);
- two commits on which every scene plays the same code: the game's Java and resources, the build, and the replay's own
  code (with --same-replay both sides run the branch's replay code, so that is left out).
Scenes and docs are not looked at: a scene plays the same on both sides whatever its file says in one.
"""
import subprocess
import sys

GAME = ["companion-core/src/main", "companion-model/src/main", "companion-persistence/src/main", "companion-scheduler/src/main",
        "companion-server-adapter/src/main", ":(glob)**/*.gradle", "gradle.properties", "gradle", "release-manifest.json"]
REPLAY = ["companion-server-adapter/src/gametest"]


def git(*args):
    return subprocess.run(["git", *args], check=True, capture_output=True, text=True).stdout.strip()


def refusal(branch, main, same_replay=False):
    """Why this pair cannot be judged, or None."""
    b, m = (git("rev-parse", "--verify", f"{c}^{{commit}}") for c in (branch, main))
    if b == m:
        return (f"Refused: {b} is on both sides, so there is nothing to compare. A merged branch is its own merge-base with "
                "main: name the main it was built on in confirm_ref.")
    paths = GAME + ([] if same_replay else REPLAY)
    if not git("diff", "--name-only", b, m, "--", *paths):
        return (f"Refused: {b} and {m} are two commits with the same code, so every scene plays the same on both. Nothing in "
                f"{', '.join(p.removeprefix(':(glob)') for p in paths)} differs.")
    return None


def main(argv):
    same_replay = "--same-replay" in argv
    sides = [a for a in argv if not a.startswith("--")]
    if len(sides) != 2:
        print(__doc__, file=sys.stderr)
        return 1
    why = refusal(*sides, same_replay)
    if why:
        print(why)
        return 2
    print(f"{sides[0]} against {sides[1]}: their code differs")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
