package dev.kindred.core.survival;

import dev.kindred.core.guide.Need;
import dev.kindred.core.guide.NeedsAssessment;
import dev.kindred.core.guide.Objective;
import dev.kindred.core.survival.PortalRunPlanner.Action;
import dev.kindred.core.survival.StrongholdRunPlanner.Provisions;
import dev.kindred.core.survival.StrongholdRunPlanner.Stage;
import dev.kindred.core.survival.StrongholdRunSnapshot.Dimension;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * F-25c6k7: the Nether trip's kit after a death. Prepare's shield and iron chestplate steps by the Iron stage's own chain,
 * and with no kit wanted (no death) Prepare's gate, line and steps as before, byte for byte.
 */
class KitPlannerTest {
    /** Logs, planks, cobble, raw iron, ingots, the pickaxe's tier, a table near, a furnace near and smelting, its output. */
    private static PortalRunSnapshot held(int logs, int planks, int cobble, int raw, int ingots, int pickaxeTier, boolean table,
                                          boolean furnace, boolean smelting, int output) {
        return new PortalRunSnapshot(logs, planks, 0, cobble, 0, raw, ingots, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 12,
                pickaxeTier, pickaxeTier >= 2 ? 2 : 0, 2, 0, 0, table, furnace, smelting, output, 20, true, true, 0, false, 0);
    }

    private static WorldFacts seen() {
        return new WorldFacts(Map.of(WorldFacts.Source.TREE, 8, WorldFacts.Source.STONE, 4),
                Set.of(WorldFacts.Method.MINE_OBSIDIAN, WorldFacts.Method.DIG_FOR_STONE, WorldFacts.Method.REPLANT));
    }

    private static PortalRunPlanner.Step toward(PortalRunSnapshot s, String item) {
        return PortalRunPlanner.toward(s, seen(), item).orElseThrow(() -> new AssertionError(item + ": a step"));
    }

    @Test
    void theShieldsChainIsTheIronStagesOwn() {
        // No iron: mined, with the stone pickaxe it holds.
        var mine = toward(held(3, 0, 56, 0, 0, 2, true, false, false, 0), "shield");
        assertEquals(Action.MINE_IRON, mine.action());
        // Raw iron, no furnace: a furnace from its cobblestone at the table.
        var furnace = toward(held(3, 0, 56, 1, 0, 2, true, false, false, 0), "shield");
        assertEquals(Action.CRAFT, furnace.action());
        assertEquals("furnace", furnace.item());
        // Raw iron, a furnace near: smelted.
        assertEquals(Action.SMELT, toward(held(3, 0, 56, 1, 0, 2, true, true, false, 0), "shield").action());
        // Smelted: collected.
        assertEquals(Action.COLLECT_SMELTED, toward(held(3, 0, 56, 0, 0, 2, true, true, false, 1), "shield").action());
        // An ingot and wood: planks, then the shield at the table.
        assertEquals("planks", toward(held(3, 0, 56, 0, 1, 2, true, false, false, 0), "shield").item());
        assertEquals("shield", toward(held(0, 6, 56, 0, 1, 2, true, false, false, 0), "shield").item());
        // No pickaxe that mines iron: the stone pickaxe first.
        assertNotEquals(Action.MINE_IRON, toward(held(3, 0, 56, 0, 0, 1, true, false, false, 0), "shield").action());
    }

    @Test
    void theChestplateWantsEightIngots() {
        var mine = toward(held(3, 0, 56, 0, 1, 2, true, false, false, 0), "iron_chestplate");
        assertEquals(Action.MINE_IRON, mine.action());
        assertEquals(7, mine.count(), "eight less the one held");
        assertEquals("iron_chestplate", toward(held(0, 0, 56, 0, 8, 2, true, false, false, 0), "iron_chestplate").item());
    }

    private static StrongholdRunSnapshot ready() {
        return new StrongholdRunSnapshot(Dimension.OVERWORLD, true, 12, 20, 2, 2, 2, 0, 0, 56, 0, 0, 0, 0, 0,
                false, false, false, false, 0, false, false, false, false, 0, 0, 0, 0, false, 10, 0);
    }

    @Test
    void withNoKitWantedTheGateItsLineAndItsStepsAreAsBefore() {
        var s = ready();
        var trip = List.of(new NeedsAssessment.Chunk(Need.FOOD, NeedsAssessment.Kind.GATHER, 4, Objective.NETHER_TRIP, "food"));
        for (var gated : List.<Map<Objective, List<NeedsAssessment.Chunk>>>of(Map.of(), Map.of(Objective.NETHER_TRIP, trip))) {
            var before = new Provisions(List.of(), gated, Set.of(), Map.of(), false);
            var after = new Provisions(List.of(), gated, Set.of(), Map.of(), false, List.of());
            assertEquals(StrongholdRunPlanner.gate(s, before), StrongholdRunPlanner.gate(s, after));
            assertEquals(StrongholdRunPlanner.gate(s, before).text(), StrongholdRunPlanner.gate(s, after).text());
            assertEquals(StrongholdRunPlanner.plan(s, before), StrongholdRunPlanner.plan(s, after));
            assertEquals(StrongholdRunPlanner.stage(s, before), StrongholdRunPlanner.stage(s, after));
            assertFalse(StrongholdRunPlanner.gate(s, after).text().contains("kit"), "the line as before");
        }
        assertEquals(Stage.NETHER, StrongholdRunPlanner.stage(s, new Provisions(List.of(), Map.of(), Set.of(), Map.of(), false, List.of())));
    }

    @Test
    void withKitWantedPrepareHoldsAndListsItsSteps() {
        var s = ready();
        var kit = new Provisions(List.of(), Map.of(), Set.of(), Map.of(), false, List.of("shield", "iron_chestplate"));
        assertEquals(Stage.PREPARE, StrongholdRunPlanner.stage(s, kit));
        var gate = StrongholdRunPlanner.gate(s, kit);
        assertFalse(gate.open());
        assertTrue(gate.text().endsWith(", kit: shield, iron_chestplate"), gate.text());
        var whys = StrongholdRunPlanner.plan(s, kit).stream().map(StrongholdRunPlanner.Step::why).toList();
        assertTrue(whys.contains(StrongholdRunPlanner.KIT_WHY + "shield"), whys.toString());
        assertTrue(whys.contains(StrongholdRunPlanner.KIT_WHY + "iron chestplate"), whys.toString());
        assertEquals(Stage.NETHER, StrongholdRunPlanner.stage(s, new Provisions(List.of(), Map.of(), Set.of(), Map.of(), false, List.of())),
                "the kit made or given up: through");
    }
}
