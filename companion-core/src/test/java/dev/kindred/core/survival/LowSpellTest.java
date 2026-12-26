package dev.kindred.core.survival;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.kindred.core.survival.LowSpell.Told;
import org.junit.jupiter.api.Test;

/** F-25c6i17c: a spell low in the Nether and unable to heal is said as it begins and as it ends, once each, with what it did first. */
class LowSpellTest {
    private static final String HOME = "End: Fortress: Back through the portal for food - Walk to the portal";

    @Test
    void beginsOnlyLowInTheNetherHungryAndWithNothingToEat() {
        assertEquals(Told.NOTHING, new LowSpell().tick(1, false, 9, 17, 0, "", false), "in the Overworld");
        assertEquals(Told.NOTHING, new LowSpell().tick(1, true, 10, 17, 0, "", false), "at ten");
        assertEquals(Told.NOTHING, new LowSpell().tick(1, true, 9, 18, 0, "", false), "it heals by itself");
        assertEquals(Told.NOTHING, new LowSpell().tick(1, true, 9, 17, 5, "", false), "it has bread");
        assertEquals(Told.NOTHING, new LowSpell().tick(1, true, 0, 17, 0, "", false), "dead already");
        assertEquals(Told.BEGUN, new LowSpell().tick(1, true, 9.9f, 17, 0, "", false));
    }

    @Test
    void theFirstThingItDidIsNoFightAndIsKept() {
        var spell = new LowSpell();
        assertEquals(Told.BEGUN, spell.tick(100, true, 9, 17, 0, "End: Fortress: fight back - Fight magma cube", true));
        assertEquals("", spell.first());
        spell.tick(140, true, 7, 17, 0, HOME, false);
        spell.tick(180, true, 7, 17, 0, "End: Fortress: Find a Nether fortress for blazes - Explore north for a fortress", false);
        assertEquals(HOME, spell.first());
        assertEquals(100, spell.since());
    }

    @Test
    void endsOnceEachWay() {
        assertEquals(Told.HEALED, end(true, 16, 17, 0));
        assertEquals(Told.FED, end(true, 9, 17, 5));
        assertEquals(Told.FED, end(true, 9, 18, 0));
        assertEquals(Told.OUT, end(false, 9, 17, 0));
        assertEquals(Told.DEAD, end(true, 0, 17, 0));
        assertEquals(Told.NOTHING, end(true, 15.9f, 17, 0), "neither healed nor fed");
        var spell = new LowSpell();
        spell.tick(1, true, 9, 17, 0, "", false);
        assertEquals(Told.DEAD, spell.died());
        assertEquals(Told.NOTHING, spell.died(), "once");
        assertEquals(Told.BEGUN, spell.tick(900, true, 5, 10, 0, "", false), "the next is one of its own");
        assertEquals("", spell.first());
    }

    private static Told end(boolean nether, float health, int food, int points) {
        var spell = new LowSpell();
        assertEquals(Told.BEGUN, spell.tick(1, true, 9, 17, 0, "", false));
        return spell.tick(2, nether, health, food, points, HOME, false);
    }
}
