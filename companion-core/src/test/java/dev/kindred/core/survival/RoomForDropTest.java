package dev.kindred.core.survival;

import static dev.kindred.core.survival.RoomForDrop.Step.LATER;
import static dev.kindred.core.survival.RoomForDrop.Step.MAKE_ROOM;
import static dev.kindred.core.survival.RoomForDrop.Step.PASS_BY;
import static dev.kindred.core.survival.RoomForDrop.Step.WALK;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kindred.core.guide.Worth;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RoomForDropTest {
    @Test void whatGoesInIsWalkedToWhateverElse() {
        for (boolean needed : new boolean[] {false, true}) for (boolean mob : new boolean[] {false, true}) assertEquals(WALK, RoomForDrop.step(true, needed, mob));
    }

    @Test void whatItDoesNotNeedIsPassedByWithAMobOrWithout() {
        assertEquals(PASS_BY, RoomForDrop.step(false, false, false));
        assertEquals(PASS_BY, RoomForDrop.step(false, false, true));
    }

    @Test void roomIsMadeOnlyWithNoMobAbout() {
        assertEquals(MAKE_ROOM, RoomForDrop.step(false, true, false));
        assertEquals(LATER, RoomForDrop.step(false, true, true));
    }

    @Test void aRodAndAPearlAreNeededThoughNothingNamesThem() {
        var nothing = new Worth.Holding(Map.of(), Map.of(), Map.of());
        for (String item : new String[] {"minecraft:blaze_rod", "minecraft:ender_pearl"}) {
            assertTrue(RoomForDrop.needed(item, false, Worth.judge(new Worth.Stack(item, 1), nothing).keep()), item);
        }
        assertFalse(RoomForDrop.needed("minecraft:bone", false, Worth.judge(new Worth.Stack("minecraft:bone", 3), nothing).keep()));
        assertFalse(RoomForDrop.needed("minecraft:feather", false, Worth.judge(new Worth.Stack("minecraft:feather", 2), nothing).keep()));
    }

    @Test void whatIsOnItsListOrBetterThanItsKitIsNeeded() {
        var nothing = new Worth.Holding(Map.of(), Map.of(), Map.of());
        assertTrue(RoomForDrop.needed("minecraft:bone", true, Worth.Keep.LEAVE));
        assertTrue(RoomForDrop.needed("minecraft:iron_sword", false, Worth.judge(new Worth.Stack("minecraft:iron_sword", 1), nothing).keep()));
        assertTrue(RoomForDrop.needed("minecraft:bread", false, Worth.judge(new Worth.Stack("minecraft:bread", 2), new Worth.Holding(Map.of(), Map.of(), Map.of(Worth.FOOD, 40))).keep()));
    }

    @Test void ofNetherrackAStackIsKept() {
        assertEquals(0, RoomForDrop.netherrackOver(64, 64));
        assertEquals(0, RoomForDrop.netherrackOver(21, 50));
        assertEquals(64, RoomForDrop.netherrackOver(64, 149));
        assertEquals(21, RoomForDrop.netherrackOver(21, 85));
        assertEquals(21, RoomForDrop.netherrackOver(64, 85));
    }
}
