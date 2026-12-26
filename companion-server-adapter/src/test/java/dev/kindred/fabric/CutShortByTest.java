package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** F-22c162: who asked for the block searches the tick's budget cut short, the most first. */
class CutShortByTest {
    @Test void theMostComesFirstAndTiesByName() {
        assertEquals("budgetedResourceScan 41, craft 3, planSmelt < observeProgression 3",
                NativePlayerBody.cutShortBy(Map.of("planSmelt < observeProgression", 3, "budgetedResourceScan", 41, "craft", 3)));
    }

    @Test void oneAlone() {
        assertEquals("tableNear 1", NativePlayerBody.cutShortBy(Map.of("tableNear", 1)));
    }
}
