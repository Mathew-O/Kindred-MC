package dev.kindred.core.survival;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** F-25c6k40: when a block of a seal that would go in is left out. */
class SealsOnceTest {
    @Test
    void neverAgainstNewOnes() {
        assertFalse(SealsOnce.leavesOut(2, 0, 0, 20, true, true));
        assertFalse(SealsOnce.leavesOut(4, 2, 0, 20, true, true), "Two new ones beside two old");
    }

    @Test
    void againstTheSameTwo() {
        assertTrue(SealsOnce.leavesOut(2, 2, 0, 20, true, true));
        assertTrue(SealsOnce.leavesOut(3, 3, 0, 14, true, true));
    }

    @Test
    void againstOneOldWithOneNew() {
        assertTrue(SealsOnce.leavesOut(2, 1, 0, 20, true, true));
        assertTrue(SealsOnce.leavesOut(3, 2, 0, 20, true, true));
    }

    @Test
    void theLastOfThemIsLeftOpenToo() {
        assertTrue(SealsOnce.leavesOut(1, 1, 0, 20, true, true));
    }

    @Test
    void hurtUnarmedOrWithoutAShieldAsBeforeWhateverTheirNumber() {
        for (int known = 1; known <= 3; known++) {
            assertFalse(SealsOnce.leavesOut(known, known, 0, 10, true, true));
            assertFalse(SealsOnce.leavesOut(known, known, 0, 13.9f, true, true));
            assertFalse(SealsOnce.leavesOut(known, known, 0, 20, false, true));
            assertFalse(SealsOnce.leavesOut(known, known, 0, 20, true, false));
        }
    }

    @Test
    void withAnotherKindAmongThemAsBefore() {
        assertFalse(SealsOnce.leavesOut(2, 1, 1, 20, true, true));
        assertFalse(SealsOnce.leavesOut(3, 2, 1, 20, true, true));
    }
}
