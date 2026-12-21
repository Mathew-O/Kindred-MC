package dev.kindred.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.kindred.core.factions.Territory;
import dev.kindred.core.market.MarketTable;
import org.junit.jupiter.api.Test;

/**
 * F-38h: the ids moved into {@link VanillaIds} keep the exact strings saved before, in claims, the Record and the
 * market's table; a moved literal changes no saved key and no behaviour.
 */
class VanillaIdsMovedValuesTest {
    @Test
    void theMovedIdsAreTheStringsSavedBefore() {
        assertEquals("minecraft:overworld", VanillaIds.OVERWORLD);
        assertEquals("minecraft:overworld", Territory.OVERWORLD);
        assertEquals("minecraft:the_nether", VanillaIds.THE_NETHER);
        assertEquals("minecraft:white_concrete", VanillaIds.WHITE_CONCRETE);
        assertEquals("minecraft:red_concrete", VanillaIds.RED_CONCRETE);
        assertEquals("minecraft:", VanillaIds.NAMESPACE);
    }

    @Test
    void marketIdsAreQualifiedAsBefore() {
        assertEquals("minecraft:oak_log", MarketTable.id("oak_log"));
        assertEquals("minecraft:diamond", MarketTable.id("diamond"));
        assertEquals("minecraft:diamond", MarketTable.id("minecraft:diamond"));
        assertEquals("othermod:copper_gear", MarketTable.id("othermod:copper_gear"));
        assertEquals("minecraft:", MarketTable.id(""));
    }
}
