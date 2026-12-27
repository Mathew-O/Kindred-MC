package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static dev.kindred.fabric.ShieldWood.Verdict.*;
import static org.junit.jupiter.api.Assertions.*;

/** F-25c4gy: the wood for a shield before its iron, begun by day with time enough, and with an end. */
class ShieldWoodTest {
    @Test
    void begunByDayAndDoneOnceTheWoodIsIn() {
        var wood = new ShieldWood();
        assertEquals(BEGINS, wood.pass(100, 1, true, true, 5_000));
        assertEquals(FIRST, wood.pass(120, 1, true, true, 4_980));
        assertEquals(DONE, wood.pass(400, 1, false, true, 4_700));
        assertEquals(NONE, wood.pass(420, 1, true, true, 4_680), "not again in that life");
    }

    @Test
    void notBegunLateOrByNightOrBelowButLaterItMay() {
        var wood = new ShieldWood();
        assertEquals(NONE, wood.pass(0, 1, true, true, ShieldWood.DAY_LEFT - 1));
        assertEquals(NONE, wood.pass(20, 1, true, false, 0));
        assertEquals(NONE, wood.pass(40, 1, false, true, 9_000), "nothing wanted");
        assertEquals(BEGINS, wood.pass(60, 1, true, true, ShieldWood.DAY_LEFT));
    }

    @Test
    void itEndsByItsBound() {
        var wood = new ShieldWood();
        wood.pass(0, 1, true, true, 5_000);
        for (long t = 20; t < ShieldWood.BOUND_TICKS; t += 20) assertEquals(FIRST, wood.pass(t, 1, true, true, 5_000 - t));
        assertEquals(WITHOUT, wood.pass(ShieldWood.BOUND_TICKS, 1, true, true, 3_800));
        assertEquals(NONE, wood.pass(ShieldWood.BOUND_TICKS + 20, 1, true, true, 3_780));
    }

    @Test
    void twoRefusedWalksEndIt() {
        var wood = new ShieldWood();
        wood.refused();
        wood.pass(0, 1, true, true, 5_000);
        wood.refused();
        assertEquals(FIRST, wood.pass(20, 1, true, true, 4_980), "one from before it began does not count");
        wood.refused();
        assertEquals(WITHOUT, wood.pass(40, 1, true, true, 4_960));
    }

    @Test
    void aNewDeathStartsItAfresh() {
        var wood = new ShieldWood();
        wood.pass(0, 1, true, true, 5_000);
        wood.pass(2_000, 1, true, true, 3_000);
        assertEquals(NONE, wood.pass(2_020, 1, true, true, 2_980));
        assertEquals(BEGINS, wood.pass(3_000, 2, true, true, 2_000));
        assertEquals(0, wood.refusals());
    }

    @Test
    void withNoLogLeftItIsOverOnceItHasDoneAnything() {
        var wood = new ShieldWood();
        wood.pass(0, 1, true, true, 5_000);
        wood.worked();
        assertTrue(wood.end());
        assertFalse(wood.active());
        assertFalse(wood.open());
        assertEquals(NONE, wood.pass(20, 1, true, true, 4_980));
        var refused = new ShieldWood();
        refused.pass(0, 1, true, true, 5_000);
        refused.refused();
        assertTrue(refused.end());
    }

    @Test
    void carriedOffBeforeAStepOfItsOwnItWasNoTry() {
        var wood = new ShieldWood();
        wood.worked();
        wood.pass(0, 1, true, true, 5_000);
        assertFalse(wood.end());
        assertFalse(wood.active());
        assertTrue(wood.open());
        assertEquals(BEGINS, wood.pass(200, 1, true, true, 4_800));
    }

    @Test
    void diedAfterThatWoodItIsNotAfterItOnWaking() {
        var wood = new ShieldWood();
        wood.life(1);
        wood.pass(0, 1, true, true, 5_000);
        assertTrue(wood.active());
        wood.life(1);
        assertTrue(wood.active());
        wood.life(2);
        assertFalse(wood.active());
    }
}
