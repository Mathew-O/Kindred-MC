# F-25c4iu: hurt, one point short of healing, and it doesn't look for food

2027-01-02, Intelligence, at Engineering's word. The next rule of [slice 1](../proposals/choosing-without-a-goal.md), for a player with no goal. **The scenes and the bar. No code, nothing played.**

## What is wrong

A player heals only with its hunger at 18 or more. In the five Easy worlds with no goal (run 53249737292, 72,000 samples, one a second) it was **hurt with its hunger under 18 for 38.0% of its time alive**, 19% to 53% by world, and had nothing to eat. Its rule for food starts at 14 or below, and the lowest hunger seen was 17. So the rule never acted. It sat there hurt.

**With the respawn repair (F-25c4ik, #1319) this matters more:** the player no longer dies every few seconds, and it then does nothing in 96.6% of samples. Both figures are from before this rule, and the 38.0% is from a build without that repair. It has to be measured again with it before the games are judged.

## The rule

A player with **no goal** that is hurt, under 18, and carries nothing that would bring it to 18, looks for food, by the hunt and the search it already has (`LifeFirst`, `huntFood`, `lookFor`).
- It stops when it is fed enough to heal, or the search has come up empty as often as it does today (`FOOD_LOOKS`), and then it rests and tries again later as today.
- **By night it shuts itself in first,** as a player with a goal does.
- A mob after it comes first, by F-25c4ik.
- A player **with** a goal is not touched: its own food rule stands.
- It hunts what it sees. Nothing is asked of the server that a player couldn't know. The animals it is penning are spared, as today.

This is an authored need. It is a repair, and no claim that the player chooses for itself.

## The scenes, STAGED

Easy, no goal, nothing held, 10 health, hunger 17, no saturation, 80 ticks after the join. Main is the same build with the rule turned off.

| Scene | What is there | Good |
|---|---|---|
| **COW** | open grass, by day, a cow 20 blocks off in sight | it has eaten and its health is 15 or more within 3,000 ticks, alive |
| **HILL** | the same cow behind a rise, 40 off, not in sight | the same, within 6,000 |
| NONE, a guard | no animal anywhere | it looks no more often than today's bound, then rests; alive, and not walking in the last 600 of 6,000 ticks |
| WELL, a guard | COW at full health | the cow is alive and no step toward food, in 1,200 |
| HEALS, a guard | COW at 10 health and hunger 20 | the same: it heals by resting |
| BREAD, a guard | COW with two loaves in its pack | it eats them, and the cow is alive |
| NIGHT, a guard | COW at nightfall, the night held | shut in, no step toward the cow in 1,200; then day: as COW, 1,500 more |
| HUSK, a guard | COW, and 100 ticks after its walk to the cow begins a husk after it, ten off, taken away 600 ticks later | no step toward the cow while the husk is after it, and alive; then as COW. Needs #1319 |
| PEN, a guard | COW, the cow being its own ranch's kind | the cow is alive |
| GOAL, a guard | COW with the portal goal | the same steps in the same order as with the rule off, the first ten |

## The bar, written before the code

Forty starts with the rule, twenty without, one commit; starts used in trials don't judge; judged equals started, read from the result files.
- **COW and HILL:** 38 or more of 40 with the rule, 2 or fewer of 20 without.
- **Each guard: 40 of 40.** HUSK and NIGHT are guards against death: every failure is read before a merge.
- Its neighbors three times each: the food classes, `NativeArmFirst`, the ranch classes, F-25c4ik's own.
- Then 40 of 40 on the code it lands with, all new and changed classes together.

## After danger passes

Told beside HUSK and in the worlds, by World & Social's definition (`docs/proposals/wants-first-slice.md` on `claude/slice2-design-0102`): in the 20 steps after the danger, whether the player **took up** what it was doing, **began** something else, **waited**, or **fled** again, each counted apart, and how many changed nothing in the world. In HUSK "took up" can be read only if the walk to the cow had begun before the husk came, so the husk comes 100 ticks after that walk begins. It is told and judges nothing here.

## The five worlds, with a prediction

The five Easy worlds of E-73's baseline, one run each with the rule and one without, both on a build with #1319. They were looked at before, so they show whether the rule does what it says and no more.
- **Against it,** as slice 1 has it: the share of time hurt and under 18 doesn't at least halve; more deaths on the way to food than meals eaten; any change in a goal player's games.
- **I expect** the share to fall to a third or less where animals live near, and hardly at all in a world with none. Deaths may rise, as the player walks more. If they more than double, I call it a loss whatever the share does.

## Order

1. #1319 on main, as HUSK and the worlds need it.
2. The scenes on main without the rule: red where they should be. Trials, then the count.
3. The rule.
