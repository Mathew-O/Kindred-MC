package dev.kindred.fabric;

import dev.kindred.fabric.DeckReturn.Stage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6n10: back up to the fortress's deck, its stages and its clock. */
class DeckReturnTest {
    @Test
    void aFewBlocksUnderTheDeckIsAtTheFortress() {
        var back = new DeckReturn();
        assertEquals(Stage.NONE, back.pass(0, DeckReturn.BELOW, 10, false, false));
        assertEquals(Stage.TRAIL, back.pass(1, DeckReturn.BELOW + 1, 10, false, false));
    }

    @Test
    void theWayItCameThenAcrossThenUp() {
        var back = new DeckReturn();
        assertEquals(Stage.TRAIL, back.pass(0, 20, 40, false, false));
        assertEquals(Stage.TRAIL, back.pass(150, 10, 20, false, false));
        assertEquals(Stage.ACROSS, back.pass(300, 1, 1, false, false));
        assertEquals(Stage.NONE, back.pass(400, 0, 9, false, true));
        assertEquals("up on it", back.ended());
        assertNull(back.ended());
        assertFalse(back.resting(401));
    }

    @Test
    void withNoWayItCameOrThatWalkRefusedOrStalledItClimbs() {
        assertEquals(Stage.CLIMB, new DeckReturn().pass(0, 20, -1, false, false));
        assertEquals(Stage.CLIMB, new DeckReturn().pass(0, 20, 40, true, false));
        var refused = new DeckReturn();
        refused.pass(0, 20, 40, false, false);
        assertEquals(Stage.CLIMB, refused.pass(5, 20, 40, true, false));
        var stalled = new DeckReturn();
        stalled.pass(0, 20, 40, false, false);
        stalled.pass(1, 20, 40, false, false);
        assertEquals(Stage.TRAIL, stalled.pass(DeckReturn.STALL, 20, 40, false, false));
        assertEquals(Stage.CLIMB, stalled.pass(DeckReturn.STALL + 2, 20, 40, false, false));
    }

    @Test
    void aTryEndsAndRestsAndAnotherBegins() {
        var back = new DeckReturn();
        back.pass(0, 20, -1, false, false);
        assertEquals(Stage.CLIMB, back.pass(DeckReturn.TRY, 20, -1, false, false));
        assertEquals(Stage.NONE, back.pass(DeckReturn.TRY + 1, 20, -1, false, false));
        assertEquals("given up", back.ended());
        long rests = DeckReturn.TRY + 1 + DeckReturn.REST;
        assertTrue(back.resting(rests - 1));
        assertEquals(Stage.NONE, back.pass(rests - 1, 20, -1, false, false));
        assertEquals(Stage.CLIMB, back.pass(rests, 20, -1, false, false));
    }

    @Test
    void fallenFromTheWayAcrossItClimbsAgainOnTheSameClock() {
        var back = new DeckReturn();
        back.pass(0, 20, -1, false, false);
        assertEquals(Stage.ACROSS, back.pass(500, 1, -1, false, false));
        assertEquals(Stage.ACROSS, back.pass(510, DeckReturn.BELOW, -1, false, false));
        assertEquals(Stage.CLIMB, back.pass(520, 15, -1, false, false));
        assertEquals(Stage.NONE, back.pass(DeckReturn.TRY + 1, 15, -1, false, false));
    }
}
