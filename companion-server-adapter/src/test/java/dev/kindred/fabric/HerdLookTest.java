package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** F-25c4ey: only a walk is planned as a look; a look round where it saw animals has no target, and reading one from it threw. */
class HerdLookTest {
    @Test
    void onlyAWalkIsALook() {
        assertTrue(LookWalk.is("native_goto", "Explore east for animals"));
        assertTrue(LookWalk.is("native_goto", LookWalk.TO_HERD + " at 1, 2, 3"));
        assertFalse(LookWalk.is("native_wait", LookWalk.TO_HERD + ": a look round"));
        assertFalse(LookWalk.is("native_break", LookWalk.TO_HERD + " at 1, 2, 3"));
        assertFalse(LookWalk.is("native_goto", "Approach cow"));
    }

    /** F-22c207: a climb held takes the place of a look, not of these. */
    @Test
    void anAnimalInSightOrFoodLyingThereIsAtHand() {
        for (String at : new String[] {"Hunt cow", "Approach cow", "Pick up food"}) assertTrue(LookWalk.foodAtHand(at), at);
        for (String not : new String[] {"To where it last saw game at 1, 2, 3", "Land, then back to where it saw game", LookWalk.TO_HERD + " at 1, 2, 3",
                "Explore east for animals", "Fish for food"}) assertFalse(LookWalk.foodAtHand(not), not);
    }
}
