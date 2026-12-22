package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c4ej, slice D: when a player below goes up for food. */
class MealClimbTest {
    @Test
    void goesWithOneMealLeftAndRoomToHeal() {
        var climb = new MealClimb();
        assertEquals(MealClimb.Verdict.GO, climb.verdict(4, 18, 0, 0, 0));
        assertEquals(MealClimb.Verdict.STAY, climb.verdict(5, 18, 0, 0, 0));
        assertEquals(MealClimb.Verdict.GO, climb.verdict(1, 20, 0, 0, 0));
        assertEquals(MealClimb.Verdict.STAY, climb.verdict(0, 19, 0, 0, 0));
    }

    @Test
    void oneClimbInTwentyMinutes() {
        var climb = new MealClimb();
        climb.begin(100);
        assertEquals(MealClimb.Verdict.STAY, climb.verdict(0, 5, 0, 0, 24_099));
        assertEquals(MealClimb.Verdict.GO, climb.verdict(0, 5, 0, 0, 24_100));
    }

    @Test
    void staysDownNearWhereALookFoundNothing() {
        var climb = new MealClimb();
        climb.barren(0, 0, 1000);
        assertEquals(MealClimb.Verdict.NO_GAME_NEAR, climb.verdict(0, 10, 160, 0, 2000));
        assertEquals(MealClimb.Verdict.GO, climb.verdict(0, 10, 161, 0, 2000));
        assertEquals(MealClimb.Verdict.GO, climb.verdict(0, 10, 0, 0, 25_000));
        climb.game();
        assertEquals(MealClimb.Verdict.GO, climb.verdict(0, 10, 0, 0, 2000));
    }

    @Test
    void aClimbIsGivenUpAfterItsTimeButANightIsNotCounted() {
        var climb = new MealClimb();
        climb.begin(0);
        assertTrue(climb.climbing(100));
        assertTrue(climb.climbing(12_100), "a night between");
        long t = 12_100;
        for (int i = 0; i < 119; i++) assertTrue(climb.climbing(t += 100));
        assertFalse(climb.climbing(t + 100));
    }
}
