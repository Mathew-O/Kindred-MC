package dev.kindred.core.survival;

import dev.kindred.core.construction.Pos;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RanchTest {
    private static final UUID DAISY = new UUID(0, 1), BESS = new UUID(0, 2), CALF = new UUID(0, 3);

    /** A seven-by-seven pen from (0, 64, 0): its gate at (3, 64, 6), inside x and z 1 to 5. */
    private static Ranch ranch() {
        return new Ranch(new Pos(0, 64, 0), 7, 7, Ranch.Kind.COW);
    }

    private static Ranch.Animal cow(UUID id, int x, int z) {
        return new Ranch.Animal(id, Ranch.Kind.COW, new Pos(x, 64, z), true, true, false);
    }

    private static Ranch.Observation seen(int x, int z, boolean gateOpen, int wheat, long tick, Ranch.Animal... animals) {
        return new Ranch.Observation(new Pos(x, 64, z), true, gateOpen, wheat, List.of(animals), tick);
    }

    @Test
    void itBuildsThePenThenLeadsAPairInShutsThemInBreedsThemAndShutsTheGateBehind() {
        var ranch = ranch();
        assertInstanceOf(Ranch.Step.Build.class, ranch.next(new Ranch.Observation(new Pos(3, 64, 9), false, false, 8, List.of(), 0)));

        // Out to the pair, wheat in hand.
        var walk = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 9, false, 8, 10, cow(DAISY, 15, 10), cow(BESS, 16, 11))));
        assertEquals(new Pos(15, 64, 10), walk.target());
        assertTrue(walk.holdFood());
        // Following: led back to the gate a few blocks at a time, waited for when it falls behind.
        var lead = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(13, 10, false, 8, 20, cow(DAISY, 11, 10), cow(BESS, 12, 11))));
        assertEquals(new Pos(3, 64, 10), lead.target(), "round to the front of the gate, to come at it in line");
        assertTrue(lead.holdFood() && lead.leg() > 0, "a short leg at the pace of the animal behind");
        assertInstanceOf(Ranch.Step.Wait.class, ranch.next(seen(8, 10, false, 8, 30, cow(DAISY, 13, 10), cow(BESS, 13, 11))));
        // Lined up in front: to the gate, which is opened, then across the pen for them to follow in.
        var lined = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 10, false, 8, 35, cow(DAISY, 5, 11), cow(BESS, 6, 12))));
        assertEquals(new Pos(3, 64, 7), lined.target(), "to just outside the gate");
        assertEquals(new Ranch.Step.Gate(true, "Open the gate"), ranch.next(seen(3, 7, false, 8, 40, cow(DAISY, 5, 8), cow(BESS, 6, 9))));
        var in = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 7, true, 8, 50, cow(DAISY, 5, 8), cow(BESS, 6, 9))));
        assertEquals(new Pos(3, 64, 1), in.target());
        assertInstanceOf(Ranch.Step.Wait.class, ranch.next(seen(3, 1, true, 8, 60, cow(DAISY, 3, 4), cow(BESS, 3, 7))), "waits for them to come in");

        // Both in: the food put away, the gate shut on them from inside.
        var toGate = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 1, true, 8, 70, cow(DAISY, 3, 3), cow(BESS, 4, 4))));
        assertEquals(new Pos(3, 64, 5), toGate.target());
        assertFalse(toGate.holdFood(), "nothing follows it to the gate");
        assertInstanceOf(Ranch.Step.Gate.class, ranch.next(seen(3, 5, true, 8, 80, cow(DAISY, 3, 3), cow(BESS, 4, 4))));

        // Fed one after the other, each walked up to.
        assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 5, false, 8, 90, cow(DAISY, 3, 1), cow(BESS, 5, 1))));
        assertEquals(DAISY, assertInstanceOf(Ranch.Step.Feed.class, ranch.next(seen(3, 3, false, 8, 100, cow(DAISY, 3, 1), cow(BESS, 5, 1)))).animal());
        var daisyInLove = new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(3, 64, 1), true, false, true);
        assertEquals(BESS, assertInstanceOf(Ranch.Step.Feed.class, ranch.next(seen(4, 2, false, 7, 110, daisyInLove, cow(BESS, 5, 1)))).animal());
        var bessInLove = new Ranch.Animal(BESS, Ranch.Kind.COW, new Pos(5, 64, 1), true, false, true);
        assertInstanceOf(Ranch.Step.Wait.class, ranch.next(seen(4, 2, false, 6, 120, daisyInLove, bessInLove)), "waits for the young one");

        // A calf: out through the gate, and the gate shut behind.
        var calf = new Ranch.Animal(CALF, Ranch.Kind.COW, new Pos(4, 64, 1), false, false, false);
        var cooling = List.of(new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(3, 64, 1), true, false, false),
                new Ranch.Animal(BESS, Ranch.Kind.COW, new Pos(5, 64, 1), true, false, false), calf);
        var toLeave = assertInstanceOf(Ranch.Step.Go.class, ranch.next(new Ranch.Observation(new Pos(4, 64, 2), true, false, 6, cooling, 180)));
        assertEquals(new Pos(3, 64, 5), toLeave.target());
        assertEquals(new Ranch.Step.Gate(true, "Open the gate to leave"), ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, false, 6, cooling, 190)));
        var out = assertInstanceOf(Ranch.Step.Go.class, ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, true, 6, cooling, 200)));
        assertEquals(new Pos(3, 64, 7), out.target(), "one step out");
        assertFalse(out.holdFood());
        assertEquals(new Ranch.Step.Gate(false, "Shut the gate behind"), ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, true, 6, cooling, 210)));
        var done = assertInstanceOf(Ranch.Step.Done.class, ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, false, 6, cooling, 220)));
        assertTrue(done.bred());
        assertEquals("A young cow born in the pen", done.outcome());
        assertTrue(ranch.done());
    }

    @Test
    void withOneInItShutsTheGateOnItBeforeFetchingTheNext() {
        var ranch = ranch();
        // Daisy is in, Bess stayed out far off: out without the food, so Daisy stays.
        var out = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), cow(BESS, 20, 20))));
        assertFalse(out.holdFood());
        assertEquals(new Pos(3, 64, 7), out.target());
        assertEquals(new Ranch.Step.Gate(false, "Shut the gate on the cow inside"), ranch.next(seen(3, 7, true, 8, 10, cow(DAISY, 3, 3), cow(BESS, 20, 20))));
        var fetch = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 7, false, 8, 20, cow(DAISY, 3, 3), cow(BESS, 20, 20))));
        assertEquals(new Pos(20, 64, 20), fetch.target());
        assertTrue(fetch.holdFood());
    }

    /**
     * One wandered off while the pen went up (the own-ranch fixture: 43 blocks off): it goes to look where it last saw it,
     * leads in the one it finds near it there though beyond the gate's reach, and with none there it leaves as before.
     */
    @Test
    void oneShortItLooksWhereItLastSawTheOtherAndLeadsItInFromThere() {
        var ranch = ranch();
        ranch.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), cow(BESS, 20, 20)));
        ranch.next(seen(3, 7, true, 8, 10, cow(DAISY, 3, 3), cow(BESS, 20, 20)));
        // Bess gone from sight: to where it last saw her, the food in hand.
        var look = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 7, false, 8, 20, cow(DAISY, 3, 3))));
        assertEquals(new Pos(20, 64, 20), look.target());
        assertTrue(look.holdFood());
        assertTrue(look.why().startsWith("Look for the other cow"), look.why());
        // There, she is in sight close by, though farther from the gate than it fetches from: led in from there.
        var fetch = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(20, 20, false, 8, 30, cow(DAISY, 3, 3), cow(BESS, 30, 28))));
        assertEquals(new Pos(30, 64, 28), fetch.target());
        assertTrue(fetch.holdFood());

        // One that wandered off while the pen was still going up is looked for where it was last seen then.
        var early = ranch();
        early.next(new Ranch.Observation(new Pos(3, 64, 9), false, false, 8, List.of(cow(DAISY, 15, 10), cow(BESS, 25, 25)), 0));
        early.next(seen(3, 9, false, 8, 10, cow(DAISY, 15, 10)));
        var lookEarly = assertInstanceOf(Ranch.Step.Go.class, early.next(seen(3, 1, true, 8, 20, cow(DAISY, 3, 3))));
        assertEquals(new Pos(25, 64, 25), lookEarly.target(), "where it saw Bess as it built");
        // And one only seen as the ranch was chosen, before it began.
        var told = ranch();
        told.remember(BESS, new Pos(28, 64, 4));
        told.next(new Ranch.Observation(new Pos(3, 64, 9), false, false, 8, List.of(), 0));
        assertEquals(new Pos(28, 64, 4), assertInstanceOf(Ranch.Step.Go.class, told.next(seen(3, 1, true, 8, 20, cow(DAISY, 3, 3)))).target());

        // One still in sight but far off, beyond the gate's reach and its own: walked toward, the food in hand.
        var far = ranch();
        far.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), cow(BESS, 40, 40)));
        far.next(seen(3, 7, true, 8, 10, cow(DAISY, 3, 3), cow(BESS, 40, 40)));
        var toward = assertInstanceOf(Ranch.Step.Go.class, far.next(seen(3, 7, false, 8, 20, cow(DAISY, 3, 3), cow(BESS, 40, 40))));
        assertEquals(new Pos(40, 64, 40), toward.target(), "toward the one it can see far off");
        assertTrue(toward.holdFood());

        // Not there either: it leaves, saying so, as before.
        var gone = ranch();
        gone.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), cow(BESS, 20, 20)));
        gone.next(seen(3, 7, true, 8, 10, cow(DAISY, 3, 3), cow(BESS, 20, 20)));
        assertInstanceOf(Ranch.Step.Go.class, gone.next(seen(3, 7, false, 8, 20, cow(DAISY, 3, 3))));
        Ranch.Step step = gone.next(seen(20, 20, false, 8, 30, cow(DAISY, 3, 3)));
        for (int tick = 40; tick < 2000 && !(step instanceof Ranch.Step.Done); tick += 10) {
            var feet = step instanceof Ranch.Step.Go go ? go.target() : new Pos(3, 64, 7);
            step = gone.next(new Ranch.Observation(feet, true, false, 8, List.of(cow(DAISY, 3, 3)), tick));
        }
        assertEquals("Only one cow in the pen; no other in sight", assertInstanceOf(Ranch.Step.Done.class, step).outcome());
    }

    @Test
    void oneThatWillNotComeInIsLeftAndWithNoneLeftItSaysSoAndLeaves() {
        var ranch = ranch();
        ranch.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), cow(BESS, 3, 8)));
        // Bess stands just outside, following, and never comes in: drawn from across the pen, then from just inside the gate.
        assertInstanceOf(Ranch.Step.Wait.class, ranch.next(seen(3, 1, true, 8, 30, cow(DAISY, 3, 3), cow(BESS, 3, 7))));
        var toGate = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 1, true, 8, 100, cow(DAISY, 3, 3), cow(BESS, 3, 7))));
        assertEquals(new Pos(3, 64, 5), toGate.target());
        assertTrue(toGate.holdFood());
        assertEquals(new Ranch.Step.Wait(false, "That cow will not come in"), ranch.next(seen(3, 1, true, 8, 400, cow(DAISY, 3, 3), cow(BESS, 3, 7))));
        // Gone back to twice, as one given up may only have waited its turn behind another, and then left.
        int tries = 0;
        Ranch.Step.Go leaving = null;
        for (int tick = 410; tick < 20_000 && leaving == null; tick += 10) {
            var step = ranch.next(seen(3, 1, true, 8, tick, cow(DAISY, 3, 3), cow(BESS, 3, 7)));
            if (step.equals(new Ranch.Step.Wait(true, "Try the cows again"))) tries++;
            if (step instanceof Ranch.Step.Go go && !go.holdFood() && go.why().contains("Out")) leaving = go;
        }
        assertEquals(2, tries, "tried again twice");
        assertNotNull(leaving, "then leaves");
        assertFalse(leaving.holdFood());
        ranch.next(seen(3, 7, true, 8, 420, cow(DAISY, 3, 3), cow(BESS, 3, 9)));
        var done = assertInstanceOf(Ranch.Step.Done.class, ranch.next(seen(3, 7, false, 8, 430, cow(DAISY, 3, 3), cow(BESS, 3, 9))));
        // Still in sight, outside the gate: said so (F-22c88).
        assertEquals("Only one cow in the pen; one in sight would not come in", done.outcome());
        assertFalse(done.bred());
    }

    @Test
    void oneHungOnTheFenceBesideTheGateIsBroughtRoundInLineWithItAgainFromOutside() {
        var ranch = ranch();
        ranch.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), cow(BESS, 2, 7)));
        // Bess follows to the fence beside the gate and stays there: drawn from inside a while first.
        assertInstanceOf(Ranch.Step.Wait.class, ranch.next(seen(3, 1, true, 8, 30, cow(DAISY, 3, 3), cow(BESS, 2, 7))));
        // Then out through the gate, the food put away, to bring her round.
        var out = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 1, true, 8, 130, cow(DAISY, 3, 3), cow(BESS, 2, 7))));
        assertEquals(new Pos(3, 64, 7), out.target());
        assertEquals("Out to bring the cow round to the gate", out.why());
        assertFalse(out.holdFood());
        // Outside, Daisy in the pen and the gate open: the gate shut on her first (F-22c43).
        assertInstanceOf(Ranch.Step.Gate.class, ranch.next(seen(3, 7, true, 8, 140, cow(DAISY, 3, 3), cow(BESS, 2, 8))));
        // Then round to the front of the gate with the food, for her to come up behind it in line.
        var round = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 7, false, 8, 145, cow(DAISY, 3, 3), cow(BESS, 2, 8))));
        assertEquals(new Pos(3, 64, 10), round.target());
        assertTrue(round.holdFood());
        // In line with the gate, as one that will not come in, she is in the end given up as before.
        var stubborn = ranch();
        stubborn.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), cow(BESS, 3, 7)));
        assertInstanceOf(Ranch.Step.Wait.class, stubborn.next(seen(3, 1, true, 8, 130, cow(DAISY, 3, 3), cow(BESS, 3, 7))));
    }

    /**
     * F-22c88: asked again before its walk out has begun, as the game asks it (twice and more a tick), it is still on its way out to bring
     * her round. Asked again from inside, it had begun its wait anew, and both its goes round were spent without one step outside.
     */
    @Test
    void askedAgainBeforeItIsOutItStillGoesRoundForTheOneOnTheFence() {
        for (var at : List.of(new Pos(2, 64, 7), new Pos(3, 64, -1))) {
            var ranch = ranch();
            var bess = new Ranch.Animal(BESS, Ranch.Kind.COW, at, true, true, false);
            ranch.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), bess));
            for (int tick : new int[] {130, 130, 131, 140}) {
                var step = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 1, true, 8, tick, cow(DAISY, 3, 3), bess)), "at " + tick + " from " + at);
                assertEquals("Out to bring the cow round to the gate", step.why(), "at " + tick + " from " + at);
            }
            // Out, it goes on as before: the gate shut on the one inside, then round to the gate's front with the food.
            assertInstanceOf(Ranch.Step.Gate.class, ranch.next(seen(3, 7, true, 8, 150, cow(DAISY, 3, 3), bess)));
        }
    }

    /** F-22c88: a go it cannot get out for is spent, said once, and does not hold it in the pen: its way out refused, or not out in 300 ticks. */
    @Test
    void aWayOutRefusedOrNotTakenInTimeSpendsThatGoAndItWaitsInsideAgain() {
        var daisy = cow(DAISY, 3, 3);
        var bess = cow(BESS, 2, 7);
        var refused = ranch();
        refused.next(seen(3, 1, true, 8, 0, daisy, bess));
        assertEquals("Out to bring the cow round to the gate", assertInstanceOf(Ranch.Step.Go.class, refused.next(seen(3, 1, true, 8, 130, daisy, bess))).why());
        assertNull(refused.takeRoundNote(), "asked once, nothing to say");
        refused.next(seen(3, 1, true, 8, 131, daisy, bess));
        assertTrue(refused.takeRoundNote().startsWith("still on its way out"), "said once it is asked again");
        refused.next(seen(3, 1, true, 8, 132, daisy, bess));
        assertNull(refused.takeRoundNote(), "and once only");
        refused.refused();
        assertTrue(refused.takeRoundNote().endsWith("its way out was refused"));
        assertEquals(new Ranch.Step.Wait(true, "Wait for the cow to come in"), refused.next(seen(3, 1, true, 8, 133, daisy, bess)), "waited for again, not given up");
        assertTrue(refused.diagnosis().startsWith("given up []"), refused.diagnosis());

        var late = ranch();
        late.next(seen(3, 1, true, 8, 0, daisy, bess));
        late.next(seen(3, 1, true, 8, 130, daisy, bess));
        assertInstanceOf(Ranch.Step.Go.class, late.next(seen(3, 1, true, 8, 430, daisy, bess)), "still going at 300 ticks");
        late.takeRoundNote();
        assertInstanceOf(Ranch.Step.Wait.class, late.next(seen(3, 1, true, 8, 431, daisy, bess)), "then no longer");
        assertTrue(late.takeRoundNote().endsWith("not out after 300 ticks"));
    }

    @Test
    void oneThatSlipsOutAsItLeavesIsBroughtBackIn() {
        var ranch = ranch();
        var daisy = new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(2, 64, 2), true, false, false);
        var bess = new Ranch.Animal(BESS, Ranch.Kind.COW, new Pos(4, 64, 2), true, false, false);
        var calf = new Ranch.Animal(CALF, Ranch.Kind.COW, new Pos(3, 64, 2), false, false, false);
        // Shut in, not ready to breed again: it leaves with all three penned.
        ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, false, 8, List.of(daisy, bess, calf), 0));
        ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, true, 8, List.of(daisy, bess, calf), 10));
        // Out and the gate shut, the calf has slipped out behind it: it turns back for it, wheat in hand.
        var calfOut = new Ranch.Animal(CALF, Ranch.Kind.COW, new Pos(10, 64, 12), false, false, false);
        var back = assertInstanceOf(Ranch.Step.Go.class, ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, false, 8, List.of(daisy, bess, calfOut), 20)));
        assertTrue(back.holdFood());
        assertEquals("bringing a cow back into the pen", ranch.phase());
        // Led in, the gate shut on them all from inside, then out again.
        var calfIn = new Ranch.Animal(CALF, Ranch.Kind.COW, new Pos(3, 64, 3), false, false, false);
        assertInstanceOf(Ranch.Step.Gate.class, ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, true, 8, List.of(daisy, bess, calfIn), 30)));
        assertInstanceOf(Ranch.Step.Gate.class, ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, false, 8, List.of(daisy, bess, calfIn), 40)));
        assertInstanceOf(Ranch.Step.Go.class, ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, true, 8, List.of(daisy, bess, calfIn), 50)));
        ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, true, 8, List.of(daisy, bess, calfIn), 60));
        assertInstanceOf(Ranch.Step.Done.class, ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, false, 8, List.of(daisy, bess, calfIn), 70)));
    }

    @Test
    void oneOfTheHerdItBeganWithThatSlipsOutAsItGoesInIsBroughtBackBeforeItIsDone() {
        // F-22c86: the pen built, the pair and their calf in it as the run begins; the calf walks out through the gate it
        // opened to go in, before it shut them in. In CI on #344 such a calf was never counted, and the run said done.
        var ranch = ranch();
        var daisy = new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(2, 64, 2), true, false, false);
        var bess = new Ranch.Animal(BESS, Ranch.Kind.COW, new Pos(4, 64, 2), true, false, false);
        var calf = new Ranch.Animal(CALF, Ranch.Kind.COW, new Pos(3, 64, 2), false, false, false);
        var calfOut = new Ranch.Animal(CALF, Ranch.Kind.COW, new Pos(3, 64, 9), false, false, false);
        assertEquals(new Ranch.Step.Gate(true, "Open the gate"),
                ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, false, 8, List.of(daisy, bess, calf), 0)));
        assertInstanceOf(Ranch.Step.Go.class, ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, true, 8, List.of(daisy, bess, calfOut), 10)));
        assertEquals(new Ranch.Step.Gate(false, "Shut the cows in"),
                ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, true, 8, List.of(daisy, bess, calfOut), 20)));
        // The pair not ready: it leaves, out through the gate and shuts it behind.
        ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, false, 8, List.of(daisy, bess, calfOut), 30));
        ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, true, 8, List.of(daisy, bess, calfOut), 40));
        ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, true, 8, List.of(daisy, bess, calfOut), 50));
        var back = ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, false, 8, List.of(daisy, bess, calfOut), 60));
        assertFalse(back instanceof Ranch.Step.Done, "not done with the calf it began with outside: " + back);
        assertEquals("bringing a cow back into the pen", ranch.phase());
    }

    @Test
    void anAnimalOfAnotherKindInThePenAsTheRunBeginsIsNotCountedItsOwn() {
        // F-22c86: only its own kind join the herd it began with; a sheep that stood in the cow pen and wandered off is not
        // fetched back as one of its cows.
        var ranch = ranch();
        var daisy = new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(2, 64, 2), true, false, false);
        var bess = new Ranch.Animal(BESS, Ranch.Kind.COW, new Pos(4, 64, 2), true, false, false);
        UUID woolly = new UUID(0, 9);
        var sheep = new Ranch.Animal(woolly, Ranch.Kind.SHEEP, new Pos(3, 64, 2), true, false, false);
        var sheepOut = new Ranch.Animal(woolly, Ranch.Kind.SHEEP, new Pos(3, 64, 9), true, false, false);
        ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, false, 8, List.of(daisy, bess, sheep), 0));
        ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, true, 8, List.of(daisy, bess, sheepOut), 10));
        ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, true, 8, List.of(daisy, bess, sheepOut), 20));
        ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, false, 8, List.of(daisy, bess, sheepOut), 30));
        ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, true, 8, List.of(daisy, bess, sheepOut), 40));
        ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, true, 8, List.of(daisy, bess, sheepOut), 50));
        assertInstanceOf(Ranch.Step.Done.class, ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, false, 8, List.of(daisy, bess, sheepOut), 60)));
    }

    @Test
    void oneThatWalksBackInOnItsOwnWhileItIsOutsideIsShutInFromInsideThePen() {
        var ranch = ranch();
        var daisy = new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(2, 64, 2), true, false, false);
        var bess = new Ranch.Animal(BESS, Ranch.Kind.COW, new Pos(4, 64, 2), true, false, false);
        var calf = new Ranch.Animal(CALF, Ranch.Kind.COW, new Pos(3, 64, 2), false, false, false);
        ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, false, 8, List.of(daisy, bess, calf), 0));
        ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, true, 8, List.of(daisy, bess, calf), 10));
        var calfOut = new Ranch.Animal(CALF, Ranch.Kind.COW, new Pos(10, 64, 12), false, false, false);
        assertInstanceOf(Ranch.Step.Go.class, ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, false, 8, List.of(daisy, bess, calfOut), 20)));
        // The calf back in on its own while it was outside: the gate opened, then in past the gateway to shut it.
        var calfIn = new Ranch.Animal(CALF, Ranch.Kind.COW, new Pos(3, 64, 3), false, false, false);
        assertEquals(new Ranch.Step.Gate(true, "Open the gate"),
                ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, false, 8, List.of(daisy, bess, calfIn), 30)));
        var into = assertInstanceOf(Ranch.Step.Go.class,
                ranch.next(new Ranch.Observation(new Pos(3, 64, 6), true, true, 8, List.of(daisy, bess, calfIn), 40)));
        assertTrue(ranch.inside(into.target()), "in the pen: " + into);
        assertTrue(Math.sqrt(into.target().distanceSquared(ranch.gate())) > into.range(), "standing in the gateway is not in: " + into);
        assertEquals(new Ranch.Step.Gate(false, "Shut the cows in"),
                ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, true, 8, List.of(daisy, bess, calfIn), 50)));
    }

    @Test
    void walledInItLeadsTheAnimalUpToTheDoorwayInLineThenThroughItWithoutStopping() {
        // The pen in a ward walled at z 12, its doorway at x 3; the spot two out from it at z 14.
        var ranch = new Ranch(new Pos(0, 64, 0), 7, 7, Ranch.Kind.COW, new Pos(3, 64, 14));
        var up = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 20, false, 8, 0, cow(DAISY, 3, 23))));
        assertEquals(new Pos(3, 64, 14), up.target());
        assertTrue(up.holdFood());
        // There, the cow off to one side: it waits for it to come up behind, in line.
        assertInstanceOf(Ranch.Step.Wait.class, ranch.next(seen(3, 14, false, 8, 10, cow(DAISY, 5, 17))));
        // In line behind: through the doorway in one walk, not a leg at a time.
        var through = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 14, false, 8, 20, cow(DAISY, 3, 16))));
        assertEquals(ranch.front(), through.target());
        assertEquals(0, through.leg(), "no stop in the doorway");
        // Inside, the cow following: the gate opened for it, as in the open.
        var gate = ranch.next(seen(3, 10, false, 8, 30, cow(DAISY, 3, 13)));
        assertTrue(gate instanceof Ranch.Step.Gate || gate instanceof Ranch.Step.Go go && go.why().startsWith("To the gate"), "the gate next: " + gate);
        // One that will not come into line is not waited on for ever, and asked again before it has gone, the same walk.
        var stubborn = new Ranch(new Pos(0, 64, 0), 7, 7, Ranch.Kind.COW, new Pos(3, 64, 14));
        stubborn.next(seen(3, 14, false, 8, 0, cow(DAISY, 6, 16)));
        var go = assertInstanceOf(Ranch.Step.Go.class, stubborn.next(seen(3, 14, false, 8, 100, cow(DAISY, 6, 16))));
        assertEquals(go, stubborn.next(seen(3, 14, false, 8, 100, cow(DAISY, 6, 16))));
        assertEquals(go, stubborn.next(seen(3, 14, false, 8, 120, cow(DAISY, 6, 16))));
    }

    @Test
    void aPairSideBySideAtTheDoorwayIsLetComeUpOneBehindTheOther() {
        // The cattle fixture: a pair abreast at the doorway, one wide, each overhanging the wall beside it, stood so for
        // thousands of ticks. At the doorway it waits for one to come up behind the other, then goes through.
        var ranch = new Ranch(new Pos(0, 64, 0), 7, 7, Ranch.Kind.COW, new Pos(3, 64, 14));
        ranch.next(seen(3, 20, false, 8, 0, cow(DAISY, 3, 23), cow(BESS, 4, 23)));
        assertEquals(new Ranch.Step.Wait(true, "Let the cows come up one behind the other"),
                ranch.next(seen(3, 14, false, 8, 10, cow(DAISY, 3, 16), cow(BESS, 4, 16))));
        var through = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 14, false, 8, 20, cow(DAISY, 3, 16), cow(BESS, 4, 17))));
        assertEquals(ranch.front(), through.target());
        // A pair that stays abreast is not waited on for ever.
        var stuck = new Ranch(new Pos(0, 64, 0), 7, 7, Ranch.Kind.COW, new Pos(3, 64, 14));
        stuck.next(seen(3, 20, false, 8, 0, cow(DAISY, 3, 23), cow(BESS, 4, 23)));
        stuck.next(seen(3, 14, false, 8, 10, cow(DAISY, 3, 16), cow(BESS, 4, 16)));
        assertInstanceOf(Ranch.Step.Go.class, stuck.next(seen(3, 14, false, 8, 100, cow(DAISY, 3, 16), cow(BESS, 4, 16))));
    }

    @Test
    void oneThatStoodInTheGatewayAsTheGateShutIsFetchedAgainNotBredWithout() {
        // The cattle fixture, once in ten: the gate shut with one cow in its gateway, not in the pen, and with one cow in the
        // pen the pair was "not ready to breed", and it left. Now that one is fetched in again.
        var ranch = ranch();
        ranch.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), cow(BESS, 4, 4)));
        assertInstanceOf(Ranch.Step.Gate.class, ranch.next(seen(3, 5, true, 8, 10, cow(DAISY, 3, 3), cow(BESS, 4, 4))));
        assertEquals(new Ranch.Step.Gate(true, "Open the gate for the cow"), ranch.next(seen(3, 5, false, 8, 20, cow(DAISY, 3, 3), cow(BESS, 3, 6))));
    }

    @Test
    void aYoungOneBornAndOutOfTheGateBeforeItIsCountedIsBroughtInNotLeftOut() {
        // F-22c102 (#359's CI): the pair fed, their young one born, and out at the gate before the run counted it, the gate
        // opened meanwhile to fetch one of the pair again. Counting only young inside the pen, the run took the pair for
        // "not ready to breed again yet" and left, done with the lamb outside. Now it is counted as born, and brought in.
        var ranch = ranch();
        ranch.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), cow(BESS, 4, 4)));
        ranch.next(seen(3, 5, true, 8, 10, cow(DAISY, 3, 3), cow(BESS, 4, 4)));
        ranch.next(seen(3, 5, false, 8, 20, cow(DAISY, 3, 1), cow(BESS, 5, 1)));
        assertEquals(DAISY, assertInstanceOf(Ranch.Step.Feed.class, ranch.next(seen(3, 3, false, 8, 30, cow(DAISY, 3, 1), cow(BESS, 5, 1)))).animal());
        var daisyInLove = new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(3, 64, 1), true, false, true);
        assertEquals(BESS, assertInstanceOf(Ranch.Step.Feed.class, ranch.next(seen(4, 2, false, 7, 40, daisyInLove, cow(BESS, 5, 1)))).animal());
        // Bred: the pair cooling, and their calf already out past the gate.
        var daisy = new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(3, 64, 3), true, false, false);
        var bess = new Ranch.Animal(BESS, Ranch.Kind.COW, new Pos(4, 64, 4), true, false, false);
        var calfOut = new Ranch.Animal(CALF, Ranch.Kind.COW, new Pos(3, 64, 8), false, false, false);
        var steps = new ArrayList<Ranch.Step>();
        steps.add(ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, false, 6, List.of(daisy, bess, calfOut), 60)));
        steps.add(ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, true, 6, List.of(daisy, bess, calfOut), 70)));
        steps.add(ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, true, 6, List.of(daisy, bess, calfOut), 80)));
        var after = ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, false, 6, List.of(daisy, bess, calfOut), 90));
        assertFalse(after instanceof Ranch.Step.Done, "not done with its calf outside: " + steps + " then " + after);
        assertEquals("bringing a cow back into the pen", ranch.phase(), "after " + steps + " then " + after);
        assertTrue(ranch.bred(), "the calf counted as born");
    }

    @Test
    void leavingAndPushedIntoTheGatewayAsTheGateOpensItWalksOutRatherThanShutTheGateOnItself() {
        // F-22c105 (#417's CI): leaving, the pen crowded at its gate, the gate opened and the player stood in the gateway
        // itself, pushed there by the cows: its cell is the fence's line, so not inside the pen, and the run took it for out
        // and shut the gate behind. Shut on its cell, the gate put it back in the pen, and it opened the gate again, 15
        // times, until its look back began from inside and found no walk to the gate's front. Now, in the gateway with the
        // gate open, it walks on out.
        var ranch = ranch();
        ranch.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), cow(BESS, 4, 4)));
        ranch.next(seen(3, 5, true, 8, 10, cow(DAISY, 3, 3), cow(BESS, 4, 4)));
        ranch.next(seen(3, 5, false, 8, 20, cow(DAISY, 3, 1), cow(BESS, 5, 1)));
        assertEquals(DAISY, assertInstanceOf(Ranch.Step.Feed.class, ranch.next(seen(3, 3, false, 8, 30, cow(DAISY, 3, 1), cow(BESS, 5, 1)))).animal());
        var daisyInLove = new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(3, 64, 1), true, false, true);
        assertEquals(BESS, assertInstanceOf(Ranch.Step.Feed.class, ranch.next(seen(4, 2, false, 7, 40, daisyInLove, cow(BESS, 5, 1)))).animal());
        // Bred: their calf born in the pen, and the run leaves.
        var daisy = new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(3, 64, 3), true, false, false);
        var bess = new Ranch.Animal(BESS, Ranch.Kind.COW, new Pos(5, 64, 2), true, false, false);
        var calfIn = new Ranch.Animal(CALF, Ranch.Kind.COW, new Pos(2, 64, 2), false, false, false);
        var open = ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, false, 6, List.of(daisy, bess, calfIn), 60));
        assertEquals(new Ranch.Step.Gate(true, "Open the gate to leave"), open);
        // The gate open, the player in the gateway (the gate's own cell, on the fence's line).
        var next = ranch.next(new Ranch.Observation(new Pos(3, 64, 6), true, true, 6, List.of(daisy, bess, calfIn), 70));
        var out = assertInstanceOf(Ranch.Step.Go.class, next, "in the gateway, walked on out, not the gate shut on it: " + next);
        assertEquals(new Pos(3, 64, 7), out.target());
        // Out past the gateway, the gate is shut behind as before.
        assertEquals(new Ranch.Step.Gate(false, "Shut the gate behind"),
                ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, true, 6, List.of(daisy, bess, calfIn), 80)));
    }

    @Test
    void leavingFromTheGatewayWithTheGateShutItOpensTheGateAndWalksOutRatherThanFetchFromThere() {
        // F-22c124 (#493's CI, run 45143611807): leaving, the player stood in the gateway (the gate's own cell, on the fence's
        // line) with the gate shut, a calf penned before it in the gateway too. Not inside the pen, the gate shut, and one
        // penned out of it: the run took the player for out and turned to bring the calf back, and its walk round to the
        // gate's front, from within the shut gate's cell, had no route ("1 got out"). The gate-open case's twin (F-22c105):
        // in the gateway, open or shut, it is not out yet; it opens the gate and walks on out.
        var ranch = ranch();
        ranch.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), cow(BESS, 4, 4)));
        ranch.next(seen(3, 5, true, 8, 10, cow(DAISY, 3, 3), cow(BESS, 4, 4)));
        ranch.next(seen(3, 5, false, 8, 20, cow(DAISY, 3, 1), cow(BESS, 5, 1)));
        assertEquals(DAISY, assertInstanceOf(Ranch.Step.Feed.class, ranch.next(seen(3, 3, false, 8, 30, cow(DAISY, 3, 1), cow(BESS, 5, 1)))).animal());
        var daisyInLove = new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(3, 64, 1), true, false, true);
        assertEquals(BESS, assertInstanceOf(Ranch.Step.Feed.class, ranch.next(seen(4, 2, false, 7, 40, daisyInLove, cow(BESS, 5, 1)))).animal());
        // Bred: their calf born in the pen, and the run leaves.
        var daisy = new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(3, 64, 3), true, false, false);
        var bess = new Ranch.Animal(BESS, Ranch.Kind.COW, new Pos(5, 64, 2), true, false, false);
        var calfIn = new Ranch.Animal(CALF, Ranch.Kind.COW, new Pos(2, 64, 2), false, false, false);
        assertEquals(new Ranch.Step.Gate(true, "Open the gate to leave"),
                ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, false, 6, List.of(daisy, bess, calfIn), 60)));
        // The gate still shut, the player and the calf in the gateway, as CI's log has them both at the end.
        var calfInGateway = new Ranch.Animal(CALF, Ranch.Kind.COW, new Pos(3, 64, 6), false, false, false);
        var next = ranch.next(new Ranch.Observation(new Pos(3, 64, 6), true, false, 6, List.of(daisy, bess, calfInGateway), 70));
        assertEquals(new Ranch.Step.Gate(true, "Open the gate to leave"), next, "in the shut gateway, the gate opened to go out, not a fetch from there: " + next);
        assertEquals("leaving the pen", ranch.phase());
        // Out past the gateway with the gate open and the calf still in the gateway: the gate is not shut on it a while.
        var wait = ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, true, 6, List.of(daisy, bess, calfInGateway), 80));
        assertEquals(new Ranch.Step.Wait(false, "Wait for the cow to step off the gateway"), wait);
        // The calf steps back into the pen: the gate shut behind, nothing got out.
        assertEquals(new Ranch.Step.Gate(false, "Shut the gate behind"),
                ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, true, 6, List.of(daisy, bess, calfIn), 90)));
        var done = assertInstanceOf(Ranch.Step.Done.class, ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, false, 6, List.of(daisy, bess, calfIn), 100)));
        assertFalse(done.outcome().contains("got out"), "None got out: " + done.outcome());
    }

    @Test
    void aCalfThatStaysInTheGatewayIsWaitedForAWhileThenTheGateShutAndItBroughtBack() {
        // F-22c124: one in the gateway is waited for only a while (CLEAR); then the gate is shut, and the one still out of
        // the pen is brought back from outside, where the player now is.
        var ranch = ranch();
        ranch.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), cow(BESS, 4, 4)));
        ranch.next(seen(3, 5, true, 8, 10, cow(DAISY, 3, 3), cow(BESS, 4, 4)));
        ranch.next(seen(3, 5, false, 8, 20, cow(DAISY, 3, 1), cow(BESS, 5, 1)));
        ranch.next(seen(3, 3, false, 8, 30, cow(DAISY, 3, 1), cow(BESS, 5, 1)));
        var daisyInLove = new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(3, 64, 1), true, false, true);
        ranch.next(seen(4, 2, false, 7, 40, daisyInLove, cow(BESS, 5, 1)));
        var daisy = new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(3, 64, 3), true, false, false);
        var bess = new Ranch.Animal(BESS, Ranch.Kind.COW, new Pos(5, 64, 2), true, false, false);
        var calfIn = new Ranch.Animal(CALF, Ranch.Kind.COW, new Pos(2, 64, 2), false, false, false);
        ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, false, 6, List.of(daisy, bess, calfIn), 60));
        var calfInGateway = new Ranch.Animal(CALF, Ranch.Kind.COW, new Pos(3, 64, 6), false, false, false);
        assertInstanceOf(Ranch.Step.Wait.class, ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, true, 6, List.of(daisy, bess, calfInGateway), 70)));
        assertEquals(new Ranch.Step.Gate(false, "Shut the gate behind"),
                ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, true, 6, List.of(daisy, bess, calfInGateway), 70 + Ranch.CLEAR + 1)));
        var calfOut = new Ranch.Animal(CALF, Ranch.Kind.COW, new Pos(3, 64, 8), false, false, false);
        ranch.next(new Ranch.Observation(new Pos(3, 64, 7), true, false, 6, List.of(daisy, bess, calfOut), 80 + Ranch.CLEAR));
        assertEquals("bringing a cow back into the pen", ranch.phase());
    }

    @Test
    void aCalfThatWasAlreadyThereStepsInWhileThePairIsFedIsNotTakenForOneBorn() {
        // F-22c142 (#685's CI, the shut-gate calf test): the calf brought back in still stood in the gateway as breeding
        // began, so it was not among the young counted inside; it stepped in after the first cow was fed, the count of young
        // inside rose, and that was taken for a birth: "A young cow born in the pen" after one feed, the pair never bred.
        // Now a birth is a young one inside that was not about as breeding began, so the second cow is fed.
        var ranch = ranch();
        var calfInGateway = new Ranch.Animal(CALF, Ranch.Kind.COW, new Pos(3, 64, 6), false, false, false);
        ranch.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), cow(BESS, 4, 4), calfInGateway));
        ranch.next(seen(3, 5, true, 8, 10, cow(DAISY, 3, 3), cow(BESS, 4, 4), calfInGateway));
        ranch.next(seen(3, 5, false, 8, 20, cow(DAISY, 3, 1), cow(BESS, 5, 1), calfInGateway));
        assertEquals(DAISY, assertInstanceOf(Ranch.Step.Feed.class,
                ranch.next(seen(3, 3, false, 8, 30, cow(DAISY, 3, 1), cow(BESS, 5, 1), calfInGateway))).animal());
        var daisyInLove = new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(3, 64, 1), true, false, true);
        var calfInside = new Ranch.Animal(CALF, Ranch.Kind.COW, new Pos(3, 64, 4), false, false, false);
        var next = ranch.next(seen(4, 2, false, 7, 40, daisyInLove, cow(BESS, 5, 1), calfInside));
        assertFalse(ranch.bred(), "the calf that was already there not taken for one born; its step " + next);
        assertEquals(BESS, assertInstanceOf(Ranch.Step.Feed.class, next, "the second cow fed").animal());
    }

    @Test
    void oneThatLeftThePenAsTheOtherWasFedIsFetchedAgainNotTakenForNotReady() {
        // The cattle fixture, once in ten: both in and the gate shut, one stood on the shut gate as the other was fed; with
        // one in the pen the pair was "not ready to breed again", and it left. Now that one is fetched in again.
        var ranch = ranch();
        ranch.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), cow(BESS, 4, 4)));
        ranch.next(seen(3, 5, true, 8, 10, cow(DAISY, 3, 3), cow(BESS, 4, 4)));
        ranch.next(seen(3, 5, false, 8, 20, cow(DAISY, 3, 1), cow(BESS, 5, 1)));
        assertEquals(DAISY, assertInstanceOf(Ranch.Step.Feed.class, ranch.next(seen(3, 3, false, 8, 30, cow(DAISY, 3, 1), cow(BESS, 5, 1)))).animal());
        var daisyInLove = new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(3, 64, 1), true, false, true);
        var bessOnTheGate = new Ranch.Animal(BESS, Ranch.Kind.COW, new Pos(3, 65, 6), true, true, false);
        assertEquals(new Ranch.Step.Gate(true, "Open the gate for the cow"), ranch.next(seen(3, 5, false, 7, 40, daisyInLove, bessOnTheGate)));
    }

    @Test
    void aPairJammedAtTheDoorwaysMouthIsLetWanderOffWithTheFoodPutAway() {
        // The cattle fixture: two outside at the wall's foot, in the doorway's own column, held each other there for good.
        // Five seconds so, the food is put away for ten; then the pair is led up again.
        var ranch = new Ranch(new Pos(0, 64, 0), 7, 7, Ranch.Kind.COW, new Pos(3, 64, 14));
        ranch.next(seen(3, 20, false, 8, 0, cow(DAISY, 3, 23), cow(BESS, 4, 23)));
        assertNotEquals(new Ranch.Step.Wait(false, "Let the cows wander off the way in"),
                ranch.next(seen(3, 10, false, 8, 10, cow(DAISY, 3, 13), cow(BESS, 3, 13))));
        var loosen = new Ranch.Step.Wait(false, "Let the cows wander off the way in");
        assertEquals(loosen, ranch.next(seen(3, 10, false, 8, 120, cow(DAISY, 3, 13), cow(BESS, 3, 13))));
        assertEquals(loosen, ranch.next(seen(3, 10, false, 8, 300, cow(DAISY, 2, 15), cow(BESS, 4, 16))));
        assertNotEquals(loosen, ranch.next(seen(3, 10, false, 8, 320, cow(DAISY, 2, 15), cow(BESS, 4, 16))));
        // The same at the pen's gate, one wide: a pair either side of it outside, each against the fence.
        var gated = new Ranch(new Pos(0, 64, 0), 7, 7, Ranch.Kind.COW);
        gated.next(seen(3, 12, false, 8, 0, cow(DAISY, 3, 16), cow(BESS, 4, 16)));
        gated.next(seen(3, 3, true, 8, 10, cow(DAISY, 2, 7), cow(BESS, 4, 7)));
        assertEquals(loosen, gated.next(seen(3, 3, true, 8, 120, cow(DAISY, 2, 7), cow(BESS, 4, 7))));
        // A pair that clears the mouth before five seconds are up is not waited on.
        var passing = new Ranch(new Pos(0, 64, 0), 7, 7, Ranch.Kind.COW, new Pos(3, 64, 14));
        passing.next(seen(3, 20, false, 8, 0, cow(DAISY, 3, 23), cow(BESS, 4, 23)));
        passing.next(seen(3, 10, false, 8, 10, cow(DAISY, 3, 13), cow(BESS, 2, 13)));
        passing.next(seen(3, 10, false, 8, 60, cow(DAISY, 3, 12), cow(BESS, 3, 13)));
        assertNotEquals(loosen, passing.next(seen(3, 10, false, 8, 130, cow(DAISY, 3, 11), cow(BESS, 3, 13))));
    }

    @Test
    void backOutForTheAnimalTheWaitForItToComeIntoLineBeginsAfresh() {
        var ranch = new Ranch(new Pos(0, 64, 0), 7, 7, Ranch.Kind.COW, new Pos(3, 64, 14));
        ranch.next(seen(3, 20, false, 8, 0, cow(DAISY, 3, 23)));
        assertInstanceOf(Ranch.Step.Wait.class, ranch.next(seen(3, 14, false, 8, 10, cow(DAISY, 5, 17))));
        var through = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 14, false, 8, 20, cow(DAISY, 3, 16))));
        assertEquals(ranch.front(), through.target());
        // Inside, the cow stopped at the wall's foot outside: waited for, then gone back out for.
        assertEquals(new Ranch.Step.Wait(true, "Let the cow catch up"), ranch.next(seen(3, 8, false, 8, 30, cow(DAISY, 4, 13))));
        var back = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 8, false, 8, 160, cow(DAISY, 4, 13))));
        assertTrue(back.why().startsWith("Back out through the doorway"), back.why());
        // Out at the doorway again, the cow off to one side: it waits for it to come into line again. With the first
        // wait's clock kept, it went straight back through with the cow still beside the doorway.
        assertEquals(new Ranch.Step.Wait(true, "Let the cow come up behind, in line with the doorway"),
                ranch.next(seen(3, 14, false, 8, 200, cow(DAISY, 5, 16))));
    }

    @Test
    void anAnimalThatStopsJustOutOfReachIsWaitedForAWhileThenGoneBackFor() {
        // In the open, the cow stopped five behind: waited for a while, then gone back to.
        var open = ranch();
        assertEquals(new Ranch.Step.Wait(true, "Let the cow catch up"), open.next(seen(3, 12, false, 8, 0, cow(DAISY, 3, 17))));
        var to = assertInstanceOf(Ranch.Step.Go.class, open.next(seen(3, 12, false, 8, 121, cow(DAISY, 3, 17))));
        assertEquals(new Pos(3, 64, 17), to.target());
        assertTrue(to.why().startsWith("Back to the cow"), to.why());
        // Walled in: through the doorway to the front of the gate, the cow stopped outside the wall, in line with the
        // doorway or a block beside it. Waited for, then gone back out for through the doorway, to bring it up in line
        // again, not walked to across the wall.
        var ranch = new Ranch(new Pos(0, 64, 0), 7, 7, Ranch.Kind.COW, new Pos(3, 64, 14));
        assertEquals(new Ranch.Step.Wait(true, "Let the cow catch up"), ranch.next(seen(3, 8, false, 8, 0, cow(DAISY, 4, 13))));
        assertEquals(new Ranch.Step.Wait(true, "Let the cow catch up"), ranch.next(seen(3, 8, false, 8, 100, cow(DAISY, 4, 13))));
        var back = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 8, false, 8, 121, cow(DAISY, 4, 13))));
        assertEquals(new Pos(3, 64, 14), back.target(), "out to the doorway's approach");
        assertTrue(back.why().startsWith("Back out through the doorway"), back.why());
        assertEquals(0, back.leg(), "all the way out, not in legs");
        assertTrue(back.holdFood(), "with the food in hand, to draw it on");
        // Asked again before the walk, the same walk; caught up, the wait begins afresh another time.
        assertEquals(back, ranch.next(seen(3, 8, false, 8, 121, cow(DAISY, 3, 13))));
        ranch.next(seen(3, 11, false, 8, 140, cow(DAISY, 3, 13)));
        assertEquals(new Ranch.Step.Wait(true, "Let the cow catch up"), ranch.next(seen(3, 8, false, 8, 150, cow(DAISY, 3, 13))));
    }

    @Test
    void itOpensTheGateToLeaveOnlyFromJustInsideItWithNoneBetweenItAndTheGate() {
        var ranch = ranch();
        var daisy = new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(3, 64, 5), true, false, false);
        var bess = new Ranch.Animal(BESS, Ranch.Kind.COW, new Pos(1, 64, 1), true, false, false);
        // Not ready to breed: it leaves, from two back, by way of the middle of the cell just inside the gate.
        var there = assertInstanceOf(Ranch.Step.Go.class, ranch.next(leaving(3, 3, 0, true, false, daisy, bess)));
        assertEquals(new Pos(3, 64, 5), there.target());
        // There, but Daisy is between it and the gate.
        assertEquals(new Ranch.Step.Wait(false, "Wait for the cows to move off the gate"), ranch.next(leaving(3, 5, 20, true, true, daisy, bess)));
        // Beside it or behind it, she isn't waited for: about it in so small a pen they nearly always are.
        assertInstanceOf(Ranch.Step.Gate.class, ranch.next(leaving(3, 5, 40, true, false, daisy, bess)));
        assertTrue(ranch.takeOpenNote().contains("40 ticks"));
        assertNull(ranch.takeOpenNote(), "said once");
    }

    @Test
    void theWalkToTheGateAndTheWaitThereAreOneWaitAndEndInTheGateOpened() {
        // One that never moves off is not waited on for ever.
        var stays = ranch();
        var daisy = new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(3, 64, 5), true, false, false);
        stays.next(leaving(3, 5, 0, true, true, daisy));
        for (long tick = 20; tick <= Ranch.CLEAR; tick += 20) assertInstanceOf(Ranch.Step.Wait.class, stays.next(leaving(3, 5, tick, true, true, daisy)));
        assertInstanceOf(Ranch.Step.Gate.class, stays.next(leaving(3, 5, Ranch.CLEAR + 1, true, true, daisy)));
        // Pushed off that cell again and again by its herd, it walks there again, and the wait is still the one begun.
        var pushed = ranch();
        for (long tick = 0; tick <= Ranch.CLEAR; tick += 20) assertInstanceOf(Ranch.Step.Go.class, pushed.next(leaving(4, 4, tick, true, false, daisy)));
        assertInstanceOf(Ranch.Step.Gate.class, pushed.next(leaving(4, 4, Ranch.CLEAR + 1, true, false, daisy)));
        // Pushed to the side of the cell, its middle is tried for a few times only.
        var side = ranch();
        for (int i = 0; i < Ranch.MIDDLES; i++) assertInstanceOf(Ranch.Step.Go.class, side.next(leaving(3, 5, i, false, false, daisy)));
        assertInstanceOf(Ranch.Step.Gate.class, side.next(leaving(3, 5, 10, false, false, daisy)));
    }

    @Test
    void itsWalkToTheGateRefusedItOpensTheGateFromWhereItStands() {
        var ranch = ranch();
        var bess = new Ranch.Animal(BESS, Ranch.Kind.COW, new Pos(1, 64, 1), true, false, false);
        assertInstanceOf(Ranch.Step.Go.class, ranch.next(leaving(3, 4, 0, true, false, bess)));
        ranch.refused();
        assertInstanceOf(Ranch.Step.Gate.class, ranch.next(leaving(3, 4, 10, true, false, bess)));
        // The next way out tries for the gate again.
        ranch.next(new Ranch.Observation(new Pos(3, 64, 5), true, true, 8, List.of(bess), 20));
        assertInstanceOf(Ranch.Step.Go.class, ranch.next(leaving(3, 4, 30, true, false, bess)));
    }

    @Test
    void refusedOnlyAfterALongWalkItStillOpensTheGateFromWhereItStands() {
        var ranch = ranch();
        var bess = new Ranch.Animal(BESS, Ranch.Kind.COW, new Pos(1, 64, 1), true, false, false);
        assertInstanceOf(Ranch.Step.Go.class, ranch.next(leaving(3, 4, 0, true, false, bess)));
        ranch.refused();
        assertInstanceOf(Ranch.Step.Gate.class, ranch.next(leaving(3, 4, 60, true, false, bess)), "a walk that gets nowhere gives up only after 40 ticks");
    }

    @Test
    void pushedOffItsWayByLongWalksItsWaitStillRunsOut() {
        var ranch = ranch();
        var bess = new Ranch.Animal(BESS, Ranch.Kind.COW, new Pos(1, 64, 1), true, false, false);
        for (long tick = 0; tick <= Ranch.CLEAR; tick += 60) assertInstanceOf(Ranch.Step.Go.class, ranch.next(leaving(4, 4, tick, true, false, bess)));
        assertInstanceOf(Ranch.Step.Gate.class, ranch.next(leaving(4, 4, 240, true, false, bess)));
    }

    /** Inside with the gate shut and too few to breed or feed: on its way out. */
    private static Ranch.Observation leaving(int x, int z, long tick, boolean middle, boolean ahead, Ranch.Animal... animals) {
        return new Ranch.Observation(new Pos(x, 64, z), true, false, 0, List.of(animals), tick, middle, ahead);
    }

    @Test
    void withNoFoodOrNoAnimalsOrNoneReadyToBreedItStops() {
        assertEquals("No wheat to lead cows with",
                assertInstanceOf(Ranch.Step.Done.class, ranch().next(seen(3, 9, false, 0, 0, cow(DAISY, 15, 10)))).outcome());
        assertEquals("No cows in sight to bring in", assertInstanceOf(Ranch.Step.Done.class, ranch().next(seen(3, 9, false, 8, 0))).outcome());
        // A pig is no cow; a cow far beyond the ranch's range is not looked for.
        var pig = new Ranch.Animal(BESS, Ranch.Kind.PIG, new Pos(10, 64, 10), true, true, false);
        assertInstanceOf(Ranch.Step.Done.class, ranch().next(seen(3, 9, false, 8, 0, pig, cow(DAISY, 80, 80))));

        var ranch = ranch();
        var cooling = new ArrayList<Ranch.Animal>();
        cooling.add(new Ranch.Animal(DAISY, Ranch.Kind.COW, new Pos(3, 64, 2), true, false, false));
        cooling.add(new Ranch.Animal(BESS, Ranch.Kind.COW, new Pos(4, 64, 2), true, false, false));
        ranch.next(new Ranch.Observation(new Pos(3, 64, 4), true, false, 8, cooling, 0));
        assertTrue(ranch.phase().startsWith("leaving") || ranch.done());
        assertThrows(IllegalArgumentException.class, () -> new Ranch(new Pos(0, 0, 0), 6, 7, Ranch.Kind.COW));
    }

    /**
     * A walk the body refused (no route there it can come back from: the wheat fixture, a cow past the field's edge 3
     * below) is not asked for again and again: the one walked toward is given up, a spot looked at is crossed off, and it
     * leaves with what it has.
     */
    @Test
    void aWalkRefusedTowardAnAnimalOrASpotIsNotAskedForAgain() {
        var far = ranch();
        far.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), cow(BESS, 40, 40)));
        far.next(seen(3, 7, true, 8, 10, cow(DAISY, 3, 3), cow(BESS, 40, 40)));
        var toward = assertInstanceOf(Ranch.Step.Go.class, far.next(seen(3, 7, false, 8, 20, cow(DAISY, 3, 3), cow(BESS, 40, 40))));
        assertEquals(new Pos(40, 64, 40), toward.target());
        far.refused();
        var after = far.next(seen(3, 7, false, 8, 30, cow(DAISY, 3, 3), cow(BESS, 40, 40)));
        assertFalse(after instanceof Ranch.Step.Go go && go.target().equals(new Pos(40, 64, 40)), "not toward Bess again: " + after);

        var spot = ranch();
        spot.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), cow(BESS, 20, 20)));
        spot.next(seen(3, 7, true, 8, 10, cow(DAISY, 3, 3), cow(BESS, 20, 20)));
        var look = assertInstanceOf(Ranch.Step.Go.class, spot.next(seen(3, 7, false, 8, 20, cow(DAISY, 3, 3))));
        assertEquals(new Pos(20, 64, 20), look.target());
        spot.refused();
        var then = spot.next(seen(3, 7, false, 8, 30, cow(DAISY, 3, 3)));
        assertFalse(then instanceof Ranch.Step.Go go && go.target().equals(new Pos(20, 64, 20)), "not to that spot again: " + then);

        // One near the gate it walked up to, refused: given up, so it is not walked up to over and over.
        var near = ranch();
        near.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), cow(BESS, 8, 12)));
        var walk = assertInstanceOf(Ranch.Step.Go.class, near.next(seen(3, 7, false, 8, 10, cow(DAISY, 3, 3), cow(BESS, 8, 12))));
        near.refused();
        var next = near.next(seen(3, 7, false, 8, 20, cow(DAISY, 3, 3), cow(BESS, 8, 12)));
        assertFalse(next instanceof Ranch.Step.Go go && go.target().equals(walk.target()), "not walked up to again at once: " + next);
    }

    /**
     * One following the food from behind the pen, outside a fence other than the gate's, walks straight at the player
     * inside and stays pressed to that fence: it is brought round to the gate from outside, as one beside the gate is,
     * not given up as one that will not come in (the own-ranch fixtures: a sheep behind the far fence, and the cattle
     * fixture in CI: a cow past the pen's far corner).
     */
    @Test
    void oneFollowingFromBehindThePenIsBroughtRoundToTheGateNotGivenUp() {
        for (var behind : List.of(cow(BESS, 3, -1), cow(BESS, 8, 3), cow(BESS, -2, 4))) {
            var ranch = ranch();
            ranch.next(seen(3, 1, true, 8, 0, cow(DAISY, 3, 3), behind));
            assertInstanceOf(Ranch.Step.Wait.class, ranch.next(seen(3, 1, true, 8, 30, cow(DAISY, 3, 3), behind)));
            var out = assertInstanceOf(Ranch.Step.Go.class, ranch.next(seen(3, 1, true, 8, 130, cow(DAISY, 3, 3), behind)), "from " + behind.at());
            assertEquals("Out to bring the cow round to the gate", out.why(), "from " + behind.at());
            assertFalse(out.holdFood());
        }
    }
}
