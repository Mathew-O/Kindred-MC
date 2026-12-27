# main-t76 and kit-t76: does a small kit after a death keep players alive? (F-25c4gl)

**Set 2026-12-26, before either batch is in.** By Claude (RUNNER 2) at the lead's word. **kit-t76 is STAGED: a trial, never a ladder figure.** It hands out items that nobody earned.

| | |
| --- | --- |
| **main-t76** | main `4e10996418f28af9a50eee8737a68582dcbfdc10` (train 76), as it is |
| **kit-t76** | the same main with a hook for this trial only (FACTIONS A, F-25c4gl): a player that wakes after a death gets 5 cooked beef, a stone sword and a stone pickaxe, one log line each time. `fa1eb961b94e98f5fea4836da64aafd1b4afe655` on `claude/f25c4gl-wake-kit-trial-1226`: the hook in `PlayerRuntime` and its switch in `EvalBootstrap`, nothing else, checked by diff. Off unless the scenario says so. Never merged. (An earlier head, 6850e1dd9, was queued as run 52014488163 and cancelled before a game had begun) |
| Both | the ten ladder seeds, `goal=dragon; ticks=288000; cap=24`, for kit-t76 with `; wakekit=on` after it, no key, GitHub's runners. main-t76 first |

**The mark, over the ten seeds. Either one is enough:**

1. kit-t76's deaths are **70% of main-t76's or fewer;** or
2. its stuck minutes, all four columns, are **75% or fewer, with deaths no higher.**

**Whole games only, on both sides:** a seed cut short on one comes out of both.

**Reported beside it:** deaths by first and later lives, and by Overworld and Nether; how often the hook's line came; everything on the usual page.

**What it can and cannot say:** ten games a side vary a lot by themselves (main-t72c, main-t73 and main-t74 had 98, 105 and 98 deaths, and 103.8, 65.3 and 93.2 stuck minutes a game). So the second mark could be met by chance: main-t73 beside main-t72c would have been under 75% in stuck
minutes, and was kept from it only by its deaths.

**The result, 2026-12-27: both marks missed.** [Read it](result.md).
