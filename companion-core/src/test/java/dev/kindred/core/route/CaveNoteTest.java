package dev.kindred.core.route;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class CaveNoteTest {
    private static final Cell LEDGE = new Cell(0, 24, 0), NEXT = new Cell(3, 24, 1);

    @Test
    void dueOnlyAWhileAfterTheFirstGivingUp() {
        var note = new CaveNote();
        assertTrue(note.due("home", 10_000).isEmpty());
        note.gaveUp("home", LEDGE, 100);
        assertTrue(note.due("home", 100 + CaveNote.LATER - 1).isEmpty());
        assertEquals(Optional.of(LEDGE), note.due("home", 100 + CaveNote.LATER));
    }

    @Test
    void givenUpAgainItKeepsItsFirstTickAndTheLastPlace() {
        var note = new CaveNote();
        note.gaveUp("home", LEDGE, 100);
        note.gaveUp("home", NEXT, 9_000);
        assertEquals(Optional.of(NEXT), note.due("home", 9_000));
        assertEquals(8_900, note.ago(9_000));
    }

    @Test
    void anotherPortalBeginsAfreshAndThroughItIsForgotten() {
        var note = new CaveNote();
        note.gaveUp("home", LEDGE, 100);
        note.gaveUp("far", NEXT, 9_000);
        assertTrue(note.due("far", 9_100).isEmpty());
        assertEquals(Optional.of(NEXT), note.due("far", 9_000 + CaveNote.LATER));
        assertTrue(note.due("home", 20_000).isEmpty());
        assertTrue(note.due("far", 20_000).isEmpty(), "bound for another in between");
        note.gaveUp("home", LEDGE, 30_000);
        note.forget();
        assertTrue(note.due("home", 90_000).isEmpty());
    }
}
