package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/**
 * F-22c156: a loose librarian off the laid line, where no line can be planned from (in another free cell of the hall, or
 * beside the column before its door), is still brought home: the bring is not given up with "No rail line from where the
 * librarian wandered to.". The scene is {@link NativeBringGameTests}'s; these are its own class so they run alone.
 */
public final class NativeBringWanderedGameTests implements FabricGameTest {
    /**
     * F-22c156. As the first, the librarian loose and off the line once the cart is down, up on the bed of another of the
     * hall's free cells, as CI's walked in through the doorway Hal had opened (#747, run 50972275119: on the middle cell's
     * bed with cell 0 its cell; #756, run 51027023217: on cell 2's): Hal brings it home, never giving the bring up with "No
     * rail line from where the librarian wandered to.". Staged: the librarian (its AI off) set on that bed, once.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bringIntoACell", tickLimit = 14000)
    public void aLibrarianThatWalksIntoAnotherFreeCellIsStillBroughtHome(TestContext context) {
        NativeBringGameTests.scene(context, false, false, false, false, false, false, false, false, false, false, false, false, false, 13);
    }

    /**
     * In plain terms: an AI player has broken its cart out on the line, and the cart lies two steps off. It walks up to it and takes it along.
     *
     * <p>Technical: F-22c237, from main's CI: each of its walks to the cart's item was done within 2.5 blocks of it, where it already stood, and an
     * item is picked up from one. STAGED: as the last, the item set down two blocks from Hal, once. Fails when Hal ends without the cart.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bringCartItemNear", tickLimit = 14000)
    public void itsCartsItemTwoBlocksOffIsWalkedUpToAndTakenBack(TestContext context) {
        NativeBringGameTests.scene(context, false, false, false, false, false, false, false, false, false, false, false, false, false, 34);
    }

    /**
     * F-22c156. As the first, the librarian loose and off the line once the cart is down, one block west of the column
     * before the hall's door, where CI's stood (#758, run 50975137730, attempt 2, at (3.33, 0, 8.50) from the hall): no
     * line starts there, for every line comes up to the door past its own start. Held there 100 ticks, then back where it
     * first stood, as one that strolls on. Hal brings it home, never giving the bring up with "No rail line from where the
     * librarian wandered to.". Staged: the librarian (its AI off) set there, then back, once.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bringByTheDoor", tickLimit = 14000)
    public void aLibrarianThatStopsBesideTheDoorsColumnIsStillBroughtHome(TestContext context) {
        NativeBringGameTests.scene(context, false, false, false, false, false, false, false, false, false, false, false, false, false, 14);
    }

    /**
     * F-22c156d. As the lake's, the librarian in the lake as Hal sets about holding it in a boat, where CI's had strolled
     * (#823, run 51101708151, at (-10.5, -0.46, 14.2) from the hall): Hal holds it there and brings it home. On main Hal aimed
     * its boat at the lake's bed, its look met the water twelve times in a second, and it let the librarian be. Staged: the
     * librarian, its AI on but slowed to a stand until it sits in a boat, set in the water, once.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bringFromTheWater", tickLimit = 16000)
    public void aLibrarianStandingInTheLakeIsHeldInABoatThere(TestContext context) {
        NativeBringGameTests.scene(context, false, false, false, false, true, true, false, false, false, false, false, false, false, 16);
    }

    /**
     * F-22c156c. As the lake's, the boat rowed across still a block of water short of the bank as Hal gets out of it, as
     * CI's was (#777, run 51030775893, 1.2 off its landing; #796, run 51091605127, 1.1): Hal brings it in to the bank and the librarian
     * home, never giving the bring up with "No line along the bank past the librarian's boat.". Staged: the boat kept there for its first landing,
     * the librarian slowed to a stand until it sits in a boat (strolling, one went round the lake and was brought home by land).
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bringShortOfTheBank", tickLimit = 16000)
    public void aBoatThatStopsShortOfTheBankIsBroughtInToIt(TestContext context) {
        NativeBringGameTests.scene(context, false, false, false, false, true, true, false, false, false, false, false, false, false, 17);
    }

    /**
     * F-22c156e. As the lake's, the boat rowed across still moving along the bank as Hal is to get out of it, as CI's was (#865, run
     * 51184291427): the rails were planned past where it was then, it came to rest three blocks on, and the cart rolled past it. Hal lets
     * it come to rest first, and the librarian is brought home. Staged: the boat given one push along the bank, at a rowed boat's speed.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bringDriftingBoat", tickLimit = 16000)
    public void aBoatStillMovingAlongTheBankIsLetComeToRestFirst(TestContext context) {
        NativeBringGameTests.scene(context, false, false, false, false, true, true, false, false, false, false, false, false, false, 20);
    }

    /**
     * F-22c169. As the one whose iron is mined and smelted first, no crafting table near as Hal comes to make the rails, so that it puts
     * the bring off a while, as in F-22c156e's run a-1, and a table by the ore from then on. Hal made an iron pickaxe there of the rails'
     * iron and its only two sticks (in CI too, runs 51007774839 and 51000286303), and never had a stick for the rails. The iron and the
     * sticks are kept for the rails, and the librarian is brought home. Staged: the table, put there once Hal has found none.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bringIronPutOff", tickLimit = 30000)
    public void theRailsIronIsNotMadeIntoAPickaxeWhileTheBringIsPutOff(TestContext context) {
        NativeBringGameTests.scene(context, true, false, false, true, false, false, false, false, false, false, false, false, false, 21);
    }

    /**
     * F-22c169. As the last, its only pickaxe gone as the table comes: with no pickaxe at all, it makes itself one of the iron and
     * sticks held for the rails, a first pickaxe coming before any rails. Staged: the table, and the pickaxe taken from its bag.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bringNoPickaxe", tickLimit = 30000)
    public void aPlayerWithNoPickaxeMakesOneOfTheRailsIron(TestContext context) {
        NativeBringGameTests.scene(context, true, false, false, true, false, false, false, false, false, false, false, false, false, 22);
    }

    /**
     * F-22c172. As the first, Hal with two dirt, and the librarian loose and off the line once the cart is down, on the ground beyond water
     * four wide: the line back from there wants four blocks of bridge and one to shut the cell. 100 ticks on it is back where it first
     * stood, as one that strolls on, as CI's might have been (#890, run 51229476054). Hal brings it home, never beginning a bridge it
     * has too few blocks for ("I ran out of blocks to bridge the water for the librarian."). Staged: the librarian (its AI off) set there,
     * then back, once.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bringBeyondWater", tickLimit = 14000)
    public void aLibrarianBeyondMoreWaterThanItHasBlocksForIsStillBroughtHome(TestContext context) {
        NativeBringGameTests.scene(context, false, false, false, false, false, false, false, false, false, false, false, false, false, 23);
    }

    /**
     * F-22c64. As the first, the front's rail, taken up once the librarian is in, dropping on the cell's own floor, as in #838's CI (run
     * 51159798466): out of reach of the break, and behind the block the front is then shut with. Hal has every rail back but the
     * floor's own, and leaves none lying. Staged: the drop, set there once as the rail comes up.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bringRailInCell", tickLimit = 14000)
    public void theFrontRailsDropOnTheCellsFloorIsTakenBackToo(TestContext context) {
        NativeBringGameTests.scene(context, false, false, false, false, false, false, false, false, false, false, false, false, false, 24);
    }

    /**
     * F-22c175. As the strolling librarian's, it boards Hal's boat off by the field's corner, where no line has room for it, as in #926's CI
     * (run 51276925676): Hal lets it out, gives that bring up, and has its boat back as it ends, not left lying there till it was gone. With
     * it, Hal brings the librarian home the next time. Staged: the boat, set there once as it takes the librarian up, and the librarian back where
     * it first stood once that bring is given up.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bringBoatLeft", tickLimit = 18000)
    public void aBoatBrokenWhereNoLineHasRoomIsTakenBackAsTheBringIsGivenUp(TestContext context) {
        NativeBringGameTests.scene(context, false, false, false, false, true, false, false, false, false, false, false, false, false, 25);
    }

    /**
     * F-22c179. As the lake's, a boat that did not hold the librarian broken on the water by the field's fence, as in #908's and #936's CI (runs
     * 51290187163 and 51300534319): the one dry block within two of its item is outside the fence. Hal gets it from the water, and brings the
     * librarian home by boat in the same bring. Staged: the first boat to take it up, broken there and then, and its item set on the lake.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bringBoatOnWater", tickLimit = 16000)
    public void itsBoatsItemOnTheWaterByAFenceIsTakenBackAndTheBringGoesOn(TestContext context) {
        NativeBringGameTests.scene(context, false, false, false, false, true, true, false, false, false, false, false, false, false, 26);
    }

    /**
     * In plain terms: an AI player's boat lies on a lake just too far from the bank to reach. It stands by it a moment, then goes in for it, and
     * does not stand there for five minutes until the boat is gone.
     *
     * Technical: F-22c220, from LOOPS's local round: 1,996 walks to the stand it stood on, each done at once. STAGED: as the last, the
     * item two blocks out from the south bank and held there till Hal is in the water, the dry stand by it in place. Fails when the boat isn't in its bag 1,200 ticks on, or the
     * librarian isn't brought home after.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bringBoatOutOfReach", tickLimit = 16000)
    public void itsBoatsItemJustOutOfReachFromTheBankIsGoneInFor(TestContext context) {
        NativeBringGameTests.scene(context, false, false, false, false, true, true, false, false, false, false, false, false, false, 31);
    }

    /**
     * In plain terms: an AI player rows a villager over a lake, and the boat ends up at the bank right in front of the hall's door, where its
     * rails can't start. It rows a little way along the bank and brings the villager home, and does not give up.
     *
     * Technical: F-22c222, from train 80's first head: two rows in, each at the landing a block inland, swung along the bank and left the boat
     * before the door again. STAGED: the boat at rest there as Hal is to get out of it, and again after
     * a row in that ran out its twenty seconds (never after one that came to its end). Fails when the bring is given up with
     * "No line along the bank past the librarian's boat." or the librarian isn't brought home.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bringBoatBeforeDoor", tickLimit = 16000)
    public void aBoatAtRestBeforeTheDoorIsRowedAlongTheBank(TestContext context) {
        NativeBringGameTests.scene(context, false, false, false, false, true, true, false, false, false, false, false, false, false, 32);
    }

    /**
     * In plain terms: an AI player pushes a cart at a villager in a boat, gently, so that the cart takes the boat up. The push is always enough,
     * wherever behind the cart the player happens to stand.
     *
     * Technical: F-22c223, from #1087's CI: from close behind, a gentle push (F-22c98c) stepped back out of the cart after two shoves, at 0.094 a
     * tick; a cart takes nothing up below a tenth. STAGED: the first push stops short, as F-22c98c's case has it; for each one after it, Hal
     * at rest 0.8 behind the cart. Fails when the bring is given up with "The cart wouldn't take the librarian up" or the librarian isn't brought home.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bringGentleFromClose", tickLimit = 14000)
    public void aGentlePushFromCloseBehindTheCartIsStillEnough(TestContext context) {
        NativeBringGameTests.scene(context, false, false, false, false, true, false, false, false, false, false, false, false, false, 33);
    }

    /**
     * F-22c179. The same with a drowned in sight in the water by the boat: Hal doesn't go in for it. It gives the bring up, says it couldn't get
     * its boat back out of the water, and is alive and dry 200 ticks on. Staged: as the last, and the drowned, its AI off, three blocks from the item.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bringBoatDrowned", tickLimit = 16000)
    public void withADrownedInSightItDoesNotGoInForItsBoat(TestContext context) {
        NativeBringGameTests.scene(context, false, false, false, false, true, true, false, false, false, false, false, false, false, 27);
    }

    /**
     * F-22c187. As main's CI had it (run 51357314686): the while Hal has to fetch what lies in its librarian's cell runs out as it sets out on its
     * walk in; the walk goes on, and Hal stands on the cell's floor as the front is to be shut. It comes out first, and the librarian is brought
     * home. Staged: that while, run out on the walk's first tick. Criteria in docs/evidence/F-22c187.md, set before any run.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "bringOutFirst", tickLimit = 14000)
    public void inItsLibrariansCellAsTheFrontIsToBeShutHalComesOutFirst(TestContext context) {
        NativeBringGameTests.scene(context, false, false, false, false, true, false, false, false, false, false, false, false, false, 28);
    }
}
