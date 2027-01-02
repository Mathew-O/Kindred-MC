# E-75 — decisions that use something no client is told

Read at main `c8967efe`; the rows for walking, dropped kit and the sight walk were added at main `a6f234fbe`. **Ordered by how much play leans on each**, most first. The order is a judgment from where each is read, not a measurement of how often; the third column says why. `#` keeps each row's earlier number, which other pages cite. Nothing is repaired here.
Paths are under `companion-server-adapter/src/main/java/dev/kindred/fabric/`. A human has none of these either, so each matters to today's player too.

| # | What it knows | Where | What it decides | What a client could use | Play leans on it |
| --- | --- | --- | --- | --- | --- |
| W | Loaded ground it has never seen | `NativeNavigator.find`, used by walking in 12 classes | which way it walks, and that there is a way | the chunks it is sent: a client does hold unseen blocks within its view distance, so this is past what a person sees more than past what a client is told. Beyond that distance, nothing | every walk |
| 1 | Which mob is after it (`getTarget`, 44 decision places; sight and range in [E-75-targets.md](E-75-targets.md)) | `PortalRunCampaign` (31, e.g. 4312, 16413, 19960), `LowRoofStand` (8), `NativeFightAction` (665, 691, 768, 1385), `PlayerRuntime` (4786, 8141), `SeaWayOut:375`, `Threats:66`, `NativeWaitSkill:102` | fight, flee, shelter, eat, which neutral mobs are a threat | a guess from pose (attacking, angry, bow drawn, fuse), where the mob walks and looks, and who hit it. No exact answer | every fight and flight; 44 decision places |
| 3 | Furnace stacks with no screen open | `PortalRunCampaign` 6965–7392 and 12730–12806, `PlayerRuntime:5550`, `RoamingEdits:274`; brewing stands, `PlayerRuntime:18268, 18361` | iron, food and fuel counts; whether to wait, collect or take the furnace | what it put in, the lit state, elapsed time; open it to check | the whole iron and brewing chain |
| 5 | Direct container moves read the stacks first | `NativePlayerBody` 1693, 1834–1866, 2269, 2991; `NativeTakeAction:200`, `NativeChestOrganizeAction:113`, `FurnaceEvidence`, `ChestEvidence` | what to move and whether it was conserved | open the screen: then all of it is sent | every move into or out of a container |
| 4 | Chest contents with no screen open | `PlayerRuntime` 8286 (food at home), 17676 (stored count), 8490 (free slots); `BuildRunner:1073` (within 64 blocks), `:1259` | whether to go for food or materials, whether a cell is someone's | its memory from the last time it opened the chest | food and materials runs, building |
| 10 | Spawn protection and build permission (`canPlayerModifyAt`) | `NativePlayerBody:3118, 3145`, `PortalRunCampaign:8963`, `RoamingEdits:254` | where it may dig | try once, remember the refusal | every dig, though it refuses only on protected land |
| 8 | Animals' breeding age and love state | `NativeFeedAction:64, 77`, `RanchRunner:258` | which animal to feed | the baby flag, heart particles, whether the food was taken | every ranch round |
| D | Whether a mob has its dropped kit in sight, at any distance in a box round the drop site | `PortalRunCampaign:7151` (`watched`), asked at 7111, 21042, 21563 | whether to go back for the drop | which mobs it can see itself, and where they look. Intelligence is taking it out in F-25c4ip; still on `main` as read | after each mob kill that drops something |
| 2 | Fire time left (`getFireTicks`) | `PlayerRuntime:3655` | whether to eat or run for water | the on-fire flag, and its own count since it caught light | only while burning |
| 11 | Portal cooldown | `PortalRunCampaign:3260, 16418, 16494`, `StrongholdLeg:3140` | whether to stand still in a portal | its own timer since it arrived. Not settled that this matches | each portal crossing |
| S | Blocks between a standing place and a furnace or chest it cannot see from where it is | `SightWalk.stand` (E-75a, on `claude/body-integrity-0102`) | where to step to, and whether to give up | the chunks it is sent, as for walking; a person would step round and look. It does pick only a place from which the block is in sight | only when a furnace or chest is wanted and out of sight |
| 7a | Whether a mob's own pathfinder reaches it | `PlayerRuntime:4793` (`mobReachingToEat`) | whether to hold a meal back | its own path search from the mob to it: a guess | meals with a mob near |
| R1 | Which mob it sees is after it (`mob.getTarget() == player`), a further place of row 1 | `PlayerRuntime`, `huntersSeen` (F-25c4ik, #1319; not on `main` as read) | whether to walk off from it, and from which | as row 1: pose, where it looks and walks, who hit it | only with no goal and nothing to fight with |
| R2 | Whether that mob can get at it: a path search by the mob's own rules of walking, over ground the player may not have seen, and a ray from where the path ends | `PlayerRuntime`, `canGetAt` (F-25c4ik, #1319) | whether to move or stay where it is | its own path search from the mob, over the chunks it is sent: a guess, as row 7a | as R1 |
| 7b | Who threw a dropped item | `PortalRunCampaign:21178`, `NativePlayerBody:3518` | whether a drop is free to take; whom to thank for a gift | whether it saw the toss | picking up others' drops |
| 7 | Its bed block from far off or another dimension | `StrongholdLeg:303–305` | whether its respawn point still stands | memory; it learns at respawn | the End leg |
| 12 | Whether a chest was ever opened (`getLootTable`) | `Valuables:116, 121` | whether a chest is worth looting | memory of chests it opened or placed. No exact answer | chests found while exploring |
| 6 | Teammates' inventories | `PlayerRuntime:12081–12082` (`divideTheRun`) | who gets which part of the run | teammates say what they hold | team play only |
| 9 | A human's hunger | `InitiativeLane:158` | whether to offer food unasked | the person says so, or is seen failing to sprint | only with a human present |
| 13 | The world seed | `PlayerRuntime:7479` | the style of its house | its own random number. Nothing is lost | once a world |

**A drop's age** (`PortalRunCampaign:7071`) is derived only if the client saw the item fall. If it did not, nothing gives it.

**Not in this list.** Logs and server features that read server-only facts (41 places in the table). The 123 unknown decision places, above all entities found by ID at any distance: each needs a distance bound to settle.

**A note on block reads.** They count as sent, but a client is sent blocks it has never seen. Whether a decision uses only what was seen is the F-22c135 census, not this one.
