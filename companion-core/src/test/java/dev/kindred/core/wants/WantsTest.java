package dev.kindred.core.wants;

import org.junit.jupiter.api.Test;

import static dev.kindred.core.wants.Wants.Kind.DEFENCE;
import static dev.kindred.core.wants.Wants.Kind.FOOD;
import static dev.kindred.core.wants.Wants.Kind.NIGHT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WantsTest {
    @Test
    void theDesignsFiveWorkedCases() {
        assertEquals(18, Wants.score(0.3, 20), 0.5);
        assertEquals(5, Wants.score(0.1, 32), 0.5);
        assertEquals(36, Wants.score(0.5, 12), 0.5);
        assertEquals(43, Wants.score(0.75, 24), 0.5);
        assertEquals(26, Wants.score(0.75, 60), 0.5);
        assertEquals(10, Wants.score(Wants.past(12000), 32), 0.5);
        // Case 3: food scores higher afresh; night, already begun, is kept: 7 is under the margin.
        assertTrue(Wants.ranked(FOOD, 0.75, 24, null) > Wants.ranked(NIGHT, 0.5, 12, null));
        assertTrue(Wants.ranked(NIGHT, 0.5, 12, NIGHT) > Wants.ranked(FOOD, 0.75, 24, NIGHT));
        // Case 4: the cow far off, night.
        assertTrue(Wants.score(0.5, 12) > Wants.score(0.75, 60));
        // Case 1: defence over looking further.
        assertTrue(Wants.ranked(DEFENCE, 0.3, 20, null) > Wants.score(0.1, 32));
    }
}
