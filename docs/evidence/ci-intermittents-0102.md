# How often the full suite is green at the first try, 2026-12-28 to 2027-01-02

Date: 2027-01-02
Agent / branch: Claude (Research Data), claude/scoreboard-2-0102, at the Engineering lead's word
Status: a count. No case was changed, re-run or judged. The earlier count is [2026-12-22 to 2026-12-23](ci-intermittents-1223.md)

## The count

Every finished `build.yml` run begun from 2026-12-28 00:00 to 2027-01-02 10:27 UTC: 275, read from their results files with [`fixture_ledger.py`](../../tools/support-batch-01/fixture_ledger.py). 137 have a first attempt with all six gametest shards. A re-run is left out, as it is asked for because something was red.

| | Runs | Share |
| --- | --- | --- |
| **Green at the first try** | **84 of 137** | **61%** (95%: 53% to 69%) |
| Runs with no game code or scene changed: green | 25 of 52 | 48% (35% to 61%) |
| Pushes to main: green | 15 of 29 | 52% |
| Red at the first try | 53 of 137 | 39% |
| Red only for cases the change can't have caused, or that were red elsewhere too | 46 of 137 | **34%** (27% in the earlier count) |

Of the 53 red runs, 35 had one red case, 17 two and 1 three. 27 of the 53 held no game code at all.

**In plain terms:** half the time, a change that can't alter the game still fails the suite once. It was not looked into why those runs do worse than the rest; by day, 28 December was 37 of 53 and the days after 47 of 84.

**How a red was placed**, by script, from the changed files. *Can't have caused it:* no Java, resource or build file changed. *Red elsewhere too:* the same case passed again on the same commit, or was red in another run. That second test is weaker: a change could make a shaky case worse. Left over are 7 runs: 2 with a changed scene among their reds (one of them, #1307, red on purpose), and 5 with a case seen red only there.

## What mending would buy

| Mended, by sightings | Runs green at the first try |
| --- | --- |
| None, as it was | 84 of 137 (61%) |
| The first 5 cases | 90 (66%) |
| The first 10 | 100 (73%) |
| The first 15 | 104 (76%) |
| All 66 | 137 |

So five owners help a little, and the rest is a long tail: 43 of the 66 were seen once. By kind, more is gained: **the blaze scenes together are 23 of the 109 sightings**, in 8 cases, and `NativeTossLength` another 9 in 3.

## Every case seen red

Sightings count every attempt, re-runs too. *Runs by change:* no game code / game code but not this scene / this scene changed. *Flips:* passed and failed inside one run, so on the same commit.

| Case | Red of played | Last seen | Runs by change | Flips |
| --- | --- | --- | --- | --- |
| `NativeBlazeRoundWall.hiddenBehindAWallWithTheBlazeComeRoundItToWithinReachItHidesAgainAndLives` | 7 of 177 | 2027-01-01 | 3 / 4 / 0 | yes |
| `NativeBlazeHurt.badlyHurtByABlazeWithNothingToEatItIsNotSentBackIntoTheFightAgainAndAgain` | 5 of 181 | 2027-01-01 | 2 / 3 / 0 | yes |
| `NativeBlazeWorldCover.badlyHurtWithNothingToEatAndItsWayHomeInSightItGetsBehindAWallOfTheFortress` | 4 of 181 | 2026-12-31 | 1 / 3 / 0 | yes |
| `NativeKnownWay.cutSinceItGivesTheStairsUpAndDigs` | 4 of 99 | 2027-01-01 | 4 / 0 / 0 | yes |
| `NativeTossLength.aHoglinKeptOnItFortyBlowsNeverThrowsItIntoTheLava` | 4 of 180 | 2026-12-28 | 1 / 3 / 0 | yes |
| `NativeBlazeRhythm.aBlazeBehindAWallAsItLightsUpIsClosedOn` | 3 of 178 | 2027-01-02 | 2 / 1 / 0 | yes |
| `NativeFrameAgain.aFrameFarRoundIsNotGoneBackTo` | 3 of 130 | 2027-01-01 | 2 / 1 / 0 | yes |
| `NativeFramePlaceTaken.aBatInItsCornersPlaceIsWaitedFor` | 3 of 132 | 2027-01-02 | 1 / 2 / 0 | yes |
| `NativeShutIn.withOneOfThemInSightItsPlanWaits` | 3 of 110 | 2027-01-02 | 2 / 1 / 0 | no |
| `NativeTossLength.aZombieKeptOnItTwentyBlowsNeverKnocksItIntoTheLava` | 3 of 180 | 2026-12-28 | 0 / 3 / 0 | yes |
| `NativeTurnFault.theFifthFaultWhileDeadTakesItOutOnceRespawnedWithNothingDoubled` | 3 of 180 | 2026-12-28 | 0 / 3 / 0 | yes |
| `NativeCastMouldMend.aHoleUnderItsMouldIsFilledAndTheFirstCast` | 2 of 135 | 2026-12-28 | 0 / 1 / 1 | yes |
| `NativeCove.afloatByAShoreWithASkeletonOnItItLives` | 2 of 175 | 2026-12-28 | 0 / 2 / 0 | yes |
| `NativeCoverMiddle.nearItsBlocksEdgeUnderArrowsItsCoverGoesUp` | 2 of 174 | 2027-01-02 | 1 / 1 / 0 | yes |
| `NativeGhastRest.hurtWithAGhastAfterItAndNoBlocksItGoesRoundTheCorner` | 2 of 173 | 2027-01-02 | 1 / 1 / 0 | no |
| `NativeHoglinFlip.badlyHurtJustStruckByAHoglinSixOffItGoesUpRatherThanFlip` | 2 of 180 | 2026-12-28 | 0 / 2 / 0 | yes |
| `NativeHungryCrossing.afterAWholeDayHeldItIsLetThroughAndStays` | 2 of 174 | 2027-01-01 | 0 / 2 / 0 | yes |
| `NativeLavaFooting.onALedgeOverLavaACubeNeverThrowsItOff` | 2 of 174 | 2026-12-28 | 0 / 2 / 0 | yes |
| `NativeLowRoofElse.oneThatStepsOffAgainIsLookedAtAgain` | 2 of 97 | 2027-01-02 | 2 / 0 / 0 | no |
| `NativeObsidianPickup.theWaterTakenBackItsLastFlowStillDrainingTheObsidianIsPickedUpFirst` | 2 of 175 | 2027-01-02 | 0 / 2 / 0 | no |
| `NativeTossLength.betweenTwoLavasWithNoBetterGroundItFightsAHoglinNoWorse` | 2 of 180 | 2027-01-02 | 2 / 0 / 0 | yes |
| `NativeWayIn.fromTheNearSideItStillGetsIn` | 2 of 180 | 2026-12-28 | 0 / 2 / 0 | yes |
| `NativeWayIn.fromTheOtherNearStartItStillGetsIn` | 2 of 180 | 2026-12-28 | 0 / 2 / 0 | yes |
| `NativeBlazeShadow.hiddenPastTheWallsEndItGoesOnInTheShadowBeforeTheBlazeComesRound` | 1 of 173 | 2027-01-02 | 0 / 1 / 0 | no |
| `NativeBring.aLibrarianThatStrollsIsHeldInABoatWhileTheLineIsLaid` | 1 of 179 | 2026-12-31 | 1 / 0 / 0 | no |
| `NativeBring.givenUpWithTheCartDownHalStillPutsItsHallsDoorBack` | 1 of 179 | 2026-12-28 | 0 / 1 / 0 | yes |
| `NativeClosedShelter.withNothingOnAStoneLedgeItDigsInUntilOneSideIsOpen` | 1 of 170 | 2026-12-28 | 0 / 1 / 0 | no |
| `NativeCookFirst.aZombieComesAsItCooksAndItHasItsFurnaceAndMeatAfter` | 1 of 144 | 2026-12-29 | 1 / 0 / 0 | yes |
| `NativeCoverBlazeClose.badlyHurtWithABlazeCloseAboveItStillPutsUpItsCover` | 1 of 180 | 2026-12-31 | 0 / 1 / 0 | yes |
| `NativeCoverClimb.itKeepsItsCoverFromAZombieAndClimbsForFoodOnceItIsGone` | 1 of 171 | 2027-01-02 | 1 / 0 / 0 | no |
| `NativeEncounter.aFoeThatIsOnlyGoneIsNotWrittenAsKilled` | 1 of 174 | 2026-12-28 | 0 / 1 / 0 | yes |
| `NativeFightsFromDig.withASkeletonBehindTheZombieItLives` | 1 of 169 | 2026-12-28 | 0 / 1 / 0 | no |
| `NativeFireEdge.inTheEdgeOfAFireWithNowhereToStepItPutsItOut` | 1 of 176 | 2026-12-28 | 0 / 1 / 0 | no |
| `NativeFlameBetween.aFlameAtItsFeetIsLeftAndTheFightGoesOn` | 1 of 172 | 2026-12-31 | 0 / 1 / 0 | no |
| `NativeGhastRest.hurtAtATunnelsEndWithNoBlocksItDoesNotRestOnInTheGhastsSight` | 1 of 173 | 2026-12-30 | 1 / 0 / 0 | no |
| `NativeGravelBySight.itMinesTheObsidianItCastItself` | 1 of 175 | 2026-12-28 | 0 / 1 / 0 | yes |
| `NativeHazardEdge.onMagmaTooACornersCellBetweenTwoWallsIsNeverSteppedToThroughTheGap` | 1 of 176 | 2027-01-02 | 1 / 0 / 0 | no |
| `NativeHoglinBlazeCover.badlyHurtBehindBlazeCoverAFarHoglinItSealsItselfInAndComesOut` | 1 of 175 | 2027-01-02 | 1 / 0 / 0 | yes |
| `NativeHoglinBlazeCover.sealedInAgainFromAHoglinAsItLooksOutItStillOpensASideAndComesOut` | 1 of 175 | 2027-01-02 | 1 / 0 / 0 | yes |
| `NativeLavaSideWalk.cutOffAsItLinesUpAndAskedAgainItGoesThrough` | 1 of 178 | 2026-12-28 | 0 / 1 / 0 | no |
| `NativeLowRoofElse.tooHurtToHuntItGetsAPearlsEndermanFromUnderARoof` | 1 of 148 | 2026-12-28 | 0 / 1 / 0 | yes |
| `NativeLowRoof.losingAtFiveItKillsTheEndermanFromUnderALowRoof` | 1 of 144 | 2026-12-28 | 0 / 1 / 0 | yes |
| `NativeMagmaCube.aBigCubesSplitIsDealtWithTogetherAndNoneChased` | 1 of 175 | 2027-01-02 | 0 / 1 / 0 | no |
| `NativeNewGroundLook.itLooksWhereItHasNotStood` | 1 of 128 | 2026-12-28 | 0 / 0 / 1 | no |
| `NativeOwnRanch.aCalfInTheGatewayIsBroughtInFirstAndTheCowBehindItAfter` | 1 of 176 | 2026-12-31 | 1 / 0 / 0 | yes |
| `NativeOwnRanch.aCalfThatSlipsOutAsItGoesInIsBroughtBackBeforeItIsDone` | 1 of 176 | 2027-01-02 | 1 / 0 / 0 | no |
| `NativeOwnRanch.inTheShutGatesCellAsItTurnsBackForACalfItStillBringsTheCalfIn` | 1 of 176 | 2026-12-28 | 0 / 1 / 0 | yes |
| `NativeOwnRanch.withOneCarrotItGrowsMoreThenKeepsAPairOfPigs` | 1 of 176 | 2027-01-02 | 0 / 1 / 0 | yes |
| `NativePassageSeal.twoZombiesDownADarkTunnelAreSealedOutAndWaitedOut` | 1 of 180 | 2026-12-28 | 0 / 1 / 0 | no |
| `NativePiglinGoldFirst.heldByPiglinsItRemembersItGoesOnOnceTheMemoryEnds` | 1 of 174 | 2026-12-28 | 0 / 1 / 0 | yes |
| `NativePlotCleared.whatATestLeavesStandingIsGoneBeforeTheNext` | 1 of 176 | 2026-12-28 | 0 / 1 / 0 | no |
| `NativePool.onALevelLegDeepUnderItSinksToItsWay` | 1 of 174 | 2026-12-28 | 0 / 1 / 0 | yes |
| `nativerespawnunderattackgametests.withnothinginhandandnogoalitoutlivesonehusk` | 1 of 2 | 2027-01-02 | 0 / 0 / 1 | no |
| `NativeRoundTheWater.killedOnItsWayAcrossItDigsDownOnlyFromAStart` | 1 of 171 | 2026-12-28 | 0 / 1 / 0 | yes |
| `NativeSealsOnce.theSameTwoZombiesAreSealedOffOnceThenFought` | 1 of 178 | 2026-12-28 | 0 / 1 / 0 | no |
| `NativeSealsOnce.twoPiglinsAreSealedOffAgain` | 1 of 178 | 2026-12-28 | 0 / 1 / 0 | yes |
| `NativeShutOpening.withFewBlocksItSwimsAsEver` | 1 of 98 | 2026-12-31 | 0 / 1 / 0 | yes |
| `NativeStopCrossing.aPlayerDisconnectedInTheTickItComesHomeComesBackAtHome` | 1 of 173 | 2027-01-02 | 1 / 0 / 0 | no |
| `NativeStronghold.withTheRodsAndNoPearlComingItComesHomeAndHuntsThemThere` | 1 of 174 | 2026-12-28 | 0 / 1 / 0 | yes |
| `NativeStruckBackOff.struckFromBehindByOneThatKeepsPaceItTurnsAndFights` | 1 of 177 | 2027-01-01 | 1 / 0 / 0 | yes |
| `NativeTableAlong.withNoTreeAnywhereItTakesItsTableAlong` | 1 of 170 | 2026-12-28 | 0 / 1 / 0 | yes |
| `NativeToolsFirst.withAPickaxeItStillTakesFlintFromTheGravelAtHand` | 1 of 181 | 2026-12-28 | 0 / 1 / 0 | yes |
| `NativeUnreachedFoe.onceTheCreeperCanComeItIsFought` | 1 of 171 | 2026-12-31 | 0 / 1 / 0 | yes |
| `NativeWalksBack.oreInViewFromNoStandIsLetBeAfterTwoWalks` | 1 of 177 | 2026-12-28 | 0 / 1 / 0 | yes |
| `NativeWayBack.itsWayShutForGoodItGivesItUpForTheClimb` | 1 of 178 | 2026-12-28 | 0 / 0 / 1 | no |
| `Replay.echo-73670_1` | 1 of 178 | 2027-01-01 | 1 / 0 / 0 | no |

**Already in hand:** `NativeKnownWay`, `NativeFrameAgain`, `NativeShutIn` and `NativeHoglinBlazeCover` have a repair of their staging counted in #1318 ([F-22c280](F-22c280.md)). Cases last seen on 28 December may have been mended since; that was not checked.

**Not in the table:** #1315's run 53281170038, still going as this was read. It changes no game code and went red in three shards by three cases: `NativeCoverMiddle.nearItsBlocksEdge…` (in the table), and two seen for the first time, [F-22c282](F-22c282.md) and [F-22c283](F-22c283.md).

Nor is #1322's run 53284356530, finished at 11:06 with one red of its own, the first of this case: `NativeFlintOnWayIn.onItsWayIntoItsLitPortalItGoesOnPastFlint`, 629 ticks of 600 ([F-25c6k24e](F-25c6k24e.md)). It changes no game code either.

## Week by week

**The figure to follow is the one with no game code changed,** first read at 25 of 52: it doesn't depend on who wrote the change. [`green_rate.py`](../../tools/support-batch-01/green_rate.py) counts it, and `corpus-weekly.yml` runs that each Sunday for the seven whole days before, its result in the run's summary. At some 50 such runs a week the figure is known to about 13 points either way, so one week's small move means nothing. Nothing is loosened, skipped or re-run because of it.

```sh
python3 tools/support-batch-01/green_rate.py --since 2026-12-28 --until 2027-01-02
```

## Limits

- Only files the build keeps for 14 days were read. 96 of the 275 runs were cancelled, most before their results were written.
- A case red once in about 175 plays has an upper bound near 3%. The order below the first few is mostly chance.
- Most runs played all cases or nearly all; the number grew over the days.

## Seen since the count

Added by hand by Engineering as they are met; the table above is the script's and is not changed here.

| Case | Where | What it said | Placed |
| --- | --- | --- | --- |
| `NativeBlazeRoundWall.hiddenBehindAWallWithTheBlazeComeRoundItToWithinReachItHidesAgainAndLives` | [#1329](https://github.com/Mathew-O/Kindred-MC/pull/1329), run [53299568536](https://github.com/Mathew-O/Kindred-MC/actions/runs/53299568536), shard 2, first attempt, on `6a1386350`, 2027-01-02 12:55 UTC | In sight 41 ticks where 40 is the limit, no shot, alive. Unlike the earlier sightings its spell in sight began at once (2.6 off, after 0 ticks out of sight), 40 ticks after the blaze was set, in a play begun right after a server pause of 4.7 s | The PR changed no blaze or cover code. Green on the one re-run of the same commit, so a flip. [F-22c280](F-22c280.md) holds it as a fault of the player, 2 of 60 counted; not mended here |
