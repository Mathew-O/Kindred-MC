# F-25c4ht: walking back again and again to iron ore it never gets

Date: 2026-12-28
Agent / branch: Claude, CI SPEED, at the lead's word; from [e40c18's slow work](eval/slow-work/e40c18.md)
Build: read only, forty full games: e40c16 (both arms), e40c17, e40c18
Status: resting (read; the lead's mark; no code)

**No one reason is half of them. The largest is that no walk leads there from where the player stands: two trips in five of the minutes. What they share is that a later trip stops where an earlier one did.**

## How it was read

327 ores were walked back to three times or more and never mined, nor one within 3 of them. Walks less than 400 ticks apart are one trip ([whyore3.py](eval/ore-walks/whyore3.py)): 1,149 trips, 187 minutes, each walk capped at 600 ticks. Forty of the 327 were drawn by lot and are printed with what the player did at the end of three of their walks ([forty.txt](eval/ore-walks/forty.txt)).

## What stopped the trips

| What stopped it | Trips | Minutes | From the third trip on | Main cause of | Of the forty |
|---|---|---|---|---|---|
| **No route on from there** | 546 | **77.3** | 37.2 | 127 | 9 |
| Walked as near as it could, short of it by 17 or more | 130 | 48.5 | 15.7 | 76 | 10 |
| A mob | 90 | 17.0 | 4.5 | 32 | 8 |
| Its breath too short | 30 | 10.0 | 3.1 | 15 | 3 |
| A route blocked or under water | 21 | 7.9 | 4.0 | 11 | 0 |
| In the water, out of it first | 43 | 7.1 | 3.5 | 12 | 4 |
| Another ore, another errand, night | 260 | 7.6 | 2.7 | 33 | 4 |
| Within 16 of it, and not taken | 29 | 11.6 | 4.4 | 21 | 2 |

"No route on" and "as near as it could" are the ground's: 126 of the 187 minutes. A walk back may end part of the way, and then counts as done; the next one from there is refused. **Of all refused trips to ores walked back to twice or more, 729 of 881 stopped more than 40 blocks off.**

## Why it goes again

- A refused walk back leaves such walks alone for a minute (`leadFailedUntil`), whatever the ore.
- The ore's sighting is let go when the ore's own cell was set aside. Past 96 blocks the walk goes to a leg's end, so it is the leg's end that is set aside, and the sighting stays.
- Let go or not, it is noted again the next time the ore is seen from afar, across a cave say.
- Nothing remembers how near an earlier trip came. **516 of 820 later trips came no nearer than one before.**

## Three rules weighed

Over all 762 ores walked back to twice or more, got in the end or not ([whyore4.py](eval/ore-walks/whyore4.py)):

| Let be after | Ores let be | Minutes spared | Of it to ores never got | Got after that all the same |
|---|---|---|---|---|
| the third walk | 471 | 87.3 | 73.6 | **61** |
| the second trip stopped by the ground | 293 | 76.8 | 67.0 | 27 |
| **a trip stopped by the ground that came no nearer than one before** | 257 | **69.6** | 60.7 | **21** |

The last spares four fifths of what the first does and gives up a third as many ores. It is a reckoning from logs: what the player does with the time instead isn't in it.

## Outline

- **When:** a walk back ends refused, or done short of the ore, for the ground (not for a mob, night, water or another errand), and the player stands no more than 3 nearer to the ore than an earlier trip's end did.
- **What:** that ore, and any within 3 of it, is let be, by its own cell and not by the leg's. A sighting from afar doesn't bring it back.
- **Until** it has it within reach and in sight, or a day (24,000 ticks) has passed. Not "for that life": a day is enough to end the circle, and the ground does change, by its own digging.
- **Not touched:** ore it walks to because it sees it now; the walk to coal or diamonds seen before, unless the lead wants those too.

Cases, bars to be agreed: a kept moment of the circle, if one stands within a trip of it; staged, an ore seen across a ravine with no way over, a second ore farther off that can be got: the second in hand. Guards: an ore a zombie kept it from twice; an ore reached on the second trip by another way.

**Not looked for yet:** what a player does in place of the walk, and whether a dig toward the ore, 40 blocks and more, would be worth it. "Dig down toward iron" already follows many of the refusals.

## Rests, the lead's word

The narrower rule is the better one, but it is 1.7 minutes a game, and in e40c18 only 9 of its minutes are stuck ones. **Back** when ten full games have 15 stuck minutes or more of it, or when nothing larger is left; then built as outlined, iron only.
