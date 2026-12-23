package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6q2: walks refused from inside its own pit forgotten once the climb has opened the way. */
class SetAsideForgetTest {
    private static final Cell TABLE = new Cell(6, 3, 1);
    private static final Cell FLOOR = new Cell(0, 0, 0);

    @Test
    void forgetsOnlyTheColumnsGivenUpFromWhereThePredicateHolds() {
        var aside = new SetAside();
        aside.avoid(TABLE, true, false, 100, FLOOR);
        Cell far = new Cell(40, 3, 40);
        aside.avoid(far, true, false, 100, new Cell(30, 3, 30));
        assertTrue(aside.unreachable(TABLE, 200, FLOOR));
        int forgotten = aside.forgetFrom(from -> from.equals(FLOOR));
        assertEquals(3 * 13 * 3, forgotten, "the table's column: three by thirteen by three");
        assertFalse(aside.unreachable(TABLE, 200, FLOOR), "the table walked to again");
        assertFalse(aside.blocked(TABLE.asLong(), 200), "nor set aside itself");
        assertTrue(aside.unreachable(far, 200, new Cell(30, 3, 30)), "a column given up from elsewhere stands");
        assertTrue(aside.blocked(far.asLong(), 200));
    }

    @Test
    void theFailureCountSurvivesSoARefusalAgainBacksOffLonger() {
        var aside = new SetAside();
        aside.avoid(TABLE, true, false, 100, FLOOR);
        aside.forgetFrom(from -> true);
        assertEquals(1, aside.failures().get(TABLE.asLong()));
        aside.avoid(TABLE, true, false, 200, FLOOR);
        assertEquals(2, aside.failures().get(TABLE.asLong()));
        assertTrue(aside.blocked(TABLE.asLong(), 200 + 4799), "doubled: 4,800 ticks");
    }

    @Test
    void atTheClimbsOpeningOnlyRefusalsFromInsideItsBoxAreForgotten() {
        // Refused from the pit's floor, then (earlier) from the surface ten off; the climb opens the way on its first stair.
        var aside = new SetAside();
        Cell surface = new Cell(-10, 3, 0);
        Cell tree = new Cell(-20, 3, 0);
        aside.avoid(TABLE, true, false, 100, FLOOR);
        aside.avoid(tree, true, false, 50, surface);
        Cell stair = new Cell(0, 1, -1);
        aside.forgetFrom(from -> Rim.inBox(stair, from));
        assertFalse(aside.unreachable(TABLE, 200, stair), "the pit's refusal: forgotten");
        assertTrue(aside.unreachable(tree, 200, surface), "the surface's: stands");
        assertTrue(aside.blocked(tree.asLong(), 200));
    }

    /** F-25c4fp: a place an early move's walk was refused at is as it was before that move. */
    @Test
    void aPlaceReopenedIsNoLongerAsideAndItsCountIsAsBefore() {
        var aside = new SetAside();
        aside.avoid(TABLE, false, false, 100, FLOOR);
        aside.reopen(TABLE.asLong(), 0);
        assertFalse(aside.blocked(TABLE.asLong(), 101));
        assertFalse(aside.failures().containsKey(TABLE.asLong()));
        aside.avoid(TABLE, false, false, 200, FLOOR);
        assertTrue(aside.blocked(TABLE.asLong(), 200 + 2399));
        assertFalse(aside.blocked(TABLE.asLong(), 200 + 2400), "the first failure's time, not doubled");
        aside.avoid(TABLE, false, false, 3000, FLOOR);
        aside.reopen(TABLE.asLong(), 1);
        assertEquals(1, aside.failures().get(TABLE.asLong()));
    }
}
