# E-75 step 2 — which client body, and how much of today's code it keeps

Date: 2027-01-02. Design only: no game code changed. Code read at main `c8967efe`. Step 1: [E-75-map.md](E-75-map.md).

## Answer

- **Use the ordinary Minecraft client running our code.** The proof still waits for the owner's yes to the rule wording, and to the license question below.
- **9,924 of 10,391 decision places (95.5%) use members that a client's classes also have.** 276 use a server member with a plain stand-in. 179 (1.7%) use something only the server has. 12 did not resolve to a game member.
- **"Has the member" is not "has the value".** All 152 server-only places of step 1 compile on a client. No client is told a mob's target, so I expect `getTarget` there to answer nothing, with no error. This is the main risk.
- **A protocol library keeps far less.** The libraries have their own types, not the game's classes, so every file that uses those changes.

## The number

Resolved by the Java compiler against the mapped 1.21.1 classes (`E-75-scripts/Resolve.java`, `share.py`). 0 compile errors.
"Shared" means a class outside `net.minecraft.server` declares the member, or declares what a server class overrides.

| By the compiler \ by step 1 | Sent | Derived | Server-only | Unknown | Action | Direct write | All |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Shared | 7,957 | 1,535 | 152 | 53 | 176 | 51 | 9,924 |
| Server, plain stand-in | 0 | 276 | 0 | 0 | 0 | 0 | 276 |
| Server only | 54 | 21 | 0 | 69 | 28 | 7 | 179 |
| No game member | 8 | 3 | 0 | 1 | 0 | 0 | 12 |

- **Stand-ins:** `getServerWorld` (the client's world) and the server's tick count (its own count).
- **Server only, most used:** entity by ID on the server world (66), a player by ID (33), block interaction (15), the bed's position (13), the player list (10). Each has a client form or drops out, but each needs an edit.
- **Step 1 said sent or derived for 75 of the server-only places.** The client is told the fact, by another route.
- **The 12 unresolved** (`getName`, `isIgnited`, `matches`, `isEmpty`) are step 1 counting a call that is not on a game class.

## The two routes

| | Ordinary client with our code | Protocol library |
| --- | --- | --- |
| What it gives | world, entities, own inventory, movement, collisions, digging, screens, the game's own packets | a connection and packets; some libraries add world, movement and windows (claims not checked) |
| Movement and collisions | the client's | none in MCProtocolLib; others ship their own, fidelity to 1.21.1 unproven |
| Digging times | the client's | write or trust the library's (not checked) |
| Screens and slot clicks | the client's | write, or the library's window code (not checked) |
| Reconnecting | we write it; never after a kick or a ban | the same |
| Where the brain runs | inside the client, on its thread | beside it: same Java process (MCProtocolLib) or another language |
| Cost per player | a whole client: memory, and a display or a headless launcher | small |
| SYS-01 "do not build a client engine" | kept | at risk wherever the library falls short |

## Candidates

Public pages read on 2027-01-02. Nothing downloaded or run. "Not stated" means the page did not say.

| Candidate | 1.21.1 | License | Maintained |
| --- | --- | --- | --- |
| [MCProtocolLib](https://github.com/GeyserMC/MCProtocolLib) (Java) | no 1.21.1 tag; a [1.21-1 tag](https://github.com/GeyserMC/MCProtocolLib/tags) of 2024-10-30. Not confirmed to work with 1.21.1 | [MIT](https://github.com/GeyserMC/MCProtocolLib/blob/master/LICENSE.txt) | yes, 2026-12-29, for newer versions |
| [mineflayer](https://github.com/PrismarineJS/mineflayer) (Node 22) | [listed as tested](https://raw.githubusercontent.com/PrismarineJS/mineflayer/master/lib/version.js) | [MIT](https://github.com/PrismarineJS/mineflayer/blob/master/LICENSE) | yes, release 4.39.1, 2026-12-13 |
| [azalea](https://github.com/azalea-rs/azalea/tree/1.21.1) (Rust) | a `1.21.1` branch says supported | [MIT](https://raw.githubusercontent.com/azalea-rs/azalea/main/LICENSE.md) | main targets newer; the branch's date not stated |
| [HeadlessMc](https://github.com/headlesshq/headlessmc) (launcher for the real client without a window) | not stated | [MIT](https://raw.githubusercontent.com/headlesshq/headlessmc/main/LICENSE) | dates not stated |
| The ordinary client | it is 1.21.1; our build already compiles against it | **unclear, for the owner** | pinned by us |

- **For the owner:** may an automated program drive the ordinary client, on our own test server now and on others later? The [EULA](https://www.minecraft.net/en-us/eula) and [usage guidelines](https://www.minecraft.net/en-us/usage-guidelines) could not be read today (HTTP 503). The proposal's summary of them is in [experiential-learning.md](../proposals/experiential-learning.md).
- A library that logs into Minecraft raises the same question for the account.

## The port

Three parts. The brain in `companion-core` does not change.

1. **The game's shared classes** (`PlayerEntity`, `World`, `Entity`, `ItemStack`, block states). Decision code takes these instead of the server's types.
2. **Facts:** one interface for what the server knows and a client must work out or remember. The [13 kinds on step 1's list](E-75-server-only.md): who is after me, what a chest or furnace holds, fire time left, a teammate's items, and so on. The native body answers from the server. A client body answers from what it saw, or says it does not know.
3. **Actions:** one interface for what `NativePlayerBody` does on the server today. One `ActionArbiter` and one admission path stay.

Part 2 helps today's player too: it is where a hidden read can be replaced, one at a time.

## How much stays unchanged

Main code is 166,097 lines. `companion-core`, `scheduler`, `persistence` and `model` (58,576) use no Minecraft.

| Route | Keeps its text | Basis |
| --- | --- | --- |
| Ordinary client | **over 90%, my estimate** | 3,990 lines (2.4%) name a server type or server member. Not tested by retyping |
| Protocol library | about 38% | 58,576 plus the 4,407 lines of adapter files that use no Minecraft |

The estimate leaves out the hard part. `PlayerRuntime` (24,881 lines; 780 such lines) mixes hosting many players with deciding. A client body needs the deciding without the hosting. Splitting it is real work, and the line count does not show it. `PortalRunCampaign` has 422 such lines, `NativePlayerBody` 184.

## The strongest argument against

**It compiles and then lies.** On a client I expect `getTarget` to return nothing and an unopened chest to look empty. Rules would run and conclude that nothing is after the player. A protocol library would force us to face every fact, because nothing would compile. Part 2 of the port answers this only if every server-only read goes through it, and step 1's table is found by method name and could have missed some.

Also against: a whole client per player is heavy, and the license question could rule it out.

## The smallest proof

In a new module, with no edit to `PlayerRuntime` or `NativePlayerBody`, on our own test server only:

1. A client mod joins, walks to a point, mines one block, places it, opens its inventory, sends one chat line, and leaves.
2. In the same run it reads 20 members from step 1's server-only and unknown rows on the client's objects, and logs each beside the server's answer.

Part 1 tests that the route works. Part 2 measures the silent-wrong-value risk.

**Results that would count against this route:** the client cannot run without a display on our runners; part 1 needs server help; or part 2 shows wrong values in rows step 1 filed as sent.
**Open:** how to run a client without a window (a virtual display or HeadlessMc) would be a new tool. It needs Engineering's word first.

## Not checked

- What the client really holds for each shared member. The compiler only says the member exists.
- The libraries' movement, digging and window code.
- Whether HeadlessMc runs 1.21.1 with Fabric.
- The memory and processor cost of one client.
