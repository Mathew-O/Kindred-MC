# Does remembering change what a player does? Memory kept against cleared

**Status:** design only, 2027-01-02. No run is authorized by this page, and it changes no player. It carries out the test named in [E-73](../evidence/E-73.md): "the same build and situation, relevant memory kept against cleared, and the later choice is the same" would disprove learning.

## The comparison

Play a fresh world for a while, stop it, and keep the whole world. Start copies of that same world: in half of them the player keeps its memory, in the other half one kind of memory is emptied first. Body, inventory, blocks, time, build and settings are equal, so a difference beyond chance comes from the memory.

The probe can already keep a stopped world (`stop_on`) and start copies of it (`stage_run`, `repeat`). Such plays are **staged**: they never count for E-40, for E-73's baseline or on the scoreboard's earned rows.

**First question: places only.** Lessons come second: they need repeated deaths to form, and [E-46](../evidence/E-46.md) found no clear effect in ten seeds. Bases, pens and unfinished work are projects, not places; clearing them asks about continuity and is a third, separate test.

| Arm | Places the player remembers | Everything else |
| --- | --- | --- |
| Kept | as saved | as saved |
| Cleared | none at the restart; it may learn again | as saved |

The cleared arm loses the atlas: the ore, water, trees, lava, villages and structures it saw, its dangerous spots, shelters and herds. Its portals, fortress and stronghold (`<player>.json`), bases, work, peers, lessons and rescue recipes stay in both arms.

## What has to be built first

1. **The clearing, in the probe and not in the player.** Before a copy starts, remove `world/kindred/memory/<player>.atlas.json` from it. That is the only store a decision reads these places from: a start puts its sightings back into the plan (F-30d). The knowledge web holds places too, but only speech reads it, and it takes them from that same file. No Java changes.
2. **Proof that it worked.** The console already says "recalls N sighting(s) its atlas kept from before this start". A kept player with sightings to recall must have that line, a cleared one must not; otherwise the play is invalid, whatever it shows.
3. **The choice record** (format agreed with World & Social): each decision with its options, and whether a remembered place offered one. Without it a difference in results cannot be traced to a choice.

The scenario needs a goal: the atlas takes in what the player sees only with a goal, a build or iron to bring. Ordinary evaluation games never restart, so none so far has used this recall.

## Measures, fixed before any run

- **Primary:** in the first 30 game minutes, the share of plays in which the player goes back to a useful place it had seen before the stop and cannot see at the restart.
- **Secondary:** game minutes to the next milestone; distance walked; stuck minutes; deaths.
- **Harm counts:** trips to a remembered place that is gone or unreachable.

**Chance.** Copies of one world do not play alike. Four kept and four cleared copies of each world show how much copies differ by themselves. The world is the unit of the test, not the play: compare each world's two shares, with a paired permutation test over worlds.

**Size.** A pilot of 3 worlds (24 plays) checks the clearing and measures the spread; its plays are not reused. The full run's number of worlds is set from that spread, written here before it starts, and not raised afterwards. Worlds come from new seeds drawn by label, never E-40's reserved seeds or E-73's held-out ones.

## How to read it

| Result | Meaning |
| --- | --- |
| Kept returns more, and the choice record shows remembered places offering those trips | memory changes behavior here |
| Kept returns more, but no choice names a memory | unexplained; not a result |
| No difference | places are stored but not used, or too few were useful; the offered options say which |
| Kept returns more and does worse | memory changes behavior and harms |

None of these shows learning that carries to another world; that needs a separate test on unfamiliar worlds.

**Needs a decision before it runs:** the clearing step in the probe, then the pilot's 24 plays (Engineering).
