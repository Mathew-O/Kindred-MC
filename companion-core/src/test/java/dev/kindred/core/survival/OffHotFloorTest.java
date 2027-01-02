package dev.kindred.core.survival;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** F-25c6i38: off a floor that burns first, then the fight, and an end to it. */
class OffHotFloorTest {
    /** One step off begun in {@code from} and over in {@code to}. */
    private static void step(OffHotFloor off, long from, long to) {
        off.tick(true, true, true, from);
        off.tick(true, true, false, to);
    }

    @Test
    void offSuchAFloorNothingGoesBeforeAFight() {
        var off = new OffHotFloor();
        assertFalse(off.first(0));
        off.tick(false, true, false, 1);
        assertFalse(off.first(1));
    }

    @Test
    void theWayOffGoesFirstUntilItWasRefusedTwiceWhereItStood() {
        var off = new OffHotFloor();
        off.tick(true, true, false, 1);
        assertTrue(off.first(0));
        step(off, 1, 1);
        assertTrue(off.first(5));
        step(off, 1, 1);
        assertFalse(off.first(10));
        assertTrue(off.givenUp(10));
    }

    @Test
    void aStepThatBroughtItOnIsNotRefused() {
        var off = new OffHotFloor();
        for (int n = 0; n < 5; n++) step(off, n, n + 1);
        assertTrue(off.first(50));
    }

    @Test
    void aWayOffNeverBegunHasAnEndToo() {
        var off = new OffHotFloor();
        off.tick(true, true, false, 1);
        assertTrue(off.first(1_000));
        assertTrue(off.first(1_000 + OffHotFloor.LONGEST - 1));
        assertFalse(off.first(1_000 + OffHotFloor.LONGEST));
    }

    @Test
    void timeOnItWithNoFightCountsForNothing() {
        var off = new OffHotFloor();
        for (int n = 0; n < 5_000; n++) off.tick(true, true, false, 1);
        assertTrue(off.first(5_000));
    }

    @Test
    void aHopIsNoEndOfASpellAndGroundThatDoesNotBurnIs() {
        var off = new OffHotFloor();
        step(off, 1, 1);
        step(off, 1, 1);
        off.tick(false, false, false, 2);
        off.tick(true, true, false, 1);
        assertFalse(off.first(20));
        off.tick(false, true, false, 3);
        off.tick(true, true, false, 1);
        assertTrue(off.first(30));
    }

    @Test
    void itCrouchesOnlyWhereAFightAndTheWayOffHaveMetOrThatIsRefused() {
        var walk = new OffHotFloor();
        for (int n = 0; n < 20; n++) {
            walk.tick(true, true, false, n);
            assertFalse(walk.crouches(n), "a walk over it");
        }
        walk.first(20);
        assertTrue(walk.crouches(20));
        walk.tick(false, true, false, 21);
        assertFalse(walk.crouches(21), "off it");
        step(walk, 1, 1);
        assertFalse(walk.crouches(30));
        step(walk, 1, 1);
        assertTrue(walk.crouches(31), "refused twice, no fight about");
    }
}
