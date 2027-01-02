# After a death, the kit: go back for it, or make it again?

2027-01-02, Intelligence, at Engineering's word. A read of e40c22's ten three-player games, 30 players, 68 deaths. No code, nothing counted. Which candidate is built is Engineering's choice.

**In short.** After a death far from home no player ever went back for its kit. It then went 30 to 92 game minutes without a chestplate, or never had one again. The kit lay 80 to 256 blocks off. Making armor again fails for want of iron, not because the goal comes first. **I would build the walk back, and not "armor before the goal".** But the walk reaches only 3 of the 24 unarmored deaths directly, and most of these kits lie deep in the mine the player died in.

## The twelve kits too far off

Died in the Overworld in armor, 80 blocks or more from where it came back, and no walk back was ever offered. The cause is in `PortalRunCampaign.recoverDrops`: it forgets the place for good once the ground there isn't loaded, or is more than 140 blocks off.

| Player | Off | At Y | When | A chestplate again after | What came next |
|---|---|---|---|---|---|
| 101 Kindred | 164 | 31 | day | 44,100 ticks | died in the Nether, in armor |
| 101 Echo | 242 | -25 | day | never, 34,300 to the end | |
| 202 Kindred | 109 | 81 | day | 45,000 | lived to the end |
| 202 Sol, first | 172 | -51 | day | never | **died unarmored after 28,500** |
| 202 Sol, third | 198 | -49 | night | 110,500 | lived to the end |
| 20261030 Kindred | 153 | 81 | day | 36,400 | lived to the end |
| 20261030 Echo | 148 | -11 | day | never, 185,400 to the end | |
| 20261030 Sol, first | 256 | -50 | day | 35,800 | died in armor |
| 20261030 Sol, second | 176 | 31 | day | 74,800 | died in armor |
| 20261030 Sol, third | 159 | 66 | night | never | **died unarmored after 33,400** |
| 31102026 Sol | 147 | 19 | night | 108,400 | died in the Nether, in armor |
| 404 Kindred | 80 | 64 | night | never | **died unarmored after 64,200** |

- **Time without a chestplate: 800,900 ticks, 667 game minutes,** in twelve lives. That is 9% of all the play in the batch.
- A walk of 256 blocks is about 1,200 ticks. Five minutes are 6,000.
- **Eight of the twelve kits lie at Y 31 or lower,** in the mine the player died in, often with what killed it. The way there is its own dug way. Whether it is still open can't be told from the consoles.
- Four died at night.

## The twenty-four who died again without armor

| Where the last kit in armor was lost | These deaths | Could a walk from farther off have changed it? |
|---|---|---|
| Overworld, far off (202 Sol, 20261030 Sol, 404 Kindred) | 3 | yes |
| Overworld, 71 and 72 blocks off: a walk was offered and failed (505 Sol, 8675309 Echo), and each died on and on after it | 10 | no; a walk that is carried through might, for Echo's |
| The Nether (303 Kindred, 404 Sol, 505 Echo, 606 Kindred, 707 Echo, 707 Sol) | 10 | no: the kit is behind the portal |
| It never had armor (202 Kindred) | 1 | no |

- **The two near kits weigh most.** Echo's lay under water. Its walk there and "a weapon first", a climb for logs, took turns, and it went down and up again. It died six times after that. Sol's lay by lava, at night, with mobs at it; it died four times.
- **How long they lived:** 622 to 108,700 ticks. Fifteen of the 24 lives were longer than 17,000, about 14 minutes.
- **Iron:** the pickups of each life add up to 8, a chestplate's worth, in **3 of the 24** (404 Sol, 505 Sol, 606 Kindred). Thirteen picked up none at all.
- **What they did:** in the long lives most time went to food, waiting for daylight, and "the Nether trip's kit", which is already shield and chestplate first: up to 52% of a life. Flint for the End fight took 4 to 20% in eight of them.
- **What killed them:** ten fell to zombies, four were shot by skeletons, two each fell to creepers, spiders and drowned. In most the last step was a fight or a flight.

## What a person would do

They know where they died, what they carried, and that things left lying vanish after five minutes while someone is near. They don't know which ground is loaded.

- **By day, or with the kit in a mine they know: straight back,** with a stone sword and something to eat made or found on the way, not first.
- They look before they go in: what killed them may stand on it.
- They take the chestplate and the shield first and leave the rest if they must.
- After more than five minutes they still go and look, if it isn't far out of their way, as the things may be there. That is honest for the player too: it can't know, so it goes and sees. **No rule may read whether the ground is loaded, or how old the drop is, before the player sees it.**
- At night, unarmed, they wait for the morning.
- A kit in the Nether they mostly give up, if the portal isn't at hand.

## The two candidates

| | A: go back from farther off | B: make armor before taking up the goal |
|---|---|---|
| What it is | The place is kept in the player's own memory. By day, up to some 260 blocks, it walks there first, by its own known ways. Empty, or not reached: let go for good | After a death in later life, iron for a chestplate and shield before any other step of the goal |
| Of the 12 far kits | All 12 would be walked to, the four of the night in the morning | It would shorten the 30 to 92 minutes by the time now spent on other steps, not by the search for iron |
| Of the 24 deaths | 3 directly. The 10 after near kits only if a walk begun is also finished | Few. Three of the 24 ever held the iron. The goal's own order already puts shield and chestplate first |
| What it costs | One or two minutes unarmored, toward what killed it | A longer stay unarmored underground, where the iron is |
| What would count against it, ten full games | Deaths on the walk, 2 or more in ten walks; kits reached in fewer than half; a second walk to a place already found empty, 1 or more | Chestplates again no sooner than now: the middle of those who got one is 45,000 ticks |

**My choice: A, in two steps,** each with its own case and count.
1. **A walk begun is finished.** While the walk back is on, "a weapon first" and the night's shelter don't take turns with it: they come before it or after it. It is the smaller change and stands behind more of the 24 deaths.
2. **From farther off,** as above. This one answers the 667 minutes.

**What I don't know.** Whether a player with its kit back would have lived: 16 of the 68 died in the Overworld in armor. Whether the way down to the eight deep kits is still open. And these were games of three; a player alone has nobody to ask for iron, and nobody to take its kit either.

**Not looked at: a second set.** A person with iron to spare keeps a spare chestplate at home. It would answer the Nether's ten as well. Whether a first life has eight iron to spare by then can be read from the same consoles, if wanted.

## How it was read

[`lives.py`](kit-after-death-scripts/lives.py) over the consoles and results of `claude/corpus-data-e40c22-0102`. A chestplate counts as had again when one is crafted; one found would be missed. Iron is counted as it is picked up. Distances are in a straight line, height included. The time a life's steps took is from the goal's own lines, each held to a minute at most.

## Engineering's choice

2027-01-02: **A, in the two steps above and in that order.** F-25c4ip is "a walk begun is finished", F-25c4iq is "from farther off". B is dropped: 3 of 24 ever held the iron. Step 1 rests on two players who died on and on, and says so on its own page.

The walk gets an end, in the rule and in its bar: it looks before it goes in; a second death within sight of the kit ends it for good; a place it can't get to, or finds empty, is let go and never walked to again; by night and unarmed it shelters first. No rule reads whether ground is loaded or how old a drop is. The spare set is left for the open-play work, as a want and not a rule.
