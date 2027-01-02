# How far apart teammates are, and why

2027-01-02. A read of existing consoles, asked for by Engineering; nothing run, nothing built. Bears on social intelligence. Runs: e40c22 (52355177573, ten three-player games) and world 101 of 53258313310 (eight players, build `7bb93b7e`). Script: [apart.py](teammates-apart-0102-scripts/apart.py), run in a folder of the runs' seed artifacts.

## How far apart

Share of player time with another within 16 and 32 blocks. "Nearest" is the median distance to the nearest teammate.

| Stage (e40c22) | Player-hours | Within 16 | Within 32 | Nearest |
| --- | --- | --- | --- | --- |
| Wood | 1.0 | 12.9% | 19.4% | 110 |
| Stone | 0.5 | 10.0% | 20.6% | 73 |
| Iron | 7.4 | 1.3% | 6.0% | 123 |
| Prepare for the Nether | 7.6 | 0.3% | 2.4% | 144 |
| Nether | 3.6 | 0.1% | 0.5% | another dimension or none seen |
| Fortress and blaze rods | 2.4 | 0.4% | 2.2% | 147 and 225 |
| **All stages** | **23.3** | **1.4%** | **4.5%** | |
| Eight players, world 101, all stages | 6.7 | 6.1% | 13.6% | 50 to 109 |

Hours are the clock's; these games ran faster than play. They start 7 to 27 blocks apart, and in each of the ten games all three are more than 64 apart within 43 to 252 seconds.

## Why

- Each player plans alone: its own `PortalRunCampaign`, with its own exploring heading (`PortalRunCampaign.java:235`). Logs near the spawn run out and each looks its own way.
- I found **no rule that brings teammates together** while they work a goal. I searched the adapter and core for meeting, regrouping and nearness to a teammate; what exists is for fights and for follow or outings a person asks for. This rests on a search, not on a trace of every path.
- Work is shared out in words ("I'll get iron, food and wood", "I'll dig the obsidian"). I did not trace whether the share itself sends them apart.

## What they do when together

Hand over, rarely: 3 handed-over lines in the ten games (swords and gold boots). Of 833 finds shared out, 139 had a teammate by. They tell each other places: trees, lava, the lit portal. The consoles don't show a trade between players, and do not show whether anyone slept, ate or fought side by side.

## What a group of people would do differently

Meet where everyone has to go anyway. The portal is the one place they all return to, and "look for food before going through" was the costliest repeated step (144 minutes, [Simulation](https://github.com/Mathew-O/Kindred-MC/blob/406331e9/docs/evidence/eval/e40c22-lost-time.md)). A person with spare food would leave it or hand it over there. **The one thing I would defend, as a question before a change:** how often is a teammate with food to spare near a player that is held at the portal? The consoles hold no inventories, so this needs a record first.

**Where it would cost the goal:** walking to meet takes time from gathering, and players standing together share one danger.

## What the records can't show

Places come only from goal lines, a player's last one if under 30 clock seconds old. The dimension is guessed from the stage's name. Nearness is not sight. One eight-player world only.
