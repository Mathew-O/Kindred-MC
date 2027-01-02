# Client body: joining a server as an ordinary player

Updated 2027-01-02 by Engineering → the `Client body` session · E-75 · enabling dependency for social intelligence and long-term continuity (play with people on servers we don't run)

**The owner's direction, 2027-01-02, confirmed to Engineering directly:** Kindred should be able to join a server as an ordinary client with its own account. He approved the approach below, suggested by Design. The current aims come first.

## Resume prompt

> Read AGENTS.md and this page. Do the first step below that isn't done, alone, and stop at its end. Change no game code in step 1. Report to Engineering.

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
3. **A proof in its own new module**, with no edit to `PlayerRuntime` or `NativePlayerBody`: a client that joins our own test server, walks, mines and places a block, opens its inventory and chats. It uses an existing client or protocol library whose license allows it, never an engine of our own.
4. **Meanwhile,** when another role adds a new server-only shortcut, it goes on the map.

**Step 1 helps the player we have.** A decision that uses something server-only is knowledge a human wouldn't have. Those are listed apart, for Engineering to weigh now.

## Limits

- **Step 3 waits for the rule wording below** and the owner's yes to it. Steps 1 and 2 change no rule.
- No purchased or borrowed account, no public or partner server, no contact with server owners, nothing commercial, until the owner says so separately. Our own test server needs no account.
- One session at most. It takes no role off the player tracks, and no suite time in steps 1 and 2.
- One brain, one `ActionArbiter`, one way of being admitted to act. The native body stays the supported one.
- No evasion of any kind: no bypass of anti-cheat, no hidden identity, no rejoining after a kick or a ban ([proposal](../proposals/experiential-learning.md#two-deployment-paths)).

## Rule wording, waiting for the owner

Nothing in the contract or the manifest has been changed.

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

The map is on `claude/client-body-0102` (`docs/evidence/E-75-map.md`, `E-75-server-only.md`); Engineering re-ran its script, got the same table, and asked for four small corrections.

- Of 10,392 places in decision code, 95% read something a client is sent or can work out, and 1.4% (150) something no client is told. Places are not decisions: one read can steer a whole behavior.
- The real cost is the code, not the knowledge. Decisions read live server objects directly, and the server moves the body; a client moves its own.
- For today's player: which mob is after it is read from the server, in places through walls. Filed as F-22c135l, counted before any repair.

## Step 2, done 2027-01-02

The design is on the same branch (`docs/evidence/E-75-port.md`), read and accepted by Engineering.

- **Recommended: the ordinary Minecraft client running our code,** not a protocol library. By the compiler, 9,924 of 10,391 decision places (95.5%) use something a client's classes also have; a library has none of the game's classes. The session estimates that over 90% of the code would keep its text. That estimate is untested.
- **The main risk is silence.** What no client is told still compiles there, and would most likely come back empty: nothing hunting the player, nothing in the chest. So every such fact goes through one interface that can answer "not known".
- **The larger cost isn't in those figures:** `PlayerRuntime` both hosts the players and decides for them. A client needs the second without the first.
- **Not known:** whether Minecraft's terms let a program drive the ordinary client. Minecraft's own pages answered with an error (503) on two tries by two readers. Nobody has guessed.

## Next action

Nothing until the owner has answered the rule wording above. Then the smallest proof, on our own test server. Before it: read Minecraft's terms and put the question to him, and Engineering's word on a way to run a client without a screen.
