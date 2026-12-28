package dev.kindred.core.survival;

import dev.kindred.core.route.Cell;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeaTryTest {
    private static Cell cell(int x) { return new Cell(x, 48, 0); }

    @Test void aStayGoesOnWhileItKeepsAboutThere() {
        var sea = new SeaTry();
        assertEquals(0, sea.shutFor(500));
        assertFalse(sea.may(5), "no stay yet");
        sea.at(cell(0), false, 100);
        sea.at(cell(16), false, 700);
        assertEquals(600, sea.shutFor(700));
        sea.at(cell(17), false, 710);
        assertEquals(0, sea.shutFor(710), "further off, another stay");
    }

    @Test void outItIsOver() {
        var sea = new SeaTry();
        sea.at(cell(0), false, 0);
        sea.begin(cell(1), 5);
        sea.at(cell(0), true, 900);
        assertFalse(sea.may(5));
        assertEquals(0, sea.shutFor(900));
        sea.at(cell(0), false, 1000);
        assertTrue(sea.may(5));
        assertFalse(sea.tried(cell(1)));
    }

    @Test void fourAStayAndNoCellTwice() {
        var sea = new SeaTry();
        sea.at(cell(0), false, 0);
        for (int i = 1; i <= SeaTry.MOST; i++) {
            assertTrue(sea.may(5));
            sea.begin(cell(i), 5);
            assertTrue(sea.tried(cell(i)));
        }
        assertFalse(sea.may(20));
        assertEquals(SeaTry.MOST, sea.made());
    }

    @Test void noneAfterTheFirstWithLessHealth() {
        var sea = new SeaTry();
        sea.at(cell(0), false, 0);
        sea.begin(cell(1), 5);
        assertFalse(sea.may(4.9f));
        assertTrue(sea.may(5));
        sea.begin(cell(2), 8);
        assertTrue(sea.may(5), "by the first one's health");
    }

    @Test void hurtItGoesUpByDayWithEnoughOfItLeft() {
        assertTrue(SeaTry.dayEnough(0), "by morning");
        assertTrue(SeaTry.dayEnough(11_000));
        assertFalse(SeaTry.dayEnough(11_001));
        assertFalse(SeaTry.dayEnough(18_000), "by night");
        assertFalse(SeaTry.dayEnough(23_999));
        assertTrue(SeaTry.dayEnough(3 * 24_000L + 6_000));
    }

    @Test void itTurnsBackWithBreathForTheWayAndTheBlock() {
        assertFalse(SeaTry.turnsBack(300, 2));
        assertTrue(SeaTry.turnsBack(80, 2));
        assertFalse(SeaTry.turnsBack(81, 2));
    }
}
