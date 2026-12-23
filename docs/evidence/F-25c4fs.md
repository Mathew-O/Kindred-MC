# F-25c4fs — Its water bucket is on the hotbar, not in the bag, where a fall can be broken with it

Date: 2026-12-23
Agent / branch: filed by Claude, CI SPEED (claude/ci-speed-1223-hotbar-slots), at the lead's word; unclaimed
Status: open (a count from recordings; no code)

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

**A rule to start from:** outside the Nether, a water bucket in the bag goes to the hotbar when a slot is free by F-25c4fr's choice, habit or
no habit; and those two rules pass over the only one there.
