# F-25c4hp: a frame let go with most of it cast is taken up again

Date: 2026-12-27
Agent / branch: Claude, CI SPEED (claude/f25c4hp-frame-again-1227), at the lead's word; parts C and D of [F-25c4hk](F-25c4hk.md)'s outline
Build: on F-25c4hk's head, with F-25c4gb and F-25c4du2 in it; main `2ba6daad4`
Status: open (outline agreed; built, not yet read by the lead, not counted)

Three frames of thirty games were let go with 7, 9 and 8 of ten cast, their players near them again with lava in hand, 3 blocks or more from where they had let go, within 37 to 738 ticks. 160,509 ticks went by to those players' next lit portals. Echo of 404 stood one block from nine obsidian and worked on another frame.

## The rule (`KeptFrames`, asked from `castPortal`)

- **Remembered:** a frame let go with 6 or more of its obsidian standing, two at most; a third pushes out the one with least. With it: where the player stood, why it was let go, the world.
- **Taken up again** in place of the frame it works on or looks for, asked once in 40 ticks, when all of this holds:
  - in the same world, within 8 of its stand, a walk of 24 steps at most to one of its stands;
  - lava and water in hand, no mob after it, 6 health or more;
  - 6 or more of its obsidian standing now, by the world and not by memory, and more than in the one it works on;
  - what let it go has changed: for no way, reach, sight or a mould it stands 3 or more from that place; for a block it couldn't harvest it holds a tool that does; for water in it, never.
- **A walk not found** isn't looked for again until it stands 3 or more off.
- **Once.** Let go a second time it is forgotten, its moulds with it.
- **The frame it leaves** is not given up. It is remembered only if it has 6 itself.
- **No new site across it:** its frame, opening, row in front or the row over them on the remembered frame's cells or the row behind. The dig for room for a frame keeps off them too: staged, it took a mould out.
- **No room:** no site found for 1,200 ticks, and the moulds are given free, the obsidian not.
- **Never while a teammate's told portal is walked to,** nor once one is lit: `toldPortal` stands before the cast, and with a lit portal nothing is cast.
- **Its lines:** "F-25c4hp keeps", "takes up again", "forgets", "gives the moulds free".

**Not as the outline had it: it doesn't outlast a restart.** The goal's memory is written into kept moments only; after a restart the campaign keeps none of its frames. A kept moment has them from now on.

## Cases (`NativeFrameAgainGameTests`; the rules one by one in `KeptFramesTest`)

| Case | Ground | Passes when | Bar |
|---|---|---|---|
| BESIDE | 404 Echo's kept moment, tick 53,360; the frame put in as let go from where it was, since a moment of that day holds none | the tenth cast in it within 300 ticks | 40 of 40; main red in 14 of 20 or more |
| MOULDS | an open hall, eight cast, moulds behind; the player three behind it, as 202 Sol was | it casts in another, or the ninth in this, every obsidian and mould still there, within 1,200 | the same |
| ONCE (guard) | nine cast, no mould to be had | taken up once, let go, forgotten, not again to 2,400 | 40 of 40 |
| FEWER (guard) | six in the one let go, seven in the one it works on, side by side | the eighth cast in that | 40 of 40 |
| NO ROOM (guard) | shut in bedrock behind the frame | the moulds given free and a site held within 2,400 | 40 of 40 |
| FAR ROUND (guard) | bedrock between, six off by line and some forty steps round | it casts in one of its own, the old one not taken up, no more than 200 ticks later than main | 40 of 40 |

On main BESIDE is as recorded, and in the others the frame is held as its own with no site: what main knows.

## Tried at `0f24466c5`, twenty plays a case, not counted

| Case | With it | Main `2ba6daad4` |
|---|---|---|
| BESIDE | 20 of 20, the tenth cast at tick 38 to 40 | red 20 of 20 |
| MOULDS | 20 of 20, at 165 to 173 | red 20 of 20, a mould gone at 156 to 161 |
| ONCE | 20 of 20 | not played |
| FEWER | 20 of 20, at 164 to 169 | not played |
| NO ROOM | 20 of 20, at 1,337 to 1,342 | not played |
| FAR ROUND | 20 of 20, at 142 to 165 | 20 of 20, at 149 to 163 |

The 22 casting classes, the four new ones and `ReplayGameTests`, once: 172 of 172. The adapter's unit tests, once: no failure.

## The mark, the lead's, for its first thirty full games

Frames with 6 or more cast, let go, stood within 8 of again with lava in hand and not taken up: 0 done, 1 read, 2 or more back. Told beside it: ticks from letting go to that player's next lit portal, how often one was taken up, how often the moulds were given free.
