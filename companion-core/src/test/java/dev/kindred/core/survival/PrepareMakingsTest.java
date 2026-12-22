package dev.kindred.core.survival;

import dev.kindred.core.survival.PortalRunPlanner.Action;
import dev.kindred.core.survival.StrongholdRunSnapshot.Dimension;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F-25c6k3j: the End trip's Prepare stage asks for a spare pickaxe and a sword and, with no makings, had no way back to
 * them. The inventories are probe p11's (main f40904fc), its 14 latched "waiting for a feasible step (Prepare)" spells,
 * all in the Overworld with the portal lit: each now gets the portal run's own next step toward the item, and with
 * nothing seen, still a step whose realization looks for it.
 */
class PrepareMakingsTest {
    /** The portal run's view of an inventory: what p11's spell replays list, the portal lit. */
    private static PortalRunSnapshot inventory(int logs, int planks, int sticks, int cobble, int tables, int pickaxeTier, int swordTier,
                                               boolean tableNearby) {
        return new PortalRunSnapshot(logs, planks, sticks, cobble, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, tables, 0, 0, 0,
                pickaxeTier, pickaxeTier >= 2 ? 1 : 0, swordTier, 0, 0, tableNearby, false, false, 0, 20, true, true, 0, false, 0);
    }

    /** A tree and stone in sight, ground to dig. */
    private static WorldFacts seen() {
        return new WorldFacts(Map.of(WorldFacts.Source.TREE, 8, WorldFacts.Source.STONE, 4),
                Set.of(WorldFacts.Method.MINE_OBSIDIAN, WorldFacts.Method.DIG_FOR_STONE));
    }

    private static PortalRunPlanner.Step toward(PortalRunSnapshot s, WorldFacts facts, String item) {
        Optional<PortalRunPlanner.Step> step = PortalRunPlanner.toward(s, facts, item);
        assertTrue(step.isPresent(), item + ": a step toward it");
        return step.get();
    }

    @Test
    void p11sThreeOhThreeEchoNoPickaxeCobbleAndNoWoodGathersLogsForSticks() {
        // 303 Echo, spell 1: cobblestone 624, a stone sword, no pickaxe, no planks, sticks or logs, no table.
        var s = inventory(0, 0, 0, 624, 0, 0, 2, false);
        var step = toward(s, seen(), "stone_pickaxe");
        assertEquals(Action.GATHER_LOGS, step.action(), step.toString());
    }

    @Test
    void p11sThreeOhThreeKindredSticksAndTwoPlanksNoTableGathersALogForTheTable() {
        // 303 Kindred, spells 2 to 4: sticks 16, oak planks 2, cobblestone 126 to 129, an iron sword, no pickaxe, no table.
        var s = inventory(0, 2, 16, 129, 0, 0, 3, false);
        var step = toward(s, seen(), "stone_pickaxe");
        assertEquals(Action.GATHER_LOGS, step.action(), step.toString());
        assertTrue(step.why().contains("crafting table"), step.why());
        // A log later: planks for the table, then the table, then the pickaxe at it.
        assertEquals("planks", toward(inventory(1, 2, 16, 129, 0, 0, 3, false), seen(), "stone_pickaxe").item());
        assertEquals("crafting_table", toward(inventory(0, 6, 16, 129, 0, 0, 3, false), seen(), "stone_pickaxe").item());
        assertEquals(Action.PLACE_TABLE, toward(inventory(0, 2, 16, 129, 1, 0, 3, false), seen(), "stone_pickaxe").action());
        var at = toward(inventory(0, 2, 16, 129, 0, 0, 3, true), seen(), "stone_pickaxe");
        assertEquals(Action.CRAFT, at.action());
        assertEquals("stone_pickaxe", at.item());
    }

    @Test
    void p11sSevenOhSevenSolAndEchoWithDirtFlintAndGravelOnlyStartFromLogs() {
        // 707 Sol, spells 1 to 3, and Echo, spells 1 to 4: dirt, flint and gravel only; no tool, no wood, no stone.
        var s = inventory(0, 0, 0, 0, 0, 0, 0, false);
        for (String item : List.of("stone_pickaxe", "stone_sword")) {
            var step = toward(s, seen(), item);
            assertEquals(Action.GATHER_LOGS, step.action(), item + ": " + step);
            assertTrue(step.why().contains("wooden pickaxe"), step.why());
        }
        // Wood enough: the wooden pickaxe first (no pickaxe to mine stone with), then stone, then the item.
        var wood = toward(inventory(3, 0, 0, 0, 0, 0, 0, false), seen(), "stone_pickaxe");
        assertEquals(Action.CRAFT, wood.action());
        assertEquals("planks", wood.item());
        assertEquals(Action.GATHER_STONE, toward(inventory(0, 4, 2, 0, 0, 1, 0, true), seen(), "stone_pickaxe").action());
        assertEquals(Action.GATHER_STONE, toward(inventory(0, 4, 2, 1, 0, 1, 0, true), seen(), "stone_sword").action());
        var sword = toward(inventory(0, 4, 2, 2, 0, 1, 0, true), seen(), "stone_sword");
        assertEquals(Action.CRAFT, sword.action());
        assertEquals("stone_sword", sword.item());
    }

    @Test
    void withNothingSeenTheStepIsStillOneThatLooksForIt() {
        // No tree, no stone seen (WorldFacts.ordinary): the gathering steps, whose realization explores for logs and
        // searches or digs for stone; never nothing.
        var none = WorldFacts.ordinary();
        assertEquals(Action.GATHER_LOGS, toward(inventory(0, 0, 0, 0, 0, 0, 0, false), none, "stone_pickaxe").action());
        assertEquals(Action.GATHER_LOGS, toward(inventory(0, 2, 16, 129, 0, 0, 3, false), none, "stone_pickaxe").action());
        assertEquals(Action.GATHER_STONE, toward(inventory(0, 4, 2, 0, 0, 1, 0, true), none, "stone_pickaxe").action());
    }

    /** As {@link #inventory}, with iron ingots. */
    private static PortalRunSnapshot withIron(int iron, int logs, int planks, int sticks, int tables, boolean tableNearby) {
        return new PortalRunSnapshot(logs, planks, sticks, 64, 0, 0, iron, 0, 0, 0, 0, 0, 0, 0, 0, tables, 0, 0, 3,
                2, 2, 2, 0, 0, tableNearby, false, false, 0, 20, true, true, 0, false, 0);
    }

    @Test
    void forTheSparePickaxeItsHandleComesFirstAndWithNothingToBeHadThereIsNoStep() {
        // #733's Bare (F-25c6j5) on #747 merged: one stone pickaxe, no stone, no wood, no tree. Before, the spare's makings mined
        // stone first, then looked for logs never seen, and held the spare's give-up off (20 runs of 20). Now nothing: the
        // give-up decides.
        var bare = inventory(0, 0, 0, 0, 0, 2, 2, false);
        assertTrue(PortalRunPlanner.toward(bare, WorldFacts.ordinary(), "stone_pickaxe", true).isEmpty());
        // Not the spare (the sword, or Prepare's own count from none): the chain as before, its stone first.
        assertEquals(Action.GATHER_STONE, toward(bare, WorldFacts.ordinary(), "stone_pickaxe").action());
        // A tree seen: a log for the handle, before any stone.
        var log = PortalRunPlanner.toward(bare, seen(), "stone_pickaxe", true).orElseThrow();
        assertEquals(Action.GATHER_LOGS, log.action());
        assertTrue(log.why().contains("handle"), log.why());
        // A handle held: its stone (realized by the spare's own gather), then the craft.
        assertEquals(Action.GATHER_STONE, PortalRunPlanner.toward(inventory(0, 2, 0, 0, 0, 2, 2, false), WorldFacts.ordinary(), "stone_pickaxe", true)
                .orElseThrow().action());
        // No pickaxe at all, a tree seen (Stripped): the wood for a table and a wooden pickaxe, as before.
        var stripped = PortalRunPlanner.toward(inventory(0, 0, 0, 0, 0, 0, 0, false), seen(), "stone_pickaxe", true).orElseThrow();
        assertEquals(Action.GATHER_LOGS, stripped.action());
        assertTrue(stripped.why().contains("wooden pickaxe"), stripped.why());
    }

    @Test
    void p11sFiveOhFiveSolsIronSwordGetsItsStickAndTableNeverItsIron() {
        // F-25c6k3l: 505 Sol, two ingots, "not walking to its table for iron_sword: not the makings" 186 times in Prepare.
        var none = withIron(2, 0, 0, 0, 0, false);
        assertEquals(Action.GATHER_LOGS, toward(none, seen(), "iron_sword").action());
        assertEquals("planks", toward(withIron(2, 1, 0, 0, 0, false), seen(), "iron_sword").item());
        assertEquals("stick", toward(withIron(2, 0, 4, 0, 0, false), seen(), "iron_sword").item());
        assertEquals("crafting_table", toward(withIron(2, 0, 4, 4, 0, false), seen(), "iron_sword").item());
        assertEquals(Action.PLACE_TABLE, toward(withIron(2, 0, 0, 4, 1, false), seen(), "iron_sword").action());
        var at = toward(withIron(2, 0, 0, 4, 0, true), seen(), "iron_sword");
        assertEquals(Action.CRAFT, at.action());
        assertEquals("iron_sword", at.item());
        // Iron short: nothing here, never a step toward the iron.
        assertTrue(PortalRunPlanner.toward(withIron(1, 0, 0, 0, 0, false), seen(), "iron_sword").isEmpty());
    }

    @Test
    void onlyPreparesToolsAreItsBusiness() {
        assertTrue(PortalRunPlanner.toward(inventory(0, 0, 0, 0, 0, 0, 0, false), seen(), "boat").isEmpty());
    }

    @Test
    void p11sSevenOhSevenEchoHurtAndUnfedLooksForAnimalsWhenNoneIsInSight() {
        // 707 Echo, spells 5 to 7: health 10.5, food 16, nothing to eat, a hurt spell; the hunt alone (an animal in sight)
        // had no task. The look for them follows it.
        var s = new StrongholdRunSnapshot(Dimension.OVERWORLD, true, 0, 16, 0, 0, 0, 0, 0, 41, 0, 0, 0, 0, 0, false, false, false,
                false, 0, false, false, false, false, 0, 0, 0, 2, true, 0, 0);
        var actions = StrongholdRunPlanner.plan(s).stream().map(StrongholdRunPlanner.Step::action).toList();
        assertEquals(List.of(StrongholdRunPlanner.Action.HUNT, StrongholdRunPlanner.Action.SEEK_FOOD), actions);
    }
}
