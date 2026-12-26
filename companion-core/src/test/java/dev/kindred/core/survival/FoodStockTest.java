package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c4ej, slice A: how much food is taken at a herd, and when it ends. */
class FoodStockTest {
    private static FoodStock.Verdict at(FoodStock stock, long tick, int points) { return stock.verdict(tick, points, false, false); }

    @Test
    void stocksToFullAlone() {
        var stock = new FoodStock();
        assertEquals(FoodStock.Verdict.ON, at(stock, 0, 0));
        assertEquals(FoodStock.Verdict.ON, at(stock, 0, 23));
        assertEquals(FoodStock.Verdict.FULL, at(stock, 0, 24));
    }

    @Test
    void stopsAtHalfWhileATeammateIsShort() {
        var stock = new FoodStock();
        assertEquals(FoodStock.Verdict.ON, stock.verdict(0, 11, true, false));
        assertEquals(FoodStock.Verdict.TEAMMATE_SHORT, stock.verdict(0, 12, true, false));
        assertEquals(FoodStock.Verdict.ON, stock.verdict(0, 12, false, false));
    }

    @Test
    void leavesTheLastTwoOnlyOnceItHasEnoughForItself() {
        assertFalse(FoodStock.spared(11, 1));
        assertTrue(FoodStock.spared(12, 2));
        assertFalse(FoodStock.spared(12, 3));
    }

    @Test
    void oneStopEndsAndThenRests() {
        var stock = new FoodStock();
        for (long t = 0; t < FoodStock.STOP_TICKS; t += 20) {
            assertEquals(FoodStock.Verdict.ON, stock.verdict(t, 3, false, true), "tick " + t);
            stock.took(t, true, 3);
        }
        assertEquals(FoodStock.Verdict.STOP_OVER, stock.verdict(1800, 3, false, true));
        stock.rest(1800);
        assertEquals(FoodStock.Verdict.RESTING, stock.verdict(7799, 3, false, true));
        assertEquals(FoodStock.Verdict.ON, stock.verdict(7800, 3, false, true));
    }

    @Test
    void looksBeforeTheIronPickaxeHaveThreeMinutesOfTheirOwn() {
        var stock = new FoodStock();
        long t = 0;
        for (; t <= 3600; t += 20) stock.took(t, false, 0);
        assertEquals(FoodStock.Verdict.EARLY_OVER, at(stock, t, 3), "the stops' own time is over");
        for (int i = 0; i <= 180; i++, t += 20) {
            assertTrue(stock.mayLook(t, false), "tick " + t);
            stock.looked(t, false);
        }
        assertFalse(stock.mayLook(t, false));
        assertTrue(stock.mayLook(t, true), "with the pickaxe, a look of its own");
    }

    @Test
    void theFirstLookWithThePickaxeIsLongAndLaterOnesShort() {
        var stock = new FoodStock();
        assertEquals(6000, looks(stock, 0));
        assertFalse(stock.mayLook(23_999, true));
        assertEquals(2400, looks(stock, 24_000));
        assertFalse(stock.mayLook(47_999, true));
        assertTrue(stock.mayLook(48_000, true));
    }

    private static long looks(FoodStock stock, long from) {
        long t = from;
        for (; stock.mayLook(t, true); t += 20) stock.looked(t, true);
        return t - 20 - from;
    }

    @Test
    void aGapBeginsANewStop() {
        var stock = new FoodStock();
        stock.took(0, true, 3);
        assertEquals(FoodStock.Verdict.ON, stock.verdict(5000, 3, false, true));
        stock.took(5000, true, 3);
        assertEquals(FoodStock.Verdict.ON, stock.verdict(5100, 3, false, true));
    }

    @Test
    void allItsStopsBeforeTheIronPickaxeAreBoundedTogether() {
        var stock = new FoodStock();
        long t = 0;
        for (int stop = 0; stop < 3; stop++, t += 1000) for (int i = 0; i <= 60; i++, t += 20) stock.took(t, false, 0);
        assertEquals(FoodStock.Verdict.EARLY_OVER, stock.verdict(t, 3, false, false));
        assertEquals(FoodStock.Verdict.ON, stock.verdict(t, 3, false, true));
    }

    @Test
    void withTwelvePointsAStopSpendsNoneOfTheLifesTime() {
        var stock = new FoodStock();
        long t = 0;
        for (int stop = 0; stop < 6; stop++, t += 1000) for (int i = 0; i <= 60; i++, t += 20) stock.took(t, false, 12);
        assertEquals(FoodStock.Verdict.ON, stock.verdict(t, 3, false, false));
    }

    @Test
    void aNewLifeHasAllItsTimeAgain() {
        var stock = new FoodStock();
        long t = 0;
        for (; t <= 3600; t += 20) { stock.took(t, false, 0); stock.looked(t, false); }
        assertFalse(stock.mayLook(t, false));
        assertEquals(FoodStock.Verdict.EARLY_OVER, at(stock, t, 0));
        stock.newLife();
        assertTrue(stock.mayLook(t, false));
        assertEquals(FoodStock.Verdict.ON, at(stock, t, 0));
    }

    @Test
    void itClimbsOutOnlyWithDayEnoughLeft() {
        long night = FoodStock.NIGHTFALL;
        assertTrue(FoodStock.dayToClimb(6500, OptionalInt.of(110), night), "deep: 6,000 ticks of day left");
        assertFalse(FoodStock.dayToClimb(6501, OptionalInt.of(110), night));
        assertTrue(FoodStock.dayToClimb(8500, OptionalInt.of(10), night), "shallow: a look, and ten blocks up");
        assertFalse(FoodStock.dayToClimb(8501, OptionalInt.of(10), night));
        assertTrue(FoodStock.dayToClimb(6500, OptionalInt.empty(), night), "its depth not known: as from the deepest");
        assertFalse(FoodStock.dayToClimb(6501, OptionalInt.empty(), night));
        assertFalse(FoodStock.dayToClimb(14_000, OptionalInt.of(0), night), "night");
        assertTrue(FoodStock.dayToClimb(24_000 * 7 + 23_500, OptionalInt.of(110), night), "dawn");
    }

    @Test
    void itClimbsOutOnceForALook() {
        var stock = new FoodStock();
        assertTrue(stock.mayClimb(0));
        assertTrue(stock.climbs(0), "it begins");
        assertFalse(stock.climbs(20), "the same climb");
        assertTrue(stock.mayClimb(5999));
        assertFalse(stock.mayClimb(6000), "five minutes at most");
        assertTrue(stock.climbOver(), "up");
        assertFalse(stock.climbOver(), "said once");
        assertFalse(stock.mayClimb(100), "down again: no second climb for the same look");
        stock.lookAfresh();
        assertTrue(stock.mayClimb(100), "a new look");
    }

    /** As its planner asks, every 20 ticks from {@code from} on. True once it is told to give up, by {@code to}. */
    private static boolean stallsBy(FoodStock stock, long from, long to, long cell, int y) {
        for (long tick = from; tick <= to; tick += 20) if (stock.climbStalls(tick, cell, y)) return true;
        return false;
    }

    @Test void aClimbForALookThatGetsNowhereIsGivenUp() {
        FoodStock stock = new FoodStock();
        assertFalse(stock.climbStalls(0, 1, 40), "none is on");
        stock.climbs(0);
        // To and fro between two walls: the first visit to each counts, no later one.
        assertFalse(stock.climbStalls(0, 1, 40));
        assertFalse(stock.climbStalls(20, 2, 40));
        assertFalse(stallsBy(stock, 40, 300, 1, 40));
        assertTrue(stock.climbStalls(20 + FoodStock.CLIMB_STALL, 2, 40), "nowhere new for that long");
        // A new cell, as on a long walk back along its tunnel, and a step higher each begin it again.
        assertFalse(stock.climbStalls(340, 3, 40), "somewhere new");
        assertFalse(stallsBy(stock, 360, 600, 3, 40));
        assertFalse(stock.climbStalls(620, 3, 41), "higher");
        assertFalse(stallsBy(stock, 640, 900, 3, 41));
        assertTrue(stock.climbStalls(920, 3, 41));
        stock.climbOver();
        assertFalse(stock.climbStalls(940, 3, 41), "over");
        stock.lookAfresh();
        stock.climbs(2000);
        assertFalse(stallsBy(stock, 2000, 2280, 3, 20), "a new look's climb starts afresh, lower down too");
        assertTrue(stock.climbStalls(2300, 3, 20), "and one that never leaves its first cell ends too");
    }

    @Test void onlyTheClimbsOwnTurnsCountTowardGivingItUp() {
        FoodStock stock = new FoodStock();
        stock.climbs(0);
        assertFalse(stallsBy(stock, 0, 200, 1, 40));
        // A step as long as its longest is still its turn; a fight, a meal or a night in the same cell is not.
        assertFalse(stock.climbStalls(200 + FoodStock.CLIMB_STEP + 1, 1, 40), "something else had the turn: afresh");
        assertFalse(stallsBy(stock, 361, 621, 1, 40));
        assertTrue(stock.climbStalls(641, 1, 40), "300 ticks of its own turns");
        stock.lookAfresh();
        stock.climbs(1000);
        assertFalse(stock.climbStalls(1000, 1, 40));
        assertFalse(stock.climbStalls(1140, 1, 40));
        assertFalse(stock.climbStalls(1280, 1, 40));
        assertTrue(stock.climbStalls(1420, 1, 40), "its longest steps, one after another, are its own turns");
        stock.lookAfresh();
        stock.climbs(2000);
        assertFalse(stock.climbStalls(2000, 1, 40));
        assertFalse(stock.climbStalls(14_000, 1, 40), "a night slept in the same cell");
    }
}
