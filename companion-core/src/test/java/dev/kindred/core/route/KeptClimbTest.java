package dev.kindred.core.route;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** F-35c3: a climb begun for want of a way is kept for a few blocks, farther each time it is led back, and not for ever. */
class KeptClimbTest {
    private static Cell at(int y) { return new Cell(0, y, 0); }

    @Test void keptUntilThreeUpAndStanding() {
        var climb = new KeptClimb();
        assertFalse(climb.holds(at(50), true, 0));
        climb.step(at(50), 0);
        assertTrue(climb.holds(at(51), true, 20));
        assertTrue(climb.holds(at(53), false, 40), "in the air it is not up yet");
        assertFalse(climb.holds(at(53), true, 60));
        assertTrue(climb.gotUp());
        assertFalse(climb.gotUp(), "said once");
    }

    @Test void letGoWhenItGetsNoHigherForLong() {
        var climb = new KeptClimb();
        climb.step(at(50), 0);
        assertTrue(climb.holds(at(51), true, 599));
        assertTrue(climb.holds(at(51), true, 599 + KeptClimb.TIME - 1), "a block higher gives it its time again");
        assertFalse(climb.holds(at(51), true, 599 + KeptClimb.TIME));
        assertFalse(climb.gotUp());
    }

    @Test void refusedItIsOverAndNoOtherIsBegunUnasked() {
        var climb = new KeptClimb();
        climb.step(at(50), 0);
        climb.refused();
        assertFalse(climb.holds(at(51), true, 20));
        assertFalse(climb.gotUp());
    }

    @Test void ledBackToTheSameBottomTwiceAsFarAndInTheEndLeftAlone() {
        var climb = new KeptClimb();
        climb.step(at(50), 0);
        long now = 0;
        for (int far : new int[] {3, 6, 12, 24}) {
            assertEquals(far, climb.far());
            assertFalse(climb.holds(at(50 + far), true, now += 20));
            assertTrue(climb.gotUp());
            assertEquals(far < KeptClimb.MOST, climb.holds(at(50), true, now += 20), "back at the bottom from " + far);
        }
        assertTrue(climb.spent());
        climb.step(at(50), now += 20);
        assertFalse(climb.holds(at(51), true, now += 20), "spent: that bottom is left alone");
        climb.step(new Cell(9, 50, 0), now += 20);
        assertTrue(climb.holds(new Cell(9, 51, 0), true, now += 20), "another bottom is another climb");
        assertEquals(KeptClimb.UP, climb.far());
    }

    @Test void theMadeWayIsAskedForFirstFromUpThere() {
        var kept = new KeptWay();
        assertEquals(KeptWay.Way.WALK, kept.ask(0, 110));
        kept.started(KeptWay.Way.WALK);
        kept.ended(KeptWay.Way.WALK, true);
        assertEquals(KeptWay.Way.MAKE, kept.ask(20, 110));
        kept.ended(KeptWay.Way.MAKE, false);
        kept.climbed();
        assertEquals(KeptWay.Way.MAKE, kept.ask(200, 113));
        assertTrue(kept.begun());
        kept.ended(KeptWay.Way.MAKE, false);
        assertEquals(KeptWay.Way.WALK, kept.ask(220, 113));
    }
}
