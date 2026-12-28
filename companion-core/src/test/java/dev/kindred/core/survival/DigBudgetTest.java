package dev.kindred.core.survival;

import dev.kindred.core.survival.DigBudget.Verdict;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Whether its pickaxes reach the portal (F-25c6k6). */
class DigBudgetTest {
    private static final int WOODEN = 59, STONE = 131, IRON = 250;

    @Test
    void anIronPickaxeAloneBeginsEightyBelow() {
        assertEquals(300, DigBudget.needed(100));
        assertEquals(Verdict.BEGIN, DigBudget.verdict(80, DigBudget.has(IRON, 0, 0, 0, false)));
        assertEquals(Verdict.WOOD_IF_NEAR, DigBudget.verdict(100, DigBudget.has(IRON, 0, 0, 0, false)));
        assertEquals(Verdict.WOOD_FIRST, DigBudget.verdict(127, DigBudget.has(IRON, 0, 0, 0, false)), "101 Sol's depth");
    }

    @Test
    void aWoodenOneAloneDoesNotBeginSixtyBelow() {
        assertEquals(Verdict.WOOD_FIRST, DigBudget.verdict(60, DigBudget.has(WOODEN, 0, 0, 0, false)));
        assertEquals(Verdict.BEGIN, DigBudget.verdict(19, DigBudget.has(WOODEN, 0, 0, 0, false)));
        assertEquals(Verdict.WOOD_IF_NEAR, DigBudget.verdict(26, DigBudget.has(WOODEN, 0, 0, 0, false)));
        assertEquals(Verdict.WOOD_FIRST, DigBudget.verdict(27, DigBudget.has(WOODEN, 0, 0, 0, false)));
    }

    @Test
    void twoLogsAreATableAndFourPickaxes() {
        assertEquals(4, DigBudget.makeable(0, 0, 2, false));
        assertEquals(0, DigBudget.makeable(0, 0, 1, false), "the table takes the one log");
        assertEquals(4, DigBudget.makeable(0, 0, 1, true));
        assertEquals(1, DigBudget.makeable(2, 0, 0, true));
        assertEquals(0, DigBudget.makeable(2, 0, 0, false), "sticks and no table");
        assertEquals(0, DigBudget.makeable(1, 1, 0, true), "a stick and a plank");
        assertEquals(Verdict.BEGIN, DigBudget.verdict(127, DigBudget.has(WOODEN, 0, 0, 2, false)));
    }

    @Test
    void withNoPickaxeTheWoodIsNoneToTheDig() {
        assertEquals(0, DigBudget.has(0, 8, 8, 8, true));
        assertEquals(Verdict.WOOD_FIRST, DigBudget.verdict(8, 0));
    }

    @Test
    void wornPickaxesCountByWhatIsLeft() {
        assertEquals(Verdict.BEGIN, DigBudget.verdict(60, DigBudget.has(STONE + 49, 0, 0, 0, false)));
        assertEquals(Verdict.WOOD_IF_NEAR, DigBudget.verdict(60, DigBudget.has(STONE + 7, 0, 0, 0, false)));
    }

    @Test
    void aStonePickaxeInPiecesInItsPack() {
        assertTrue(DigBudget.makesOne(105, 17, 1, 2, false), "e40c14's 202 Sol");
        assertTrue(DigBudget.makesOne(3, 9, 0, 1, false), "one log, its sticks held: the log is the table");
        assertFalse(DigBudget.makesOne(64, 2, 3, 0, false), "a plank short of its table");
        assertTrue(DigBudget.makesOne(64, 2, 3, 0, true), "the same by a table");
        assertFalse(DigBudget.makesOne(2, 17, 1, 2, false), "a cobblestone short");
        assertFalse(DigBudget.makesOne(64, 1, 0, 1, false), "its one log is the table, and a stick short");
    }

    @Test
    void aChestForItsRodsLeavesTheDigItsWood() {
        assertEquals(0, DigBudget.keeps(60, 180), "enough held");
        assertEquals(0, DigBudget.keeps(60, 0), "none held: its tools come first");
        assertEquals(6, DigBudget.keeps(60, 100), "a table and one pickaxe's sticks");
        for (int levels = 7; levels < 130; levels++) for (int uses = 1; uses < 400; uses += 13) {
            int keeps = DigBudget.keeps(levels, uses);
            assertTrue(DigBudget.has(uses, 0, keeps, 0, false) >= DigBudget.needed(levels), levels + " levels, " + uses + " uses");
            assertTrue(keeps <= 10, "never more than a few planks: " + keeps);
        }
    }
}
