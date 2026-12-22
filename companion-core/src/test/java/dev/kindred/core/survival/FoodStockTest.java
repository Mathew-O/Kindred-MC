package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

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
            stock.took(t, true);
        }
        assertEquals(FoodStock.Verdict.STOP_OVER, stock.verdict(1800, 3, false, true));
        stock.rest(1800);
        assertEquals(FoodStock.Verdict.RESTING, stock.verdict(7799, 3, false, true));
        assertEquals(FoodStock.Verdict.ON, stock.verdict(7800, 3, false, true));
    }

    @Test
    void aGapBeginsANewStop() {
        var stock = new FoodStock();
        stock.took(0, true);
        assertEquals(FoodStock.Verdict.ON, stock.verdict(5000, 3, false, true));
        stock.took(5000, true);
        assertEquals(FoodStock.Verdict.ON, stock.verdict(5100, 3, false, true));
    }

    @Test
    void allItsStopsBeforeTheIronPickaxeAreBoundedTogether() {
        var stock = new FoodStock();
        long t = 0;
        for (int stop = 0; stop < 2; stop++, t += 1000) for (int i = 0; i <= 60; i++, t += 20) stock.took(t, false);
        assertEquals(FoodStock.Verdict.EARLY_OVER, stock.verdict(t, 3, false, false));
        assertEquals(FoodStock.Verdict.ON, stock.verdict(t, 3, false, true));
    }
}
