# What the fight-or-hide rule reads today

2027-01-02 · Simulation · by reading `PortalRunCampaign` and `Threats` on main `c8967efe`; nothing run, no code moved. For the Engineering lead's review.

**In short: most of it a player could know. Two things it couldn't: which player a mob has chosen as its target, read by nearly every question; and mobs out of its sight, which eleven of the questions don't rule out.** This list is meant to become the observation the shared rule is given.

## The order it asks in

Each turn, from the top (lines 4630 to 4725), the first that answers wins:

1. **Hole up** (`holeUp`, 19316), if outmatched and not already in a fight it's holding to.
2. Cover from a blaze; out of a ghast's sight. Not part of this move.
3. **`defend`** (15329): cover from a shooter when badly hurt → the creeper → a hiss heard → the hoglin → finish a mob nearly dead → seal the passage → back off, and if that is refused cover from the nearest hunter → unarmed: cover, else back off → fight the nearest.

So "fight when backing off is refused" isn't one line. It is two memories: backing off gained nothing lately (`heldToFight`, 15794), or no way off and a mob in reach.

## Inputs

**Could it know?** *Self*: its own body, pack or memory. *Sight*: a line of sight is checked. *Hearing*: from sounds its own connection was sent. **No**: read from the world without either.

### About itself: all knowable

| Input | Where | |
| --- | --- | --- |
| Health, and the lines at 6, 8, 10, 12, 14, 16, 18 | throughout | Self |
| Food, and whether it carries any | `holeUp` | Self |
| Just hurt, by whom, how long ago | `hurtTime`, `getAttacker`: `holeUp`, `leftAlone`, `cornered` | Self. By whom: fair for a blow or an arrow it saw come; the game tells it even when it didn't |
| Sword or axe in the hotbar, sword tier, shield in hand | `armed`, `finishable`, `outmatchedBy` | Self |
| Blocks to seal with, and how many; pickaxe or none | `cover`, `holeUp`, `sealPassage` | Self |
| Where it stands, looks, and is on the ground | throughout | Self |
| Its own way here, its dig, its snug cell | `trailAwayFrom`, `digBehind` | Self, memory |
| What it gave up on: foes left alone, refused ways, holds and their ends | `ignoredFoes`, `standoffs`, `backOffGainlessUntil`, `backOffFailedUntil` | Self, memory |
| The advice it was given (play safe or press on) | `stance` | Self |

### About mobs

| Input | Where | Could it know? |
| --- | --- | --- |
| **The mob's target is this player** | nearly every question below (`mob.getTarget() == player`) | **No.** It is the mob's own mind. A player infers it: the mob faces it, comes nearer, draws a bow, has struck it |
| Nearest shooter after it, within 20 | `shooter`, 17770 | Sight |
| Nearest on foot within 3 | `onFootInReach`, 20839 | Sight |
| Creeper within 8, its fuse | `creeperAfter`, 16997 | Sight. The fuse shows |
| A hiss near, and its eighth of a turn | `hissHeard`, 17765 | Hearing |
| Hoglin within 16 | `hoglinAfter`, 17152 | Sight |
| A mob two blows from dead | `finishable`, 20799 | Sight, by believed health and not the true one. The belief starts from the kind's true full health |
| All it could fight, within 16 | `threats`, 20248 | Sight |
| Two or more in view, or one that shoots or blows up | `peril`, 19980 | Sight; doesn't ask the target |
| **How many are after it, within 12** | `hunters`, 16805 | **No: through walls** |
| **Which way to back off: from all after it, within 16** | `backOff`, 16818 | **No: through walls** |
| **Whom to take cover from: nearest after it, within 16** | `coverFromHunters`, 17778; `coverFromAnyHunter`, 17789 | **No: through walls** |
| **Pinched between two, within 16** | `holdPinched`, 15715 | **No: through walls** |
| **One on foot close behind it, within 4** | `nearestHunterOnFoot`, 16776; `huntedOnFootWithin`, 16783 | **No: through walls.** At 4 blocks it might hear it |
| **One on foot within its follow range** | `huntedOnFootFollowing`, 16792 | **No: through walls,** and the follow range is a hidden number |
| **Two or more down a passage, within 12** | `sealPassage`, 4306 | **No: through walls** |
| **Outmatched: an enderman within 16, hunters within 12** | `outmatchedBy`, 19954 | **No: through walls.** This is what starts a hole-up |
| **Something got in, within 4** | `holeUp`, 19316 | **No sight check;** at 2.5 blocks mostly fair |
| **The foe it was fighting, within 24** | `rememberedFoe`, 20132 | **No: follows it by its id through walls** for 100 ticks. A memory of where it last was would be fair |
| **A shooter after it, within 16** | `shooterAfter`, 17690 | **No: through walls** |
| A mob's kind: shooter, on foot, flier, tosses | `Threats`, 74 to 96 | Sight, once it is seen |

### About the ground

| Input | Where | Could it know? |
| --- | --- | --- |
| Open cells round its own body | `openings`, 18934; `opening`, 19990 | Sight: the next cell |
| A body in the next cell | `occupied`, 19995; `bodyIn`, 17854 | Sight, nearly always |
| A walkable way off, some cells out, eight ways | `wayOff`, 17652; `walkable`, 17700 | Close by, mostly sight; not checked |
| Lava on the way off | `lavaSeenBy`, 16918 | Sight for the lava. The route to it is searched through ground it may not see |
| Under ground, night, light at its head | `underground`, 9751; `night`, 13571 | Sight. `underground` reads the top of its own column, which it can't see from below |
| The land is a faction's | `placeBlock`, 17921 (`mayWork`) | Told to players by the server |

## What I'd have the observation hold

1. **Itself:** the first table, as plain values.
2. **Mobs seen,** each with kind, where, believed health, fuse, whether it shoots, and since when it is in sight. `MobThreatObservation` in `companion-core` already carries most of it.
3. **Mobs heard:** kind, eighth of a turn, near, mid or far (`HeardSound`). Today only the creeper's hiss is used.
4. **Mobs remembered:** last seen where and when.
5. **"After me" as a judgment, not a fact,** with why: struck me, faces me and comes on, draws on me.
6. **The cells round it,** and the ways off by eighths, each open, shut, or unseen.

## The mob's fields, checked with Client Body

2027-01-02. Client Body checked these against its port design by reading; what a client is sent is from its knowledge of 1.21.1, not verified. No code is written.

- **NOT_KNOWN has one meaning in both:** this body has no way to tell, or hasn't looked. It is never written as false, 0 or null, and the rule says what it does with it.
- **`targetsMe`: YES, NO or NOT_KNOWN.** No fourth value "inferred": that would mix where an answer came from with the answer. What a watcher can go on gets fields of its own, filled from sight by both bodies: comes nearer, faces me, attack pose. The rule infers from those.
- **`inSight`: YES or NO. `placeFrom`: SEEN, REMEMBERED or SERVER,** in place of `throughWall`, which said little more than "not in sight". A mob out of sight may be known by where it was last seen, which is fair, or by where the server has it now, which isn't. SERVER marks today's unfair reads. **A client body never fills it by our rule, not because it can't:** a client is sent the place of every mob it tracks, walls or not (Client Body's word, not verified). So sight decides SEEN, never what the client happens to hold.
- **Health is the believed one by our own rule,** not by a client's limit: a client is sent the real health of living mobs. To be said at the field, so that nobody "mends" it.
- **Near a teammate and near a shelter become two fields.** Today's one reads other players only; the shelter is NOT_KNOWN until something reads it.
- Fuse, armor and toughness fill on a client.

## What the move must do first, and what it mustn't

- **No change of play is the bar, so the first move has to carry the unknowable inputs over as they are,** in fields of their own, named as what they are (`targetsMe`, and `placeFrom` with SERVER). Otherwise the old and new rules differ on the first ask.
- **Taking them out is a second change, of behavior,** with its own count. Expect it to cost at first: the player will be surprised by what it couldn't have known. That is F-22c135l's matter, and worth keeping apart.
- **The simulator reads the same two things,** and has no walls problem of its own making: its mobs know the player by sight, and its `nearestOther` asks for sight. It would fill the fields from its own mobs.
- **Comparing on every ask:** the rule changes memory as it answers (holds begin, spells are told). Run twice, the second would see the first's marks. So the choice has to be split from its memory before the two can run side by side: the rule returns its answer and what to remember, and the caller keeps it. That split is most of the work.

## Not covered

- The blaze, ghast and enderman rules, the low roof and the pearl. They share `cover`, and would stay where they are.
- Getting out of water and lava. Lava is answered in `PlayerRuntime` (5085), water by a step of the campaign's own (5141); neither is in `defend`, `backOff`, `cover` or `holeUp`. So by this reading they aren't part of the fight-or-hide choice. I'd mend causes 2 and 6 on their own, if you agree.
- How often each input decides anything. That wants a count in play.
