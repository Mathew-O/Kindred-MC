package dev.kindred.core.survival;

import dev.kindred.core.survival.CookFirst.Look;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class CookFirstTest {
    private final CookFirst cook = new CookFirst();

    /** Three beef, a furnace, coal and a pickaxe, by day, nothing near. */
    private static Look at(int bar) { return new Look(true, true, false, false, false, bar, 3, false, true, true, false, true, false); }

    @Test
    void theRawMealWaitsWhileItsThreePiecesCook() {
        assertTrue(cook.holds(at(12), 0));
        assertEquals(3, cook.pieces());
        cook.worked(3 * CookFirst.PIECE + CookFirst.OVER);
        assertTrue(cook.holds(at(12), 3 * CookFirst.PIECE + CookFirst.OVER));
        assertFalse(cook.holds(at(12), 3 * CookFirst.PIECE + CookFirst.OVER + 1));
        assertTrue(cook.on());
    }

    @Test
    void theCookedMeatInItsBagIsEatenAtOnce() {
        assertTrue(cook.holds(at(12), 0));
        assertFalse(cook.holds(new Look(true, true, false, false, false, 12, 1, true, true, true, false, true, false), 500));
        assertTrue(cook.on(), "its furnace is still to be taken along");
    }

    @Test
    void tooHungryToRunItEatsOneRawAndCooksTheRest() {
        assertFalse(cook.holds(at(4), 0));
        assertTrue(cook.on());
        assertEquals(2, cook.pieces());
        assertFalse(cook.holds(at(4), 10));
        cook.ate();
        assertTrue(cook.holds(at(6), 40));
    }

    @Test
    void itsOnlyPieceAtSuchABarIsEatenRaw() {
        assertFalse(cook.holds(new Look(true, true, false, false, false, 4, 1, false, true, true, false, true, false), 0));
        assertFalse(cook.on());
    }

    @Test
    void nothingIsBegunWithoutAllItTakes() {
        var no = new Look[] {
                new Look(false, true, false, false, false, 12, 3, false, true, true, false, true, false), // the Nether
                new Look(true, false, false, false, false, 12, 3, false, true, true, false, true, false), // in water
                new Look(true, true, true, false, false, 12, 3, false, true, true, false, true, false), // night in the open
                new Look(true, true, false, false, true, 12, 3, false, true, true, false, true, false), // a mob
                new Look(true, true, false, false, false, 12, 0, false, true, true, false, true, false), // no meat
                new Look(true, true, false, false, false, 12, 3, true, true, true, false, true, false), // bread in its bag
                new Look(true, true, false, false, false, 12, 3, false, false, true, false, true, false), // no furnace
                new Look(true, true, false, false, false, 12, 3, false, true, false, false, true, false), // no fuel
                new Look(true, true, false, false, false, 12, 3, false, true, true, true, true, false), // iron in it
                new Look(true, true, false, false, false, 12, 3, false, true, true, false, false, false)}; // no pickaxe to take it up
        for (var look : no) {
            assertFalse(cook.holds(look, 0), look.toString());
            assertFalse(cook.on(), look.toString());
        }
        assertTrue(cook.holds(new Look(true, true, true, true, false, 12, 3, false, true, true, false, true, false), 0)); // night in its shelter
    }

    @Test
    void afterABlowItWaitsAndEatsAsBefore() {
        cook.blow(100);
        assertFalse(cook.holds(at(12), 100 + CookFirst.QUIET - 1));
        assertFalse(cook.on());
        assertTrue(cook.holds(at(12), 100 + CookFirst.QUIET));
        cook.blow(400);
        assertFalse(cook.holds(at(12), 401));
        assertTrue(cook.on(), "its furnace is still to be had back");
        cook.worked(400 + CookFirst.QUIET);
        assertTrue(cook.holds(at(12), 400 + CookFirst.QUIET));
    }

    @Test
    void refusedItRestsAndFedItMayAgain() {
        cook.holds(at(12), 0);
        cook.over(CookFirst.End.REFUSED, 10);
        assertFalse(cook.holds(at(12), 9 + CookFirst.REST));
        assertTrue(cook.holds(at(12), 10 + CookFirst.REST));
        cook.over(CookFirst.End.COOKED, 3000);
        assertTrue(cook.holds(at(12), 3000));
    }

    @Test
    void notHadBackItIsLetGo() {
        cook.holds(at(12), 0);
        assertFalse(cook.overdue(CookFirst.BACK_BY));
        assertTrue(cook.overdue(CookFirst.BACK_BY + 1));
    }

    @Test
    void beforeACrossingItCooksAllItHasUpToEightOnce() {
        var bag = new Look(true, true, false, false, false, 20, 11, true, true, true, false, true, false);
        assertTrue(cook.crosses(bag, 0));
        assertTrue(cook.crossing());
        assertEquals(CookFirst.MOST_CROSSING, cook.pieces());
        cook.over(CookFirst.End.COOKED, 1700);
        assertFalse(cook.crosses(bag, 1701), "once a crossing");
        cook.through();
        assertTrue(cook.crosses(bag, 9000));
    }

    @Test
    void aMobPutsTheCrossingsCookingOffAndWithoutFuelThereIsNone() {
        assertFalse(cook.crosses(new Look(true, true, false, false, true, 20, 4, false, true, true, false, true, false), 0));
        assertTrue(cook.crosses(new Look(true, true, false, false, false, 20, 4, false, true, true, false, true, false), 1));
        var other = new CookFirst();
        assertFalse(other.crosses(new Look(true, true, false, false, false, 20, 4, false, true, false, false, true, false), 0));
        assertFalse(other.crosses(new Look(true, true, true, false, false, 20, 4, false, true, true, false, true, false), 0), "night in the open");
        assertFalse(other.on());
    }

    @Test
    void shutInItBeginsNothing() {
        var shut = new Look(true, true, false, true, false, 12, 3, false, true, true, false, true, true);
        assertFalse(cook.holds(shut, 0));
        assertFalse(cook.crosses(shut, 0));
        assertFalse(cook.on());
    }

    @Test
    void withOtherStepsGivenInsteadItEatsAndStillGoesBackForItsFurnace() {
        assertTrue(cook.holds(at(12), 0));
        cook.worked(20);
        assertTrue(cook.holds(at(12), 20 + CookFirst.IDLE));
        assertFalse(cook.holds(at(12), 21 + CookFirst.IDLE));
        assertTrue(cook.on());
        cook.worked(300);
        assertTrue(cook.holds(at(12), 301));
    }

    @Test
    void tooHungryToRunItEatsOneRawBeforeItsCrossingToo() {
        assertFalse(cook.crosses(new Look(true, true, false, false, false, 6, 1, false, true, true, false, true, false), 0), "its only piece is eaten raw");
        assertTrue(cook.crosses(at(6), 1));
        assertEquals(2, cook.pieces());
        assertFalse(cook.holds(at(6), 2));
        cook.ate();
        assertTrue(cook.holds(at(6), 40));
    }

    /** Log only: it says why for each look that begins nothing, nothing for each that begins, and asked first it changes no answer. */
    @Test
    void whatItSaysARawMealIsEatenForIsWhatRefusedIt() {
        int begun = 0;
        for (int bits = 0; bits < 1 << 11; bits++) for (int raw = 0; raw <= 2; raw++) for (int bar : new int[] {4, 12}) {
            var look = new Look(on(bits, 0), on(bits, 1), on(bits, 2), on(bits, 3), on(bits, 4), bar, raw, on(bits, 5), on(bits, 6), on(bits, 7), on(bits, 8), on(bits, 9), on(bits, 10));
            CookFirst asked = new CookFirst(), not = new CookFirst();
            String why = asked.why(look, 0);
            assertEquals(not.holds(look, 0), asked.holds(look, 0));
            assertEquals(not.on(), asked.on());
            assertEquals(why.isEmpty(), asked.on(), why + ": " + look);
            if (asked.on()) begun++;
        }
        assertTrue(begun > 0);
        cook.blow(0);
        assertEquals("a blow", cook.why(at(12), 1));
        cook.holds(at(12), CookFirst.QUIET);
        cook.over(CookFirst.End.REFUSED, CookFirst.QUIET);
        assertEquals("rests", cook.why(at(12), CookFirst.QUIET + 1));
    }

    private static boolean on(int bits, int at) { return (bits >> at & 1) != 0; }
}
