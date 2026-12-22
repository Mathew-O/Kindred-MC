package dev.kindred.core.guide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kindred.core.Capabilities;
import dev.kindred.core.VanillaIds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * F-38f: a food vanilla does not write (a mod's), with a food component the server read and nothing it is made of to go
 * by, is worth its nutrition at the median worth a nutrition point of vanilla's priced foods; vanilla's own foods keep
 * exactly the worth they had, installed or not.
 */
class WorthFoodTest {

    @AfterEach
    void vanillaAgain() { Capabilities.reset(); }

    private static final Worth.Holding EMPTY = Worth.Holding.of(Map.of(), Map.of());

    private static double worth(String item) {
        return Worth.judge(new Worth.Stack(item, 1, 0), EMPTY).worth();
    }

    private static void installWith(Map<String, Capabilities.Food> extra) {
        var foods = new HashMap<>(VanillaIds.foods());
        foods.putAll(extra);
        Capabilities.install(Capabilities.fromServer(Map.of(), Map.of(), List.of(), List.of(), foods, VanillaIds.fuels()));
    }

    @Test
    void aModsFoodIsWorthItsNutrition() {
        installWith(Map.of("mymod:berry_pie", new Capabilities.Food(8, 4.8f), "mymod:berry", new Capabilities.Food(4, 1.2f)));
        double pie = worth("mymod:berry_pie"), berry = worth("mymod:berry");
        assertTrue(berry > 0, "a mod's food with nutrition is worth something: " + berry);
        assertEquals(2 * berry, pie, 1e-9);
    }

    @Test
    void vanillasFoodsKeepTheirWorth() {
        double bread = worth("minecraft:bread"), beef = worth("minecraft:cooked_beef"), cookie = worth("minecraft:cookie");
        installWith(Map.of("mymod:berry_pie", new Capabilities.Food(8, 4.8f)));
        assertEquals(bread, worth("minecraft:bread"), 1e-12);
        assertEquals(beef, worth("minecraft:cooked_beef"), 1e-12);
        assertEquals(cookie, worth("minecraft:cookie"), 1e-12);
    }

    @Test
    void aModsItemWithNoFoodComponentIsNotPricedAsFood() {
        installWith(Map.of());
        assertEquals(0, worth("mymod:pebble"));
    }
}
