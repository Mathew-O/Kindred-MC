"""Did every game that was started also end? Shared by the readers of consoles. Python 3 standard library only.

The rule (Engineering, 2027-01-02): plays judged must equal plays started, and a play with no closing line is a failure, never absent.
A game's closing line is "Evaluation run: N ticks run, result written", with N the ticks its scenario asked for. A game without it is named
and counts as failed in whatever is judged by game; what its console holds is still read, as far as it goes.
A console that isn't there can't be seen from those that are, so the number started has to be given: --started N.
"""
import re

ASKED = re.compile(r"Evaluation run: starters=.*?\bticks=(\d+)")
ENDED = re.compile(r"Evaluation run: (\d+) ticks run, result written")


def started(argv):
    """(the other arguments, the number after --started or None)."""
    argv = list(argv)
    if "--started" not in argv:
        return argv, None
    i = argv.index("--started")
    if i + 1 >= len(argv) or not argv[i + 1].isdigit():
        raise SystemExit("--started is followed by the number of games started")
    return argv[:i] + argv[i + 2:], int(argv[i + 1])


def why_not(lines):
    """Why a game did not end as it should, or None if it did."""
    asked = run = None
    for text in lines:
        if "Evaluation run: " in text:
            if asked is None and (m := ASKED.search(text)):
                asked = int(m[1])
            if m := ENDED.search(text):
                run = int(m[1])
    if run is None:
        return "no closing line"
    if asked is not None and run < asked:
        return "%d of %d ticks" % (run, asked)
    return None


def told(games, number):
    """The lines that say it: games is {name: why_not's answer}."""
    failed = {name: why for name, why in games.items() if why}
    if number is None:
        out = ["Games read: %d. Started: NOT GIVEN (--started N), so a game with no console here would go unseen." % len(games)]
    elif number != len(games):
        out = ["GAMES DON'T ADD UP: %d started, %d read. Nothing below is a result until each is accounted for." % (number, len(games))]
    else:
        out = ["Games started: %d, all read." % number]
    return out + ["  FAILED, %s: %s" % (why, name) for name, why in failed.items()]
