# E-75 step 1 — what a client body would have, and what only the server has

Date: 2027-01-02. Read at main `c8967efe`, `companion-server-adapter/src/main`. Reading only: no game code changed, nothing run in Minecraft.
Handoff: `docs/handoffs/client-body.md`. Separate list: [E-75-server-only.md](E-75-server-only.md).

## Answer

- **Most of what a player's decisions read, a client has.** Of 10,391 places in decision code, 8,019 are sent (77%) and 1,835 derived (18%).
- **152 read what no client is told** (1.5%). 123 more are not settled (1.2%). The other 262 are actions and direct writes.
- **The server-only places are few but some matter.** Which mob is after the player (44). Furnace and chest contents with no screen open (80 rows). The fire time left.
- **The bigger cost is not knowledge.** The decision code reads live server objects directly. The two classes `ServerPlayerEntity` and `ServerWorld` are named 1,760 times in 110 files.
- **A client body must also move itself.** Today the server computes the body's movement, swimming and collisions. A client computes its own.
- **Not examined:** whether a library with a fitting license speaks 1.21.1. That is not a reading of our code.

## What the classes mean

- **Sent:** the server sends it to a client. This is not "a human sees it". A client receives whole chunks, ore behind stone included. Sight is a separate question (F-22c135).
- **Derived:** a client can work it out from what it is sent.
- **Server-only:** no client is told.
- **Unknown:** reading did not settle it. Mostly whether a thing is near enough for the server to send it.

## The counts

A place is one call, method reference or game field read in the source. One line can hold several.

| Class | Decision | Log | Test or setup | Server feature | Old mob body | All |
| --- | --- | --- | --- | --- | --- | --- |
| Sent | 8,019 | 972 | 121 | 693 | 66 | 9,871 |
| Derived | 1,835 | 84 | 18 | 96 | 24 | 2,057 |
| Server-only | 152 | 19 | 7 | 15 | 0 | 193 |
| Unknown | 123 | 1 | 7 | 30 | 8 | 169 |
| Action | 204 | 0 | 0 | 29 | 13 | 246 |
| Direct write | 58 | 0 | 2 | 83 | 8 | 151 |
| All | 10,391 | 1,076 | 155 | 946 | 119 | 12,687 |

- **Server feature:** code for matches, builder mode, menus, commands, factions and the client mod's screens. It is not the player choosing.
- **Decision** is the default. It includes checks of whether an action worked.

## Examples

Paths are under `companion-server-adapter/src/main/java/dev/kindred/fabric/`.

| Class | Read | Example | Used by |
| --- | --- | --- | --- |
| Sent | block states | `BuildRunner.java:186` | decision |
| Sent | own inventory | `BuildRunner.java:201` | decision |
| Sent | another entity's position | `BuildRunner.java:252` | decision |
| Derived | server tick, as its own clock | `ChatIntents.java:57` | decision |
| Derived | line of sight | `BuildRunner.java:994` | decision |
| Derived | on the ground | `BuildRunner.java:509` | decision |
| Server-only | a mob's target | `NativeFightAction.java:691` | decision |
| Server-only | furnace stacks, no screen open | `PortalRunCampaign.java:7152` | decision |
| Server-only | server tick length | `PlayerRuntime.java:4348` | log |
| Unknown | an entity by its ID, any distance | `BuildRunner.java:1090` | decision |
| Unknown | another player's position | `ChatIntents.java:133` | decision |

Unknown in decision code: 71 entity lookups by ID, 40 reads of another player, 7 containers, 3 ender chest, 2 other dimension.

## Actions

Sorted by reading `NativePlayerBody.java`. Most actions already go through the server method that handles a client's packet.

| Action | Today (line) | A client sends | What tells it that it worked |
| --- | --- | --- | --- |
| Walk, jump, sneak, sprint | input set, server moves it (3231–3233) | its own position and input, each tick | nothing, unless the server corrects its position |
| Swim, dive | the same, plus a downward push written to velocity (3232) | its own position | the same |
| Look | yaw and pitch set (645) | rotation | nothing |
| Select a hotbar slot | `selectedSlot` written (973) | held-slot change | nothing |
| Mine | `processBlockBreakingAction` (2147) | start, stop or abort digging | block update and the server's acknowledgement; it times the dig itself |
| Place, use on a block | `interactBlock` (1953) | use-on-block | block and inventory updates |
| Use an item, eat | `interactItem` (853) | use-item | hunger, inventory and entity state updates |
| Attack | `attack`, `swingHand` (978) | interact-entity, swing | damage event, health, knockback |
| Craft | screen opened directly (1376), grid filled with `setStack` (1332, 1396) | use the table, then slot clicks or a recipe request | open-screen and slot updates |
| Containers | looting clicks slots (2338); take, reorder and furnace load move stacks directly (2269, 2999, 1836–1878) | open, click slots, close | screen contents and slot updates |
| Sleep | `trySleep`, then `setSpawnPoint` (2092–2094) | use the bed | sleeping state, spawn message |
| Respawn, leave the End | `respawnPlayer` (440, 1067) | a respawn request | respawn packet |
| Portals | the server moves a player who stands in one | stand in it | respawn packet with the new dimension |
| Toss to a player | drop, then the item's velocity is set to reach them (3033) | look, then drop | the item entity appears; a client cannot set its flight |
| Chat | `sendMessage`, `broadcast` | chat | the message comes back |

Direct writes a client cannot do: the container moves above, the aimed toss, and the dive push.

## What would count against the idea

The handoff names three. Here is where the map leaves each.

1. **"Most decisions in survival and combat rest on server-only facts."** No. It is 1.5% of places. A count of places is not a count of decisions: one `getTarget` filter can gate a whole behavior. Combat and shelter lean on it. A client has clues (an angry or attacking pose, a drawn bow, a creeper's fuse, damage taken), not the fact. Fights would likely get worse. How much is not known without a trial.
2. **"The port can't be drawn without rewriting the runtime."** Not settled, and this is the real risk. 10,391 decision places sit on server objects. Three files hold 60% of them: `PlayerRuntime`, `PortalRunCampaign`, `NativePlayerBody`. A small port of data snapshots means changing most of these places. A cheaper way may exist: many calls are on types that a client's world and player share with the server's. Reading did not settle how many.
3. **"No library with a fitting license speaks 1.21.1."** Not examined.

**A suggestion for step 2.** Compare two bodies before drawing a port: a protocol library, and the ordinary Minecraft client running our code. A protocol library may leave us to write physics and digging times, which SYS-01 rules out. The real client already has them. Its license terms need the owner.

## Method and its check

- `E-75-scripts/Calls.java` parses the sources with the Java compiler, with no Minecraft classes. It lists 74,000 calls with the receiver's declared type where the source says it.
- `classify.py` keeps calls on game objects and sorts them by method name. `overrides.tsv` holds the places settled by reading. `sites.tsv` is the full table.
- Run: `java Calls.java <repo> > calls.tsv`, then `python3 classify.py calls.tsv overrides.tsv sites.tsv`.

**Corrected after review.** A mob's own pathfinder (`PlayerRuntime:4793`) and who threw a dropped item are server-only, not derived or sent. A drop's age is derived only if the client saw it fall. Four `getTarget` places only write a line.

**Limits.** Names are sorted by one rule each. A receiver with no declared type is judged by its name. A server object reached only through our own helper is counted at the helper. Block reads count as sent even if the chunk is beyond a client's view distance. "Decision" or "server feature" is judged from file and method names.

**Check of the sorting** (`sample.py sites.tsv <seed>` on the table of commit `690917a2`, each place read again by hand):

| Draw | Seed | Wrong | What was wrong |
| --- | --- | --- | --- |
| 1 | 750102 | 4 of 30 | host, match and command code counted as the player's decisions; one of them was also not a read |
| 2, after the fix | 750203 | 2 of 30 | a command's argument parser counted as a position read; the list of a dimension's players counted as sent |

- The two errors of draw 2 are left in the table: 30 argument-parser rows (none in decision code) and 17 `getPlayers` rows (14 in decision code).
- Sent and derived fill 94% of the table, so a random draw says little about the rare classes. A third draw took only decision places marked server-only or unknown (seed 750304): 3 of 30 wrong. An admission check and a builder restore are not decisions. A chest's size follows from its block, so the 13 `size` rows are too strict.
