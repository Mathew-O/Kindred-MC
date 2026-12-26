# The fourth stuck column: stuck while the bot's clock isn't running

Claude (REFACTOR), 2026-12-26, at the lead's word. **The rule was set before any e40c15 game, and isn't changed after the first one.** By [`tools/eval/unclocked_stays.py`](../../../../tools/eval/unclocked_stays.py).

The bot's stuck clock takes some steps for safety or honest waiting and doesn't run during them (`passive`, `PortalRunCampaign`). A player held there is in no stuck figure: on main-t72c 202 Echo spent 72 minutes in one place under "Get out of the water", to the end of the run. STRONGHOLD found it.

## The rule

A stay is the time a player keeps within 8 blocks, in any direction, of where it began, without dying. In it, the time under steps the clock skips is added up.

- **"Wait for daylight" is left out.** The bot gives it only at night, below ground or in its shelter, after closing the way in where it can. A person would wait too. Digging in and sealing are kept in, so a player that digs in again and again counts.
- **The first six minutes of digging by hand are left out.** A player with no pickaxe digs itself out by hand, as a person would.
- If three minutes or more are left, they count, less what the official figure, `missed_stuck.py` or a circle already has. **A minute counts in one column only.**

**The six minutes, measured:** eight blocks of its own stair up through solid deepslate, bare hand, took 7,420 ticks (6.2 minutes) in three plays of three, 928 ticks a step. STAGED: a player with an empty bag in a pocket of deepslate, fed throughout, in the wood stage of its goal. The lead's word was "never more than six", so the rule takes six.

## main-t72c

| Seed | Official | Missed | Circles in neither | Clock not running | Together | *Waiting for daylight* | *By hand, all of it* |
|---|---|---|---|---|---|---|---|
| 101 | 59.1 | 25.0 | 18.5 | 0.0 | **102.7** | 79 | 95 |
| 202 | 31.0 | 0.0 | 2.7 | 80.4 | **114.1** | 92 | 59 |
| 20261030 | 35.2 | 0.0 | 0.6 | 0.0 | **35.8** | 71 | 173 |
| 303 | 64.1 | 0.0 | 1.6 | 7.4 | **73.1** | 91 | 51 |
| 31102026 | 105.2 | 0.0 | 3.2 | 22.7 | **131.1** | 117 | 106 |
| 404 | 27.1 | 0.0 | 2.6 | 11.6 | **41.2** | 186 | 33 |
| 505 | 137.0 | 0.0 | 25.7 | 28.1 | **190.8** | 88 | 70 |
| 606 | 45.7 | 0.0 | 1.5 | 0.0 | **47.2** | 111 | 25 |
| 707 | 15.0 | 0.0 | 3.1 | 15.3 | **33.4** | 166 | 61 |
| 8675309 | 27.0 | 225.7 | 0.7 | 15.2 | **268.6** | 43 | 46 |
| **A game** | 54.7 | 25.1 | 6.0 | 18.1 | **103.8** | 104 | 72 |

Under 24 minutes: 0 of 10 games.

## e40c14

| Seed | Official | Missed | Circles in neither | Clock not running | Together | *Waiting for daylight* | *By hand, all of it* |
|---|---|---|---|---|---|---|---|
| 101 | 82.1 | 0.0 | 3.3 | 13.6 | **99.0** | 57 | 181 |
| 202 | 153.1 | 0.0 | 23.2 | 7.1 | **183.4** | 63 | 75 |
| 20261030 | 81.0 | 0.0 | 21.0 | 10.3 | **112.3** | 81 | 69 |
| 303 | 149.1 | 0.0 | 4.1 | 0.0 | **153.1** | 75 | 77 |
| 31102026 | 28.4 | 0.0 | 1.3 | 6.0 | **35.7** | 13 | 159 |
| 404 | 74.0 | 0.0 | 12.3 | 5.4 | **91.6** | 57 | 96 |
| 505 | 299.0 | 0.0 | 14.9 | 5.5 | **319.4** | 71 | 11 |
| 606 | 36.0 | 66.6 | 10.5 | 0.0 | **113.2** | 95 | 108 |
| 707 | 48.9 | 0.0 | 15.3 | 7.6 | **71.9** | 136 | 39 |
| 8675309 | 59.1 | 0.0 | 1.8 | 46.3 | **107.2** | 130 | 9 |
| **A game** | 101.1 | 6.7 | 10.8 | 10.2 | **128.7** | 78 | 82 |

Under 24 minutes: 0 of 10 games.

"By hand, all of it" is every minute under such a step in the game, so that a change which moves stuck time there is seen. The part past six minutes in a stay is in the fourth column as well.

## The stays

**main-t72c**

- 202 Echo, tick 197033, at -117, 52, 38: 71.6 min, mostly "Get out of the water"
- 505 Kindred, tick 39774, at 80, 11, -123: 28.1 min, mostly "Get out of the water"
- 707 Sol, tick 101732, at 43, 62, 69: 15.3 min, mostly "Get out of the water"
- 8675309 Sol, tick 69572, at 16, -48, 79: 11.9 min, mostly "Take cover"
- 202 Kindred, tick 277448, at -208, 12, -162: 8.8 min, mostly "Get out of the water"
- 31102026 Sol, tick 11500, at 164, 63, 72: 5.8 min, mostly "Get out of the water"
- 31102026 Sol, tick 175677, at 39, 62, -3: 5.3 min, mostly "Get out of the water"
- 404 Kindred, tick 244487, at 51, 75, -53: 4.4 min, mostly "Dig in"
- 303 Kindred, tick 129781, at 74, 93, 81: 4.3 min, mostly "Fight"
- 31102026 Echo, tick 170793, at -127, -27, 114: 4.2 min, mostly "by hand"
- 31102026 Sol, tick 2969, at 165, 63, 70: 4.2 min, mostly "Get out of the water"
- 404 Sol, tick 41015, at 42, 75, -56: 3.9 min, mostly "Dig in"
- 31102026 Echo, tick 159652, at -124, -34, 110: 3.3 min, mostly "by hand"
- 8675309 Kindred, tick 278832, at 150, 36, 188: 3.3 min, mostly "Hole up"
- 404 Kindred, tick 270275, at 52, 77, -35: 3.2 min, mostly "Back off"
- 303 Sol, tick 259970, at 146, -46, 34: 3.0 min, mostly "by hand"

**e40c14**

- 8675309 Sol, tick 188135, at 27, 46, 65: 16.0 min, mostly "Get out of the water"
- 8675309 Kindred, tick 175488, at 27, 47, 66: 10.4 min, mostly "Get out of the water"
- 20261030 Kindred, tick 168049, at 79, -45, 214: 10.3 min, mostly "Take cover"
- 8675309 Kindred, tick 164280, at 22, 37, 67: 9.3 min, mostly "Get out of the water"
- 101 Sol, tick 184874, at -295, 0, -349: 7.6 min, mostly "by hand"
- 8675309 Kindred, tick 46682, at 65, 1, 238: 6.7 min, mostly "Get out of the water"
- 31102026 Kindred, tick 24777, at 31, 29, 166: 6.0 min, mostly "Take cover"
- 101 Sol, tick 210604, at -292, 26, -351: 6.0 min, mostly "by hand"
- 404 Sol, tick 249617, at 144, 38, 7: 5.4 min, mostly "Get out of the water"
- 202 Kindred, tick 256076, at 246, 69, -83: 4.8 min, mostly "Fight"
- 707 Echo, tick 281154, at 30, 25, -133: 4.0 min, mostly "Hole up"
- 8675309 Echo, tick 10065, at -14, 39, 111: 3.9 min, mostly "Hole up"
- 707 Echo, tick 91519, at 50, 20, -121: 3.6 min, mostly "Hole up"
- 505 Kindred, tick 199742, at 5, 44, -35: 3.2 min, mostly "Get out of the water"
- 202 Kindred, tick 182418, at -165, 93, 2: 2.3 min, mostly "Fight"
- 505 Kindred, tick 235384, at 24, 51, -44: 2.2 min, mostly "Get out of the water"
