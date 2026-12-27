# F-25c4gw — No room for its bed on that side, and it asks for it all night

Date: 2026-12-27
Agent / branch: Claude CENSUS 2, `claude/f25c4gw-wet-bed-room-1227`, at the lead's word; found by the lead, and by Claude (CI SPEED) in a kept moment
Status: in review; every bar of the count met

## What was seen

Shut in for the night with its bed, a player digs two cells beside its pocket for it. "Room for its bed" was then refused every tick:

| Player | Refusals | Why |
| --- | --- | --- |
| main-t72c, 505 Sol | 3,582 | Nothing solid to break |
| main-t72c, 505 Echo | 3,601 | Out of sight, a portal block in the way |
| main-t73, 606 Echo | 3,600 | Out of sight, a portal block in the way |
| main-t72c, 202 Kindred; main-t76, 101 Kindred | 116; 42 | Nothing solid to break |

The first three are a whole stuck spell each. No refusal for the portal's reason is in main-t76 or e40c15, by the lead's count.

- **The water was its own.** In 505 Sol's next recording water stands in the cell it was in at level 3, and in the two it dug at 4 and 5. The test of a side looked for a fluid all round the room, but not in the player's own cell.
- **In its portal** it does not see the cell past the portal's blocks. Both had just come home through it at night.

## The rule

- No side is chosen while its own pocket has a fluid in it.
- A side found filled as it is dug is set aside for the night, and another tried.
- A side whose breaks are refused for 60 ticks running, whatever for, is set aside too. A break that goes, or 20 ticks with none asked, begin that again.
- With no side left the bed stays in the pack and the night goes on as it does with no room beside it. The morning forgets it all.
- **Its lines:** "F-25c4gw: … makes no room for its bed at … tonight: …" for each side, and the older "keeps its bed in its pack tonight: …" with this row's ID, each reason once a night.

## The count

STAGED, `NativeBedWetRoomGameTests`, 600 ticks of held night in rock, on `d1199adc3`; main is the same cases on `24691c45c`. The criteria were committed before any counted run.

- **WET:** water runs into its own cell along a tunnel. **GATE:** it stands in its lit portal, rock on both faces. **FILL:** a dry pocket, and the fixture sets water in the first cell it digs for the bed.
- Each passes when it is alive, its bed is down or it said why not, and no more than 5 breaks for the room were refused; in GATE 260, for two faces from each of the portal's two columns.
- **DRY, the guard:** its bed is down in its room.

| Case | Main, ten | With the change, forty | Breaks refused, main | With the change |
| --- | --- | --- | --- | --- |
| WET | **0** | **40** | 537 to 542 | 0 |
| GATE | **0** | **40** | 577 or 578 | 245 |
| FILL | **0** | **40** | 582 to 584 | 0 |
| DRY, a guard | 10 | 40 | 0 | 0, its bed down in 67 to 74 ticks |

- **In GATE it still takes some 12 seconds:** four times sixty ticks, as the portal is two wide.
- **GATE's limit was 130 in the first draft,** for two faces. The trial showed four, and it was set to 260 before the count.
- **Its night after:** below ground it works on, as it does without a bed's room. Nothing here keeps it in its pocket.
- **Nine bed classes** three times, 26 of 26 each: `BedLeft`, `BedPocket`, `BedRetry`, `BedRoomCover`, `BedTakeUp`, `LakeBedClimb`, `SeabedWater`, `WakeAtBed`, `WakeAtLeftBed`.
- **No corpus gate,** by the lead's word: the change only takes a step away.
- **Counted on this session's machine, not on Actions.**

## The kept moment, uncounted

Main-t76's 101 Kindred at tick 285,700, found by CI SPEED, night falling at once. Played on for its whole 3,600 ticks:

| | Main, three plays | With the change, six |
| --- | --- | --- |
| "Room for its bed" refused, a play | 2,856 to 2,862 | **0** |
| Bed kept for the water in its pocket, said | | 6 of 6 |
| Out of its stuck spell | 0 of 3 | **0 of 6** |

**So here the change ends the asking and not the being stuck.** The one play read further stands in a low flooded passage, its portal 110 off, and goes to and fro between getting out of the water and looking for another way. That is another cause, not looked into here. No one died.

## Remaining

1. On the ladder: no spell of "Room for its bed" refused.
2. How much stuck time that gives back is not shown: see the kept moment.
