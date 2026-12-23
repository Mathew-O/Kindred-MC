package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What a player loses to hits close together, for a log line (E-40t). */
class HurtWindowTest {
    @Test
    void sixInAHundredTicksIsSaidWithWhatDidIt() {
        var window = new HurtWindow();
        assertTrue(window.hit(1000, 4, "blaze's small_fireball").isEmpty());
        var burst = window.hit(1100, 2.5f, "inFire").orElseThrow();
        assertEquals(6.5f, burst.taken());
        assertEquals(100, burst.ticks());
        assertEquals(2, burst.hits());
        assertEquals("blaze's small_fireball 4.0, inFire 2.5", burst.by());
    }

    @Test
    void theSameHitsATickFartherApartAreNot() {
        var window = new HurtWindow();
        assertTrue(window.hit(1000, 4, "zombie").isEmpty());
        assertTrue(window.hit(1101, 4, "zombie").isEmpty());
    }

    @Test
    void oneBlowOfSixIsEnoughAndOneJustUnderIsNot() {
        assertEquals(0, new HurtWindow().hit(5, 6, "piglin").orElseThrow().ticks());
        assertTrue(new HurtWindow().hit(5, 5.9f, "piglin").isEmpty());
    }

    @Test
    void aLongBurstIsSaidAtEachSixNotAtEachHit() {
        var window = new HurtWindow();
        int said = 0;
        for (int i = 0; i < 12; i++) if (window.hit(10 + i * 10L, 1.5f, "magma_cube").isPresent()) said++;
        assertEquals(3, said, "18 health in twelve hits");
    }

    @Test
    void aHitThatTookNothingIsNoHit() {
        var window = new HurtWindow();
        assertTrue(window.hit(5, 0, "skeleton").isEmpty());
        assertTrue(window.hit(6, Float.NaN, "skeleton").isEmpty());
        assertEquals(1, window.hit(7, 7, "skeleton").orElseThrow().hits());
    }

    @Test
    void aClockGoneBackStartsAfresh() {
        var window = new HurtWindow();
        window.hit(5000, 5, "zombie");
        assertTrue(window.hit(20, 5, "zombie").isEmpty());
    }
}
