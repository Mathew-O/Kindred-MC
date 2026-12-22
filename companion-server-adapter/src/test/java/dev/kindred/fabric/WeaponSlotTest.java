package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * F-25c6y: the weapon held again as a task ends is a true weapon (a sword, an axe, a mace), never a tool. In the gate on
 * d47f1f51 the re-hold took an iron pickaxe as the hardest-hitting thing in the hotbar (R7f91529_1, at 4.3 health beside a
 * zombie).
 */
class WeaponSlotTest {
    @Test
    void aHotbarOfPickaxesAndBlocksHasNoWeapon() {
        assertEquals(-1, Weapons.weaponSlot(List.of("iron_pickaxe", "cobblestone", "granite", "", "stone_pickaxe", "dirt")));
    }

    @Test
    void anAxeIsAWeapon() {
        assertEquals(2, Weapons.weaponSlot(List.of("iron_pickaxe", "cobblestone", "stone_axe", "dirt")));
    }

    @Test
    void theHigherTierFirstAndASwordBeforeAnAxeOfItsTier() {
        assertEquals(1, Weapons.weaponSlot(List.of("stone_sword", "iron_axe", "cobblestone")));
        assertEquals(0, Weapons.weaponSlot(List.of("iron_sword", "iron_axe")));
        assertEquals(1, Weapons.weaponSlot(List.of("iron_axe", "iron_sword")));
        assertEquals(2, Weapons.weaponSlot(List.of("netherite_sword", "diamond_sword", "mace")));
    }

    @Test
    void onlyTheHotbarCounts() {
        assertEquals(-1, Weapons.weaponSlot(List.of("dirt", "dirt", "dirt", "dirt", "dirt", "dirt", "dirt", "dirt", "dirt", "iron_sword")));
        assertEquals(-1, Weapons.weaponRank("wooden_pickaxe"));
        assertEquals(-1, Weapons.weaponRank("pickaxe"));
    }
}
