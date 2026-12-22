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
    void lavaAboveTheStepOrDeeperThanAFallIsNotOnTheWay() {
        // F-25c6w (A2) moved the floor of the window from two under the step to DEPTH (Navigator.MAX_SAFE_DROP + 1, 4):
        // lava 3 under a step, the old case here, is now on the way (lavaUnderADropBesideAStepIsOnTheWay).
        assertNull(LavaWayJudge.judge(east(8), FEET, List.of(new BlockPos(4, 65, 0), new BlockPos(4, 64 - LavaWayJudge.DEPTH - 1, 0)), cell -> true, false, BY));
    }

    @Test
    void lavaUnderADropBesideAStepIsOnTheWay() {
        // e40c11 101 Sol: backed off from Y 42, in lava at Y 38, four under its feet (F-25c6w (A2)).
        var below = new BlockPos(4, 60, 1);
        var verdict = LavaWayJudge.judge(east(8), FEET, List.of(below), cell -> true, false, BY);
        assertNotNull(verdict, "lava four under, a cell beside a step: withheld");
        assertEquals(below, verdict.lava());
    }

    @Test
    void aLedgeThreeWideOverLavaThreeDownIsWalkedAlongItsMiddleNotItsEdge() {
        // The ledge's rows at z -1, 0, 1, its floor at 63 (feet 64); lava under the drop on each side at z -2 and 2, Y 60
        // (four under the feet). The route along the middle row passes; along the edge row it is withheld (F-25c6w (A2)).
        var lava = new ArrayList<BlockPos>();
        for (int x = 0; x <= 9; x++) { lava.add(new BlockPos(x, 60, -2)); lava.add(new BlockPos(x, 60, 2)); }
        assertNull(LavaWayJudge.judge(east(8), FEET, lava, cell -> true, false, BY), "the middle row: walkable");
        var edge = new ArrayList<BlockPos>();
        for (int x = 1; x <= 8; x++) edge.add(new BlockPos(x, 64, 1));
        assertNotNull(LavaWayJudge.judge(edge, FEET, lava, cell -> true, false, BY), "the edge row: withheld");
    }

    @Test
    void lavaUnderADropTwoAcrossIsNotOnTheWay() {
        // Deeper than two under, only a cell beside a step counts: a ledge three wide over lava three down is walked along
        // its middle (F-25c6w (A2)).
        assertNull(LavaWayJudge.judge(east(8), FEET, List.of(new BlockPos(4, 61, 2)), cell -> true, false, BY));
        assertNotNull(LavaWayJudge.judge(east(8), FEET, List.of(new BlockPos(4, 62, 2)), cell -> true, false, BY),
                "two under and two across: withheld, as F-25c6h1 had it");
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
}
