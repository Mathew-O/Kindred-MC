# Scoring a build: the evaluation engine (F-26)

Three scripts, Python 3 standard library only, run a build of Kindred MC unattended on many seeds and score it.

| Script | What it does |
| --- | --- |
| `run.py` | Builds a git ref (or takes a built jar), and for each seed starts a fresh Fabric server in `run/eval/<build>/<seed>/` with the jar and the pinned Fabric API, its world from the seed and `KINDRED_EVAL` set to the scenario. The mod plays the scenario with no one at the console and stops the server; the script keeps the server's whole console (`console.txt`), `latest.log`, `eval-result.json` and the jar's name (in `run.json`), and removes the world. With `--keep-world` it keeps the world's region files as the run left them (`world-kept/`), so a stuck place can be staged from its own ground, and the world's companion database (`world-kept/kindred/companions.sqlite` with its WAL), to measure what the World Record and the ledgers hold; and the run's players' own saves (`world-kept/playerdata/<uuid>.dat`, one for each player the result names, matched by `usercache.json`; every save there is when either file is missing), so a stuck place can be staged with what its player really carried (F-26d). It also keeps what a restart of the world needs: `level.dat` (world time, gamerules, spawn), the world's `data/`, and Kindred's `memory/`, `mode.properties` and `edits.properties`, each when the run had one, so a kept world can be started again as the server left it (M-06k8). All of it is for diagnosis only. A stopped `run.py` stops its servers: on SIGTERM, SIGINT or any other exit it sends each running server SIGTERM, gives it 60 s, then kills it, and prints one line for each (`seed 101: server stopped (pid N) on run.py's SIGTERM`); it then exits 128 plus the signal's number. A server left running would keep playing and, with a model key, keep spending. A stop that hangs (M-06k4a): where a server's console has stood at `Saving worlds` 120 s with no `All dimensions are saved`, three thread dumps 10 s apart and the world's file times (`level.dat`, `session.lock`, the region files, the companion database) go to the seed's `stall/` folder, kept with its log, and at 600 s the server is killed, its result already written (`seed 101: its stop hung 600 s at "Saving worlds"; killed`). It is counted, not silent: the seed's `run.json` carries `stopHung` (`killedAfter`, `dumps`), and `score.py`'s summary says "Seed 101: stop hung past Saving worlds, killed at 600 s, dumps in stall/". |
| `score.py` | Turns a build's results into `summary.md` and `summary.json`: per seed and per player the stage reached, the time to each stage, deaths a game hour by cause, stuck spells and stuck game minutes (three for each spell, the watchdog's minutes of no progress before it gives a spot up), rescue plans and how many got the player out, `RunMetrics`' measures (from `console.txt`, the whole run: `latest.log` starts again at midnight), tokens, and the social lanes' lines (between AI players, said first to people, a meeting noted with nobody to hear) with the lines a game minute (E-51, E-53); then medians and ranges across the seeds. A time to a stage is over every seed, a seed that never reached the stage counted as later than any that did, so its median or the top of its range can read "not reached". A run some of whose starters never came into the world is named and left out, and a seed run on another jar than its build's is said so. Each player's blocks for reconciliation ("Native player … blocked: Native action outcome requires reconciliation") are counted apart from stuck minutes, so the exit measure stays comparable: `blockedForReconciliation`, `blockedMinutes` (from the block to its next completed action, or the run's end, in game minutes) and each block's tick and reason, with the team's figures in the summary (E-40). |
| `compare.py` | Puts two builds' summaries side by side on the seeds both ran. First, paired by seed (F-26c): for the portal, the Nether, stuck minutes, deaths an hour and the minutes to an iron pickaxe and to the portal (a seed that never reached a stage counted as the run's length), each seed's difference, how many seeds it helped and hurt, the median difference with a bootstrap 95% interval, and an exact two-sided sign test. Then the unpaired ranges, a difference worth noting only when they do not overlap. An older build with only a `summary.md` is read from its per-seed table (furthest stage, deaths an hour, stuck spells), with no times to a stage. |
| `probe.py` | The checks of the Actions probe (below): its seeds and scenario line refused before a runner is taken, and a seed that did not run all its ticks failed, never scored short. |

```
tools/eval/run.py --ref HEAD --seeds 101,102,103,104,105,106,107,108,109,110 --scenario "goal=nether; ticks=144000" --parallel 2
tools/eval/score.py run/eval/<build>
tools/eval/compare.py run/eval/<old>/summary.json run/eval/<new>/summary.json --out compare.md
```

## A simulated run (F-28)

`companion-sim` writes each of its runs as `run.py` keeps a server's: `<pack>/<seed>/eval-result.json` and
`latest.log`. So `score.py run/sim/<pack>` scores a scenario pack as it scores a build, `RunMetrics` included, and the
summary says the build is `sim`. A simulated run tests the players' decisions and plans, not their execution; see the
operator guide.

## The scenario

`KINDRED_EVAL` is `key=value` pairs separated by `;`. Anything else is not an evaluation run; a person runs it by hand.

| Key | Values | Default |
| --- | --- | --- |
| `starters` | Kindred, Sol, Echo, comma-separated | all three |
| `goal` | `nether`, `end`, `dragon`, `none` | `nether` |
| `edits` | `on`, `off` (the players may break and place blocks) | `on` |
| `ticks` | 1 to 10,000,000 (144,000 is two game hours) | 144000 |
| `sprint` | `on`, `off` (`/tick sprint` the ticks) | `on` |
| `strategist` | `on`, `off` | `off` |
| `voice` | `on`, `off` | `off` |
| `keep` | `inventory`, `none` (the `keepInventory` rule) | `none` |
| `lessons` | `on`, `off` (the players' own lessons from their deaths, E-46) | `on` |
| `atlas` | `on`, `off` (the players' atlas of the world, F-30) | `on` |
| `rescue` | `on`, `off` (a stuck player asks the strategist for a way out, F-29; only with `strategist=on`) | `on` |
| `advice` | `on`, `off` (the strategist's advice; with `strategist=on`, `advice=off` asks it for rescue plans alone) | `on` |
| `mode` | `survival`, `factions` (a faction world the starters joined, M-06i; its locked rules audited from the World Record at the end) | `survival` |
| `players` | more AI players by name beside the starters, comma-separated (3 to 16 letters, digits or `_`; native players with no preset) | none |
| `founders` | with `mode=factions`, how many of the players (the starters first, in order) are set to found a faction and invite, the others to wait to be asked | 0 |
| `sleep` | `on`, `off` (E-70a's nights: home by dusk, the bed it carries, a bed as a standing want; `off` keeps the nights as they were before it, for a clean comparison) | `on` |
| `cap` | 1 to 24: each player's daily activity cap in whole hours (E-40c12a), set once the players are in the world through the operator's own path (`PlayerRuntime.nativeSetCap`, the control panel's daily cap; the store's ordered writer). The eval's operator policy, set openly; not a change to the product's default | not set: the product's default, 2 h a UTC day |
| `resume` | `on`, `off`: each player resumed once it is in the world, before any goal, by the operator's own `resume` (`PlayerRuntime.nativeLifecycle`; E-73). A new player only looks on until an operator's act sets it to play; this is that act, with no goal in it. The eval's operator policy, set openly. `eval-result.json` says `resume` and each player's `playstyles` as its run began | `off` |

- **The daily activity cap (E-40c12a).** A player's charged activity is capped each UTC day (the product's default is
  2 h); a run that outlasts it has its players blocked for the rest of the run, as e40c11's seed 202 was from 2 h 13 min
  of wall time. A run as long as a criteria batch sets `cap=24`. `eval-result.json` records `activityCapHours` (null
  when not set), `activityCap` ("set by the scenario (the eval's operator policy)" or "default 2 h, not set") and
  `activityCapsStoredHours`, each player's cap as the store held it a game minute in (halfway through a shorter run);
  `score.py` prints them as one line under the scenario. The cap hands nothing out: a run with it stays earned.
- **Stage batches (E-40s): diagnosis only, never qualifying.** To study a late stage without playing up to it each time.
  1. `run.py --stop-on "<regex>"` stops a seed's server when a console line matches, `--stop-wait <seconds>` after it (what
     a player has just seen is written to its memory a moment later than its line). It is told `stop` on its
     console, as an operator would, and that saves the world, and the whole of it is kept in the seed's `stage-world/` with `stage.json` (the line, the jar's sha256, the
     world's sha256). A world is never copied while its server runs. A stop that hung, was killed or did not save keeps
     no world.
  2. `run.py --from-stage <seed folder> [...] --repeat N` starts N runs from a copy of each kept world, named
     `<seed>-r1`, `-r2` and so on. It refuses one whose files have changed since it was kept, and takes no `--policy`,
     `--recipes` or `--factions`. A world made by another jar is refused too, unless `--other-build` says it is meant: two
     builds compared, both on the same worlds. The summary then says which jar made each. Make the worlds on the older of
     the two: an older build may not open what a newer one saved.
     `--memory-arm NAME=WHAT` (F-26h), once an arm, runs each world `--repeat` times in every arm, named `<seed>-<arm>-r1`: the
     copy's memory files are taken out and put back as they were (`own:atlas`), empty (`empty:atlas`) or from a folder holding
     a named set under `memory/` or `model-context/`. Every arm must write the same files, and reserved or held-out seeds are
     refused. `run.json` says the arm, the sha256 of everything else the copy started with (blocks, bodies, records: checked against the
     kept world before each start, so the same in every arm) and how many sightings were recalled at the start: **a cleared run that recalled any, or a
     kept one that recalled none of those it had, is invalid.** The workflow takes the first two as `memory_arms`.
  - **Labelled:** `-stage` is added to the batch's name, `build.json` and the summary say "stage batch, non-qualifying",
    and `compare.py` refuses it. No rung and no exit batch counts one.
  - **Read by world:** runs from one world are not independent, so the summary gives a row for each world.
  - **What a restart loses:** each player's goal (the eval sets it again) and its campaign's working state (the plan,
    steps set aside or given up, clocks and counts). The world with its mobs and items, the players' inventories, health
    and places, and their records are saved.
  - **What a restarted run's own record says:** a milestone the player had already reached is stamped with the run's first
    look (tick 20), and the item ledger counts one violation for each player that starts holding items. A drop that lay on
    the ground when the world was saved has lost the tag of its source, so picking it up can count one as well. The summary
    gives the carried-in ones apart, and the untagged pickups beside any other.
- **The second stuck figure (E-40).** `nopick.py <run dir> <seeds,comma>` gives the share of player time below ground with no
  pickaxe, digging up by hand or waiting to. It stands beside the official stuck figure on every probe card from e40c13 on, and
  changes neither that figure nor its bar (which every card says is the three players' stuck minutes added together over the
  length of one game, so it can pass 100%): digging by hand counts as progress there, so a player can spend an hour on its way
  up with a bare hand and score nothing. Its rule is in the script's head; [how it was checked](../../docs/evidence/eval/no-pickaxe.md).
- **Which change in hand would have spoken at each death.** `deaths_by_change.py DIR [--csv OUT]` reads a batch's consoles and marks, for each death, the changes
  whose own condition held before it; its rules are in its head, two batches read with it [here](../../docs/evidence/eval/deaths-by-change/README.md).
- **The stuck minutes the official figure misses (E-40, F-25c4es).** `missed_stuck.py <run dir> <seeds,comma> [stays.json]` finds the
  stays in which a player repeats one step for hours and is not counted as stuck: 20 game minutes or more in one place, one step at
  least 90% of it, under a tenth of it counted. It prints official, missed and the two together for each seed. The official figure is
  not changed. **From e40c14 on every exit table has both, and the stuck bar is judged on the two together.** The rule was made after
  e40c13 was seen, so it decides nothing for that batch or an earlier one.
- **The fourth stuck column.** `unclocked_stays.py <run dir> [seeds] [-v]` prints official, missed, the circles in neither, and the time held
  under steps the bot's stuck clock skips: [the rule](../../docs/evidence/eval/stuck-by-change/clock-not-running.md).
- **The way back after a death (F-25c4iq).** `way_to_death.py <run dir or console.txt> [...]` counts, from the line a player writes as it wakes,
  how many died 80 blocks or more off and how many of those still knew their own way in. A waking with no line is unknown. Its rule is in its head.
- **Time lost to instant repeats (E-74).** A step that ends as it begins and is asked for again at once, eight times or more in every twenty
  ticks, thirty game seconds or more in the run. `score.py` gives it for every batch: a line and a table in `summary.md`, by player and by
  step, and in `summary.json` each player's `instantRepeatSeconds` and `instantRepeats` (null where no console was kept), each
  seed's `teamInstantRepeatSeconds` (null if any of its players' is), the team's `instantRepeatSeconds` with the seeds it was read on, and the
  two limits it counts from, `instantRepeatLimits`: 0 means under them, not never. It stands beside the stuck minutes and is never added to them: in the four eight-player games 12% of it lay inside
  counted stuck spells. `instant_repeats.py <run dir or seed folder> [...]` prints it alone; its rule is in its head.
- **What held a stuck player (F-22c281).** `stuck_options.py <run dir or console.txt> [...]` sorts each stuck spell's own line into waiting,
  refused by the place, under way or not told, with the minutes. It shows the split only when at most a quarter of them is not told. An older
  build has no such line: that reads as unknown, not zero. Its rule is in its head.
- **Stuck minutes by change in hand.** `stuck_by_change.py <run dir> [--landed ID,ID] [--played FILE] [--csv OUT]` says how many lie where a
  change's own condition is met. That is an upper bound, not a forecast: [the page](../../docs/evidence/eval/stuck-by-change/README.md).
- **What an unassigned player spent its run on (E-73).** `open_play.py <seed folder> [--view <view folder>]` prints the ticks with a skill running and without, by skill, from a
  recording (`--view events` is enough), and from the console the distinct steps completed, the refused ones repeated and the runtime's own notes of why it began
  something. It reads only; what it cannot say is in its head and on [the E-73 page](../../docs/evidence/E-73.md).
- **Earned or staged.** A run is earned only when nothing in it is handed out or kept: the starters spawn with empty
  inventories, edits are on under the roaming policy, and `keep=none`. Every other run is staged, and the summary says
  so at the top. A staged run is not earned progress. A run on a server that allowed free travel or free items
  (`/aiplayer teleport|freeitems allow`) at any point is never earned: `eval-result.json` records both under `policy`,
  `score.py` names the seed, and `compare.py` refuses the comparison, so no ladder counts a teleport or a free item.
- **The model players.** `strategist=on` needs the strategist configured as in play (`KINDRED_STRATEGIST=on` and a key
  in your environment); `run.py` passes the key and the `KINDRED_STRATEGIST*` settings to a server only when its
  scenario says `strategist=on` or `voice=on`, and never writes them to a file. The voice has no switch of its own: it
  speaks only when spoken to, through the strategist, so in a run with no people it is rarely asked. A run that asks
  for either with none configured says so in its result's `build` field.
  - The voice's and the Chronicle's own daily token caps pass too, by name and under the same rule (F-34h1):
    `KINDRED_VOICE_DAILY_TOKENS`, `KINDRED_VOICE_PLAYER_DAILY_TOKENS`, `KINDRED_CHRONICLE_DAILY_TOKENS` and
    `KINDRED_CHRONICLE_PLAYER_DAILY_TOKENS`. Unset, each falls back to the strategist's cap. With
    `strategist=off` the Chronicle's pages still ask the model once a game day for each player when a provider is
    set; `KINDRED_CHRONICLE_DAILY_TOKENS=0` keeps them the plain list (the start line says "pages 0 and 0"). Every
    other `KINDRED_` setting is still left out.
  - The release jar `run.py --ref` builds does not carry the Anthropic SDK, so a run reaches Anthropic's server through
    the compatible route. Give these to the one `run.py` process, on its command line:
    `KINDRED_STRATEGIST=on`, `KINDRED_STRATEGIST_PROVIDER=openai-compatible`,
    `KINDRED_STRATEGIST_BASE_URL=https://api.anthropic.com/v1`, `KINDRED_STRATEGIST_MODEL` set to the default in
    `ClaudeStrategist.DEFAULT_MODEL` (the compatible route has none of its own), and the key as
    `KINDRED_STRATEGIST_API_KEY`. With the provider named, `ANTHROPIC_API_KEY` is not read.
  - Before a whole arm, check one short seed: its console says "Kindred strategist on:", a spell is followed by a rescue
    asked for, and its `eval-result.json` counts tokens. Two arms on 8 November ran with the strategist off because only
    `ANTHROPIC_API_KEY` was set: no plans and no tokens on any seed.
- **The dragon.** `goal=dragon` is refused, as in play, unless the dragon fight is on in the server's edit policy
  (`/aiplayer dragonfight on`); the run does not turn it on.

## What a run writes

`logs/eval-result.json`, per player (every tick counted from the run's start, when the goals were set): the first tick it reached each stage (first wooden tool, stone tools, iron ingot,
iron pickaxe, diamond, obsidian, portal lit, Nether entered, blaze rods, eyes, stronghold, End, dragon), every death
(the tick, the cause as the game records it, x y z, light level, time of day, dimension, hunger, under the sky or not,
the goal's stage, the stance and habits in force, the task it was on), every stuck spell (when the campaign's watchdog
gave a spot up), every rescue plan (F-29: when, and its line, `rescue: <steps> -> unstuck`, `-> failed: <why>` or
`-> refused: <why>`), the model tokens it used, and its chunk-loads (chunks that came into its loaded area, the square
the server's view distance keeps round it, counted once a game second) and chunk-minutes (those chunks times the
minutes held; E-70a), and its bridge blocks and the seconds its bridge runs took (`bridgeBlocks`, `bridgeSeconds`,
over every `native_bridge` run, whether it reached its end or stopped short; E-71a); and the scenario, earned or staged, the seed, the ticks run, whether the run ran all its ticks, and
`days`, the Overworld's days that passed over the run (a night slept through passes in moments). `score.py` reports
the chunk counts per game hour of ticks, deaths and stuck minutes per game day as well as per game hour, and bridge
blocks a second, per player and for the team, where it bridged at all. Stages are seen once a game second from the player's inventory and dimension, and from the
cast and the portal's lighting as they complete; a frame's obsidian is cast where it stands and never held.

## A faction world (M-06i)

`mode=factions` plays the run in a faction world, under the settings in the server's
`config/kindred/factions.properties` (the defaults when it is not there).
- The world's mode is set to Factions once every starter is in the world, as an operator's choice would set it: each
  starter's playstyle, the territory guard and the borders. The spawn hub is made a safe zone, its lighthouse not
  built.
- The starters then play it on their own, with nothing staged. A starter with a goal (`goal=nether` and so on) works
  at that too. `goal=none` leaves them to the faction world alone.
- At the end, the run reads the World Record back and audits it against the locked rules:
  - every claim and capture is decided again by the same rules from the state just before it;
  - no player is killed inside a safe zone;
  - every coin balance follows from the one before and never goes below zero;
  - coins come into being only as starting coins or a market sale;
  - the auction house only moves or destroys coins;
  - every sale has its seller's intent, not cancelled;
  - nothing from the auction house is handed over twice.
- The result is written into `eval-result.json` as `factions`: `audited`, a `note` when it could not run, `counts`
  (events, factions, claims, captures, sales, purchases, listings, deliveries, deaths, kills) and `violations` (each
  rule broken, with its event). `score.py` adds the audit's table to `summary.md`.
- `founders=N` sets each player's bounded traits as its administrator may set them: the first N to found at once and to
  invite the players they meet (initiative 80, sociability 60), the others to wait to be asked and to join (20, 70).
  Everything else is the players' own: who meets whom, who asks, and who joins whom (an invited player joins the faction
  with the fewest members that asked it).
- A run with more than three players in all needs the server to allow them: `--policy maxNativePlayers=8` writes that
  line into each server's `world/kindred/edits.properties` before it starts (the server's own policy; default 3, at
  most 12). Without it the first three are made and the run notes that the others did not come.
- The mode is not yet an operator's choice (`GameModes` keeps it unplayable until M-06i is complete). The run sets it
  for itself.
- The Factions mode's settings, as its operator writes them (F-34h): `--factions KEY=VALUE`, repeatable, writes each
  server's `config/kindred/factions.properties` before it starts, with only the keys given; the rest keep the rulebook's
  defaults (`border` 8,000 round 0, 0, `spawnExclusion` 500, `safeRadius` 64 ...). The keys are `FactionSettings`' own
  (an unknown key, a value that is not a whole number or a key given twice is refused here; the server would refuse
  them only by falling back to every default with one error line). The settings are a staged condition of the run:
  each seed's `run.json` keeps them (`factions`) and says whether the server read them (`factionsSettings`: `read`, or
  `refused` when it fell back to the defaults), and the build's `build.json` keeps them too. The border is the mode's
  own, round 0, 0 (`FactionsService.applyBorders`): a seed's spawn must lie inside it.
- The world's difficulty: `--difficulty peaceful|easy|normal|hard` writes `difficulty=` into each server's
  `server.properties` and `difficulty` into `build.json`. Not given, neither is written and the server's default (easy)
  holds. It changes the world's rules, not the player; the probe workflow's `difficulty` input passes it.

```
tools/eval/run.py --ref HEAD --seeds 101,102,103,104,105,106,107,108,109,110 --scenario "goal=none; mode=factions; ticks=288000" --parallel 2
tools/eval/run.py --ref HEAD --seeds 101,102,103 --policy maxNativePlayers=8 --parallel 1 \
    --scenario "starters=Kindred,Sol,Echo; players=Ada,Bram,Cleo,Dara,Eli; founders=3; goal=none; mode=factions; ticks=72000"
tools/eval/run.py --ref HEAD --seeds 8675309 --policy maxNativePlayers=8 --factions border=400 --factions spawnExclusion=96 \
    --scenario "starters=Kindred,Sol,Echo; players=Ada,Bram,Cleo,Dara,Eli; founders=4; goal=none; mode=factions; ticks=72000"
```

Every run's result now also carries the server's load (`server`: the mean tick over the run from the server's own
last-hundred mean, taken once a game second; the worst tick and when it fell, in ticks into the run (`tickMsWorstAt`);
how many of the run's ticks took over 50 and over 200 ms (`ticksOver50ms`, `ticksOver200ms`), each tick counted once
and the set-up before the run's start not counted; the heap at most), and `score.py` adds a table of it. An autosave
falls every 6,000 ticks and its time counts in its tick, so a worst tick at a multiple of 6,000 is the save. That
is the measurement a larger run is qualified by. Run such a run one server at a time (`--parallel 1`), so no other
server shares its cores.

## Stuck spells and deaths by kind (F-26c)

`score.py` puts every stuck spell and every death in a bucket and prints the build's distribution in `summary.md` (and
`stuckKinds` and `deathKinds` in `summary.json`, per player and for the build). The rules are tables at the top of the
script, `STUCK_RULES` and `DEATH_RULES`, tested by `python3 -m unittest discover -s tools/eval`.

- **A death** goes to the first rule it matches: lava, drowning, fall (by the game's cause), starving with a mob near
  (a mob killed it at hunger 6 or less), cornered (a mob killed it while it was backing off, taking cover or holing up),
  dark melee (a mob that does not shoot killed it at light 7 or less), else other.
- **A stuck spell** is read from the player's last 60 console lines before the watchdog gave the spot up (its "Goal made
  no progress ... near" line there, or the spell's tick placed on the console's clock): the bucket whose lines match most
  often, at least three times, of water loop, no walkable route (BLOCKED lines only), the same refusal repeated, hole or
  pit, hemmed in. Failing those, ordinary work that went on through the spell (`STUCK_QUIET_RULES`): waiting for daylight
  or a teammate, or mining for a find. Failing those, a busy-work loop when one step, its numbers aside, came six times or
  more; else other. A run with no console has its spells counted as unmatched.

## Conventions

- **Ten seeds or more.** The same seed never plays the same way twice. A comparison needs ten seeds at the least, and
  every summary prints medians and ranges, never a single number; a difference is worth noting only when the ranges do
  not overlap.
- **Summaries only.** Results go under `docs/evidence/eval/` as `summary.md` files, no logs; the tracker cites them as
  it cites any evidence.
- **Cores and memory.** Each server wants about 3 GB of heap and a core or more. On four cores and 15 GB, up to three
  at a time (`--parallel 3`). Watch the pace in the run's own lines ("ticks run N, T s" for each seed): if a server falls under 20 ticks a second, go back to two.
  Nothing else should run on the cores meanwhile, or the runs take longer.
- **The server.** `run.py` fetches the Fabric server launcher once into `run/eval/cache/` at the pinned loader version,
  and uses the vanilla server jar from Loom's cache (or Mojang's, fetched once). It needs the network the first time.
  Loom's `runServer` is the fallback with no network: copy the scenario into its environment by hand.
- **What `RunMetrics` measures.** Its windows (ten minutes for a repeated failure, five for work resumed) are read from
  the log's clock, so on a sprinted run they cover more game time than on a played one; compare sprinted runs with
  sprinted runs.

## Rescue recipes (F-29d)

Each run keeps its fights as the game recorded them, tick by tick, in `encounters.tar.gz` beside its console (F-27a16): `<player's id>/<fight>.jsonl`, the newest
fifty a player, which is all the game keeps; `usercache.json` has whose id it is.

Each run keeps its server's rescue recipes beside its result (`rescue-recipes.json`), with its `stuck` replays under
`replays/`. `--recipes <run folder>` starts each seed's world with the file that seed kept in that folder, and
`--recipes <file>` starts every world with one file: the way to measure a second run with the recipes carried over.
`tools/eval/seeds-20.txt` is F-29e's twenty seeds.

## On GitHub's runners (E-40p)

`.github/workflows/e40-probe.yml` ("E-40 probe", started by hand) runs a batch with one seed a job: the ref, the batch's
name, the seeds, the scenario line (its default is e40c10's and e40c11's), its ticks and whether to keep the worlds. Each seed's folder is an
artifact (`e40-seed-<seed>-<attempt>`), a kept world another (`e40-world-…`), and a last job runs `score.py` over them
(`e40-summary-<attempt>`). A seed that did not run all its ticks fails its job, is left out of the summary and fails the score
job, named; "Re-run failed jobs" runs it again. One job builds the batch's jar and every seed runs it (`e40-jar`, kept 90 days); `jar_run` gives an earlier
batch's run ID to use its jar again, of the same commit. No model key: a line with `strategist=on` or `voice=on` is refused. Each seed's `run.json`
says its host (cores, memory, CPU), its ticks a second and its jar's sha256, and the summary opens with them.

- **Pace:** seed 101 ran 288,000 ticks in 31 min 50 s on a runner (4 cores, 15 GB; about 151 ticks a second, one seed),
  against 1 h 33 min in e40c11's container with two seeds at a time.
- **Compare a runner's batch with a runner's batch.** The line is the same, but what is counted in real time is not. The
  daily activity allowance (2 h a player by default) is charged in real time, so a seed done in half an hour cannot use it
  up, as e40c11's seed 202 did; and the players' thinking is budgeted in milliseconds a tick.

**A stage batch there** (E-40s; diagnosis only, never qualifying) takes two runs of the workflow:
1. `stop_on`, a regular expression for a console line, and `stop_wait`, the seconds after it. Each seed is stopped at that line
   and its whole world kept 30 days (`e40-stage-<seed>-<attempt>`). A seed that never comes to the line plays on to its end;
   that is a result, not a fault. A stop that saved no world fails its job.
2. `stage_run`, the first run's ID, with the same ID as `jar_run` (a kept world starts on the jar that made it; `other_build` runs it on another, `ref`'s own or another batch's, to compare two builds), the
   seeds wanted, and `repeat`, the runs from each world. They are named `<seed>-r1`, `-r2` and so on.

### A load read: more players, the pack's heap and a profiler (E-74)

The probe workflow takes three optional inputs for measuring a server's load. They change no decision and no scenario.

- `policy`: comma-separated `KEY=VALUE`, each passed as `run.py --policy` (for eight players, `maxNativePlayers=8,bases=true`).
- `memory`: `-Xmx` then `-Xms`, as `"10G 8G"` (`run.py --memory`, `--memory-start`).
- `spark`: `off`, `over-200` or `every-tick`. The Factions pack's own spark, at the version and SHA-512 its index pins, is put beside Kindred (`--extra-mod`), its tick monitor started at "Done", and its profile saved to a file at tick 72,000 (`--console-on REGEX=>COMMAND`, each command sent once). Nothing is uploaded to spark's site.

`build.json` records `memory`, `extraMods` (name and SHA-256) and `consoleSends`. A run with a profiler is a profiling run: read its attribution, never its timings, beside a plain run's. Time with `spark=off`.

The eight-player baseline of [the runtime handoff](../../docs/handoffs/compute.md), one world at a time:

```sh
gh api -X POST repos/Mathew-O/Kindred-MC/actions/workflows/e40-probe.yml/dispatches -f ref=main \
  -f "inputs[ref]=$FULL_SHA" -f 'inputs[batch]=e74-base-8' -f 'inputs[seeds]=101,20261030' -f 'inputs[at_once]=1' \
  -f 'inputs[policy]=maxNativePlayers=8,bases=true' -f 'inputs[memory]=10G 8G' -f 'inputs[spark]=over-200' \
  -f 'inputs[scenario]=starters=Kindred,Sol,Echo; players=Ada,Bram,Cleo,Dara,Eli; founders=3; goal=none; mode=factions; edits=on; ticks=84000; sprint=off; strategist=off; voice=off; keep=none'
```

That is run 51935147532's own line and policy (2026-12-26, `build.json` of its seed artifacts), which had spark at `over-200`. Repeat it so for a like-for-like read, and once more with `spark=off` for the timing that stands alone.

## Episode inventory (F-26-index)

Each finalized seed directory includes one episode.jsonl row (kindred.native-eval.v1). Concatenate these files to inventory native evaluations. Deduplicate copied rows by episodeId. Keep retries and staged variants of the same worldSeed in one split. Join the relative evidence paths inside that seed directory and consult the parent build.json for configuration. Status describes execution only. A completed evaluation can include deaths or missed goals. Evidence lists presence only. Combat traces are bounded and do not cover general play.

All rows begin with trainingApproved false. Review consent, trace integrity and benchmark exclusions separately before use. The index omits player names and chat. Raw evidence needs separate privacy review. CI retention still applies. Interrupted jobs and failed finalization may have no row. Check stderr and reconcile against the seed plan.

## Scoreboard (F-26f)

`scoreboard.py read` turns one full batch's unpacked seed artifacts into that panel's numbers in `docs/scoreboard.json` and writes [docs/scoreboard.md](../../docs/scoreboard.md); with no argument it writes the page again. Its header has the commands. It is told how many worlds were started, and refuses a batch with fewer results. The readers of consoles (`stuck_options.py`, `way_to_death.py`, `docs/evidence/marks-0102/read.py`) take `--started N` and name each game without its closing line as FAILED (`ended.py`). Only aggregates and each world's figures are kept.

`one_player.py` reads F-26f's one-player games, the 120 of the reference and the 60 or 120 of a build compared with it. It averages each world's games first and takes every interval over the ten worlds. It prints nothing of the play until every planned game is there, on one jar.

## Private evidence archive (F-26-index)

The [private Kindred dataset](https://huggingface.co/datasets/Mathew-K/Kindred-MC-experience) stores reviewed-for-access evidence, pending separate training approval. The Actions workflow `Archive training evidence` runs after E-40 probe completion (including failed runs), once daily for catch-up, and on manual dispatch. It scans the repository's retained artifacts with names `e40-seed-*`, `e40-trial-*`, `e40-summary-*`, `e40-plan`, `episode-verification` and `kindred-eval-*` from this repository, oldest expiry first. Other evaluation workflows must publish a `kindred-eval-*` artifact containing the finalized build/seed directory structure. Do not send gameplay recordings to the archive job via shell interpolation. The collector reads data only.

- GitHub `kindred-archive` environment must permit only `main`, with a fine-grained Hugging Face write token limited to that private dataset in its `HF_TOKEN` environment secret. The optional `HF_DATASET_REPO` environment variable overrides the default dataset. Never add tokens to source, world files, mod environment, dashboard output or PR logs.
- The collector writes an immutable pair `github/<artifact-id-group>/<artifact-id>-<source-sha256>.zip` and `.json` (catalog) in one commit. It verifies the source artifact SHA-256, refuses public destinations, skips existing pairs, verifies remote file digests and stops before 80 GB of current repository files. This is a conservative repository cap, not account-wide billing enforcement. Check available account storage before growing the corpus.
- Each catalog holds source workflow identity, episode rows, split-relevant world/stage lineage, evidence member SHA-256 and size, and archive digest. Paths within the ZIP begin with `evidence/`. IDs preserve native episode IDs when available; historical rows use `gh-<artifact-id>-<run>`. Use `sourceKey` to distinguish provenance, deduplicate copied episodes by episodeId and group source worlds across train, validation and test. All rows default to trainingApproved false.
- Row schema `kindred.archive.episode.v2`: `kind` is what the row may be called (`stage batch, non-qualifying`, `staged` for a run allowed free travel or items, else the game's own word) and `reportedKind` is the game's word. `jarSha256` comes from `episode.jsonl` or `run.json`; two that disagree are an issue. Catalogs written as v1 are rewritten by dispatching the workflow with `relabel`: each is rebuilt from its own bundle, which is checked against its digest and never rewritten, and a row that would change anything but these labels is refused. A corrected row keeps the old value beside the new as `kindV1` and `jarSha256V1`, the job summary gives the dataset revision before and after and the rows changed by field, and earlier revisions keep the v1 catalogs.
- `handOvers` (F-26g) lists each hand-over a run's console recorded: `recorded` is the game's word, kept as it was; `verified` is true only when the receiver is seen to pick the piece up within 20 seconds, false when anyone else did, null when it cannot be told; `said` is what the line claims, "tossed" before the repair of F-25c4ij and "picked up" after it; `firstHolder` is the count of [F-25c4ij](https://github.com/Mathew-O/Kindred-MC/blob/claude/intel-tossed-back-0102/docs/evidence/F-25c4ij.md). **Count only `verified: true` as cooperation** ([why the two counts differ](../../docs/evidence/F-26g.md)). A row with `commit` but no `handOvers` had no console to read; one with neither was never checked, its original gone: unknown. Consoles stay out of the bundle, and no name is kept. `commit` is the commit whose jar the run played, told only where the run's own jar hash matches it, else null. What the game's "handed over" line means changes with the repair of F-25c4ij, so **never pool rows from before and after it**. Rows archived before this are filled in by dispatching the workflow with `hand_overs`, while GitHub still keeps their artifacts.
- Structured evidence includes run/build/result records, plan and summary JSON, bounded combat archives, replays, rescue recipes and future experience JSONL/Parquet shards. Console/log files, raw worlds, stage world binaries, player caches, videos and jars are excluded. Keep those separately for diagnostics. A failed or interrupted run with no final metadata is an issue in the source catalog. Reconcile with seed plans; archive success does not imply gameplay success or complete telemetry.
- Invoke `python tools/eval/archive.py --inventory-only` with read access to GitHub to inspect eligibility. For standalone runs on a trusted workstation, after finalization run `python tools/eval/archive.py --local-build run/eval/<build>` with the Hub destination and scoped token configured only in the collector process. Install `huggingface_hub==1.10.0` in that process's Python environment. Local workers must publish automatically to a matching CI artifact or schedule their own collector after completion; they are not observed by repository-wide Actions.
- **What these tools install, pinned, in the workflows alone:** `huggingface_hub==1.10.0`, to write the private dataset, and `pynacl==1.5.0`, for `sealed.py`, its tests and opening sealed records. PyNaCl because its sealed box can't be opened by whoever made it, so the job that plays a game can't read back what it sealed. The mod and the rest of `tools/eval` need neither.
- Restore by downloading a catalog and ZIP from the private Hub, checking bundleSha256 and each evidenceFiles digest, then opening the ZIP as data. Do not execute archive content. Compare the catalog inventory to GitHub plan/seed artifacts. Review provenance, censorship/truncation, consent, and held-out split membership before any derived training export.

