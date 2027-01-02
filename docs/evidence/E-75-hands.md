# E-75 step 2b: what a watcher would see

2027-01-02. Code read on main `c8967efe`. No runner time was used and no game code changed.

**Question.** Where does today's native player act in a way a person's client can't, or a person wouldn't, and would a client body be needed to mend it?

**Answer.** Most of the gap is visible: no arm movement when mining or placing, a head that jumps from one direction to another, and furnaces, crafting and some chest moves done without looking. Every item below can be mended in the native body. None of them is a reason to build a client body. A client program would not mend them by itself either, because a program can turn in one step and click in one tick unless something stops it.

## Ranked by what a player beside it would notice

The order is my judgement. Nobody has watched for these in an ordinary client. "Breaks", "places" and so on are counts from the games described under [Counts](#counts).

Paths are in `companion-server-adapter/src/main/java/dev/kindred/fabric/`; `Body` is `NativePlayerBody.java`.

| # | What a watcher sees | Where | What a client does | In the games | Tracker row |
| --- | --- | --- | --- | --- | --- |
| 1 | **Blocks crack and appear with no arm movement.** | `Body` `mine` (2136), `afterTick` (3286), `placeBlock` (1882, 1913): no `swingHand`. The only calls to it in the game code are for hits and other uses. | Swings while it mines and when it places, and tells the server so. | 21,744 breaks, 1,781 places | none found |
| 2 | **The head jumps.** To a block, a mob, a portal frame or a chest in one tick, and the hit or use happens in that same tick. | `Body.face` (2965, 19 callers), `faceBlock` (3183), `look` (2771), `attack` (1016), `move` (632, used by fights). `walk` (695) does ease. | Nothing in the game stops a program doing the same. A hand on a mouse cannot. | 942 attacks, 100 fights, and the breaks above (`NativeBreakAction` 126, 340 face the block first) | E-33b names breaking and placing. It does not name hits, uses or fight movement. |
| 3 | **Places a block without looking at it.** A crafting table, a wall or a pillar goes down while it looks elsewhere. | `PortalRunCampaign` 17928–17948 passes a side and a slot, no look; `Body.placeBlock` turns only when a look is given (1949). It prefers a face in sight, and uses an unseen one if there is none (`SeenFaces.choose`). `NativePillarAction` gives no look. Bridge, stair and build steps do look. | Clicks what the crosshair is on, so it must look first, at a face it can see. | 1,781 places, 65 pillar steps | E-33b |
| 4 | **Spins half round and throws things behind it**, in one tick. | `Body.discard` (3056–3068): yaw + 180, pitch 0, drop. | Turns, then presses drop. | 338 | none found |
| 5 | **Furnace used from where it stands**: no look, no hand, nothing opened. | `Body.smelt` (1819–1878) moves the stacks into and out of the block; distance check only, no sight check. | Looks at the furnace, opens it, clicks, closes. It cannot through a wall. | 503 (119 loads, 384 takes) | none found |
| 6 | **Things leave or enter a chest that never opens**: the lid stays shut, no sound. | `Body.takeFromContainer` (2261–2284) and `applyChestMove` (2980): distance check only. `useContainer` (2305) looks, clicks, swings and opens the screen, but tests distance only too. | Opens the chest. It cannot through a wall. | 0 takes in these games; chest sorting not counted | none found |
| 7 | **Crafts without a glance at the table**, and the whole recipe takes one tick. | `Body.craft3x3Internal` (1358–1421): opens the screen, sets the grid slots directly, takes the result and closes. `craft2x2Internal` (1313) likewise. | Looks at the table, opens it, places ingredients click by click, and cannot walk meanwhile. | 900 | none found |
| 8 | **Stares ahead while walking; head and body never apart.** | `walk` (713) and `move` (645–646) set head yaw to body yaw. Looking about runs only in the wait (E-33a). | A person looks around. | not countable | E-33b, E-33c |
| 9 | **Two players say the same thing at once**, such as both claiming the portal obsidian. | Team lines in chat. Replies to people already wait 250–2,000 ms by length (`SpeechTiming`). | A person reads the other's line first. | 11 of 83 chat lines repeat another player's line within the same second of the log | E-55 (typing pace) is nearest |
| 10 | **Gets into bed, or works a block, without looking.** | `Body.sleepInBed` (2079–2094) calls `trySleep` directly; `tillBlock`, `plantCrop`, `ignitePortal` send the click with no turn. | Looks, then clicks. | 8 sleeps, 3 portal lightings | E-33b covers placing only |

Also seen in code and left out of the ranking: `tossTowardPlayer` (3026–3034) sets the thrown item's speed toward the taker without turning the player, so the item can leave sideways.

## What is already done well

- An ordinary hit keeps a client's reach and needs sight (`Body.attack`, 1004–1005).
- Mining needs reach and a line to some part of the block (`canMine`, 3142).
- `walk` eases the turn, at most 45 degrees a tick.
- Loot and the base-chest store look, click, swing and open the chest (`useContainer`). **Corrected 2027-01-02:** they test no sight, and a probe stored into a chest through a wall. Table crafting and sleeping work through a wall too. [E-75a](https://github.com/Mathew-O/Kindred-MC/blob/claude/body-integrity-0102/docs/evidence/E-75a.md) has the probes and the fixes made since.
- Chat is not answered in the tick it was heard.

## Counts

Run 53278645911 (branch `claude/choice-record-0102`, `f360176c`): five seeds (467708886, 565130020, 678742818, 1670451435, 1990709197), three players each, goal `dragon`, 72,000 ticks: 15 players, one game hour each. Counts are `native_*` lines marked COMPLETED in the five console logs. These artifacts expire; the numbers are kept here.

Limits:
- The logs carry wall time, and the server ran at 80–125 ticks a second, so nothing about spacing in ticks is measured from them.
- No recording I found keeps head angles finely enough to count jumps. The one view artifact I read samples too coarsely (every 20 ticks in its profile).
- The runs are one goal on one build. Building, farming and trading hardly appear.

Not checked: whether a shield raised and a hit in the same tick, or a hotbar change and a use in the same tick, differ from what a client can send.

## Against the E-33b and E-55 design

Both are open and unbuilt; [the proposal](../proposals/organic.md) is a design, so no row above settles an item.

- **E-33b** plans an eased turn before a break or placement, with the head arriving "a few ticks before the hand swings". On those two paths there is no swing today (item 1), so its acceptance check needs the swing added first. Its head-apart and glance work covers item 8. It does not name hits, other uses or fight movement (item 2).
- **E-55** plans a typing pace of about 60–80 ms a character, up to about six seconds. Today's is 32 ms, up to two (`SpeechTiming`). That would change when replies land (item 9), not whether two players say the same thing. It also says a hotbar swap can land in the same tick as the use, which this page did not check.
- Neither covers the arm swing, the throw-away turn, or furnace, chest and crafting use (items 1, 4–7).

## Who would take these

| Items | Owner |
| --- | --- |
| 1–7, 10 (`NativePlayerBody`) | Engineering |
| 8 | Whoever holds E-33b and E-33c |
| 9 | World & Social |
| Integrity part of 5 and 6 (use through a wall) | Engineering; it is a rule matter, not only a look |

A suggested order, smallest first: the arm swing (item 1); a sight check on the furnace and chest paths (5, 6); one "look, then act" step inside the body that every use goes through (2, 3, 4, 10); then screens and pacing (5, 6, 7), which cost game time and need their own measurement.

**What would count against this page:** a person watching an ordinary client does not notice items 1–3, or one of them cannot be mended without a client.

## Simulation's threat record and the port

`MobThreatObservation` is already in `companion-core`, and `NativeTacticalObserver` (104–160) fills it from mobs in sight with a believed health, not the server's number. From my knowledge of vanilla, not verified here, every field can be filled on a client: armour, toughness and a creeper's fuse are sent to it, and health is believed in the same way. The port in [E-75-port.md](E-75-port.md) should use this record as its threat facts and add no second one.
