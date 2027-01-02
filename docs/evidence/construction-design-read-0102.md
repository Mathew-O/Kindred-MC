# What a player builds on its own, and how it differs by place

Read-only study of the code for "Creative agency" and "Long-term continuity" ([research](../research.md)), 2027-01-02. Nothing was run or changed. "Test" means a GameTest I located by name or header, not one I ran. `PR` = `PlayerRuntime.java`, `PRC` = `PortalRunCampaign.java` (adapter); other names are core classes.

## Short answer

- Every authored building is a **fixed template** or a **selection among authored variants**. The site mostly decides *where*, not *what*.
- Blocks that follow the site are **composed** step by step for an immediate need: shelter, cover, routes, lights, a rail line.
- With no goal, a player can begin only the base family: the operator's `bases` leave, AI world edits and stone tools are needed, and nothing goalless fetches the tools ([E-73](E-73.md), [live run 70](live-run-70.md)).
- Shelter, cover, portal and most route work run only under a standing goal (`PR:5894`), given by a person, a race or a faction world. Faction worlds also start bases under a goal.

## What starts itself

| Construction (trigger) | Design comes from | Site inputs that change the blocks | Tests / evidence pages |
| --- | --- | --- | --- |
| Base: cabin, house, manor (`BaseProgression.java:55`, `PR:7474`) | Selected: stage by progress; one of 32 variants and 4 facings hashed from world seed, player, stage, wood (`BuildStyle.java:43`, `Houses.java:82`). Stone is always cobblestone | Wood carried, else nearest known tree (`PR:7928`): material, and via the hash also shape and facing. Another player's near-copy moves the variant (`PR:7803`). Terrain and water: **site only** (`BaseSite.java:72`) | `NativeBaseGameTests`, `NativeSeedBuildGameTests`, `NativeHouseGameTests`, `NativeSeenSiteGameTests`, `NativeFactionBaseGameTests`; [M-01c](M-01c.md), [E-29a](E-29a.md), [E-30](E-30.md) (two players in play: not run). Live: none found; run 70 began no base |
| Repair and resume of a base or hall (`PR:7385`) | Copied from its own record | Damage decides which blocks are placed, not the design | `NativeBaseRepairGameTests`; [E-31a](E-31a.md). Live: none found |
| Trading hall (`PR:7835`), once it keeps a villager | Fixed template, 3 cells (`TradingHall.java:133`) | Wood copied from the last base. Terrain: site only. A hall already standing keeps its old cell spacing | `NativeTradingHallGameTests`; [E-45d](E-45d.md) (live run remains) |
| Pen (`PR:7515`, `PR:7744`) | Fixed 7x7 (`Generators.java:168`) | Wood held when the run starts. Animals seen pick which kind, not the shape. Site only | `NativeOwnRanchGameTests`; [M-01a](M-01a.md). Live: none found |
| Wheat, carrot or potato plot (`PR:7642`) | Fixed 2x2, no water placed (no water code found in `WheatRunner`) | Animals and held items pick the crop. Site only | `NativeOwnRanchGameTests`, `NativePlotGrassGameTests`; [M-01a1](M-01a1.md) (live run remains) |
| Night dig-in and seal (`PRC:10498`, `PRC:17986`) | Composed over a digging rule (`Digger.java:629`) | Terrain changes which cells are dug and sealed. Blocks held change the material; sand or gravel only over solid ground (`PRC:20015`) | `NativeNightShelterGameTests`, `NativeShelterSealGameTests`, `NativeShelterWayGameTests`; [F-25c4](F-25c4.md), [E-40](E-40.md) |
| Hole-up, cover, pit in the open (`PRC:19316`, `PRC:17800`, `PRC:19593`) | Composed from openings and the threat's direction; the pit is a fixed 3-deep column | Cave shape, attacker direction, blocks held | `NativePortalCampaignGameTests` (`goalWallsOffACave...`), `NativeCover*`, `NativePit*`; [E-40](E-40.md), [E-71e](E-71e.md) |
| Portal frame and cast (`PRC:13739`, `PRC:14088`) | Fixed 4x5 frame; cast moulds composed | Ground and obsidian already there pick site and facing (`PRC:14946`). Held blocks change the corners (`PRC:14914`) and the moulds | `NativePortalCampaignGameTests` (`goalBuildsAndLights...`), `NativePortal*`, `NativeCast*`; [E-40](E-40.md) reports lit portals in game runs |
| Pillars, stairs, bridges, dug staircases and tunnels (`PRC:12170`, `PRC:12203`) | Composed from the planned route | Terrain, water and lava, blocks held | `NativeBridgeGameTests`, `NativeStair*`; [F-10e](F-10e.md) (no live run yet), [E-71a](E-71a.md) |
| Rail line, bridge or boat crossing to bring a villager to the hall (`PR:14266`) | Composed route to an authored cell | The seen ground and water change the line and choose bridge or boat (`PR:15618`) | `NativeBringGameTests`; [E-45e](E-45e.md). Live: none found |
| Table, furnace (`PRC.placeItem`), bed | Single blocks, placed where needed | Position only | Campaign tests; not listed here |

**Automatic only after a person sets a scope:** torches in a work area (composed from dark cells, `PR:17899`; `NativeLightGameTests`, [E-06](E-06.md)) and replanting an approved patch (`PR:17826`).

**Excluded, a person must start it:** `/aiplayer build` generators and schematics (hut, tower, pyramid, lighthouse, keep and wards, corner towers, smelter, bunker), `ranch`, `pasture` and `field` commands or chat requests, and build battles (library or recoloured design). I found no self-started free-standing chest, wall or mine design beyond the rows above; that absence rests on searches, so treat it as unverified.

Not verified: whether `unique()` ever fires between two real players, and how often its 0.9 likeness test (`DesignFingerprint.java:26`) rejects house or manor variants, which differ only in size and mirroring.

## Telling copied, selected, modified and composed apart

| Kind | The record would need | Recorded today |
| --- | --- | --- |
| Copied | Source plan or record, and an equal as-built hash | Blueprint `source` string exists in memory; command builds and resumes keep a plan name. No as-built hash |
| Selected | The options, the one taken, the inputs behind it | `.bases.json` keeps stage, site, wood, variant, turns, seed block. Console: `base:` reason, a log line when a variant is moved for a near-copy. No options or input values |
| Modified | Base plan, changed cells, and why each changed | Nothing structured. `build:` progress lines; some give-up diagnostics |
| Composed | No plan id, the cells placed, the purpose, the observations | Step labels (`Seal the shelter at`, `Hole up: seal`), shelter and pit lines, `RunObserver.ended` per step and `bridged` counts. No structure object ties cells together |

The World Record has no build or placement event kind (`EventKinds`), and the Chronicle's day kinds (death, journal, capture, claim, unclaim, match) have none either. Kept moments replay ground and player state; I found no design or plan field in `DeathReplays`. Saved worlds hold the blocks but not who chose them or why.

For continuity: base records, halls, pens, plot and kept work with scaffold survive restart, so "same project resumed" can be read from them. Composed shelters and routes have no saved project identity (unverified beyond `ownSeals` being campaign memory).

## Three smallest changes for a later experiment (none made)

1. **One "construction chosen" event** where a player starts its own build: plan source, initiator (self, command, match), options considered, wood and where it came from, grown and final variant, site.
   - Against it: across worlds only hashed variant and wood vary, with no link to anything the player needed or noticed. Then the event counts seeded variety and would be read as creativity. Also worthless if unassigned runs reach no base, as E-73 predicts.
2. **One "construction ended" event** with the as-built cells against the plan: a shape hash, a material-aware hash (`DesignFingerprint` ignores materials), and a reason per differing cell.
   - Against it: nearly all differences come from refused placements, mobs, shortages or damage. "Modified" would then measure failure, not adaptation.
3. **A structure id and purpose on composed work**, so shelter, cover, bridge and rail steps group into one record with the terrain cells that drove them.
   - Against it: the same rule yields the same shape on the same ground every time, and differences follow the terrain alone. Then "composed" is pathfinding and reflex, and should not count without a choice between purposes or forms.

For any of the three, compare the same player, build and inputs across sites, and swap one input at a time. If shape changes as much when only the world seed changes as when the site's constraint changes, the difference is not adaptation.
