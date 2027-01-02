# E-75 — the 48 `getTarget` places: does it see the mob, and how far it looks

Read at main `c8967efe`, each place with its method and callers. For F-22c135l.

- **27 use the target with no check that the player sees the mob.**
- 17 also require the player to see it (`canSee`).
- 4 only write a line. They are not decisions.

**How far** is blocks out from the player to each side, and up and down where it differs (the search box).
**Sees** is the player's own sight of that mob, in the rule or in the caller that acts on it.

| Place | Method | How far | Sees | What it decides |
| --- | --- | --- | --- | --- |
| `LowRoofStand:86` | `after` | 32, and 16 up | **no** | the enderman that is after it: starts and keeps the low roof |
| `LowRoofStand:92` | `otherInReach` | 3 | yes | another mob in reach |
| `LowRoofStand:283` | `step` | 32 | **no** | give up or wait on an enderman not after it |
| `LowRoofStand:288` | `step` | 16 or 24 | **no** | wait for it to come near |
| `LowRoofStand:296` | `step` | 32 | **no** | give up on one not drawn |
| `LowRoofStand:317` | `along` | 32 | **no** | step along; acts only when no part of it is seen |
| `LowRoofStand:376` | `inReach` | 4 | **no** | whether to strike |
| `LowRoofStand:384` | `strike` | 32 | **no** | draw it or push it |
| `NativeFightAction:665` | `keepsToItsDig` | 20, and 10 up | yes | guard while shot at |
| `NativeFightAction:691` | `stepsIntoItsDig` | 2.8 (box 3.8) | **no** | step back into its dig |
| `NativeFightAction:768` | `nearInReach` | 4 | yes | which mob to strike |
| `NativeFightAction:1385` | `watchIdle` | 2.8 | log | a line about an idle fight |
| `NativeWaitSkill:102` | `read` | 16 | yes | a neutral mob as the nearest threat |
| `PlayerRuntime:4786` | `mobReachingToEat` | 3 or 6 | **no** | hold a meal back; checks the mob's sight and path, not the player's |
| `PlayerRuntime:8141` | `nightCandidates` | 12, and 6 up | **no** | whether it is fighting, so no walk home or sleep |
| `PortalRunCampaign:2244` | `shotAt` | 20, and 10 up | yes | no low roof while shot at |
| `PortalRunCampaign:4312` | `sealPassage` | 12, and 6 up | **no** | seal the passage |
| `PortalRunCampaign:8385` | `inBlowFeetHeld` | 5 | yes | strike while its feet are held |
| `PortalRunCampaign:15590` | `nearerToDig` | 12, and 6 up | yes | whether to go back to its dig |
| `PortalRunCampaign:15680` | `sayNotFromItsDig` | 12, and 6 up | log | a line only |
| `PortalRunCampaign:15717` | `holdPinched` | 16, and 6 up | **no** | stand when mobs are on both sides |
| `PortalRunCampaign:16413` | `outOfGhastsSight` | 32 | yes | cover from a ghast |
| `PortalRunCampaign:16778` | `nearestHunterOnFoot` | 4 | **no** | which mob to fight when held |
| `PortalRunCampaign:16785` | `huntedOnFootWithin` | 4, 8 or 16 | **no** | whether to rest, heal or hold |
| `PortalRunCampaign:16794` | `huntedOnFootFollowing` | 48, and the mob's follow range | **no** | whether to stay in the open |
| `PortalRunCampaign:16807` | `hunters` | 12, and 6 up | **no** | back off when outnumbered |
| `PortalRunCampaign:16813` | `trailBackFromHunters` | 16, and 6 up | log | a piglin fight record |
| `PortalRunCampaign:16824` | `backOff` | 16, and 6 up | **no** | which way to back off |
| `PortalRunCampaign:16999` | `creeperAfter` | 8 | yes | flee a creeper |
| `PortalRunCampaign:17154` | `hoglinAfter` | 16, and 6 up | yes | answer a hoglin |
| `PortalRunCampaign:17692` | `shooterAfter` | 16, and 6 up | **no** | no turn in the way off |
| `PortalRunCampaign:17772` | `shooter` | 20, and 10 up | yes | cover from a shooter |
| `PortalRunCampaign:17781` | `coverFromHunters` | 16, and 6 up | **no** | wall one off |
| `PortalRunCampaign:17792` | `coverFromAnyHunter` | 16, and 6 up | **no** | wall one off |
| `PortalRunCampaign:19341` | `holeUp` | 4 | **no** | whether it is pressed |
| `PortalRunCampaign:19830` | `hostileAfterWithin` | 8 or 16 | **no** | fight or swim on, afloat |
| `PortalRunCampaign:19927` | `meets` | 16, and 8 up | yes | a danger met with no pickaxe |
| `PortalRunCampaign:19960` | `outmatchedBy` | 16, and 6 up | **no** | shut itself in from an enderman |
| `PortalRunCampaign:19963` | `outmatchedBy` | 12, and 6 up | **no** | shut itself in from hunters by their number |
| `PortalRunCampaign:20039` | `handPillarSlot` | 16 | **no** | no hand pillar while hunted |
| `PortalRunCampaign:20135` | `rememberedFoe` | 24 | **no** | keep after a foe noted before; how it was first noted may be unseen |
| `PortalRunCampaign:20251` | `threats` | 16, and 6 up | yes | what to fight |
| `PortalRunCampaign:20421` | `struckBackingOff` | 3 | yes | strike back |
| `PortalRunCampaign:20803` | `finishable` | 3 or 5 | yes | finish a hurt mob |
| `PortalRunCampaign:20816` | `cubeTooFar` | none | log | only gates a line; the cube is let be either way |
| `PortalRunCampaign:20841` | `onFootInReach` | 3 | yes | fight what is in reach |
| `SeaWayOut:375` | `mob` | 16 | **no** | a target counts with no sight; whether to dig out |
| `Threats:66` | `closeBy` | the caller's | yes | a neutral mob as a threat |
