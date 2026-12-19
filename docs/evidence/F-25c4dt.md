# F-25c4dt: A fight that starts with food in hand: not a bug; the start line now says what it draws

Date: 2026-12-19
Agent / branch: Claude (CI GREEN) / `claude/ci-green-1219-foodhand`, from main `2933f74e`
Build: the class runs' builds, successful
Status: done 2026-12-19: no behaviour bug (the lead's ruling); the log-only change goes in with F-22c134's PR (#559, #558 folded into it), and the lead merges it.

Filed by REFACTOR from F-22c134's trace. In `NativeBackOffFlipGameTests`' "fights both and lives" (main `af18c3c6`, the failing run), two lines came in one tick:
- "Pacebehind meal held back: zombie 0.9 blocks off can get at it (… weapon cooked_porkchop …)";
- "Pacebehind fight starts with zombie: health 2.4, … weapon cooked_porkchop …".

The row read this as the held-back meal leaving the porkchop in hand as the fight began.

## What the lines are

- **"fight starts with" is said before the fight draws.** `PlayerRuntime` logs it as the `native_fight` task is built (F-25c4dh4's line). `NativeFightAction` draws its weapon on its own first tick, in the READY phase, before any swing: `int strikeWith = slot >= 0 ? slot : Weapons.hardestInHotbar(player); … body.selectHotbar(issuedLease, strikeWith)`. The line's "weapon" was the hand before that draw.
- **The porkchop in hand is the fixture's.** `NativeBackOffFlipGameTests.run` stages `selectedSlot = 0 // Food in hand, as after eating`.
- **"meal held back" never touches the hand.** It logs once a spell and skips the eat (F-25c4dh4).

## Measured

Main `2933f74e`, `NativeBackOffFlipGameTests` ×5 then ×10, with a log at the fight's draw (diagnostic only, never committed):

| Count | Result |
| --- | --- |
| Fight starts by the staged players (Pace*) | 92 |
| Holding the iron sword once drawn (slot 1, `strikeWith` 1) | 92 of 92 |
| Start lines that said "weapon cooked_porkchop" | 75 |
| "meal held back" lines | 57 |
| Tests passed | 150 of 150 |

The failing run of "fights both and lives" did not come in these 15 class runs. Its single hit's item cannot be shown from the trace REFACTOR read. Every fight passes through the same draw before any strike. That run's death is F-22c134's case 1: the second zombie in reach at @96 at 2.4 health.

## The change (log only)

- **The start line ends with what the fight will draw:** "<name> fight starts with <mob>: <state>; drawing <item>". `PlayerRuntime.drawing` names the item the way `NativeFightAction` chooses it: the weapon slot given; else the hardest-hitting thing in the hotbar; else what the hand holds.
- **It is said last,** so readers of "fight starts with <mob>: health …" read the line as before: `NativeFightLogGameTests`, the hoglin fixtures, and iteration 29's `iter29-deaths.py`.
- **Nothing it decides reads it.**

**On this branch,** the fight classes ×3 (`NativeBackOffFlipGameTests`, `NativeFightLogGameTests`, `NativeHoglinFlipGameTests`, `NativeHoglinHoldGameTests`) pass 48 of 48. The Pace* start lines read "weapon cooked_porkchop … drawing iron_sword" 15 times and "weapon iron_sword … drawing iron_sword" 15 times.
