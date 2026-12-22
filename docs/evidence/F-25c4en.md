# F-25c4en: the last two of a kind left, in every hunt

Date: 2026-12-22
Agent / branch: Claude (MODES on MOVEMENT), `claude/movement-1222-herd-pair`, on F-25c4ej's slice A
Status: criteria written; no counted run yet.

**The rule (the lead's option 1):** holding 12 food points or more, a player leaves the last two animals of a kind it can see, whatever it hunts for. Under 12 it takes what there is, as slice A has it.

**Why:** a herd eaten to the last animal never comes back. Slice A's own stop already leaves two, but the plan's older hunts spare none. The plan wants 6 *items* for work below, so a player with 4 raw beef (12 points) and a stone pickaxe hunts on into the last two.

**"Unless close to starving" is not in the code.** It would mean nothing to eat in the bag, with food at 6 or less, or under 10 health with food too low to heal. A player at 12 points or more always has something to eat, so it can never be both.

**What this does not do.** "In sight" is what one player sees within 24 blocks. Several hungry players, each under 12 points, can still empty an area over weeks. If e40c14's lines show that happening, breeding a pair is the answer, in a row of its own, not a stricter rule here.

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
