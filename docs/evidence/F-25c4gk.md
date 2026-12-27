# F-25c4gk — The fishing rod and the water bucket put each other out of one slot

Date: 2026-12-27
Agent / branch: Claude CENSUS 2, `claude/f25c4gk-rod-slot-1226`, at the lead's word; found by Claude (REFACTOR) in main-t74's stuck minutes
Status: in review; every bar of the count met, its corpus gate passed

## What was seen

202 Sol on main-t74, hungry by water, its hotbar full, the bucket in the last slot and the rod in its bag: the rod went over the bucket, and the bucket back over the rod, some 840 times each way between ticks 76,000 and 94,000. Not one line was thrown in that time.

**Why:** `fish` took a free slot for the rod, else always the last. Whatever else is made ready goes by one shared choice (F-25c4fr, F-25c4fs), which gives up the only water bucket last and marks what it brought, so that nothing takes that slot for 600 ticks. The rod asked neither, and the bucket's own step found a loose thing where the bucket had been.

## The change

- The rod is made ready by that same choice, `swapToHotbar`.
- Its mark is set again with each cast, since a cast may last 60 seconds and the mark 30.
- **Its line:** "F-25c4gk: … readies its rod into slot N, over …: slot 8 keeps its water bucket", once in 200 ticks, only where the rod would have gone over the only bucket.

## The counts

STAGED, `NativeRodSlotGameTests`, on `716f71312`; main is the same cases on `4e1099641`. Every criterion was committed before any counted run.

| Case | Main, ten | With the change, forty |
| --- | --- | --- |
| BOTH: nine slots full, the bucket in the last, the rod in the bag | **0** | **40**, its line out at 6 to 9 ticks of 600 |
| BAG: the bucket in the bag too | **0** | **40**, at 10 to 15 ticks |
| FREE, a guard: one slot empty, and the rod goes there | 10 | 40 |

- In each the line is out within 600 ticks, the rod was brought to hand once at the most, and the bucket is on the hotbar then.
- **Classes** three times, 4 of 4 each time: `Fish`, `HotbarSwap`.
- **Counted on this session's machine, not on Actions.**

## Sol's own moments, uncounted

Recorded at ticks 84,820 and 90,260, twelve plays a side of up to 3,600 ticks:

| | Main | With the change |
| --- | --- | --- |
| Still in the stuck spell at the end | 9 of 12 | 3 of 12 |
| Swaps of rod and bucket | 308 to 319 each way in those nine | the rod once or twice, the bucket never |
| Lines thrown onto water | 0 | 0 |

- The three that stayed mined for lava and shut themselves in: refused casts did not hold them.
- **No cast succeeded there.** The nearest water lay behind solid stone. That is F-25c4gn, a row of its own.

## The corpus gate

**52023247304,** `716f71312` against main `4e1099641`: passes, with nothing over a threshold. 498 scenes, three runs a side: 333 failures of 1,494 with the change and 334 without. A pass says no broad harm, and no more.

- **The change was never seen to act:** none of its lines came in any run. The rod was brought to hand 27 times on its side and 36 on main's, never where it would have gone over the only bucket.
- **One scene to read,** `f29e-on-4h-707-kindred-222518`, alone: 5 of 10 failed against main's 1. Its rod is on the hotbar from the start, where the changed code isn't asked, and it never fished in any of the twenty plays. So the change can't be the cause.

In nine main-side runs before it (gates 51971279512 and 51984208607) the rod was brought to hand 42 times, and the bucket never went back over it. So the corpus shows only what else the change does: the rod may take another slot than the last.

## Remaining

1. On the ladder: swaps of rod and bucket by turns, none.
2. F-25c4gn.
