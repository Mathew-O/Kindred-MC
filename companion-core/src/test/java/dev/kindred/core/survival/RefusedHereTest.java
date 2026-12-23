package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** A way refused from a cell stays refused from it, for a while only (F-25c4fp). */
class RefusedHereTest {
    @Test
    void itHoldsFromThatCellOnly() {
        var r = new RefusedHere<String, Integer>();
        r.refused("home", 1, 100);
        assertTrue(r.holds("home", 1, 101));
        assertFalse(r.holds("home", 2, 101));
        assertFalse(r.holds("logs", 1, 101));
    }

    @Test
    void itLapsesAfterFiveMinutes() {
        var r = new RefusedHere<String, Integer>();
        r.refused("home", 1, 100);
        assertTrue(r.holds("home", 1, 100 + RefusedHere.LAPSE - 1));
        assertFalse(r.holds("home", 1, 100 + RefusedHere.LAPSE));
        assertEquals(0, r.size());
        r.refused("home", 1, 9_000);
        assertTrue(r.holds("home", 1, 9_001), "refused again, it stands again");
    }

    @Test
    void lettingGoOfACellNamesWhatItHeld() {
        var r = new RefusedHere<String, Integer>();
        r.refused("home", 1, 0);
        r.refused("logs", 2, 0);
        assertEquals(List.of("home"), r.letGo(1));
        assertFalse(r.holds("home", 1, 1));
        assertTrue(r.holds("logs", 2, 1));
    }

    @Test
    void atMostSoManyTheOldestLetGoFirst() {
        var r = new RefusedHere<Integer, Integer>();
        for (int i = 0; i <= RefusedHere.MOST; i++) r.refused(i, 7, i);
        assertEquals(RefusedHere.MOST, r.size());
        assertFalse(r.holds(0, 7, 100));
        assertTrue(r.holds(1, 7, 100));
    }
}
