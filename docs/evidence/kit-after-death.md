# After a death, the kit: go back for it, or make it again?

2027-01-02, Intelligence, at Engineering's word. A read of e40c22's ten three-player games, 30 players, 68 deaths. **Chosen by Engineering the same day: going back, F-25c4ir and F-25c4iq. B is dropped. Then the reason I gave for doing F-25c4ir first turned out wrong; see [the correction](#correction-what-lost-the-four-nearer-kits). The walk back (F-25c4iq) is built, its scenes and bar are below, and it is counted, every bar met; F-25c4ir is counted too, every bar met.**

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
| Overworld, 71 and 72 blocks off: a walk was offered and failed (505 Sol, 8675309 Echo), and each died on and on after it | 10 | no: one lay under water with drowned by it, and one walk was broken off by a zombie at night |
| The Nether (303 Kindred, 404 Sol, 505 Echo, 606 Kindred, 707 Echo, 707 Sol) | 10 | no: the kit is behind the portal |
| It never had armor (202 Kindred) | 1 | no |

- **Two nearer kits stand before ten of these deaths.** Echo died six times after its first loss, Sol four times. What lost those kits is in the correction below. From the second death on they had no armor to go back for.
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
| Of the 24 deaths | 3 directly | Few. Three of the 24 ever held the iron. The goal's own order already puts shield and chestplate first |
| What it costs | One or two minutes unarmored, toward what killed it | A longer stay unarmored underground, where the iron is |
| What would count against it, ten full games | Deaths on the walk, 2 or more in ten walks; kits reached in fewer than half; a second walk to a place already found empty, 1 or more | Chestplates again no sooner than now: the middle of those who got one is 45,000 ticks |

## Correction: what lost the four nearer kits

I had written that the walk back takes turns with "a weapon first", and that finishing a walk once begun stands behind ten of the 24 deaths. **The first half is so, the second is not.** Read line by line, each of the four walks ended for another reason:

| Player | Off | How it ended |
|---|---|---|
| 404 Sol, 37213 | 42 | It got to 12 blocks over the kit, at night. **No walkable route** down to it |
| 8675309 Kindred, 75727 | 95 | A weapon and a pickaxe first, then **no walkable route** to the kit at Y 2 |
| 8675309 Echo, 225842 | 72 | It went down to the water. The kit lay under it, a drowned attacked, and its breath was too short for the way |
| 505 Sol, 150273 | 71 | A zombie attacked it on the surface, at night, by where it woke. Dead 1,658 ticks after waking |

- **The turns are real, and come from something only the server knows.** `recoverDrops` leaves the walk off while a hostile mob by the kit has a piece of it in its sight (`watched`), however far off the player is. STAGED, on main: a zombie by the kit in the open and behind a wall by turns. The player went off and on its walk at each turn, 62 blocks away. **But it still had its chestplate after 299 and 471 ticks,** two plays of two (a play before them broke the chestplate by its own staged blow and tells nothing). So the turns cost time and lost nothing there. **That is a third place where a player used what only the server knows.** It has to go in any case.
- **Two of four ended for want of a walkable way down, and eight of the twelve far kits lie at Y 31 or lower.** So a walk from farther off may end over the kit as well. That is now the main doubt about F-25c4iq, and the consoles can't settle it: they don't say whether the mine's own way was still open.

**So what first?** Not a walk that is finished. Before either is built, one thing has to be known: **from where it wakes, does the player know a way to where it died?** A line in the log at each waking would say it in real games: how far, by day or night, and whether its own walk planner finds a whole way, part of one, or none. It changes nothing a player does.

**How narrow the base is.** The nearer kits are four walks of four players, and the ten deaths after two of them are two players dying on and on. The far ones are twelve lives in six games.

**What holds for whichever is built** (Engineering): a second death by the kit ends it for good; so does a place found empty, or not reached in a bounded number of tries; by night and unarmed it shelters first; it looks before it goes in; no rule reads whether ground is loaded, how old a drop is, or what a mob can see.

**What I don't know.** Whether a player with its kit back would have lived: 16 of the 68 died in the Overworld in armor. Whether the way down to the eight deep kits is still open. And these were games of three; a player alone has nobody to ask for iron, and nobody to take its kit either.

**Not looked at: a second set.** A person with iron to spare keeps a spare chestplate at home. It would answer the Nether's ten as well. Left for later, at Engineering's word.

## Can it walk back at all? Four scenes on main

`NativeKitFarGameTests`, STAGED, no repair in it: a flat field by day, no mob. The player is set where it would have woken and given a walk to the place, again and again, until it is there or comes no nearer.

| Scene | Off | On main, one play each; OPEN and NEAR twice |
|---|---|---|
| OPEN: the place on the grass | 147 | there in 419 ticks, one walk |
| NEAR: 34 down, at the foot of its own straight stair, the mouth on the way | 151 | there in 730 ticks |
| BEYOND: the same stair, its mouth farther off than the place | 130 | there in 702 ticks |
| BRANCH: as BEYOND, and 24 along a level tunnel from the foot | 112 | there in 795 ticks |

**So want of a way down its own open stair is not the fault, and F-25c4iq goes on as chosen.** What this leaves open:
- One play each, on flat ground, with a straight and whole stair. Real mines have drops, water, filled holes and caves. Two of the four walks in e40c22 did end for want of a walkable way, and why isn't known.
- The planner isn't given the way: it searches the loaded ground itself, seen or not. So these say that a way is found, not that it is remembered. What the player remembers of its way in is cleared at its death.
- One walk may aim 160 blocks off at most. Of the twelve far kits, six lay farther (164 to 256). Those need more than one walk.

**The scene's own fault, found in the reference build's first count** (run [53309828780](https://github.com/Mathew-O/Kindred-MC/actions/runs/53309828780), `8ffc7a7ad`, 40 servers): **BEYOND 39 of 40,** the other three 40 of 40. Given up at tick 6 with the player not yet off. Its walk was taken and had not begun, as no work begins before its admission is stored. The scene read "nothing running" as "the walk ended, no nearer", asked again, was refused, and after four such ticks gave up. In 158 of that run's 160 plays this gap was one tick or none, in one two, and in the red one four. Engineering and I read it alike, apart.

**Mended, staging only:** a walk has ended only if it was seen running and is running no more; an ask refused is no walk; one not seen running within 60 ticks fails in its own words, "its walk never began", which I saw in all four cases with a task that doesn't exist. No other class of ours has this shape: `NativeKitFar` alone reads the running skill as empty. Counted again from zero beside the other five classes of the build; the 39 of 40 stays as it is.

A first and looser mend, `69420ea3c`, was dropped the same hour. Its count, run [53313782620](https://github.com/Mathew-O/Kindred-MC/actions/runs/53313782620), was cancelled by me: 28 servers ended, all four cases held in each, 4 were cut off. It decides nothing.

## F-25c4iq: back the way it came

Engineering, 2027-01-02, after the four scenes. **The planner searching loaded ground the player has never seen is a server-only reading, in all walking and not only here. This repair doesn't change it.** It leans on it as little as it can.

**What it goes by.** A player remembers its way in step by step from the last open sky (`waysIn`), and a death clears that. A person remembers it. So the last way in to where it died is kept over the death, and the walk back follows it.

**The rule.**
1. Dead in the Overworld with armor on: the place, its way in and the time are kept, whether the ground is loaded or not and however far off it wakes.
2. By night and unarmed: its shelter first, the walk in the morning.
3. To where its way in began, or to the place itself if it died under the open sky: by the planner, in walks of 128 blocks at most.
4. Down its own way, by the steps it remembers, a leg at a time.
5. In sight of the place it looks. What goes in is F-25c4ir's; until that is built, as on main.
6. **It ends for good,** with the reason said: the pieces had; none seen there; a leg of the way not walked in three tries, the climb out of a hole first if it is down one; a second death on the walk or within sight of the kit; or 12,000 ticks since the death.

**What only the server knows:** the planner's ground in step 3, as in all walking. Nothing else: no drop, no loaded ground, no drop's age.

### Bar, written before the code

STAGED, a player that dies with an iron chestplate on, the Dragon goal, by day unless said, forty starts; both arms from one commit. The scenes are to be committed before the first counted play.

| Case | Main, 20 | With it, 40 |
|---|---|---|
| FAR: open ground, 141 to 147 off, so beyond what main goes back for | its chestplate back in 2 or fewer | 38 or more, within 1,000 ticks of waking |
| MINE: dead at the foot of its own stair, 34 under the grass, waking 145 to 151 off; the way in put into its memory by the fixture | 2 or fewer | 38 or more, within 1,500 |
| BLOCKED, a guard: the stair filled partway after its death | told | 40: given up with the reason said, in three tries or fewer, alive, and never set out for it again in 1,200 more |
| EMPTY, a guard: the pieces gone | told | 40: looked once, let go, not walked to again |
| AGAIN, a guard: killed a second time on the walk | told | 40: no walk back after that, in 1,200 |
| NIGHT, a guard: waking unarmed at night, the night held | told | 40: dug in, and no step of the walk in 1,200 |
| MORNING: as NIGHT, and day comes 1,200 ticks after it wakes | 2 or fewer | 38 or more: no step by night, out of its hole and its chestplate back within 1,500 of daybreak |
| HOLE: as FAR, but waking six down a hole one block wide, a stone pickaxe and sword in hand, as one that dug for stone to arm itself | 2 or fewer | 38 or more, within 1,500 |
| BARE, **told and not judged:** FAR on the bare field, no tree, 3,000 ticks | 20 | 20 |

- **Two things in the scenes were changed after trials, before any counted play.** With no tree on the field main went all over it looking for logs, and had its chestplate back in FAR by chance, after 699 and 1,433 ticks in two trials. So four bare trunks now stand by the place it wakes, as trees would by a home, and the times, 3,000 before, are 1,000 and 1,500. Going back for it took 412 to 444 ticks in FAR and 646 to 679 in MINE. With the trunks main was still 131 to 137 blocks off after 1,000 ticks, in four trials of four.
- **The forty starts are 40 to 79.** The trials used some of 0 to 39, where the waking place shifts along the other side. So no start that served for mending judges.
- **MORNING and HOLE came later, with a mend, and the count began again from zero** (2027-01-02, before any play of the new one was counted). A trial for F-25c4ir had a player four down the hole it had dug for stone. From there it found "no walkable route" three times in nine ticks, and let its armor go for good. Now a walk over the ground that brought it no nearer, asked again from down a hole, is a climb out first. The first count had begun on the rule without this and is told as that.
- **The bare field stays, as a told case, 20 a side** (Engineering): main gets its armor back there by chance, and a rule shown only where the scene keeps main from it would be half an answer.
- Every failure is read before anything is merged. A walk over 160 blocks isn't staged, as no fixture's field is that wide: a unit test shows its legs.
- `NativeKitBeforeNight`, `NativeArmFirst`, the hand-over and the food classes, three times each.
- **Deaths on the walk are told in every case.**

**What would count against it,** ten full games: a player that dies twice or more going back for one kit, 1 or more; deaths on the walk, 2 or more in ten walks; kits reached in fewer than half of the walks; a place found empty walked to again, 1 or more.

### The first count, stopped by me for the hole

Run [53300596143](https://github.com/Mathew-O/Kindred-MC/actions/runs/53300596143), `c99c2210a`, the rule without the climb out. Told, and added to nothing.

| Scene | Main, 16 starts | With it, 20 starts |
|---|---|---|
| FAR, MINE | 0 and 0 | 20 and 20 |
| BLOCKED, EMPTY | never let go, 0 and 0 | 20 and 20 |
| AGAIN, NIGHT | 16 and 16 | 20 and 20 |

The neighbors passed in all three rounds, 16 cases each.

**Cut off by my cancelling, five plays,** neither failed nor left out for what they showed:
- With the rule: start 59 and start 69, no scene ended; start 77 after EMPTY, MINE and FAR, all three held, so BLOCKED, NIGHT and AGAIN were cut.
- Main: start 43, no scene ended; start 50 after all but AGAIN, which was cut. EMPTY, MINE, FAR and BLOCKED had failed there and NIGHT held.

**The new count plays starts 40 to 79 again.** With the rule the stopped one had no red among them, and the mend came from a play of another case, so nothing was shaped on these starts. If a scene or a start is changed after this for any reason, fresh ones from 80 up.

### The count, from zero: every bar met

Run [53301947096](https://github.com/Mathew-O/Kindred-MC/actions/runs/53301947096), `a1bbf92dc`, main `a6f234fbe` and the two log lines of #1329 in it, one build, 103 servers started and 103 judged, read from the result files.

| Case | Main, 20 | With it, 40 | Ticks with it: least, middle, most |
|---|---|---|---|
| FAR | **0** | **40** | 404, 429, 458 |
| MINE | **0** | **40** | 632, 656, 675 |
| HOLE | **0** | **40** | 681, 760, 959 |
| MORNING | **2**, as many as the bar allows | **40** | 1,650, 1,676, 2,057, of which 1,200 are night |
| BLOCKED, EMPTY | never lets go, 0 and 0 | 40 and 40 | |
| AGAIN, NIGHT | 20 and 20 | 40 and 40 | |
| **BARE, told:** no tree, 3,000 ticks | **20 of 20**, after 681, 771, 2,073 | 20 of 20, after 409, 426, 443 | |

- **No death on the walk** but the one AGAIN stages.
- **The bare field says something about main that a reader must have.** Where nothing holds it at home, main has its armor back every time, and in twice the ticks: looking for logs it goes over the whole walled field and comes within 140 blocks of the place, which its old rule still goes back to. I had called that chance, from two trials. In this field it is no chance. In a game the land isn't walled and the player has work where it wakes; there main never went back from so far, in 12 of 12.
- **Main's two in MORNING,** starts 72 and 73, lie 141 blocks off. Its night's hole brought it under 140, and its old rule did the rest.
- **Neighbors,** `NativeKitBeforeNight`, `NativeArmFirst`, `NativeHandOverCorner`, `NativeTeamShare` and `NativeFoodStock`: all passed in all three rounds.

**What it doesn't show.** Flat ground, no mob, one straight stair, and no kit more than 151 blocks off. Real mines have drops, water and caves, and six of the twelve far kits lay farther.

**Who reads what would count against it:** [`walks.py`](kit-after-death-scripts/walks.py), over the consoles of the one-player reference games. On this run's own logs it finds 280 walks: 160 had, 80 let go, 40 killed by AGAIN, as staged. On main's, and on e40c22's, none.
## F-25c4ir: a mob by the kit, by what the player sees

**On main** the walk back is left off while a hostile by the kit has a piece of it in *its* sight, asked from however far off the player is, armed or not. No player can know that.

**The rule.** The player's own eyes, and its own hands:
1. With a sword or an axe in its hotbar it goes in. The fight is the fight rules'.
2. With neither, a hostile it sees by the kit keeps it away for 600 ticks after it last saw it. "A weapon first" comes next by itself. Then it looks again.
3. It sees none: it goes.
4. By night as well: whether a mob has the kit in sight isn't asked any more, only whether the player sees one. Seen once, it keeps the player in until day.

A second death on the way ends it for good, by F-25c4iq.

**Left as it is, and still only the server's to know:** the night's walk reads how old a dropped piece is and whether its ground is loaded, and for a death without armor on, main's walk looks at the drops themselves from afar.

### Bar, written before any counted play

STAGED, `NativeKitMobGameTests`: open grass by day, killed by a zombie in an iron chestplate some 50 to 60 blocks off, waking with nothing, three oaks the other way. Starts 40 to 79, none used in a trial, 40 a side from one commit.

| Case | Bar with the rule |
|---|---|
| STANDS: the zombie by the kit, let loose as the player wakes | no death in 40; the chestplate back within 5,000 ticks in at least as many plays as on main |
| TURNS: the zombie still, by turns in the open and behind a wall, gone when the player is 24 off | the chestplate back in at least as many as on main |

- **A gain is claimed only if main dies in 6 or more of its 40 plays of STANDS and the rule in none** (p = 0.03, two-sided). I would be surprised not to see it: in the trials main went 15 and 17 times to and fro with the zombie after it, and died in 1 of 3. Asked by Engineering and written before the count. With fewer deaths on main the bar for a gain is missed. Then it is a change for fairness alone, told as that, and goes to Engineering.
- Told for both, whatever they are: the ticks until it has its chestplate, and how often it left its walk. It is a change for fairness, so its cost is told.
- `NativeKitBeforeNight`, `NativeArmFirst` and `NativeKitWay`, three times each.

**Trials, for mending only,** starts 0, 13 and 27: with the rule 3 of 3 in both cases. On main 3 of 3 in TURNS and 2 of 3 in STANDS; the third fought the zombie with its bare hands and died. TURNS took 167 to 955 ticks with the rule and 201 to 213 on main: arming itself first costs time when the zombie would have gone anyway.

### What I expect of the reference games, written before any was read

It sends a player back 150 blocks to where it has just died, and the staged scenes can't say what that costs. The reader tells, for the 120 games: walks set out; armor had; there and nothing left; let go, by each reason; and **died on the walk or within 600 ticks of getting there.** Beside them, how many died again within 3,000 ticks of waking, with a walk and with none.

- **I call it a loss at one walk in five or more that ends in such a death,** from ten walks on. That takes in the earlier mark, 2 deaths on the walk in ten, and is stricter, as it counts the 600 ticks too. Also a loss: armor had in fewer than half of the walks.
- **I expect** about one in eight to die so, armor had in about six of ten, and the rest mostly let go for want of a way down. Two of the four nearer walks in e40c22 ended for that. This is a guess from four walks.
- **Nothing left there** more than once in five means that ten minutes is too long a time to set out in: pieces lie five minutes where the ground is loaded.
- The two kinds of waking aren't alike, so their deaths are told side by side and not tested against each other.

### The first count: both scenes met, a neighbor red

Run [53305315938](https://github.com/Mathew-O/Kindred-MC/actions/runs/53305315938), `fa07b2991`, 83 servers started and 83 judged.

| Case | Main, 40 | With the rule, 40 |
|---|---|---|
| STANDS | 31; **6 died,** 3 had it not back in 5,000 ticks | **40, no death** |
| TURNS | 40 | 40 |

**But `NativeKitBeforeNight` was red, 3 of 3, in its case with a husk by the kit, and the case is right.** The player saw the husk and began its shelter. Down in its hole it no longer saw it, and walked out at night with nothing in hand. Out of sight was out of mind: by day the rule remembers for 600 ticks, by night it didn't remember at all. **Mended:** a hostile seen by its things or about itself that night keeps it in until day. Main knew when the mob had gone; now a kit can be lost for a husk that went off, and that is part of the cost.

**Counted again from zero,** the bars unchanged, the same starts as nothing was shaped on them, and `NativeKitBeforeNight` in all 40 rounds: 40 of 40 in its three cases. Main's six deaths were just the number asked. If it dies less often this time, the bar for a gain is missed, and the two counts aren't added.

### The count from zero: every bar met

Run [53307424110](https://github.com/Mathew-O/Kindred-MC/actions/runs/53307424110), `c16730406`, one build, 123 servers started and 123 judged, read from the result files.

| Case | Main, 40 | With the rule, 40 | Bar |
|---|---|---|---|
| STANDS: armor back, no second death | 30; **10 died** | **40, no death** | no death; main 6 dead or more: met |
| STANDS, ticks: least, middle, most | 1,019, 1,253, 1,490 | 1,176, 1,284, 1,419 | told |
| TURNS: armor back | 40 | 40 | as many as main: met |
| TURNS, ticks | 137, 183, 232 | 141, **927**, 1,043 | told |
| `NativeKitBeforeNight`, three cases | | 40 each | 40: met |
| `NativeArmFirst`, `NativeKitWay` | | all passed, three rounds | met |

10 deaths against none is p = 0.001, two-sided.

**Why main dies there.** It goes 13 to 16 times to and fro, as the zombie has the kit in its sight or not, unarmed, until the zombie is on it. With the rule it turns off twice, arms itself and goes in.

**What it costs.** Where the mob would have gone by itself, some 750 ticks more, as it arms itself first. By night a kit can be lost for a mob that has walked off, which main knew and a player can't. No case shows how often that is.

**What it doesn't show:** one zombie, by day, trees at hand. No archer, no creeper, no two mobs.

**Against it in the reference games,** read by [`walks.py`](kit-after-death-scripts/walks.py): a death in one of five or more such spells, from ten on; armor had after fewer than half.

**And by night, written before any game is read.** Kept in for a hostile it saw, a player can lose its kit though the mob walked off, which main would have known. I call the rule a loss if that happens in **more than one in four of all its moments,** spells by day and nights together, from ten on. Why one in four: in STANDS main died in 10 of 40, and each of those deaths cost the kit as well. A rule that loses kits more often than that takes more than it gives. I expect fewer than one in ten: this walk is asked only within 40 blocks of the kit.

It is read from two lines, log only, which no rule reads: `F-25c4ir: ... stays in tonight, its kit at ...: it saw a hostile`, and, once a night, `...: by the old rule it would go now, no mob has it in sight`. The second asks what the server knows, for the count alone. Both were seen in a trial in which the husk was taken away; the player stayed in. What the reader can't say is whether main, having gone out, would have lived.

**On the code it lands with,** #1331's head `8ffc7a7ad` with the rule and its two lines: run [53310159306](https://github.com/Mathew-O/Kindred-MC/actions/runs/53310159306), `780b49374`, 83 servers started and 83 judged. STANDS, TURNS and the three cases of `NativeKitBeforeNight` 40 of 40 each; `NativeArmFirst` and `NativeKitWay` all passed in three rounds. Rule on only; main's side stays as counted above.

**Read by Engineering, 2027-01-02,** from the result files of both runs, one build in each. On `c16730406`: the rule on, 40 servers, 80 plays, none failed; the rule off, 40 servers, 10 failed, all of them STANDS; the night class 40 servers, 120 plays, none failed. On `780b49374`: 80 and 120 plays, none failed; the neighbors 42 plays in three rounds, none failed. **The side called main is the same build with `kitByEyes` off,** which by reading takes main's branches in `watched`, `recoverDrops` and `kitBeforeNight`; it was not played on main's own jar. The second log line reads `mob.canSee`, which only the server knows: it is reached only once the player is already kept in, and the method returns with no task whatever it finds, so no decision reads it.

## How it was read

[`lives.py`](kit-after-death-scripts/lives.py) over the consoles and results of `claude/corpus-data-e40c22-0102`. A chestplate counts as had again when one is crafted; one found would be missed. Iron is counted as it is picked up. Distances are in a straight line, height included. The time a life's steps took is from the goal's own lines, each held to a minute at most.

## Engineering's choice

**2027-01-02, after the correction.** The first choice, below, rested on the reading that was wrong and is withdrawn.

1. **The log line goes in,** with the next combined pull request, and so into the one-player reference games. It asks only what the player itself knows: its own known ways, no ground loaded for it. It is bounded, once a waking after a death, and leaves no trace in the planner. Shown by the same steps in the same order with the line in and out.
2. **Two scenes on main first, no repair:** open ground with the kit 150 blocks off, by day; and the player's own mine, a stair it dug down to about Y 20, dead at the bottom, waking 150 blocks away. Does its planner find the way back down its own stair? A person remembers a tunnel they dug. Red for want of a way: that is mended first, "a player knows the way it dug". Green: F-25c4iq as chosen.
3. **F-25c4ir becomes the server-only reading, alone.** `watched` goes. Whether to go in is decided by what the player sees when it gets there: it looks first; armed it may fight; unarmed it waits or leaves; a second death within sight of the kit ends it for good. Bar, before any play: the kit back in at least as many of 40 plays as on main, and no death in 40 with the zombie by it. It is a fairness change, so its cost is reported whatever it is.

Not now: digging a new way down to a kit, and the spare set.

### Withdrawn: the first choice

2027-01-02: **A, in the two steps above and in that order.** F-25c4ir is "a walk begun is finished", F-25c4iq is "from farther off". B is dropped: 3 of 24 ever held the iron. Step 1 rests on two players who died on and on, and says so on its own page.

The walk gets an end, in the rule and in its bar: it looks before it goes in; a second death within sight of the kit ends it for good; a place it can't get to, or finds empty, is let go and never walked to again; by night and unarmed it shelters first. No rule reads whether ground is loaded or how old a drop is. The spare set is left for the open-play work, as a want and not a rule.
