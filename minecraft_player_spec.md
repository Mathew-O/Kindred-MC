# Kindred MC AI-player product contract
Version 2.0 · 15 October 2026

**Can an autonomous player experience Minecraft the way a human would?**

[Open-ended play](docs/research.md) is the primary research objective. Study how a player chooses goals, adapts strategies, creates and cooperates over time. Give players equal capabilities and allow their experiences to shape different decisions. Humans can join, request help or administer the server. The same players participate across modes. Completion lives exclusively in [the tracker](docs/feature-spec.md).

Evaluate unassigned play separately from the required three-player survival benchmark (QUAL-03). Progress on either track cannot qualify the other.

## Product
PLY-01 AI identity, personality, observations, personal goals and team commitments are independent of administrative creator/controller access. Follow/help/wait are tasks; no Companion/Independent product selector.
PLY-02 Autonomy is normal under server policy and qualified capabilities. Human logout does not inherently cancel goals. Stop, suspension, activity limits and unavailable skills still block execution. Preserve legacy restrictions until migration.
PLY-03 First integrated milestone: one AI earns tools, food, shelter and iron, survives a night and resumes after restart without instructions for every step. Next: three sharing work/resources. Production acceptance is the multi-seed team playthrough.
PLY-04 Authenticity requires ordinary mining/tool timing, durability, hunger/saturation, recipes/fuel, damage, inventory/equipment, death/drop/recovery and dimension travel. No free gear, copied usable items, teleport progress or undiscovered-resource/structure queries.

## Game modes
MODE-01 Four core modes and an optional Factions mode share one player runtime: Co-op Survival, Manhunt, Speedrun and Builder (creative), and Factions. A mode sets rules, roles and win conditions; it never creates a second body controller, skill runner or permission path. The earned survival playthrough (PLY-03, QUAL-03) stays the production objective and the base of the survival modes.
MODE-02 Co-op Survival is a regular playthrough with natural progression paced to the humans: no running ahead of the group's milestones; a house or base, farms, a ranch with animal pens, horses, XP farms, enchanting and schematic builds from earned blocks. Bases, farms and other functional builds improve in stages, from a small start to detailed, multi-floor, functional builds; a build's needs are a queue, fetched together once what can be built is built. What a player builds it keeps whole: a broken chest replaced, what is blown up or destroyed repaired, never a ruin left behind. Farms and other functional builds use working redstone. Builds vary in shape, size and palette from world to world, never one static design repeated. Life comes first: food enough to last when hunger is low and sleep at night in its own bed, ongoing builds near the bottom. Boss fights are an optional progression set per world: off, readiness for a boss without starting one; on, working toward the bosses. Speedrun plays a random seed any% glitchless with techniques the speedrunning community accepts. Manhunt pairs runners and hunters among humans and AI players, including AI against AI, all from scratch: runners beat the game quickly but reliably while evading; hunters gear up as the game goes on and hunt the runners down. Builder runs timed creative build battles on a random theme in a generated arena with minigame-server presentation; free blocks exist in Builder only.
MODE-03 A mode may hand out an item only when the rule is announced and identical for human and AI participants, such as the hunters' tracking compass (D6). An AI player attacks a human only inside a match that human joined (D7); outside matches player attacks stay refused.
MODE-04 Schematics are bundled with the mod when their licenses allow it or supplied by users as files or single links, used within each site's terms and the creator's license with attribution kept; no bulk scraping (D8). Survival builds compute a bill of materials and gather or craft every block.
MODE-05 Factions (optional) is Co-op Survival's progression with each AI player an independent, unfriendly to the other players in the match: hidden bunkers, concealed resource farms, defences, scouting and chosen fights. Its base is a walled, castle-like compound enclosing house, farms and cattle, and its bunker a multi-level, multi-room underground settlement; each grows in five stages as its needs grow (a moat and bridge among the later), walls lined and entrances discreet. An evading player keeps itself alive at a safe distance and never leads pursuers to its base. It is a match a human joins (D7); a player outside it is never attacked, and entering another participant's base or chests follows the mode's announced rules and the server's protection, the same for everyone.

## Platform and authority
SYS-01 Retain manifest-pinned Java 21/Fabric/Minecraft, server authority and ordinary-client support. Client enhancements and inference are optional. Reuse native mechanics; do not build a new client engine. A second body may join a server as an ordinary client with its own account, built on an existing, properly licensed client or protocol library. It knows only what an ordinary client is sent, and shares one brain, one action arbiter and one admission path with the native body.
SYS-02 Minecraft world access stays in the adapter/server thread. Workers receive immutable bounded observations. SQLite/network waits never block ticks. Loaded data is not automatically observed knowledge.
SYS-03 F-25b qualifies a native server-player backend: lifecycle, tracking, navigation/input, inventory, tools, survival, combat, crafting, death, respawn and portals. Current mob presentation is a compatibility fixture, not player-mechanics parity.
AUTH-01 Identity, administrative access, team membership and body mapping are separate. Models, names and friendship cannot create authority. Administrators retain stop/suspend/remove; human requests pass access policy.
AUTH-02 Migration preserves logical/native UUIDs, items, access restrictions, stop, spent activity and provenance. Missing/conflicting bodies require reconciliation, never copied replacement inventories.
CTL-01 One arbiter and skill runner own all voluntary actions. Survival interrupts through cancellation/checkpoints. Stop revokes synchronously; replacement waits for settlement. Recheck epoch/revisions, policy, activity and claims before mutation and after async work.
DATA-01 Metadata uses the existing ordered SQLite writer; native saves own inventory. Record/verify physical side effects; uncertain outcomes block rather than replay.
DATA-02 Keep verified facts, hypotheses, plans and summaries distinct, with provenance/correction/expiry. Journal queries do not start work. Never persist API credentials as memory.

## Planning and cooperation
PLAN-01 Observe, update needs/knowledge, choose feasible work, execute, verify and revise. Urgent survival precedes commitments and leisure. Continue valid local work during inference outage. No executable task means waiting with goals retained.
PLAN-02 Use supported registry recipes, resource/fuel/workstation requirements and observed routes. Bounded local retries precede replanning. Lost gear invalidates readiness without erasing truthful achievement history.
TEAM-01 Shared projects carry dependencies, assignee, stock reservations, destinations, expiry/revisions and completion evidence. One current assignment owner; no double-spent material. Share deliberately communicated facts, not private or omniscient knowledge.
TEAM-02 Death/stop/revocation/restart settles or reconciles assignments before reassignment. Each participant retains authority and limits. Preferences bias temporary roles rather than fixed professions.
PROG-01 Production covers shelter, food, industry, gear, exploration, Nether/return, stronghold/End and Dragon completion. Physical postconditions determine milestones.
PROG-03 There is no permanent product-wide boss ban. Dragon expeditions require qualified skills/readiness and server policy. Existing restrictions and unqualified Wither/Warden/modded encounters stay blocked; personality/chat cannot authorize combat.

## Optional inference
AI-01 Local gameplay requires no API key. Optional Claude/OpenAI APIs use operator keys; default provider is absent. Prefer free/open-source components. No Jev or mandatory hosted orchestration/memory.
AI-02 Models suggest bounded plans or phrase grounded speech; never executable code, permissions, inventory mutation or completion evidence. World/chat/model text is data.
AI-03 Strictly validate returned schemas, arguments, skills, identity, epoch/revisions and expiry. Plans have one to six steps; clarification/unsupported decisions have none. Revalidate each step at dispatch.
AI-04 Calls occur only on meaningful changes, new goals, exhausted recovery or permitted conversation. Coalesce duplicates and send compact relevant context. No per-tick requests or unbounded agent chatter. Local skills continue while inference is pending.
AI-05 Separate chat/planning lanes; default one request per lane/player, two globally; six/minute/player and twelve globally. Deadlines eight/fifteen seconds. Reserve conservative input plus maximum output against 50,000/100,000 daily player/global token budgets. At most one repair within original budget/deadline. Requests that may still bill remain charged; missing usage retains reservation.

## Personality and social life
SOC-01 Nine independent traits retain bounded task biases. They change choices/voice/habits, not skills, access or resources. Reuse existing social pacing.
SOC-02 Ground speech in observations/preferences/accepted commitments. Public speech is opt-in; actual recipients determine expression/privacy limits. Invalidate stale queued replies. Correctable peer-specific relationships never authorize revenge or override stop.
SOC-03 Gifts, hobbies, architectural taste, names and pets enrich capable players. Their physical items/entities and losses remain real; the detailed social contracts are refinements, not an alternative product roadmap.

## Qualification
QUAL-01 Separate pure policies, native fixtures, ordinary-client sessions and earned playthroughs. Fixture grants/repositioning are not survival/traversal evidence.
QUAL-02 Test access denial, stop latency, cancellation, item conservation, death/restart, zero-human operation, provider outage and resource performance. Historical AT labels describe only their recorded scenarios.
QUAL-03 E-40 requires three recorded previously untested seeds, normal survival, empty inventories and contributions from all three AIs through the Dragon. No human gameplay repairs, item grants or teleports. Include restart/API outage in the matrix. Report failures, deaths, recovery, interventions, time, tick cost and tokens. No production gate is passed yet.
