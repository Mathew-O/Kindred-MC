package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c4ea3: a player's own look for food at a held crossing, before the hold's and never by turns with it. */
class OwnLookTest {
    @Test
    void aPassWithoutAStepIsWaitedOutAndLongerThanThatItIsOver() {
        var look = new OwnLook();
        assertTrue(look.step(100));
        assertTrue(look.waits(120), "in the air, say");
        assertFalse(look.step(130), "the same look");
        assertTrue(look.waits(140));
        assertTrue(look.waits(179));
        assertFalse(look.waits(180), "nothing for forty ticks on end");
        assertTrue(look.over());
        assertFalse(look.step(181), "and not again at this hold");
        assertEquals(1, look.begun());
    }

    @Test
    void notToBeHadForAWhileItBeginsOnceMoreAndNoThirdTime() {
        var look = new OwnLook();
        assertTrue(look.step(0));
        look.ends();
        assertFalse(look.over(), "once: a night, or a pit it climbs out of");
        assertTrue(look.step(500));
        assertEquals(2, look.begun());
        look.ends();
        assertTrue(look.over(), "no turns with the hold's look");
        assertFalse(look.step(900));
    }

    @Test
    void aNewHoldHasItAgain() {
        var look = new OwnLook();
        look.step(0);
        look.ends();
        look.step(10);
        look.ends();
        look.reset();
        assertFalse(look.over());
        assertTrue(look.step(20));
        assertEquals(5, look.ticks(25));
    }
}
