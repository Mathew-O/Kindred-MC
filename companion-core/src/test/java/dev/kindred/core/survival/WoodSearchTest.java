package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WoodSearchTest {
    /** Passes 20 apart from {@code from} for {@code ticks}: whether it is given up at the end. */
    private static boolean look(WoodSearch search, long from, int ticks, int uses, int wood, boolean pickaxe) {
        boolean over = false;
        for (int t = 0; t <= ticks; t += 20) over = search.givenUp(from + t, uses, wood, pickaxe);
        return over;
    }

    @Test void withNoTreeAnywhereItDigsWithWhatItHas() {
        var search = new WoodSearch();
        assertFalse(look(search, 0, WoodSearch.AFTER - 20, 40, 0, true));
        assertTrue(search.givenUp(WoodSearch.AFTER, 40, 0, true));
        assertTrue(search.givenUp(90_000, 39, 0, true), "not asked again as the pickaxe wears");
    }

    @Test void moreWoodThanItHadIsLookedForAgain() {
        var search = new WoodSearch();
        assertTrue(look(search, 0, WoodSearch.AFTER, 40, 0, true));
        assertFalse(search.givenUp(7_000, 40, 8, true), "a log, not yet a pickaxe");
        assertTrue(look(search, 7_020, WoodSearch.AFTER, 40, 8, true));
        assertFalse(search.givenUp(20_000, 171, 8, true), "a pickaxe more");
    }

    @Test void aGainStartsTheClockAfresh() {
        var search = new WoodSearch();
        assertFalse(look(search, 0, 5_000, 40, 0, true));
        assertFalse(look(search, 5_020, 5_000, 171, 16, true));
    }

    @Test void aNightDugInIsNotLooking() {
        var search = new WoodSearch();
        assertFalse(look(search, 0, 3_000, 40, 0, true));
        assertFalse(look(search, 14_000, 2_900, 40, 0, true));
        assertTrue(look(search, 16_920, 200, 40, 0, true));
    }

    @Test void withNoPickaxeItGoesOnLooking() {
        var search = new WoodSearch();
        assertFalse(look(search, 0, 60_000, 0, 0, false));
        assertTrue(search.givenUp(60_020, 0, 0, true), "one in hand again");
    }
}
