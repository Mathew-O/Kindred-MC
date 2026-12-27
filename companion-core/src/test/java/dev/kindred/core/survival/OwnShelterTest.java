package dev.kindred.core.survival;

import dev.kindred.core.route.Cell;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c4ft: when a player opens its own wall, and where. */
class OwnShelterTest {
    private static final OwnShelter.Seen WELL = new OwnShelter.Seen(18, 10, true, false, false);

    private static boolean after(OwnShelter.Seen seen) {
        var shelter = new OwnShelter();
        assertFalse(shelter.ready(1000, seen));
        assertFalse(shelter.ready(1199, seen));
        return shelter.ready(1200, seen);
    }

    @Test
    void itOpensOnlyWhenAsWellAsItCanGet() {
        assertTrue(after(WELL));
        assertTrue(after(new OwnShelter.Seen(8, 6, false, false, false)), "nothing to heal on");
        assertFalse(after(new OwnShelter.Seen(17, 6, true, false, false)), "food in the bag");
        assertFalse(after(new OwnShelter.Seen(17, 18, false, false, false)), "food enough to heal");
    }

    @Test
    void notIntoTheNight() { assertFalse(after(new OwnShelter.Seen(20, 20, false, false, true))); }

    @Test
    void aHostileStartsTheQuietAgain() {
        var shelter = new OwnShelter();
        shelter.ready(0, WELL);
        assertFalse(shelter.ready(190, new OwnShelter.Seen(18, 10, true, true, false)));
        assertFalse(shelter.ready(389, WELL));
        assertTrue(shelter.ready(390, WELL));
        shelter.outside();
        assertFalse(shelter.ready(391, WELL), "another wall, from the start");
    }

    private static final Cell FEET = new Cell(0, 0, 0);

    /** A dig refused, by policy, land or a claim, ends the opening: it was asked again as long as the cell stood. */
    @Test
    void aRefusedDigIsNotAskedForAgain() {
        var shelter = new OwnShelter();
        Cell head = new Cell(-1, 1, 0), foot = new Cell(-1, 0, 0);
        shelter.open(0, FEET, new OwnShelter.Way(List.of(head, foot), foot));
        assertEquals(java.util.Optional.of(head), shelter.next(cell -> false));
        assertEquals(java.util.Optional.of(foot), shelter.next(head::equals), "the first dug, the next");
        shelter.giveUp();
        assertEquals(java.util.Optional.empty(), shelter.next(cell -> false));
        assertFalse(shelter.opening());
    }

    private static final OwnShelter.Way ONE = new OwnShelter.Way(List.of(FEET), null);

    /** Dug through, it steps out there, offered until that step has ended: left to its plan, it cut a stair of its own on another side. */
    @Test
    void onceDugItStepsOutThere() {
        var shelter = new OwnShelter();
        Cell foot = new Cell(-1, 0, 0);
        shelter.open(0, FEET, new OwnShelter.Way(List.of(foot), foot));
        assertEquals(java.util.Optional.empty(), shelter.stepOut(FEET), "not before it is dug");
        shelter.next(foot::equals);
        assertTrue(shelter.opening());
        assertEquals(java.util.Optional.of(foot), shelter.stepOut(FEET));
        assertEquals(java.util.Optional.of(foot), shelter.stepOut(FEET), "a look before it ran: the same again");
        assertEquals(java.util.Optional.empty(), shelter.stepOut(foot), "there");
        assertFalse(shelter.opening());
    }

    @Test
    void openedAgainSoonAndNearIsCounted() {
        var shelter = new OwnShelter();
        assertEquals(-1, shelter.open(0, FEET, ONE));
        assertEquals(1_200, shelter.open(1_200, new Cell(8, 0, 0), ONE));
        assertEquals(-1, shelter.open(2_401, new Cell(8, 0, 0), ONE), "too long after");
        assertEquals(-1, shelter.open(2_500, new Cell(17, 0, 0), ONE), "too far off");
        assertEquals(1, shelter.again());
    }

    private static OwnShelter.Way out(Cell toward, Set<Cell> open, Set<Cell> wall) {
        return OwnShelter.wayOut(FEET, toward, open::contains, wall::contains);
    }

    private static List<Cell> way(Cell toward, Set<Cell> open, Set<Cell> wall) { return out(toward, open, wall).dig(); }

    @Test
    void theSideTowardWhereItWantsToGo() {
        // 8675309 Kindred's pocket: level west, or a step up north; its home north-east.
        Set<Cell> open = Set.of(FEET, FEET.up(), new Cell(0, 2, -1));
        Set<Cell> wall = Set.of(new Cell(0, 1, -1), new Cell(0, 2, 0), new Cell(-1, 0, 0), new Cell(-1, 1, 0));
        assertEquals(List.of(new Cell(0, 2, 0), new Cell(0, 1, -1)), way(new Cell(28, 13, -13), open, wall));
        assertEquals(List.of(new Cell(-1, 1, 0), new Cell(-1, 0, 0)), way(new Cell(-28, 0, 3), open, wall));
        assertEquals(new Cell(0, 1, -1), out(new Cell(28, 13, -13), open, wall).out(), "up onto the step");
        assertEquals(new Cell(-1, 0, 0), out(new Cell(-28, 0, 3), open, wall).out(), "level");
        Set<Cell> held = Set.of(new Cell(0, 2, 0), new Cell(-1, 0, 0), new Cell(-1, 1, 0));
        assertEquals(List.of(new Cell(-1, 1, 0), new Cell(-1, 0, 0)), way(new Cell(28, 13, -13), open, held), "a cell held for another reason: the other side");
    }

    @Test
    void overheadOnlyWithNoSideAndNothingWithNoWall() {
        assertEquals(List.of(FEET.up(2)), way(new Cell(9, 0, 0), Set.of(FEET, FEET.up()), Set.of(FEET.up(2))));
        assertEquals(List.of(), way(new Cell(9, 0, 0), Set.of(FEET, FEET.up()), Set.of()));
    }
}
