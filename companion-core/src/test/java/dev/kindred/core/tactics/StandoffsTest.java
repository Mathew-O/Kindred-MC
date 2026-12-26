package dev.kindred.core.tactics;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** A foe fought to no effect is left alone, longer each time, and what ends it (F-25c4er). */
class StandoffsTest {
    private final UUID foe = UUID.randomUUID();
    private final Standoffs standoffs = new Standoffs();

    @Test void leftAloneForLongerEachTimeUpToALimit() {
        long tick = 100;
        long[] times = {600, 1_200, 2_400, 4_800, 6_000, 6_000, 6_000};
        for (int i = 0; i < times.length; i++) {
            var aside = standoffs.toNoEffect(foe, 4.2, 0, 2, -4, tick);
            assertEquals(times[i], aside.until() - tick);
            assertEquals(i + 1, aside.count());
            assertTrue(standoffs.aside(foe, aside.until() - 1));
            assertEquals(Optional.empty(), standoffs.look(foe, 4.2, 0, 2, -4, false, false, aside.until() - 1));
            assertEquals(Optional.of(Standoffs.Again.TIME_UP), standoffs.look(foe, 4.2, 0, 2, -4, false, false, aside.until()));
            assertEquals(Optional.empty(), standoffs.look(foe, 4.2, 0, 2, -4, false, false, aside.until() + 1), "Said once");
            assertFalse(standoffs.aside(foe, aside.until()));
            tick = aside.until() + 300;
        }
    }

    @Test void onlyItsOwnMoveNearerEndsIt() {
        standoffs.toNoEffect(foe, 5, 0, 0, 5, 0);
        // The player's work took it to two blocks from the foe, which has not stirred.
        assertEquals(Optional.empty(), standoffs.look(foe, 2, 0, 0, 5, false, false, 10));
        // The foe moved, and is no nearer.
        assertEquals(Optional.empty(), standoffs.look(foe, 5, 2, 0, 5, false, false, 11));
        assertEquals(Optional.empty(), standoffs.look(foe, 4.1, 0, 0, 3.9, false, false, 12));
        assertTrue(standoffs.aside(foe, 12));
        assertEquals(Optional.of(Standoffs.Again.CAME_NEARER), standoffs.look(foe, 4, 0, 0, 4, false, false, 13));
        assertFalse(standoffs.aside(foe, 13));
    }

    @Test void inReachOfABlowItIsAnOrdinaryFightAndItsCountIsKept() {
        standoffs.toNoEffect(foe, 2.5, 0, 0, 2.5, 0);
        assertEquals(Optional.of(Standoffs.Again.IN_REACH), standoffs.look(foe, 2.5, 0, 0, 2.5, false, true, 10));
        assertFalse(standoffs.aside(foe, 10));
        assertEquals(2, standoffs.toNoEffect(foe, 2.5, 0, 0, 2.5, 400).count());
    }

    @Test void beingHurtByItEndsItAndIsHeldAgainstNothing() {
        standoffs.toNoEffect(foe, 5, 0, 0, 5, 0);
        standoffs.toNoEffect(foe, 5, 0, 0, 5, 900);
        assertEquals(Optional.of(Standoffs.Again.HURT_BY_IT), standoffs.look(foe, 9, 0, 0, 9, true, false, 1_000));
        assertFalse(standoffs.aside(foe, 1_000));
        assertEquals(1, standoffs.toNoEffect(foe, 5, 0, 0, 5, 1_300).count(), "A first one again");
        standoffs.touched(foe);
        assertFalse(standoffs.aside(foe, 1_301));
    }

    /**
     * The lead's case: the work lies nearer the foe than where the fight was given up, and the foe paces its ledge. Over
     * three game hours of fights of 300 ticks, each begun whenever the foe is not left alone, the fights end up a small
     * share of the time, and none is begun by the player's own coming and going.
     */
    @Test void withTheWorkNearerTheFoeAndTheFoePacingTheFightsStillEnd() {
        long fighting = 0, hours = 216_000;
        int fights = 0, nearer = 0;
        for (long tick = 0; tick < hours; ) {
            double work = 2 + 3 * ((tick / 100) % 2); // The player to and fro between 2 and 5 from the ledge.
            double pace = (tick / 40) % 2;              // The foe to and fro on it, a block toward the player and back.
            var again = standoffs.look(foe, work - pace + 1, 0, 0, pace, false, false, tick);
            if (again.filter(a -> a == Standoffs.Again.CAME_NEARER).isPresent()) nearer++;
            if (standoffs.aside(foe, tick)) {
                tick++;
                continue;
            }
            fights++;
            fighting += 300;
            tick += 300;
            standoffs.toNoEffect(foe, work - pace + 1, 0, 0, pace, tick);
        }
        assertTrue(nearer <= 5, nearer + " begun again for its coming nearer");
        assertTrue(fighting < hours / 10, fights + " fights, " + fighting + " of " + hours + " ticks");
    }

    /** Free to come, it is fought though the player's work is far off by then; on a long ledge that lasts a few times only. */
    @Test void oneThatLeavesItsSpotIsFoughtAndALongLedgeStillEndsIt() {
        standoffs.toNoEffect(foe, 4, 0, 0, 4, 0);
        assertEquals(Optional.of(Standoffs.Again.CAME_NEARER), standoffs.look(foe, 7, 3, 0, 4, false, false, 50));
        standoffs.touched(foe);
        int free = 0;
        long hours = 216_000, fighting = 0;
        for (long tick = 0; tick < hours; ) {
            double along = Math.abs((tick / 5) % 24 - 12); // To and fro on a ledge twelve long.
            if (standoffs.look(foe, 5, along, 0, 4, false, false, tick).filter(a -> a == Standoffs.Again.CAME_NEARER).isPresent()) free++;
            if (standoffs.aside(foe, tick)) {
                tick++;
                continue;
            }
            fighting += 300;
            tick += 300;
            standoffs.toNoEffect(foe, 5, Math.abs((tick / 5) % 24 - 12), 0, 4, tick);
        }
        assertTrue(free <= 3, free + " begun again for its leaving its spot");
        assertTrue(fighting < hours / 10, fighting + " of " + hours + " ticks");
    }

    @Test void longAfterItIsAFirstOneAgain() {
        for (int i = 0; i < 4; i++) standoffs.toNoEffect(foe, 5, 0, 0, 5, i * 1_000L);
        long until = standoffs.of(foe).orElseThrow().until();
        assertEquals(1, standoffs.toNoEffect(foe, 5, 0, 0, 5, until + Standoffs.FORGOTTEN + 1).count());
    }

    @Test void acrossAnEdgeOnlyComingNearerOrTheLongerWhileEndsIt() {
        var aside = standoffs.toNoEffect(foe, 12, 12, 3, 0, Standoffs.EDGE_FIRST, 0);
        assertEquals(1_200, aside.until());
        // A blaze goes where it likes, and hovers a block or two to and fro: the edge is still there.
        assertEquals(Optional.empty(), standoffs.look(foe, 14, 12, 3, 9, false, false, true, 10));
        assertEquals(Optional.empty(), standoffs.look(foe, 10, 10, 3, 0, false, false, true, 11));
        assertEquals(Optional.of(Standoffs.Again.CAME_NEARER), standoffs.look(foe, 9, 9, 3, 0, false, false, true, 12));
        assertEquals(2_400, standoffs.toNoEffect(foe, 9, 9, 3, 0, Standoffs.EDGE_FIRST, 100).until() - 100, "and longer each time");
    }
}
