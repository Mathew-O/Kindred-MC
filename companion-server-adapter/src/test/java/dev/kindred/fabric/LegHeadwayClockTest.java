package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: on the way to the End, a player whose walk to its portal stops getting any nearer is counted stuck
 * after three minutes of trying, and only then: a detour, a wait, a meal or a fight on the way never counts against it.
 *
 * Technical: F-25c6k3 (slice b; the lead's four traces). {@link LegHeadwayClock} on scripted distance traces, one pass
 * every {@code STEP} ticks, the bound {@link PortalRunCampaign#STUCK_TICKS} (3,600).
 */
class LegHeadwayClockTest {
    private static final long BOUND = PortalRunCampaign.STUCK_TICKS;
    private static final long STEP = 20;
    private static final String WALK = "the walk to the portal 100, 64, 0 overworld";

    /** Passes at the walk, {@code off} each, for {@code ticks} ticks; true if a spell came due on any of them. */
    private static boolean walk(LegHeadwayClock clock, double off, long ticks) {
        boolean spell = false;
        for (long t = 0; t < ticks; t += STEP) {
            clock.elapsed(STEP);
            clock.pass(WALK, off, false);
            spell |= clock.spell(BOUND);
        }
        return spell;
    }

    @Test
    void aDetourWithNoNewBestForLessThanTheBoundThenHeadwayIsNoSpell() {
        var clock = new LegHeadwayClock();
        clock.pass(WALK, 40, false);
        assertFalse(walk(clock, 41, 3000), "3,000 ticks round an obstacle, no nearer than its best");
        assertEquals(3000, clock.worked());
        assertFalse(walk(clock, 39.4, STEP), "a new best 0.6 nearer");
        assertEquals(0, clock.worked(), "headway: the clock back to 0");
        assertFalse(walk(clock, 41, 3000), "another detour, under the bound again");
    }

    @Test
    void noNewBestForTheBoundIsASpell() {
        var clock = new LegHeadwayClock();
        clock.pass(WALK, 40, false);
        assertFalse(walk(clock, 40, BOUND - STEP), "not yet");
        assertTrue(walk(clock, 40, 2 * STEP), "past 3,600 ticks with no headway: a spell");
        clock.spellCounted(40);
        assertEquals(0, clock.worked(), "counted, the clock starts again");
        assertFalse(clock.spell(BOUND));
    }

    @Test
    void aGainOfLessThanHalfABlockFromItsBestIsNoHeadway() {
        var clock = new LegHeadwayClock();
        clock.pass(WALK, 40, false);
        boolean spell = false;
        // Edging 0.4 nearer and back, again and again: never 0.5 below the best.
        for (int i = 0; i * 2 * STEP <= BOUND + 4 * STEP; i++) {
            spell |= walk(clock, 39.6, STEP);
            spell |= walk(clock, 40, STEP);
        }
        assertTrue(spell, "0.4 nearer, again and again, is no headway");
        assertEquals(40, clock.best(), 0, "its best never moved");
    }

    @Test
    void steadyGainsAddUpAgainstTheBest() {
        // A 0.4 gain a pass that keeps going is ground made: it is measured against the best, not the last pass, so the
        // second 0.4 is 0.8 below the best and headway.
        var clock = new LegHeadwayClock();
        clock.pass(WALK, 40, false);
        double off = 40;
        boolean spell = false;
        for (long t = 0; t <= 2 * BOUND; t += STEP) {
            off -= 0.4;
            spell |= walk(clock, off, STEP);
        }
        assertFalse(spell, "a steady walk in is never stuck");
    }

    @Test
    void crossingThePortalsNearReachBothWaysIsOneClockNeverReset() {
        var clock = new LegHeadwayClock();
        clock.pass(WALK, 8, false);
        assertFalse(walk(clock, 5.5, STEP), "in past PORTAL_NEAR (6): a new best, 2.5 nearer");
        assertEquals(0, clock.worked());
        boolean spell = false;
        // Out past 6 and back in, never nearer than 5.5: the key is the same walk on both sides, so no reset.
        for (long t = 0; t <= BOUND + 4 * STEP; t += 4 * STEP) {
            spell |= walk(clock, 6.5, 2 * STEP);
            spell |= walk(clock, 5.6, 2 * STEP);
        }
        assertTrue(spell, "one clock across the near reach, both ways: the spell comes due");
        assertEquals(WALK, clock.key());
        assertEquals(5.5, clock.best(), 0);
    }

    @Test
    void anotherStepOfThePlanPausesTheClockAndKeepsItsBest() {
        var clock = new LegHeadwayClock();
        clock.pass(WALK, 40, false);
        walk(clock, 40, 3000);
        // Gathering for the way, a follow-up gate: passes with no step of the walk's.
        for (long t = 0; t < 20_000; t += STEP) {
            clock.elapsed(STEP);
            clock.pass(null, 0, false);
        }
        // The interval right after its last pass at the walk was the walk's; nothing after it.
        assertEquals(3000 + STEP, clock.worked(), "paused, not counted and not reset");
        assertEquals(40, clock.best(), 0);
        assertTrue(walk(clock, 40, 700), "back at the walk, the same clock: 600 more is past the bound");
    }

    @Test
    void timeSpentOnATaskOfItsOwnIsNotTheWalks() {
        var clock = new LegHeadwayClock();
        clock.pass(WALK, 40, false);
        walk(clock, 40, 3000);
        // Eating or a fight under the arbiter between two passes at the walk: that interval is not counted.
        clock.elsewhere();
        clock.elapsed(5000);
        assertEquals(3000, clock.worked());
        clock.pass(WALK, 40, false);
        assertFalse(clock.spell(BOUND));
    }

    @Test
    void aWaitIsTimedForItsLineOnceAndNeverCounted() {
        var clock = new LegHeadwayClock();
        clock.pass(WALK, 40, false);
        walk(clock, 40, 1000);
        boolean logged = false;
        int lines = 0;
        for (long t = 0; t < 3 * BOUND; t += STEP) {
            clock.elapsed(STEP);
            clock.pass(WALK, 40, true);
            assertFalse(clock.spell(BOUND), "a wait is never a spell");
            if (clock.waitToLog(BOUND)) lines++;
        }
        assertEquals(1, lines, "its line once past 3,600 ticks");
        // The interval right after its last pass at the walk was the walk's; nothing of the wait.
        assertEquals(1000 + STEP, clock.worked(), "the wait not counted");
    }

    @Test
    void anotherPortalOrDimensionStartsAfresh() {
        var clock = new LegHeadwayClock();
        clock.pass(WALK, 40, false);
        walk(clock, 40, 3000);
        clock.elapsed(STEP);
        clock.pass("the walk to the portal 12, 70, 0 the_nether", 60, false);
        assertEquals(0, clock.worked());
        assertEquals(60, clock.best(), 0);
    }

    /**
     * F-25c6k3 slice c: the walk to a fortress it saw. Its walk, its made way and its explore on toward it are one clock
     * (one stage, one fortress, one dimension); the blaze search within 24 of the brick is another step and pauses it.
     */
    @Test
    void theWalkToAFortressIsOneClockForItsThreeWaysAndTheBlazeSearchPausesIt() {
        String fortress = "the walk to the fortress 220, 70, -4 the_nether";
        var clock = new LegHeadwayClock();
        clock.elapsed(STEP);
        clock.pass(fortress, 40, false);
        assertEquals(0, clock.worked(), "the walk to the portal's clock is not the fortress's");
        // The walk stalls, the made way edges out and back, the explore on toward it heads off: all at the one fortress.
        boolean spell = false;
        for (long t = 0; t < 1200; t += 3 * STEP) {
            clock.elapsed(STEP);
            clock.pass(fortress, 40.2, false);
            clock.elapsed(STEP);
            clock.pass(fortress, 39.7, false);
            clock.elapsed(STEP);
            clock.pass(fortress, 44, false);
            spell |= clock.spell(BOUND);
        }
        assertFalse(spell, "under the bound");
        assertEquals(40, clock.best(), 0, "none of the three gained half a block on the best");
        long worked = clock.worked();
        // Within 24 of the brick, the blaze search: another step, the clock paused, its best kept.
        for (long t = 0; t < 10_000; t += STEP) {
            clock.elapsed(STEP);
            clock.pass(null, 0, false);
        }
        assertEquals(worked + STEP, clock.worked(), "paused through the blaze search");
        // Out past 24 again (a blaze drew it off), the walk to the same fortress: the same clock, no new best.
        boolean due = false;
        for (long t = 0; t < BOUND; t += STEP) {
            clock.elapsed(STEP);
            clock.pass(fortress, 41, false);
            due |= clock.spell(BOUND);
        }
        assertTrue(due, "the same fortress's clock, carried on: the spell comes due");
    }

    /**
     * The fight for blaze rods (slice d): its distance is the negative of rods newly held and blows landed, so each one is
     * a new best a whole 1 below the last. One clock over every blaze and the spawner's wait: a new mob is no new key.
     */
    @Test
    void theFightForRodsIsOneClockOverEveryBlazeAndEachRodOrBlowIsHeadway() {
        String rods = "the fight for blaze rods - the_nether";
        var clock = new LegHeadwayClock();
        clock.elapsed(STEP);
        clock.pass(rods, 0, false);
        // Closing on one blaze, then waiting by the spawner, then closing on another: no rod, no blow.
        for (long t = 0; t < BOUND - 3 * STEP; t += STEP) {
            clock.elapsed(STEP);
            clock.pass(rods, 0, false);
        }
        assertFalse(clock.spell(BOUND), "under the bound");
        // A blow on a fresh blaze: its health to a new low, one more landed.
        clock.elapsed(STEP);
        clock.pass(rods, -1, false);
        assertEquals(0, clock.worked(), "a blow is headway");
        // A rod picked up, then ground to powder (no new rod, no step back), then nothing for the bound.
        clock.elapsed(STEP);
        clock.pass(rods, -2, false);
        assertEquals(-2, clock.best(), 0, "a rod newly held is headway");
        boolean spell = false;
        for (long t = 0; t <= BOUND; t += STEP) {
            clock.elapsed(STEP);
            clock.pass(rods, -2, false);
            spell |= clock.spell(BOUND);
        }
        assertTrue(spell, "no rod and no blow for the bound: a spell");
    }

    /**
     * F-25c6k3 slice e: the travel to the stronghold (and the dig down to it) is one spell a stall. Spent by its spell, the
     * clock counts no second one however long the stall goes on, and logs that once; headway re-arms it, and a new
     * estimate starts afresh.
     */
    @Test
    void aTravelSpellIsOneAStallUntilHeadway() {
        String travel = "the travel to the stronghold 400, 63, 0 overworld";
        var clock = new LegHeadwayClock();
        clock.pass(travel, 400, false);
        boolean spell = false;
        for (long t = 0; t < BOUND + 2 * STEP && !spell; t += STEP) {
            clock.elapsed(STEP);
            clock.pass(travel, 400, false);
            spell = clock.spell(BOUND);
        }
        assertTrue(spell, "the first spell");
        clock.spellCountedOnce(400);
        assertTrue(clock.spent());
        int spells = 0, logged = 0;
        for (long t = 0; t < 3 * BOUND; t += STEP) {
            clock.elapsed(STEP);
            clock.pass(travel, 400.3, false);
            if (clock.spell(BOUND)) spells++;
            if (clock.spentToLog(BOUND)) logged++;
        }
        assertEquals(0, spells, "three more clocks with no headway: no second spell");
        assertEquals(1, logged, "the stall past its spell logged once");
        clock.elapsed(STEP);
        clock.pass(travel, 399.4, false);
        assertFalse(clock.spent(), "headway re-arms it");
        assertEquals(0, clock.worked());
        boolean again = false;
        for (long t = 0; t < BOUND + 2 * STEP; t += STEP) {
            clock.elapsed(STEP);
            clock.pass(travel, 399.4, false);
            again |= clock.spell(BOUND);
        }
        assertTrue(again, "a new stall after headway is a new spell");
        clock.spellCountedOnce(399.4);
        clock.elapsed(STEP);
        clock.pass("the travel to the stronghold 380, 63, 40 overworld", 390, false);
        assertFalse(clock.spent(), "a new estimate: a fresh clock");
    }

    /**
     * F-25c4fu: after its one spell, a stall that goes on is due another move elsewhere for each further clock of work,
     * and still no spell; a move under way pauses the clock, and headway or a new step starts the count of them again.
     */
    @Test
    void aStallThatGoesOnIsDueAnotherMoveEachClockAndNoSpell() {
        var clock = new LegHeadwayClock();
        clock.pass(WALK, 40, false);
        assertTrue(walk(clock, 40, BOUND + 2 * STEP), "the spell");
        assertFalse(clock.moveAgain(BOUND), "none before its spell is counted");
        clock.spellCountedOnce(40);
        int moves = 0, spells = 0;
        for (long t = 0; t < 3 * BOUND + 2 * STEP; t += STEP) {
            clock.elapsed(STEP);
            clock.pass(WALK, 40, false);
            if (clock.moveAgain(BOUND)) {
                moves++;
                assertEquals(moves, clock.movesAgain());
                assertFalse(clock.moveAgain(BOUND), "once a clock, not on every pass past it");
                // The move elsewhere, as long as it likes: no time of the step's.
                clock.pass(null, 0, false);
                for (long m = 0; m < 2 * BOUND; m += STEP) {
                    clock.elapsed(STEP);
                    clock.pass(null, 0, false);
                    assertFalse(clock.moveAgain(BOUND), "none due while it is under way");
                }
                clock.pass(WALK, 40, false);
            }
            if (clock.spell(BOUND)) spells++;
        }
        assertEquals(3, moves, "one for each of three further clocks");
        assertEquals(0, spells, "and no further spell");
        clock.elapsed(STEP);
        clock.pass(WALK, 39, false);
        assertEquals(0, clock.movesAgain(), "headway: the stall is over");
        assertFalse(clock.moveAgain(BOUND));
    }

    /**
     * F-25c4fu (the lead's review): a further move's own time is latched time, as the rest of the stall is, and brings the next move no nearer.
     * The move of the spell itself is not latched, as before; nor is a fight on the way; and headway ends it.
     */
    @Test
    void aFurtherMovesTimeIsLatchedAndBringsNoNextMoveNearer() {
        var clock = new LegHeadwayClock();
        clock.pass(WALK, 40, false);
        assertTrue(walk(clock, 40, BOUND + 2 * STEP), "the spell");
        clock.spellCountedOnce(40);
        clock.pass(null, 0, false);
        assertEquals(0, clock.elapsed(500), "the spell's own move: not latched, as before");
        clock.pass(WALK, 40, false);
        long latched = 0, stall = 0;
        boolean due = false;
        while (!due) {
            latched += clock.elapsed(STEP);
            stall += STEP;
            clock.pass(WALK, 40, false);
            due = clock.moveAgain(BOUND);
        }
        long worked = clock.worked();
        for (long t = 0; t < BOUND; t += STEP) {
            clock.movingAgain();
            latched += clock.elapsed(STEP);
            stall += STEP;
        }
        assertEquals(stall, latched, "every tick of the stall and its move latched");
        assertEquals(worked, clock.worked(), "none of the move's toward the next");
        clock.movingAgain();
        clock.elsewhere();
        assertEquals(0, clock.elapsed(300), "a fight on the way is not");
        clock.pass(WALK, 39, false);
        assertFalse(clock.spent(), "nearer than its best: the stall over");
        assertEquals(0, clock.elapsed(STEP), "and nothing latched after it");
    }

    /**
     * F-25c6k3e1: a stall's spell keeps the stall's best. Spelled while it stood 0.5 worse than its best, coming back to
     * within half a block of that best is no headway and does not re-arm the clock; only a new best below it does.
     */
    @Test
    void aSpellKeepsTheStallsBestSoJostlingBackIsNoHeadway() {
        String dig = "the dig to the stronghold 10, -40, 10 overworld";
        var clock = new LegHeadwayClock();
        clock.pass(dig, 88.1, false);
        boolean spell = false;
        for (long t = 0; t < BOUND + 2 * STEP && !spell; t += STEP) {
            clock.elapsed(STEP);
            clock.pass(dig, 88.6, false);
            spell = clock.spell(BOUND);
        }
        assertTrue(spell, "the first spell, standing at 88.6 with its best 88.1");
        clock.spellCountedOnce(88.6);
        assertEquals(88.1, clock.best(), 1e-9, "the stall's best kept");
        clock.elapsed(STEP);
        clock.pass(dig, 88.0, false);
        assertTrue(clock.spent(), "back to 88.0: 0.1 below its best, no headway");
        int spells = 0;
        for (long t = 0; t < 2 * BOUND; t += STEP) {
            clock.elapsed(STEP);
            clock.pass(dig, t % 40 == 0 ? 88.0 : 88.6, false);
            if (clock.spell(BOUND)) spells++;
        }
        assertEquals(0, spells, "jostled between 88.0 and 88.6 for two clocks: no second spell");
        clock.elapsed(STEP);
        clock.pass(dig, 87.5, false);
        assertFalse(clock.spent(), "a new best 0.6 below: headway, re-armed");
    }

    /**
     * e40c10 606: a stalled fight for ender pearls logged "best -2.0 off", its gains read as a negative distance. A fight
     * reads its best as gains; a walk keeps its distance; no pass yet reads as none (F-25c6k3, slice d's line).
     */
    @Test
    void aFightsBestReadsAsGainsAWalksAsADistance() {
        var fight = new LegHeadwayClock();
        fight.pass("the fight for ender pearls - the_nether", -2, false);
        assertEquals("best 2 gains", LegHeadwayClock.bestText(true, fight.best()));
        assertEquals("best 1 gain", LegHeadwayClock.bestText(true, -1));
        assertEquals("best 0 gains", LegHeadwayClock.bestText(true, 0));
        assertEquals("best 0 gains", LegHeadwayClock.bestText(true, -0.0));
        var walk = new LegHeadwayClock();
        walk.pass(WALK, 1.44, false);
        assertEquals("best 1.4 off", LegHeadwayClock.bestText(false, walk.best()));
        assertEquals("no best yet", LegHeadwayClock.bestText(true, new LegHeadwayClock().best()));
        assertEquals("no best yet", LegHeadwayClock.bestText(false, new LegHeadwayClock().best()));
    }
}
