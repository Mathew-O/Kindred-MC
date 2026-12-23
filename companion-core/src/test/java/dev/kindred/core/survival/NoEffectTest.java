package dev.kindred.core.survival;

import dev.kindred.core.survival.NoEffect.Kind;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Safety steps that come to nothing, and what ends a row of them (F-25c4es). */
class NoEffectTest {
    private final NoEffect steps = new NoEffect();

    private boolean safety(double x, float health) {
        return steps.ended(Kind.SAFETY, false, x, 64, 0, health);
    }

    /** The first ended step only says where it is. */
    private void row(int n) {
        for (int i = 0; i <= n; i++) safety(0, 20);
    }

    @Test void fiveInARowCountAndItIsSaidOnce() {
        row(4);
        assertFalse(steps.counts());
        assertTrue(safety(0.5, 20), "The fifth begins it");
        assertTrue(steps.counts());
        assertFalse(safety(0, 20), "Said once");
        assertTrue(steps.counts());
    }

    @Test void movingOnAHitOrHealthGainedEndsIt() {
        row(6);
        safety(2.5, 20);
        assertFalse(steps.counts(), "It moved");
        for (int i = 0; i < 5; i++) safety(2.5, 20);
        assertTrue(steps.counts());
        steps.ended(Kind.SAFETY, true, 2.5, 64, 0, 20);
        assertFalse(steps.counts(), "A hit");
        for (int i = 0; i < 5; i++) safety(2.5, 12);
        assertTrue(steps.counts(), "Health lost is no effect");
        safety(2.5, 13);
        assertFalse(steps.counts(), "Health gained");
    }

    @Test void creepingAwayIsMeasuredFromWhereTheRowBegan() {
        for (int i = 0; i < 20; i++) safety(i * 0.9, 20);
        assertFalse(steps.counts());
    }

    @Test void waitsAndWorkThatCameToNothingAreNeitherCountedNorEndIt() {
        row(3);
        for (int i = 0; i < 50; i++) steps.ended(Kind.WAIT, false, 0, 64, 0, 20);
        for (int i = 0; i < 50; i++) steps.ended(Kind.WORK, false, 0, 64, 0, 20);
        assertEquals(3, steps.row());
        steps.ended(Kind.WAIT, false, 0, 64, 0, 20);
        safety(0, 20);
        assertTrue(safety(0, 20));
        steps.ended(Kind.WORK, true, 0, 64, 0, 20);
        assertFalse(steps.counts(), "Work done");
    }
}
