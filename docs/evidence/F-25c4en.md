# F-25c4en: the last two of a kind left, in every hunt

Date: 2026-12-22
Agent / branch: Claude (MODES on MOVEMENT), `claude/movement-1222-herd-pair`, on F-25c4ej's slice A
Status: its own bars met; two older tests restaged by the lead's ruling, their runs to come.

**The rule (the lead's option 1):** holding 12 food points or more, a player leaves the last two animals of a kind it can see, whatever it hunts for. Under 12 it takes what there is, as slice A has it.

**Why:** a herd eaten to the last animal never comes back. Slice A's own stop already leaves two, but the plan's older hunts spare none. The plan wants 6 *items* for work below, so a player with 4 raw beef (12 points) and a stone pickaxe hunts on into the last two.

**"Unless close to starving" is not in the code.** It would mean nothing to eat in the bag, with food at 6 or less, or under 10 health with food too low to heal. A player at 12 points or more always has something to eat, so it can never be both.

**What this does not do.** "In sight" is what one player sees within 24 blocks. Several hungry players, each under 12 points, can still empty an area over weeks. If e40c14's lines show that happening, breeding a pair is the answer, in a row of its own, not a stricter rule here.


**The corpus barely tests this rule.** Players struck an animal twice in each of the gate's runs, each time with an empty bag, where the rule does not apply. Its evidence is its fixtures; e40c14's "hunt: strikes a ..." lines are its first real test.

## The fixture (STAGED) and its bars

`NativeHerdPairGameTests`; the staging is in its class comment.

| Case | It fails if | Main ×10 | Branch ×20 |
|---|---|---|---|
| Pair: 4 raw beef, a stone pickaxe, two cows | either cow dies in 1,200 ticks | fails at least 7 | passes at least 19 |
| Three: the same, three cows | not exactly two are left | reported, not judged | passes at least 19 |
| Newcomer, a guard: an empty bag, two cows | it has taken neither | passes at least 9 | passes at least 19 |

One local trial on slice A without this change, not counted: Pair fails at 56 ticks, one cow dead with 12 points in the bag; Three and Newcomer pass.

## What e40c14 is to show

Each animal first struck is logged once: "hunt: strikes a cow, 2 of its kind in sight, 6 points in the bag, one of the last two". It answers how often a player meets only one or two animals (the lead's option 2: spare always, unless starving), and whether areas are being emptied.

## Counted runs of the rule (run 51146822775, branch `53452a09`)

| Case | Main ×10 | Branch ×20 |
|---|---|---|
| Pair | fails 10/10, one cow dead by 56 to 59 ticks with 12 points held | passes 20/20 |
| Three | fails 5/10 (reported, not judged) | passes 20/20 |
| Newcomer | passes 10/10 | passes 20/20 |

Related classes ×3: 191 of 195 tests passed all three. The four that did not:
- `goalHuntsFirstWhenAdvisedFoodFirst` and `twoHungryDeathsTeachMoreFoodAndTheNextProvisioningWantsThreeMore`, 0 of 3 each: this rule's, below.
- `hungryWithAnAnimalUpItsStairItEatsBeforeGoingThrough`, 2 of 3: slice A's defect at the crossing, not this rule's (nothing in the bag, so it does not apply); fixed in F-25c4ej.
- `NativeFoodStockGameTests`' Far, 0 of 3: slice B's case, and slice B is not on this branch.

## Two older tests, restaged (the lead's ruling, 2026-12-22)

**What changed:** each staged one cow and now stages three. Their checks are as they were.

**Why:** both give the player six bread (30 points) and expect it to hunt because it was advised, or has learned, to carry more. With one cow the rule now leaves it: that is a change of behaviour that is meant. Letting advice override the rule would let any well-fed player take the last animal as soon as it is told to stock up. With three, advice is still followed, only not down to the last pair.

**That they keep their teeth,** bars written before the runs:

| Run | Bar |
|---|---|
| Both, restaged, on main ×20 | pass at least 19 each |
| Both, restaged, on the branch ×20 | pass at least 19 each |
| Both on the branch with what they test taken away ×10: no advice given; both deaths well fed, so no lesson learned, and the checks on the lesson itself left out | fail at least 7 each. If a player hunts one of three cows anyway, they no longer test advice, and need another staging |
| The one-cow scene, kept as a new case (`NativeHerdPairGameTests`, Advised), on the branch ×20 | passes at least 19: the cow lives, and the player goes 4 blocks or more, so it does not stand waiting |

One local run of the branch, not counted: all pass; in Advised it went off to look for other animals.

**Result** (run 51159681350; main `03208c27`, branch `fdc28d7a`, without advice or lesson `d34a87d4`):

| | Goal hunts first when advised | Two hungry deaths teach more food | Advised, one cow |
|---|---|---|---|
| Main ×20 | passes 20 | passes 20 | |
| Branch ×20 | passes 20 | passes 20 | passes 20 |
| Without what they test ×10 | fails 10 | fails 10 | |

Every bar is met. Pair, Three and Newcomer passed 20 of 20 again, and no other test of the two older classes failed on any side.

## The gate (run 51175048829, `4ddc681e`)

**Passes: no scene flagged** (304 of 472 pass in all three runs; none that passed on the baseline fails in two or more).

Deaths by kind, the mean of the three runs (`death_count.py`, actual). Three are over their caps:

| Kind | Runs 1/2/3 | Mean | Cap |
|---|---|---|---|
| zombie | 37/39/37 | 37.7 | 42 |
| **skeleton** | 25/18/28 | **23.7** | 22 |
| **drowned** | 10/13/12 | **11.7** | 10 |
| lava | 8/6/7 | 7.0 | 7.0 |
| creeper | 3/2/4 | 3.0 | 5 |
| spider | 6/1/1 | 2.7 | 8 |
| **other** | 3/1/2 | **2.0** | 1 |
| warden, witch | 1 each | 1 | 1 |
| fall | 1/1/0 | 0.7 | 2 |

**The three were cleared by the lead (2026-12-22): the rule could not have acted in them.** No line of this change or of slice A came within 10 s before any death. That alone does not prove it, as the rule says nothing when it leaves an animal, so what it needs was checked:
- **12 food points in the bag.** Of the players that died in the three runs, 19 ever held that many, in 8 scenes; of 70 skeleton deaths, 1.
- **A farm animal in sight, in a hunt.** The over-cap deaths with 12 points or more are six scenes' players. None took a hunting step in any run, and five of the six scenes were recorded with no farm animal in them. The sixth's file was not found (f29e-on-1394473968-echo-54530, a drowning), so that one rests on the hunting steps alone.
