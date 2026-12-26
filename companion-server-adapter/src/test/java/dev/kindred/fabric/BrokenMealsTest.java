package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** In plain terms: checks that a player caught eating twice in one hiding place eats elsewhere. Technical: {@link BrokenMeals} (F-25c4fh). */
class BrokenMealsTest {
    @Test
    void brokenOffTwiceInOnePlaceNoThirdMealIsBegunThere() {
        var meals = new BrokenMeals();
        meals.brokenOffAt(10, 64, 10);
        assertFalse(meals.spentAt(10, 64, 10));
        meals.brokenOffAt(11, 64, 10);
        assertTrue(meals.spentAt(11, 64, 10));
        assertTrue(meals.spentAt(12, 64, 11), "a step aside is the same place");
        assertFalse(meals.spentAt(13, 64, 10));
        meals.spellBegins();
        assertFalse(meals.spentAt(11, 64, 10));
    }

    @Test
    void anotherPlaceCountsAfresh() {
        var meals = new BrokenMeals();
        meals.brokenOffAt(10, 64, 10);
        meals.brokenOffAt(20, 64, 10);
        assertFalse(meals.spentAt(20, 64, 10));
        assertFalse(meals.spentAt(10, 64, 10));
    }
}
