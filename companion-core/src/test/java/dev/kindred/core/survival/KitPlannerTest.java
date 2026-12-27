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

    /** F-25c4gy: planks, tables carried, coal, raw iron, the pickaxe's tier, and the nearest tree. */
    private static java.util.Optional<PortalRunPlanner.Step> wood(int planks, int tables, int coal, int raw, int tier, int tree) {
        var s = new PortalRunSnapshot(0, planks, 0, 56, coal, raw, 0, 0, 0, 0, 0, 0, 0, 0, 0, tables, 1, 0, 12,
                tier, 2, 2, 0, 0, false, false, false, 0, 20, true, true, 0, false, 0);
        assertEquals(tables, s.craftingTables());
        assertEquals(coal, s.coal());
        return PortalRunPlanner.shieldWood(s, new WorldFacts(tree < 0 ? Map.of() : Map.of(WorldFacts.Source.TREE, tree), Set.of(WorldFacts.Method.DIG_FOR_STONE)));
    }

    @Test
    void theShieldsWoodComesBeforeItsIronWithATreeNear() {
        var step = wood(1, 0, 2, 0, 2, 24).orElseThrow();
        assertEquals(Action.GATHER_LOGS, step.action());
        assertEquals(3, step.count(), "ten wanted, one held");
        assertEquals(2, wood(1, 1, 2, 0, 2, 8).orElseThrow().count(), "six with a table carried");
        assertEquals(3, wood(0, 0, 0, 0, 2, 8).orElseThrow().count(), "eleven with no coal");
        assertTrue(wood(10, 0, 2, 0, 2, 8).isEmpty(), "in hand");
        assertTrue(wood(10, 0, 0, 0, 2, 8).isPresent(), "one plank more to smelt with");
        assertTrue(wood(1, 0, 2, 0, 2, 25).isEmpty(), "the tree too far off");
        assertTrue(wood(1, 0, 2, 0, 2, -1).isEmpty(), "no tree known");
        assertTrue(wood(1, 0, 2, 1, 2, 8).isEmpty(), "iron in hand");
        assertTrue(wood(1, 0, 2, 0, 1, 8).isEmpty(), "a stone pickaxe first");
    }

    @Test
    void theChestplateWantsEightIngots() {
        var mine = toward(held(3, 0, 56, 0, 1, 2, true, false, false, 0), "iron_chestplate");
        assertEquals(Action.MINE_IRON, mine.action());
        assertEquals(7, mine.count(), "eight less the one held");
        assertEquals("iron_chestplate", toward(held(0, 0, 56, 0, 8, 2, true, false, false, 0), "iron_chestplate").item());
    }

    /** F-25c6k7b: the ingots the snapshot counts include the furnace's; {@code carried} is what is in the pack.
     * The output is taken for iron here, as the rule takes it: the leg checks the slot. */
    private static boolean takenFirst(String item, int carried, int output, boolean smelting) {
        return PortalRunPlanner.smeltedFirst(held(0, 0, 56, smelting ? 1 : 0, carried + output, 2, true, true, smelting, output), item)
                .filter(step -> step.action() == Action.COLLECT_SMELTED).isPresent();
    }

    @Test
    void whatTheFurnaceFinishedIsTakenOutBeforeAnyIronIsSpent() {
        for (var spend : Map.of("shield", 1, "iron_sword", 2, "iron_boots", 4, "iron_helmet", 5, "iron_chestplate", 8).entrySet()) {
            String item = spend.getKey();
            int wanted = spend.getValue();
            assertTrue(takenFirst(item, 0, 1, false), item + ": the furnace done, whatever it made");
            assertTrue(takenFirst(item, 0, wanted, true), item + ": still smelting, what it made is enough");
            assertTrue(takenFirst(item, wanted - 1, 1, true), item + ": with what it carries, enough");
            if (wanted > 1) assertFalse(takenFirst(item, 0, wanted - 1, true), item + ": still smelting and short: not an ingot at a time");
            assertFalse(takenFirst(item, wanted, 3, false), item + ": enough in its pack already");
            assertFalse(takenFirst(item, 0, 0, false), item + ": nothing finished");
        }
        assertFalse(takenFirst("stone_sword", 0, 3, false), "no iron in it");
        assertTrue(PortalRunPlanner.smeltedFirst(held(0, 0, 56, 0, 1, 2, true, false, false, 1), "shield").isEmpty(), "no furnace near");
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

    @Test
    void withAnIngotKeptForTheShieldTheChestplateAsksForNine() {
        var eight = PortalRunPlanner.toward(held(0, 0, 56, 0, 8, 2, true, true, false, 0), seen(), "iron_chestplate", false, 1).orElseThrow();
        assertEquals(Action.MINE_IRON, eight.action(), "eight in all: one more mined, none of the shield's spent");
        var nine = PortalRunPlanner.toward(held(0, 0, 56, 0, 9, 2, true, true, false, 0), seen(), "iron_chestplate", false, 1).orElseThrow();
        assertEquals("iron_chestplate", nine.item());
        assertEquals("iron_chestplate", toward(held(0, 0, 56, 0, 8, 2, true, true, false, 0), "iron_chestplate").item(), "none kept: at eight, as before");
        assertEquals("shield", PortalRunPlanner.toward(held(0, 6, 56, 0, 1, 2, true, false, false, 0), seen(), "shield", false, 1).orElseThrow().item(), "the shield's own number as before");
    }
}
