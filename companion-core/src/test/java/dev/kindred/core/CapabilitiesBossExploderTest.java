package dev.kindred.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kindred.core.tactics.MobThreatObservation;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * F-38g: which entity types are bosses never taken on, and which blow themselves up, are facts of the installed snapshot.
 * Vanilla's written four bosses always count, with the server's #c:bosses added; the server's #kindred:explodes replaces
 * the written creeper whole, and an empty one keeps it. The two readers, {@code SurvivalPolicy.evaluateThreat} and
 * {@code MobThreatObservation.isCreeper}, follow the snapshot.
 */
class CapabilitiesBossExploderTest {

    @AfterEach
    void vanillaAgain() { Capabilities.reset(); }

    private static Capabilities server(Set<String> bosses, Set<String> exploders) {
        return Capabilities.fromServer(Map.of(), Map.of(), List.of(), List.of(), Map.of(), Map.of(), bosses, exploders);
    }

    private static MobThreatObservation mob(String type) {
        return new MobThreatObservation(UUID.randomUUID(), type, 2.0, 20.0, 20.0, 0, 0.0, false, false, true, 30, false, 20, false);
    }

    @Test
    void vanillasWrittenBossesAndCreeperStandInUntilTheServersAreInstalled() {
        var facts = Capabilities.current();
        for (String boss : List.of("minecraft:wither", "minecraft:ender_dragon", "minecraft:warden", "elder_guardian")) {
            assertTrue(facts.boss(boss), boss);
        }
        assertFalse(facts.boss("minecraft:zombie"));
        assertTrue(facts.explodes("minecraft:creeper"));
        assertTrue(facts.explodes("CREEPER"));
        assertFalse(facts.explodes("minecraft:ghast"));
        assertFalse(facts.boss(null));
        assertFalse(facts.explodes(" "));
        assertEquals(SurvivalPolicy.FORBIDDEN_BOSSES, facts.bosses());
    }

    @Test
    void theServersBossesAreAddedToVanillasAndItsExplodersReplaceTheCreeper() {
        Capabilities.install(server(Set.of("minecraft:wither", "somemod:lich"), Set.of("minecraft:creeper", "somemod:bomb_beetle")));
        var facts = Capabilities.current();
        assertTrue(facts.boss("somemod:lich"));
        // The warden and the elder guardian are not in the convention's tag, and stay bosses.
        assertTrue(facts.boss("minecraft:warden"));
        assertTrue(facts.boss("minecraft:elder_guardian"));
        assertTrue(facts.explodes("somemod:bomb_beetle"));
        assertTrue(facts.explodes("minecraft:creeper"));

        // A datapack that took the creeper out of #kindred:explodes: the server's set is taken whole.
        Capabilities.install(server(Set.of(), Set.of("somemod:bomb_beetle")));
        assertFalse(Capabilities.current().explodes("minecraft:creeper"));
        // None read: the written creeper.
        Capabilities.install(server(Set.of(), Set.of()));
        assertTrue(Capabilities.current().explodes("minecraft:creeper"));
        assertEquals(VanillaIds.bosses(), Capabilities.current().bosses());
    }

    @Test
    void theTwoReadersFollowTheSnapshot() {
        Personality fighter = Personality.defaults().withTrait(Personality.Trait.COMBATIVENESS, 100);
        assertEquals(SurvivalPolicy.Action.DEFEND, SurvivalPolicy.evaluateThreat("somemod:lich", 3.0, 20.0f, 20.0f, fighter));
        assertFalse(mob("somemod:bomb_beetle").isCreeper());

        Capabilities.install(server(Set.of("somemod:lich"), Set.of("minecraft:creeper", "somemod:bomb_beetle")));
        assertEquals(SurvivalPolicy.Action.IGNORE, SurvivalPolicy.evaluateThreat("somemod:lich", 3.0, 20.0f, 20.0f, fighter));
        assertEquals(SurvivalPolicy.Action.RETREAT, SurvivalPolicy.evaluateThreat("somemod:lich", 3.0, 10.0f, 20.0f, fighter));
        assertTrue(mob("somemod:bomb_beetle").isCreeper());
        assertTrue(mob("minecraft:creeper").isCreeper());
        assertFalse(mob("minecraft:zombie").isCreeper());
        // Vanilla's bosses as before.
        assertEquals(SurvivalPolicy.Action.IGNORE, SurvivalPolicy.evaluateThreat("minecraft:warden", 3.0, 20.0f, 20.0f, fighter));
    }
}
