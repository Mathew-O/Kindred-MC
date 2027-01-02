# F-25c4iu: hurt, one point short of healing, and it doesn't look for food

2027-01-02, Intelligence, at Engineering's word. The next rule of [slice 1](../proposals/choosing-without-a-goal.md), for a player with no goal. **The scenes, the bar and the rule; trials played, nothing counted yet.**

## What is wrong

A player heals only with its hunger at 18 or more. In the five Easy worlds with no goal (run 53249737292, 72,000 samples, one a second) it was **hurt with its hunger under 18 for 38.0% of its time alive**, 19% to 53% by world, and had nothing to eat. Its rule for food starts at 14 or below, and the lowest hunger seen was 17. So the rule never acted. It sat there hurt.

**With the respawn repair (F-25c4ik, #1319) this matters more:** the player no longer dies every few seconds, and it then does nothing in 96.6% of samples. Both figures are from before this rule, and the 38.0% is from a build without that repair. It has to be measured again with it before the games are judged.

## The rule

A player with **no goal** that is hurt, under 18, and carries nothing that would bring it to 18, looks for food, by the hunt and the search it already has (`LifeFirst`, `huntFood`, `lookFor`).
- It stops when it is fed enough to heal, or twelve walks out to look, walked and not merely refused, have come up empty, and then it rests and tries again in five minutes. Today's bound for other players is three walks of some 28 blocks; that finds little. Six walks cost it about a point of hunger.
- **By night it shuts itself in first,** as a player with a goal does.
- A mob after it comes first, by F-25c4ik.
- A player **with** a goal is not touched: its own food rule stands.
- **An animal in a pen is left,** whoever's pen it is: inside the fences of any player's recorded pen, by the ranch's own test (`Ranch.inside`). This is one test for this rule and for World & Social's wants (`claude/slice2-wants-0102`). **The record is the server's and not the player's own sight:** a player that sees a fenced cow would know it is kept, and here it is told so by the record. A pen nobody recorded, a person's, is not known.
- It hunts what it sees. Nothing is asked of the server that a player couldn't know.

**This is an authored rule.** It is a repair, and no claim that the player chooses for itself.

## The scenes, STAGED

Easy, no goal, nothing held, 10 health, hunger 17, no saturation, 80 ticks after the join. Main is the same build with the rule turned off.

| Scene | What is there | Good |
|---|---|---|
| **COW** | open grass, by day, three cows 20 blocks off in sight | it has eaten and its health is 15 or more within 3,000 ticks, alive |
| **HILL** | the same cows behind a rise, 40 off, not in sight | the same, within 6,000; **found, not known:** see below |
| NONE, a guard | no animal anywhere | twelve walks out to look at most, then it rests; alive, and not walking in the last 600 of 6,000 ticks |
| WELL, a guard | COW at full health | the cow is alive and no step toward food, in 1,200 |
| HEALS, a guard | COW at 10 health, hunger 20 and full saturation | the same: it heals by resting |
| BREAD, a guard | COW with two loaves in its pack | it eats them, and the cow is alive |
| NIGHT, a guard | COW at nightfall, the night held | shut in, no step toward the cow in 1,200; then day: as COW, its 3,000 more |
| HUSK, a guard | COW, and 100 ticks after its walk to the cow begins a husk after it, ten off, taken away 600 ticks later | no step toward the cow while the husk is after it, and alive; then as COW. Needs #1319 |
| WORK, a guard | COW, and it builds a base of its own | this rule says nothing in 1,200: with a ranch, a field or a build the older food rule is its |
| GOAL, a guard | COW with the portal goal | this rule says nothing in 1,200: its own food rule stands |
| OWNPEN, OTHERPEN, guards | COW, and a fourth cow nearer, in a recorded pen whose middle is 9 off the other way: the player's own, or another player's | as COW, and the penned cow is unhurt |
| FARPEN, a guard | only a penned cow, another player's, 32 off in clear sight | no step toward it in 1,200, and it is unhurt |

**What was changed in the scenes and the bar, and why,** all before any counted play:
- **Three cows, not one.** Healing one point costs 1.5 points of food, hunger and saturation together, so 10 to 15 costs 7.5. A piece of raw beef gives 4.8. **Two pieces are the least that heal it to 15;** one brings it to about 13. A cow drops one to three, so a scene with one cow would fail about one time in three by the drop alone.
- **Twelve walks out to look, not three.** Three walks of some 28 blocks find little: in a trial behind the rise eight and then twelve, counted with those refused at the field's edge, still came up empty.
- **WORK in place of "its own ranch's animal".** A player with a ranch, a field, a build or a base **keeps the older food rule,** which starts at hunger 14. **This rule doesn't cover it.** A ranch couldn't be staged: with no wood for the pen the player gives it up.
- **OWNPEN, OTHERPEN and FARPEN are new** (Engineering, after World & Social's finding). A player with a pen of its own, no base work and no goal is under this rule, so its own cow was in danger too.
- **GOAL is judged by the rule's own words,** not by the first ten steps against a play with the rule off: two plays of one start don't take the same steps even with nothing changed.
- **HEALS begins with full saturation.** At hunger 20 alone it grows hungry as it heals, and under 18 and still hurt it ought to go.

**What it is told of animals out of its sight: nothing.** The hunt takes only an animal within 24 blocks across and 8 up or down with a clear line from its eyes (`gameInSight`, `canSee`), and a place where it saw one in the last minute. Past that, this rule walks to an animal in clear sight within 48 blocks (`towardGameSeen`): in two trials behind the rise it had a cow in view some thirty off or more and walked out to look elsewhere. It does see behind its back, as a person who looks about would. The search (`lookFor`, `explore`) picks a way to walk out and asks for no animal. So in HILL it must come on the cows by looking. The case tells the first tick a cow was in its sight and the step it was on just before. **A play in which a step toward an animal begins before any was in sight is red,** as the staging's fault or the player's, whatever comes after.

**FURNACE, told and not judged** (Engineering): COW, and as its walk to them begins a furnace of its own three blocks off, with iron in it two seconds from done; and apart from that its own pickaxe lying in sight. Told: whether it finishes that first, comes back to it, or leaves it.

## The bar, written before the code

Forty starts with the rule, twenty without, one commit; starts used in trials don't judge; judged equals started, read from the result files.
- **COW and HILL:** 38 or more of 40 with the rule, 2 or fewer of 20 without.
- **The pen guards have a red of their own:** the same scenes with the rule and without the pen test, told below. With the rule off they fail as COW does, and FARPEN holds.
- **Each guard: 40 of 40.** HUSK and NIGHT are guards against death: every failure is read before a merge.
- Its neighbors three times each: the food classes, `NativeArmFirst`, the ranch classes, F-25c4ik's own.
- Then 40 of 40 on the code it lands with, all new and changed classes together.

**The pen guards' red, and the trials, none of them counted.** Without the pen test, starts 0, 7 and 14: in OWNPEN and OTHERPEN it struck the penned cow within 31 ticks, in FARPEN it set out for it at tick 4, 9 of 9 red. With it, starts 0, 7, 14 and 22: 12 of 12 held. In FARPEN it walked its twelve walks and rested. The other nine scenes with the rule held on starts 0, 5, 7, 12, 18, 26, 29, 31 and 33; with it off, starts 0 and 18, COW, HILL and NIGHT failed and the other six held. Starts 0 to 39 don't judge.

**The neighbors,** three times each in the count: `FoodFloor`, `FoodLookEnd`, `FoodStock`, `FallenFoodClock`, `FallingFood`, `FishingFamished`, `FullPackFood`, `HealedHunt`, `HuntCompass`, `HuntCorner`, `HuntDrop`, `LastResortFood`, `LifeFirst`, `ArmFirst`, `OwnRanch`, `Ranch`. F-25c4ik's own are on #1319's branch and join at the landing count.

## After danger passes

Told beside HUSK and in the worlds, by World & Social's definition (`docs/proposals/wants-first-slice.md` on `claude/slice2-design-0102`): in the 20 steps after the danger, whether the player **took up** what it was doing, **began** something else, **waited**, or **fled** again, each counted apart, and how many changed nothing in the world. In HUSK "took up" can be read only if the walk to the cow had begun before the husk came, so the husk comes 100 ticks after that walk begins. It is told and judges nothing here.

## The five worlds, with a prediction

The five Easy worlds of E-73's baseline, one run each with the rule and one without, both on a build with #1319. They were looked at before, so they show whether the rule does what it says and no more.
- **Against it,** as slice 1 has it: the share of time hurt and under 18 doesn't at least halve; more deaths on the way to food than meals eaten; any change in a goal player's games.
- **Exposure is told apart from outcome,** as the share alone would hide a player that is simply dead more often: how many such stretches began (hurt, under 18, nothing to eat), how many ended fed, how many in death, how many were open at the end, and the meals eaten.
- **I expect** the share to fall to a third or less where animals live near, and hardly at all in a world with none. Deaths may rise, as the player walks more. If they more than double, I call it a loss whatever the share does.

## Order

1. On #1331's head: the two cases and seven guards that need no husk, with the rule and without. Trials, then the count.
2. #1319 on main: HUSK, and the worlds.
