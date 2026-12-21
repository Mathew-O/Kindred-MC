package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6q6: the walk to the table only with the makings. */
class TableWalkTest {
    @Test
    void withoutTheMakingsNoWalkAndThePlanMovesOn() {
        assertFalse(TableWalk.walk(false));
    }

    @Test
    void withTheMakingsTheWalkAsToday() {
        assertTrue(TableWalk.walk(true));
    }
}
