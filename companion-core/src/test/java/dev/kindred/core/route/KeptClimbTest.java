package dev.kindred.core.route;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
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

    @Test void afterALongClimbTheMadeWayIsStillFirstAndNearerCountsFromUpThere() {
        var kept = new KeptWay();
        kept.ask(0, 110);
        kept.started(KeptWay.Way.WALK);
        kept.ended(KeptWay.Way.WALK, true);
        kept.ask(20, 110);
        kept.ended(KeptWay.Way.MAKE, false);
        kept.climbed();
        long up = 20 + 3 * KeptWay.FORGET;
        assertEquals(KeptWay.Way.MAKE, kept.ask(up, 134), "asked for the first time in 3,600 ticks");
        kept.started(KeptWay.Way.MAKE);
        assertEquals(KeptWay.Way.MAKE, kept.ask(up + 500, 131), "three nearer than from up there, though farther than the bottom");
        assertEquals(KeptWay.Way.MAKE, kept.ask(up + 500 + KeptWay.MADE_NO_NEARER - 1, 131), "so its time began again");
        assertEquals(KeptWay.Way.WALK, kept.ask(up + 500 + KeptWay.MADE_NO_NEARER, 131));
    }

    @Test void outInTheOpenIsUpHoweverFewBlocksItWas() {
        var climb = new KeptClimb();
        assertFalse(climb.open(), "none kept");
        climb.step(at(50), 0);
        assertFalse(climb.holds(at(53), true, 20));
        climb.gotUp();
        assertTrue(climb.holds(at(50), true, 40), "back: six up this time");
        assertTrue(climb.open());
        assertTrue(climb.gotUp());
        assertFalse(climb.holds(at(54), true, 60));
        assertTrue(climb.from(at(50), 60));
        assertFalse(climb.from(at(54), 60));
        assertTrue(climb.from(at(50), 40 + KeptClimb.NO_JUMP - 1));
        assertFalse(climb.from(at(50), 40 + KeptClimb.NO_JUMP), "it may be the only way off a ledge");
        assertTrue(climb.tellJump());
        assertFalse(climb.tellJump(), "once a climb");
    }

    @Test void eachBeginningAndEndIsToldOnce() {
        var climb = new KeptClimb();
        climb.step(at(50), 0);
        assertTrue(climb.tellBegun());
        assertFalse(climb.tellBegun());
        assertNull(climb.tellEnded());
        climb.holds(at(53), true, 20);
        assertEquals(KeptClimb.End.UP, climb.tellEnded());
        assertNull(climb.tellEnded());
        climb.holds(at(50), true, 40);
        assertTrue(climb.tellBegun());
        climb.refused();
        assertEquals(KeptClimb.End.REFUSED, climb.tellEnded());
        climb.refused();
        assertNull(climb.tellEnded(), "none kept, none ended");
        climb.holds(at(50), true, 60);
        climb.holds(at(51), true, 80);
        climb.holds(at(51), true, 80 + KeptClimb.TIME);
        assertEquals(KeptClimb.End.NO_HIGHER, climb.tellEnded());
        climb.holds(at(50), true, 900);
        climb.reset();
        assertEquals(KeptClimb.End.FORGOTTEN, climb.tellEnded());
    }
}
