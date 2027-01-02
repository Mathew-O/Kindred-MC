package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HomeForPickaxeTest {
    private static final HomeForPickaxe.Look STUCK = new HomeForPickaxe.Look(true, true, false, false, true, false);

    @Test
    void stuckWithNoPickaxeAndNoMakingsItTurnsBackOnceACrossing() {
        var home = new HomeForPickaxe();
        assertFalse(home.on());
        assertTrue(home.turns(STUCK, 113));
        assertTrue(home.on());
        assertFalse(home.turns(STUCK, 113), "already");
        assertTrue(home.over());
        assertFalse(home.over(), "said once");
        assertFalse(home.turns(STUCK, 113), "not twice a crossing");
        home.reset();
        assertTrue(home.turns(STUCK, 50));
    }

    @Test
    void itDoesNotTurnBackWhereAnyOfItIsWanting() {
        var looks = new HomeForPickaxe.Look[] {
                new HomeForPickaxe.Look(false, true, false, false, true, false), // the Overworld
                new HomeForPickaxe.Look(true, false, false, false, true, false), // not its search: its rods had, say, and on its way home by its own rule
                new HomeForPickaxe.Look(true, true, true, false, true, false), // a pickaxe
                new HomeForPickaxe.Look(true, true, false, true, true, false), // the makings
                new HomeForPickaxe.Look(true, true, false, false, false, false), // its portal not known
                new HomeForPickaxe.Look(true, true, false, false, true, true)}; // a mob after it
        for (var look : looks) {
            var home = new HomeForPickaxe();
            assertFalse(home.turns(look, 113), look.toString());
            assertFalse(home.on());
            assertTrue(home.turns(STUCK, 113), "a refusal spends nothing: " + look);
        }
    }

    @Test
    void homeNoNearerAtTheNextSpellItIsOver() {
        var home = new HomeForPickaxe();
        home.turns(STUCK, 113);
        assertFalse(home.keeps(106), "seven nearer");
        assertFalse(home.on());
        assertFalse(home.keeps(10), "over is over");
        assertFalse(home.turns(STUCK, 106));
    }

    @Test
    void homeNearerAtASpellItGoesOnAndIsMeasuredFromThere() {
        var home = new HomeForPickaxe();
        home.turns(STUCK, 113);
        assertTrue(home.keeps(105));
        assertEquals(105, home.from());
        assertTrue(home.on());
        assertFalse(home.keeps(98), "from the last spell, not from the start");
    }
}
