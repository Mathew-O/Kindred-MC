# F-25c4ey — hurt with nothing to eat, a player walks out to look for animals and dies

Date: 2026-12-23
Agent / branch: Claude CENSUS 2, at the lead's word; from [e40c14's deaths](eval/e40c14-7e487ea/visits-and-deaths.md)
Build read: e40c14, `7e487ead`; beside it e40c13, `2fc0e752`. Ten seeds each. **A read of consoles; no code.**

Status: open. The read is done; the design is not written.

## The rule as it is

`PortalRunCampaign`: in the Overworld, by day, under 10 health, with nothing edible in the bag and the food bar under 18, a player does this before anything else but a fight or a hole-up. It climbs to the surface if it is below,
hunts an animal in sight, else fishes, else explores for animals. There is no limit on how far or how long, and nothing in it asks what it wears, how hurt it is, or whether it knows of an animal. At night it does not start.

MODES has why the bag is empty (F-25c4ej), which comes before this. This is what to do once it is.

## How many, and how they end

An errand is a run of "hurt and out of food" goals, a pause of up to 1,200 ticks let stand; those of 20 ticks or less, or within 60 ticks of a death, left out. "Died" is a death within it or in the 1,200 ticks after. So the 23 here are
not quite the 21 on the deaths' page, which goes by the last errand before each death.

| | e40c13 | e40c14 |
| --- | --- | --- |
| Errands | 70 | 91 |
| **Died** | 12 (17%) | **23 (25%)** |
| Ate | 22 | 31 |
| Went on to something else, unfed | 21 | 23 |
| Dusk came | 9 | 10 |
| The run ended | 6 | 4 |
| Median length, ticks | 4,559 | 4,938 |

## What told them apart, e40c14

| | Errands | Died | Ate |
| --- | --- | --- | --- |
| **It saw or remembered an animal** | 26 | **2** | **22** |
| **It never did** | 65 | **21** | 9 |
| No armour | 45 | 16 | 15 |
| Armour | 44 | 7 | 16 |
| Set out at dawn | 43 | 12 | 17 |
| Set out by day | 33 | 7 | 9 |
| Set out in the afternoon | 15 | 4 | 5 |
| Below Y 50 | 45 | 11 | 10 |
| At Y 50 or up | 46 | 12 | 21 |

- **An animal known is the whole difference.** e40c13 says the same: with one, 2 of 17 died and 13 ate; without, 10 of 53 and 9. Part of this is how it is counted: a player that finds one has, by then, lived long enough to.
- **Armour halves it.** e40c13: 10 of 44 without, 2 of 26 with.
- **The hour does not matter much.** The rule starts none at night. 22 of the 23 died by day.

## The 23 who died

- **By:** skeletons 6, creepers 4, zombies 3 (and a zombie villager), falls 4, spiders 2, an enderman, a witch, a wall. A stone sword was the last weapon in hand for 19.
- **When:** from 108 to 12,279 ticks after setting out, the median 3,407. **How far:** 8 to 308 blocks, the median 73.
- **Since the death before:** 1,675 ticks at the shortest, the median about 43,000. Two were first lives. Most had been alive half an hour or more and had tools to lose, but 16 had no armour.
- **Health at the death's own replay** is no guide to the start, and no line gives health as an errand begins. That is not known.

## What else was there at that moment

| | Of the 21 with a replay | |
| --- | --- | --- |
| Blocks enough to wall itself in (12 or more) | **20** | |
| The makings of a fishing rod | 6 | whether water was near is not known; one errand of the 91 fished |
| Bread's three wheat | 0 | |
| A spider eye | 3 | not edible as the rule counts it |

- **A teammate with food was never there.** In none of the 23 was a teammate within 48 blocks with a point of food in the bag, going by each one's last bag line. In the 91 it was so once.
- **Food in a furnace** was not counted.

## What a person would do

At food under 18 nothing heals, so waiting alone does not help either: walled in with an empty bag it is safe and stays hurt. A person would go for an animal they know of, by the shortest way, and come back; with none known they would first
fish or make bread, and only then look, near home, giving every mob a wide berth. **What a player has to lose matters too:** one with no armour loses its tools and its place by dying, and wakes fed and healed.

## Remaining

1. MODES's cause read of the empty bags (F-25c4ej), so the two fit.
2. One design to the lead.
3. A STAGED fixture, criteria first.

Scripts: `eval/e40c14-7e487ea/visits-and-deaths/ey.py` and `eystat.py`.
