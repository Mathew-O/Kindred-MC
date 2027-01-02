# F-25c4in: helping a teammate that is attacked

2027-01-02, Intelligence, at Engineering's word. **A count first; no code.** Found in F-25c4ij's first count: a player armed and at full health stood three blocks from its teammate while a husk went for them.

## Why it doesn't help

A player defends itself against a mob whose target it is (`mob.getTarget() == player`, in `PortalRunCampaign.defend` and its neighbours). Nothing asks about a teammate.

## How often it would matter: in goal play, hardly ever

The ten consoles of e40c22, no new run ([deaths.py](F-25c4in-scripts/deaths.py), then [mates.py](F-25c4in-scripts/mates.py)). For each death, and each spell of health lost fast to a mob, the nearest teammate's place by its console line just before or after, whichever is nearer.

| | Deaths | Health lost fast to a mob, spells |
|---|---|---|
| All | 68 | 132 |
| A teammate within 8 blocks | **0** | **1** |
| within 16 | 0 (two at 16.1 and 16.2) | 2 |
| within 32 | 3 | 12 |
| within 64 | 10 | 27 |
| The nearest teammate, median | 128 blocks | 111 blocks |

**So no death of e40c22 would have been changed by help from within eight or sixteen blocks.** The players live apart. What it is worth in those games is about nothing; for cooperation, and where players keep together, it may be worth much. That these records can't show.

**What they can't tell:** a place is known only when a line is printed, so a teammate's may be some seconds old (over five in 11 of 68 and 16 of 132; the nearer of the two places was taken, which counts in the rule's favour). Blows that took little health print nothing. Whom a mob was after isn't printed. Two players at like places in two worlds would count as near. Whether the near one was armed was not needed.

## Limits from the start

- It helps against what it can **see** attacking, never by a target read from the server.
- Stepping in is a choice with a cost: too hurt, unarmed or outnumbered, it doesn't. So a guard for when not to.
- In the one fighting path there is. What the two say to each other is World & Social's.

## What would change the order

A batch where players keep together: eight players on one base, or a person in the game. Count the same there first.
