package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class TreeLeftTest {
    private static final String WALK = "Walk toward the trees seen at 10, 70, 10", CLIMB = "Climb toward the surface for logs", EXPLORE = "Explore west for logs";
    private final TreeLeft left = new TreeLeft();

    @Test
    void aTurnIsAnotherStepForWoodAndNotEachStepOfOneClimb() {
        assertTrue(left.turns(WALK, 0));
        assertFalse(left.turns(WALK, 1));
        assertTrue(left.turns(CLIMB + ": step up", 2));
        assertFalse(left.turns(CLIMB + ": clear 1, 2, 3", 3));
        assertTrue(left.turns("Walk toward the trees seen at 90, 70, 10", 4));
        assertFalse(left.turns(null, 5));
    }

    @Test
    void cuttingIsNoTurnNorIsAnythingNotForWood() {
        assertFalse(left.turns("Mine logs at 1, 2, 3", 0));
        assertFalse(left.turns("Clear the way to logs at 1, 2, 3", 1));
        assertFalse(left.turns("Pick up food", 2));
        assertTrue(left.turns("Cut through west for logs: clear 1, 2, 3", 3));
    }

    @Test
    void atATreeIsFiveAcrossAndThreeBelowToEightAbove() {
        var feet = new Cell(0, 64, 0);
        assertTrue(TreeLeft.at(feet, new Cell(5, 72, -5)));
        assertTrue(TreeLeft.at(feet, new Cell(0, 61, 0)));
        assertFalse(TreeLeft.at(feet, new Cell(6, 64, 0)));
        assertFalse(TreeLeft.at(feet, new Cell(0, 73, 0)));
        assertFalse(TreeLeft.at(feet, new Cell(0, 60, 0)));
    }

    @Test
    void aStepToTheSameTreeDoesNotLeaveIt() {
        assertTrue(TreeLeft.goesTo("Walk under the logs at 12, 75, 9", new Cell(10, 70, 10)));
        assertFalse(TreeLeft.goesTo("Walk to logs at 30, 75, 9", new Cell(10, 70, 10)));
        assertFalse(TreeLeft.goesTo(EXPLORE, new Cell(10, 70, 10)));
    }

    @Test
    void aTreeItHasJustCutAtIsNoTreeLeft() {
        left.ended("Mine logs at 10, 70, 10", false, 100);
        assertFalse(left.cutThere(new Cell(10, 75, 10), 100));
        left.ended("Mine logs at 10, 70, 10", true, 100);
        assertTrue(left.cutThere(new Cell(12, 75, 10), 100 + TreeLeft.CUT_WITHIN));
        assertFalse(left.cutThere(new Cell(12, 75, 10), 101 + TreeLeft.CUT_WITHIN));
        assertFalse(left.cutThere(new Cell(30, 75, 10), 100));
    }

    @Test
    void aTreeIsToldOnceAndNoTwoWithinTheGap() {
        assertTrue(left.tell(new Cell(10, 70, 10), 0));
        assertFalse(left.turns(EXPLORE, TreeLeft.GAP - 1));
        assertTrue(left.turns(CLIMB, TreeLeft.GAP));
        assertFalse(left.tell(new Cell(11, 74, 9), TreeLeft.GAP));
        assertTrue(left.tell(new Cell(40, 70, 10), TreeLeft.GAP));
    }

    @Test
    void theWalkToATreeIsKnownForAWhileAfterItsEnd() {
        left.given(WALK);
        assertEquals(new Cell(10, 70, 10), left.aim());
        assertNull(left.walkedTo(50));
        left.ended(WALK, true, 50);
        assertEquals(new Cell(10, 70, 10), left.walkedTo(50 + TreeLeft.WALK_ENDED));
        assertNull(left.walkedTo(51 + TreeLeft.WALK_ENDED));
        left.ended(WALK, true, 200);
        left.given("Walk to logs at 90, 70, 10");
        assertNull(left.walkedTo(200));
    }
}
