package dev.kindred.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * F-38f: a food's nutrition and saturation and a fuel's burn time are facts of the installed snapshot. Until the server's
 * are installed (and in pure tests), vanilla 1.21.1's written values stand in; once installed, the server's replace them
 * whole; an empty server list keeps the written ones.
 */
class CapabilitiesFoodFuelTest {

    @AfterEach
    void vanillaAgain() { Capabilities.reset(); }

    @Test
    void vanillasWrittenValuesStandInUntilTheServersAreInstalled() {
        var facts = Capabilities.current();
        assertEquals(new Capabilities.Food(5, 6.0f), facts.food("minecraft:bread").orElseThrow());
        assertEquals(new Capabilities.Food(8, 12.8f), facts.food("cooked_beef").orElseThrow());
        assertEquals(1600, facts.fuelTicks("minecraft:coal"));
        assertEquals(20000, facts.fuelTicks("lava_bucket"));
        assertEquals(100, facts.fuelTicks("minecraft:stick"));
        assertFalse(facts.food("minecraft:stone").isPresent());
        assertEquals(0, facts.fuelTicks("minecraft:stone"));
        assertEquals(41, VanillaIds.foods().size());
        assertEquals(248, VanillaIds.fuels().size());
        assertSame(VanillaIds.foods(), Capabilities.vanilla().foods());
    }

    @Test
    void theServersFoodsAndFuelsReplaceTheWrittenOnesWhole() {
        Capabilities.install(Capabilities.fromServer(Map.of(), Map.of(), List.of(), List.of(),
                Map.of("mymod:berry_pie", new Capabilities.Food(7, 4.2f), "minecraft:bread", new Capabilities.Food(5, 6.0f)),
                Map.of("mymod:peat", 1200)));
        var facts = Capabilities.current();
        assertEquals(7, facts.food("mymod:berry_pie").orElseThrow().nutrition());
        assertEquals(1200, facts.fuelTicks("mymod:peat"));
        // Whole: what the server did not list is not a food or fuel, whatever was written.
        assertFalse(facts.food("minecraft:apple").isPresent());
        assertEquals(0, facts.fuelTicks("minecraft:coal"));
        assertTrue(facts.food("minecraft:bread").isPresent());
    }

    @Test
    void anEmptyServerListKeepsTheWrittenValues() {
        Capabilities.install(Capabilities.fromServer(Map.of(), Map.of(), List.of(), List.of(), Map.of(), Map.of()));
        assertEquals(5, Capabilities.current().food("minecraft:bread").orElseThrow().nutrition());
        assertEquals(1600, Capabilities.current().fuelTicks("minecraft:coal"));
        // The older factories keep them too.
        Capabilities.install(Capabilities.fromServer(Map.of(), Map.of()));
        assertEquals(1600, Capabilities.current().fuelTicks("minecraft:coal"));
    }
}
