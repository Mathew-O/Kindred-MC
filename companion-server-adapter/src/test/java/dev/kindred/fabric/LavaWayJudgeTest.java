package dev.kindred.fabric;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: the check that keeps a hurt player from backing off past lava gives the same answer it always did when
 * its route search finishes, and when the search is cut short it never answers "no lava" for ground it never looked at.
 *
 * Technical: F-25c6h1c. {@link LavaWayJudge#judge} on scripted routes and lava tops: the verdict F-25c6h1 gave (a step
 * within 2 across of a seen lava top, at its level or up to two below); sight lines cast only for tops a step comes near,
 * each once; and a search stopped at its node cap withholds the way when any lava top is seen.
 */
class LavaWayJudgeTest {
    private static final int BY = PortalRunCampaign.LAVA_BY_WAY;
    private static final BlockPos FEET = new BlockPos(0, 64, 0);

    /** A route east along z 0 from x 1 to x {@code to}, at the feet's level. */
    private static List<BlockPos> east(int to) {
        var steps = new ArrayList<BlockPos>();
        for (int x = 1; x <= to; x++) steps.add(new BlockPos(x, 64, 0));
        return steps;
    }

    @Test
    void aStepNearASeenLavaTopWithholdsTheWay() {
        var lava = new BlockPos(5, 63, 2);
        var verdict = LavaWayJudge.judge(east(8), FEET, List.of(lava), cell -> true, false, BY);
        assertNotNull(verdict);
        assertEquals(lava, verdict.lava());
        assertFalse(verdict.cutShort());
    }

    @Test
    void lavaTheRouteNeverComesNearIsNotLookedAtAndTheWayIsClear() {
        var far = new BlockPos(5, 63, 9);
        List<BlockPos> looked = new ArrayList<>();
        assertNull(LavaWayJudge.judge(east(8), FEET, List.of(far), cell -> { looked.add(cell); return true; }, false, BY));
        assertTrue(looked.isEmpty(), "No sight line cast for a top no step comes near: " + looked);
    }

    @Test
    void lavaNearTheRouteButUnseenLeavesTheWayClear() {
        assertNull(LavaWayJudge.judge(east(8), FEET, List.of(new BlockPos(4, 63, 1)), cell -> false, false, BY));
    }

    @Test
    void lavaAboveTheStepOrMoreThanTwoBelowIsNotOnTheWay() {
        assertNull(LavaWayJudge.judge(east(8), FEET, List.of(new BlockPos(4, 65, 0), new BlockPos(4, 61, 0)), cell -> true, false, BY));
    }

    @Test
    void eachLavaTopIsLookedAtOnceHoweverManyStepsComeNearIt() {
        var lava = new BlockPos(4, 63, 2);
        List<BlockPos> looked = new ArrayList<>();
        assertNull(LavaWayJudge.judge(east(8), FEET, List.of(lava), cell -> { looked.add(cell); return false; }, false, BY));
        assertEquals(List.of(lava), looked);
    }

    @Test
    void theTopNamedIsTheFirstStepsFirstThenScanOrderAsF25c6h1Named() {
        var nearLaterStep = new BlockPos(7, 64, 1);
        var nearFirstStep = new BlockPos(2, 64, -1);
        var verdict = LavaWayJudge.judge(east(8), FEET, List.of(nearLaterStep, nearFirstStep), cell -> true, false, BY);
        assertEquals(nearFirstStep, verdict.lava(), "The first step near a seen top names it, though another is first in scan order");
    }

    @Test
    void noStepsAreJudgedAtItsOwnFeet() {
        var lava = new BlockPos(1, 63, 1);
        assertNotNull(LavaWayJudge.judge(List.of(), FEET, List.of(lava), cell -> true, false, BY));
    }

    @Test
    void aSearchCutShortCountsTheUnknownGroundNearAnyLavaItSees() {
        var far = new BlockPos(5, 63, 9);
        var verdict = LavaWayJudge.judge(east(3), FEET, List.of(far), cell -> true, true, BY);
        assertNotNull(verdict, "Cut short: never \"no lava\" for ground it never searched");
        assertTrue(verdict.cutShort());
        assertEquals(far, verdict.lava());
    }

    @Test
    void aSearchCutShortWithNoLavaSeenIsStillClear() {
        assertNull(LavaWayJudge.judge(east(3), FEET, List.of(new BlockPos(5, 63, 9)), cell -> false, true, BY));
        assertNull(LavaWayJudge.judge(east(3), FEET, List.of(), cell -> true, true, BY));
    }

    /** A rim of seen lava along z -2, x -3 to 12, a block under the feet's level: the player stands at its edge, z 0. */
    private static List<BlockPos> rimNorth() {
        var lava = new ArrayList<BlockPos>();
        for (int x = -3; x <= 12; x++) lava.add(new BlockPos(x, 63, -2));
        return lava;
    }

    /** A route from the feet south (z 1 to {@code to}), along x 0. */
    private static List<BlockPos> south(int to) {
        var steps = new ArrayList<BlockPos>();
        for (int z = 1; z <= to; z++) steps.add(new BlockPos(0, 64, z));
        return steps;
    }

    @Test
    void fromTheEdgeAWayInwardIsNotWithheld() {
        // F-25c6w2: the start is 2 from the rim; every step south is farther, so the cells it leaves do not count.
        assertNull(LavaWayJudge.judge(south(8), FEET, rimNorth(), cell -> true, false, BY));
    }

    @Test
    void fromTheEdgeAWayAlongTheRimIsWithheld() {
        // Along the rim at z -1: a cell from the lava, nearer than the start's two.
        var along = new ArrayList<BlockPos>();
        for (int x = 1; x <= 8; x++) along.add(new BlockPos(x, 64, -1));
        assertNotNull(LavaWayJudge.judge(along, FEET, rimNorth(), cell -> true, false, BY));
    }

    @Test
    void aWayInwardThatDipsBackNearerThanItsStartIsWithheld() {
        var steps = new ArrayList<BlockPos>(south(3));
        steps.add(new BlockPos(1, 64, 2));
        steps.add(new BlockPos(2, 64, 1));
        steps.add(new BlockPos(3, 64, 0));
        steps.add(new BlockPos(4, 64, -1)); // A cell from the rim: nearer than the start's two.
        var verdict = LavaWayJudge.judge(steps, FEET, rimNorth(), cell -> true, false, BY);
        assertNotNull(verdict);
        assertEquals(-2, verdict.lava().getZ());
    }

    @Test
    void aStartNotNearLavaIsAsBefore() {
        // The start 5 from the rim (z 3, rim at z -2): a step within 2 of it is withheld, as F-25c6h1 had it.
        var feet = new BlockPos(0, 64, 3);
        var steps = new ArrayList<BlockPos>();
        for (int z = 2; z >= -0; z--) steps.add(new BlockPos(0, 64, z));
        assertNotNull(LavaWayJudge.judge(steps, feet, rimNorth(), cell -> true, false, BY));
    }
}
