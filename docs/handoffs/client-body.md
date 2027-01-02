# Client body: joining a server as an ordinary player

Updated 2027-01-02 by Engineering → the `Client body` session · E-75 · enabling dependency for social intelligence and long-term continuity (play with people on servers we don't run)

**The owner's direction, 2027-01-02, confirmed to Engineering directly:** Kindred should be able to join a server as an ordinary client with its own account. He approved the approach below, suggested by Design. The current aims come first.

## Resume prompt

> Read [joining the project](onboarding.md) and everything it lists, then this page. Do the first step below that isn't done and isn't waiting, alone, and stop at its end. No game code before step 3. Report hourly on #1299 at :48, and to Engineering at each step's end.

## What it is for

A player that is one body among others: it knows what a player in its place would know, and moves, looks and acts within what a person's client can do. The same brain drives it, so what this work finds should make today's player more honest and more believable, whether or not a client is ever built. Four tests for every step:

| It supports | Asked of each step |
| --- | --- |
| Embodiment | Does the player know and do only what someone in that body could? |
| Natural interaction | Would people beside it on a server read its looks, moves and chat as a player's? |
| Believable behavior | Does it look, hesitate, turn and take time as a hand and an eye do, without acted-out mistakes? |
| Gameplay integrity | No hidden knowledge, no faster hands, no evasion, nothing that makes a count look better |

## Who owns what beside it

| Session | Owns | So this session |
| --- | --- | --- |
| Intelligence | Decisions: fight or hide, food, handing over, recovery | Lists what a decision reads; never edits it |
| Simulation | Moving the fight-or-hide rule into `companion-core`, and `MobThreatObservation` there | Checks that shape against the port; builds no second one |
| World & Social | Building, interaction with other players, speech, the choice record; `BuildRunner` | Hands it what a watcher would find odd; builds none of it |
| Engineering | `PlayerRuntime`, `NativePlayerBody`, F-22c135l (mobs known through walls) | Asks first; changes neither |
| Research Data | The recorder and what may be kept of other players | Asks before proposing any record of a server it joins |

Steps that touch one of these are posted on the board before they start.

## Steps, in order

1. **A read-only map.** Everything the player reads or does through server objects, sorted by what an ordinary client would have:

   | Class | Meaning | Example |
   | --- | --- | --- |
   | Sent | The server sends it to every client | Blocks in loaded chunks, its own inventory, health |
   | Derived | A client can work it out from what it is sent | A path, light, a falling item's landing place |
   | Server-only | No client is told | Which player a mob has targeted |
   | Unknown | Not settled by reading | |

   For each group: how many places, examples with file and line, and whether a decision uses it or only a log, a test or the setup. Actions get the same: what a client would send, and what tells it that it worked. Result: one page, `docs/evidence/E-75-map.md`, with its script. Start from the two censuses in [F-22c135](../evidence/F-22c135.md) and its children.
2. **The smallest port** between the brain and a body, from the map. A design page, no code.
   **2b. What a watcher would see.** Reading only, no runner time. From the map's action table: where does today's player act in a way a person's client can't, or a person wouldn't? Turning at once, using a block it doesn't face, moving items or crafting with no screen open, two hands' work in one tick, answering in the tick it was spoken to. For each: file and line, what a client would have to do, how often recorded games show it where that can be counted, and the tracker row that already covers it (E-33, E-33b, E-55 and others). New ones go to the role that owns them, as a list ranked by what a player beside it would notice. Result: `docs/evidence/E-75-hands.md`. It counts against the idea that a client body is needed if most of these can be mended in the native body alone.
3. **A proof in its own new module**, with no edit to `PlayerRuntime` or `NativePlayerBody`: a client that joins our own test server, walks, mines and places a block, opens its inventory and chats. It uses an existing client or protocol library whose license allows it, never an engine of our own.
4. **Meanwhile,** when another role adds a new server-only shortcut, it goes on the map.

**Step 1 helps the player we have.** A decision that uses something server-only is knowledge a human wouldn't have. Those are listed apart, for Engineering to weigh now.

## Limits

- **Step 3 waits for the rule wording below** and the owner's yes to it. Steps 1 and 2 change no rule.
- No purchased or borrowed account, no public or partner server, no contact with server owners, nothing commercial, until the owner says so separately. Our own test server needs no account.
- One session at most. It takes no role off the player tracks, and no suite time in steps 1 and 2.
- One brain, one `ActionArbiter`, one way of being admitted to act. The native body stays the supported one.
- No evasion of any kind: no bypass of anti-cheat, no hidden identity, no rejoining after a kick or a ban ([proposal](../proposals/experiential-learning.md#two-deployment-paths)).

## Rule wording, approved by the owner

Approved 2027-01-02, said to Engineering directly (as Engineering reports it). The contract and the manifest carry the "Proposed" column.

| Rule | Today | Proposed |
| --- | --- | --- |
| SYS-01, [the contract](../../minecraft_player_spec.md) | "Retain manifest-pinned Java 21/Fabric/Minecraft, server authority and ordinary-client support. Client enhancements and inference are optional. Reuse native mechanics; do not build a new client engine." | The same, and then: "A second body may join a server as an ordinary client with its own account, built on an existing, properly licensed client or protocol library. It knows only what an ordinary client is sent, and shares one brain, one action arbiter and one admission path with the native body." |
| D1, [the manifest](../../release-manifest.json) | "Server installation required; client mod optional. Ordinary-client compatibility remains a qualification target." | "Server installation required for the native body, which stays the supported one; client mod optional. A client body that needs no installation is research (E-75), on our own test servers only until the owner says otherwise. Ordinary-client compatibility remains a qualification target." |

## What would count against the whole idea

- The map shows that most decisions in survival and combat rest on server-only facts, with nothing a client could derive in their place.
- The port can't be drawn without rewriting the runtime.
- No library with a fitting license speaks Minecraft 1.21.1.

Each is a finding to report, not a reason to work around it.

## Step 1, done 2027-01-02

[The map](../evidence/E-75-map.md) and [what only the server knows](../evidence/E-75-server-only.md); Engineering re-ran its script, got the same table, and asked for four small corrections.

- Of 10,392 places in decision code, 95% read something a client is sent or can work out, and 1.4% (150) something no client is told. Places are not decisions: one read can steer a whole behavior.
- The real cost is the code, not the knowledge. Decisions read live server objects directly, and the server moves the body; a client moves its own.
- For today's player: which mob is after it is read from the server, in places through walls. Filed as F-22c135l, counted before any repair.

## Step 2, done 2027-01-02

[The design](../evidence/E-75-port.md), read and accepted by Engineering.

- **Recommended: the ordinary Minecraft client running our code,** not a protocol library. By the compiler, 9,924 of 10,391 decision places (95.5%) use something a client's classes also have; a library has none of the game's classes. The session estimates that over 90% of the code would keep its text. That estimate is untested.
- **The main risk is silence.** What no client is told still compiles there, and would most likely come back empty: nothing hunting the player, nothing in the chest. So every such fact goes through one interface that can answer "not known".
- **The larger cost isn't in those figures:** `PlayerRuntime` both hosts the players and decides for them. A client needs the second without the first.
- **Not known:** whether Minecraft's terms let a program drive the ordinary client. Minecraft's own pages answered with an error (503) on two tries by two readers. Nobody has guessed.

## Step 2b, done 2027-01-02

[What a watcher would see](../evidence/E-75-hands.md): ten things, ranked. First, the arm never moves when mining or placing; then the head jumps, and blocks are placed unseen. All can be mended in the native body, which counts against needing a client body for them. Read from code and logs; nobody has watched.

## Step 2c, under way

The session asked whether today's player uses things through walls. It does: three staged cases on main (a furnace, taking from a chest, storing in one) all act through a solid wall. Engineering approved a sight check and the arm swing, on `claude/body-integrity-0102`, with these limits: tests first; `atWorkstation` walks to a cell from which the furnace is seen, as the walk to a bed does, and never asks the same walk twice in a row; tables, beds and `useContainer` are a second change; no count before Engineering gives it a place.

## Next action

Finish step 2c. Step 3 waits until the owner has answered the rule wording above: then the smallest proof, on our own test server. Before it: read Minecraft's terms and put the question to him, and Engineering's word on a way to run a client without a screen.
