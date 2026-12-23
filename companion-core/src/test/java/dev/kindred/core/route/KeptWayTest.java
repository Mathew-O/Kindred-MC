package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static dev.kindred.core.route.KeptWay.Way.MAKE;
import static dev.kindred.core.route.KeptWay.Way.WALK;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** The way to a far place, once begun, is kept to (F-35c2). */
class KeptWayTest {
    private final KeptWay kept = new KeptWay();

    @Test
    void askedAgainWhileItWalksItIsTheSameWalk() {
        assertEquals(WALK, kept.ask(0, 90));
        kept.started(WALK);
        for (int t = 1; t < KeptWay.WALK_NO_NEARER; t++) assertEquals(WALK, kept.ask(t, 90), "tick " + t);
        assertEquals(MAKE, kept.ask(KeptWay.WALK_NO_NEARER, 90));
    }

    @Test
    void aWalkGettingNearerIsNeverStalled() {
        kept.ask(0, 500);
        kept.started(WALK);
        for (int t = 1; t < 2_000; t++) assertEquals(WALK, kept.ask(t, 500 - t * 0.1), "tick " + t);
    }

    @Test
    void refusedAtOnceItMakesAWayAtTheNextAsk() {
        kept.ask(0, 90);
        kept.ended(WALK, false); // Refused before it set out.
        assertEquals(MAKE, kept.ask(1, 90));
    }

    @Test
    void aWalkDoneIsJudgedByWhatItGained() {
        kept.ask(0, 90);
        kept.started(WALK);
        kept.ended(WALK, true);
        assertEquals(WALK, kept.ask(40, 80));
        kept.started(WALK);
        kept.ended(WALK, true);
        assertEquals(MAKE, kept.ask(80, 79));
    }

    @Test
    void aMadeWayIsKeptStepOnStepThoughItLeadsOff() {
        makes(90);
        for (int t = 10; t < KeptWay.MADE_NO_NEARER; t += 10) {
            kept.started(MAKE);
            kept.ended(MAKE, true);
            assertEquals(MAKE, kept.ask(t, 95), "tick " + t);
        }
        assertEquals(WALK, kept.ask(KeptWay.MADE_NO_NEARER + 1, 95));
    }

    @Test
    void aStepOfItThatDidNotGoEndsIt() {
        makes(90);
        kept.started(MAKE);
        kept.ended(MAKE, false);
        assertEquals(WALK, kept.ask(5, 90));
    }

    @Test
    void theEndOfTheWayBeforeSaysNothing() {
        makes(90);
        kept.ended(WALK, false);
        assertEquals(MAKE, kept.ask(5, 90));
    }

    @Test
    void somethingElseBetweenIsLeftOutAndTheWayStays() {
        makes(90);
        kept.started(MAKE);
        kept.cutShort();
        assertEquals(MAKE, kept.ask(50, 90));
        assertEquals(MAKE, kept.ask(1_000, 90));
        assertEquals(WALK, kept.ask(1_000 + KeptWay.FORGET + 1, 90));
    }

    @Test
    void afterLongEnoughAtAMadeWayTheWalkIsJudgedFromThere() {
        makes(90);
        for (int t = 10; t <= KeptWay.MADE_NO_NEARER; t += 10) kept.ask(t, 120);
        assertEquals(WALK, kept.ask(KeptWay.MADE_NO_NEARER + 1, 120), "farther off than it has been, but not closed for good");
        kept.started(WALK);
        kept.ended(WALK, true);
        assertEquals(WALK, kept.ask(KeptWay.MADE_NO_NEARER + 60, 110));
    }

    @Test
    void helpedAshoreItDoesNotWalkBackInForever() {
        kept.ask(0, 93);
        kept.started(WALK);
        kept.ended(WALK, true); // In the pool: its walk done there, no nearer.
        assertEquals(MAKE, kept.ask(300, 95), "swum ashore for 300 ticks since");
        kept.reset();
        kept.ask(0, 93);
        kept.started(WALK);
        kept.ask(20, 95);
        kept.ended(WALK, true);
        assertEquals(MAKE, kept.ask(40, 92.5), "nearer than ashore, no nearer than it had been");
    }

    @Test
    void anotherPlaceBeginsWithAWalkAndItsOwnNearest() {
        makes(20);
        kept.reset(); // The portal is now another, farther off.
        assertEquals(WALK, kept.ask(2, 90));
        kept.started(WALK);
        kept.ended(WALK, true);
        assertEquals(WALK, kept.ask(60, 80), "nearer to this one, though never as near as it was to the other");
    }

    private void makes(double off) {
        kept.ask(0, off);
        kept.ended(WALK, false);
        assertEquals(MAKE, kept.ask(1, off));
    }
}
