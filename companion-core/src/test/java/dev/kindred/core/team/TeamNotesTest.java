package dev.kindred.core.team;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** F-25c4dy: the team's note of a place, per world, dropped only while it is still of the place a drop is about. */
class TeamNotesTest {
    private static final String OVER = "minecraft:overworld", NETHER = "minecraft:the_nether";
    private final UUID echo = UUID.randomUUID(), sol = UUID.randomUUID();

    @Test
    void aDropForTheNotesPlaceRemovesIt() {
        var notes = new TeamNotes<String>();
        assertTrue(notes.put(OVER, "portal A", 1L, echo, "Echo", 100));
        assertTrue(notes.drop(OVER, 1L), "a teammate there found it out");
        assertTrue(notes.get(OVER).isEmpty());
    }

    @Test
    void aDropForAnotherPlaceLeavesItAndANewerNoteIsNotDroppedByAStalePlace() {
        var notes = new TeamNotes<String>();
        notes.put(OVER, "portal A", 1L, echo, "Echo", 100);
        assertFalse(notes.drop(OVER, 2L), "another place: the note stands");
        assertEquals("portal A", notes.get(OVER).orElseThrow().place());
        assertTrue(notes.put(OVER, "portal B", 2L, sol, "Sol", 200), "a newer word of another place");
        assertFalse(notes.drop(OVER, 1L), "the stale place drops nothing");
        assertEquals("portal B", notes.get(OVER).orElseThrow().place());
        assertEquals("Sol", notes.get(OVER).orElseThrow().byName());
    }

    @Test
    void theSamePlaceAgainChangesNothingAndOnlyItsFinderDropsItAsItsOwn() {
        var notes = new TeamNotes<String>();
        notes.put(OVER, "portal A", 1L, echo, "Echo", 100);
        assertFalse(notes.put(OVER, "portal A", 1L, echo, "Echo", 300), "the same place: unchanged");
        assertEquals(100, notes.get(OVER).orElseThrow().tick());
        assertFalse(notes.dropOwn(OVER, 1L, sol), "not Sol's to drop as its own");
        assertTrue(notes.dropOwn(OVER, 1L, echo));
        assertTrue(notes.get(OVER).isEmpty());
    }

    @Test
    void worldsAreApart() {
        var notes = new TeamNotes<String>();
        notes.put(OVER, "portal A", 1L, echo, "Echo", 100);
        notes.put(NETHER, "portal N", 1L, sol, "Sol", 100);
        assertTrue(notes.drop(NETHER, 1L));
        assertEquals("portal A", notes.get(OVER).orElseThrow().place(), "the overworld's note untouched");
        assertTrue(notes.get(NETHER).isEmpty());
    }
}
