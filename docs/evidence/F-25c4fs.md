# F-25c4fs — Its water bucket is on the hotbar, not in the bag, where a fall can be broken with it

Date: 2026-12-23
Agent / branch: Claude, CI SPEED (claude/ci-speed-1223-bucket-to-hand, on F-25c4fr's), at the lead's word
Build: F-25c4fr's head `281c262a` (main `125f8881` in it) and this change
Status: counted, every bar met; its gate passes (run 51354710176); on main of train 71, CI to come

A fall is broken with water only from the hotbar (`PlayerRuntime.clutchSlot`, E-07d). What e40c14's ten players that died by a fall
(F-25c4fn's list) carried, from their death recordings in run 51222108962:

| Death | Where | Water bucket | The hotbar |
| --- | --- | --- | --- |
| 404 Echo, 214,741 | Overworld, off bamboo from Y 71 to 60 | **in the bag**, slot 12 | one slot empty |
| 8675309 Echo, 220,043 | Overworld, four blocks at a time, till it was dead | **in the bag**, slot 25 | one slot empty |
| 303 Echo, 103,833 | Nether, where water is of no use | in the bag, slot 10 | full |
| 202 Kindred, 24,710 | Overworld | none; an empty bucket on the hotbar | |
| the other six | Overworld | none | |

**Two in the Overworld had one and could not reach it, with a slot free for it.** None of the ten had one on the hotbar.

**Not shown:**
- That water would have saved them. 404's fall is one the rule breaks (`FallClutch.worth`: it takes four health or more). A four-block fall
  takes one, so 8675309's counts only once its health is nearly gone, and its health at each fall was not read.
- What put the bucket in the bag. 404's was picked up again as a drop, at about 02:39:36; where it lay in between was not traced.

**Why nothing brings it back.** Only the habit `BUCKET_ON_HOTBAR` does ("Keep the water bucket to hand"), and that is taught by
falls already died of. Neither of the two had it.

**Rules that can still take it off the hotbar,** seen in the code and not counted: with no slot empty, a meal readied from the bag takes the
last slot holding no tool or weapon (`PlayerRuntime`), and `NativeBreakAction.swapDestination` takes slot 8 whatever it holds. F-25c4fr
keeps it from every other "Ready".

**How often it is in the bag.** The consoles do not log what is carried, so there is no time to give. In e40c14's death and stuck recordings outside the Nether
the player had a water bucket in 44: on the hotbar in 22, in the bag with a slot free in 9, in the bag with the hotbar full in 13. Those are bad moments,
not a fair sample of the game.

**The fall rule already breaks a fall that would leave two health or less** (`FallClutch.worth`), so 8675309's four-block falls count from three health down. Its
health was 3.7 where its death recording opens.

**The rule (the lead's, 2026-12-23; the code comes after F-25c4fr, whose choice of slot it uses):** outside the Nether a water bucket in the bag goes to the hotbar,
habit or no habit, into a free slot or one F-25c4fr's order gives up, but never one needed now, the sword's or the only food's. The two older rules pass over the only bucket there.

## Bars, fixed before the count

**`NativeFallGameTests`, two cases (STAGED):** a player doing its goal, its water bucket in the bag, is dropped 11 blocks a hundred ticks later at six health. The fall takes eight. In one a hotbar slot is free; in the other the hotbar is full of things
not needed. Main: at least 7 of 10 dead in each. The change: 40 of 40 alive in each, with the sword and the only food still to hand.

**The four older fall cases, F-25c4fr's two and `NativeLessonsGameTests`** (the habit): 40 of 40 with the change.

**Units** (`ReadySlotTest`): the bucket from the bag takes a free slot or what is not needed; never the sword's, the only food's or a needed one.

**One gate:** the line "F-25c4fs: … brings its water bucket from the bag" says where it acted.
Not every such line is this change's doing: with the falls habit learned, main brings the bucket too, only without a line (the lead). So a player with the habit is left out when the gate's own lines are read.

## Results

**The count: every bar met** (`6b17f47d0`, run 51347748532 on GitHub's runners; main's side is the same commit with `125f8881`'s `PortalRunCampaign`, `PlayerRuntime` and `NativeBreakAction`).

| | Main ×10 | This change ×40 | Bar |
| --- | --- | --- | --- |
| Slot free: killed / lived | **10** / 0 | 0 / **40** | main at least 7 killed; the change 40 lived |
| Hotbar full: killed / lived | **10** / 0 | 0 / **40** | the same |
| The ten other cases all passed | – | **40** | 40 |

With the change every one of the 80 landed unhurt, at 6.8 health. On main F-25c4fr's own case failed 10 of 10 beside them, as it should without that change; the other nine passed each time.

**Its gate is one with F-25c4fr's** (the lead, 23 December, 14:21 UTC): run 51354710176, `d25bf04ad` against main `125f8881`. F-25c4fr's own (51340930462) was cancelled with nothing played. The gated code is the counted code by `git patch-id` over the
modules: F-25c4fs's part `cea4630cba3a2c9e` at `6b17f47d0` and at `d25bf04ad`; F-25c4fr's `0833191906f84c49` at `cfc758ca8` and after main was merged in. If it stops, the two log lines say which of the two acted; where neither did, it is neither's. Only if that does not settle
it does this change get a gate of its own against F-25c4fr.

**The code was read by the lead before the count** (`3aa63d65`, 23 December). Two small things went in after it, at the lead's word, before any count began:
- The step is not given while it is set aside. Three failures of one task set it aside for 1,200 ticks, and this step had not asked. No unit: it needs a world with a swap that fails; read only.
- A tool fetched to a full hotbar with the only bucket in the last slot passes over the swords and the only food, then over the swords alone (`ReadySlot.forTool`, a unit test).

A count queued before this (run 51347051843) was cancelled twice with none of its jobs begun; the one below is new.

**On one machine, not counted.** The scene first set eight health, as many as the fall takes; with that main's player lived twice in two, healed by just enough to land on 0.8. At six health, before any count: main dead 3 of 3 in both cases, the change alive 1 of 1 in both, landing unhurt.
