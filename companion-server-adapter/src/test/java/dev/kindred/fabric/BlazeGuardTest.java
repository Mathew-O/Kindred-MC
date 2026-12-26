package dev.kindred.fabric;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** When the shield is due for a blaze, by what the player saw of it (F-25c6i3k). */
class BlazeGuardTest {
    private final UUID one = new UUID(0, 1), two = new UUID(0, 2);
    private static final int OFF = 6, AIR = BlazeGuard.inTheAir(OFF);
    private final BlazeGuard guard = new BlazeGuard();

    private void see(UUID blaze, long from, long to, boolean aflame) {
        for (long t = from; t <= to; t++) guard.saw(blaze, t, aflame, OFF);
    }

    @Test
    void seenToLightUpItIsDueInTimeForTheFirstFireball() {
        see(one, 0, 99, false);
        see(one, 100, 100 + BlazeGuard.LATE - 1, true);
        assertFalse(guard.due(one, 100 + BlazeGuard.LATE - 1), "time yet for a block or a hidden cell");
        see(one, 100 + BlazeGuard.LATE, 100 + BlazeGuard.LATE, true);
        assertTrue(guard.due(one, 100 + BlazeGuard.LATE));
        assertTrue(BlazeGuard.LATE + 5 + 10 < BlazeGuard.WIND_UP, "the stop, the task and the shield's five ticks before the shot");
    }

    @Test
    void firstSeenAflameItIsDueAtOnce() {
        see(one, 50, 50, true);
        assertTrue(guard.due(one, 50));
    }

    @Test
    void aflameAgainAfterATimeOutOfSightItIsDueAtOnce() {
        see(one, 0, 10, false);
        see(one, 40, 40, true);
        assertTrue(guard.due(one, 40), "when it lit was not seen");
    }

    @Test
    void itStaysUpUntilTheLastFireballHasLanded() {
        see(one, 0, 9, false);
        see(one, 10, 87, true);
        see(one, 88, 88 + AIR - 2, false);
        assertTrue(guard.due(one, 88 + AIR - 2), "dark, its third fireball in the air");
        see(one, 88 + AIR - 1, 88 + AIR, false);
        assertFalse(guard.due(one, 88 + AIR));
        // Ten off, a small fireball flies 16 ticks, six of them before the blaze goes dark.
        assertTrue(BlazeGuard.inTheAir(10) >= 10 + 3, "ten off");
        assertTrue(BlazeGuard.inTheAir(10) > BlazeGuard.inTheAir(3));
        assertTrue(BlazeGuard.inTheAir(500) <= 60, "bounded");
    }

    @Test
    void withinABlowAShieldUpStaysUpAflameOrNot() {
        see(one, 0, 5, false);
        assertTrue(guard.holds(one, 5, 1.9));
        assertFalse(guard.due(one, 5), "a dark one near puts none up of itself");
        assertFalse(guard.holds(one, 5, 2.8));
    }

    @Test
    void lastSeenAflameItLurksForOneRoundAndNoLonger() {
        see(one, 0, 20, true);
        assertFalse(guard.lurks(one, 20), "in sight");
        assertTrue(guard.lurks(one, 21));
        assertTrue(guard.anyLurks(20 + BlazeGuard.UNKNOWN_AFTER));
        assertFalse(guard.anyLurks(21 + BlazeGuard.UNKNOWN_AFTER));
        assertFalse(guard.aflame(one, 21 + BlazeGuard.UNKNOWN_AFTER));
    }

    @Test
    void aSecondBlazeIsKnownForTheSpellTillOneIsSeenToDie() {
        see(one, 0, 200, true);
        assertFalse(guard.second());
        see(one, 2000, 2100, true);
        assertFalse(guard.second(), "the same one again");
        see(two, 9000, 9000, false);
        assertTrue(guard.second(), "however long after the first was last seen");
        see(one, 20_000, 20_001, true);
        assertTrue(guard.second());
        guard.fell(two);
        assertFalse(guard.second());
        guard.shotFromElsewhere();
        guard.fell(two);
        assertTrue(guard.second(), "one death counts once, for as long as it lies there");
        guard.fell(one);
        assertFalse(guard.second());
        see(new UUID(0, 3), 21_000, 21_000, true);
        assertFalse(guard.second());
        see(new UUID(0, 4), 21_000, 21_000, true);
        assertTrue(guard.second());
        guard.forget();
        assertFalse(guard.second(), "a new spell");
    }

    @Test
    void aFireballIsToldFromElsewhereByTheWayItCame() {
        var east = new net.minecraft.util.math.Vec3d(6, 1, 0);
        var ball = new net.minecraft.util.math.Vec3d(2, 1, 0);
        var west = new net.minecraft.util.math.Vec3d(-0.5, 0, 0);
        assertTrue(BlazeGuard.from(ball, west, 8, east));
        assertTrue(BlazeGuard.from(new net.minecraft.util.math.Vec3d(-3, 1, 0), west, 14, east), "past the player already");
        assertFalse(BlazeGuard.from(ball.multiply(-1, 1, 1), west.multiply(-1), 8, east), "from the other side");
        assertFalse(BlazeGuard.from(new net.minecraft.util.math.Vec3d(0, 1, 3), new net.minecraft.util.math.Vec3d(0, 0, -0.5), 5, east), "from a side");
        assertTrue(BlazeGuard.from(ball, west, 8, east.add(0, 2, 2)), "what the blaze has moved since");
    }

    @Test
    void eachBlazeIsItsOwn() {
        see(one, 0, 30, false);
        see(two, 0, 30, true);
        assertFalse(guard.due(one, 30));
        assertTrue(guard.due(two, 30));
        guard.forget();
        assertFalse(guard.due(two, 30));
    }

    @Test
    void darkAndJustDoneStrikingItLeavesTheTicksBetweenItsBlows() {
        see(one, 0, 30, false);
        assertFalse(guard.felt(29, 4, false), "the first wear seen is no blow");
        assertTrue(guard.holds(one, 30, 2));
        assertTrue(guard.felt(30, 11, false), "more wear: a blow stopped");
        assertFalse(guard.holds(one, 31, 2));
        assertTrue(guard.holds(one, 30 + BlazeGuard.BETWEEN_BLOWS, 2));
        assertTrue(guard.felt(50, 11, true), "hurt");
        see(one, 51, 52, true);
        assertTrue(guard.holds(one, 52, 2), "aflame, its shot may come between");
    }
}
