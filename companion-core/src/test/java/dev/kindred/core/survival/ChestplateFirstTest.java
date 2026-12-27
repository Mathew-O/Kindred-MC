package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static dev.kindred.core.survival.StrongholdRunSnapshot.CHEST;
import static dev.kindred.core.survival.StrongholdRunSnapshot.FEET;
import static dev.kindred.core.survival.StrongholdRunSnapshot.HEAD;
import static dev.kindred.core.survival.StrongholdRunSnapshot.SLOTS_UNKNOWN;
import static org.junit.jupiter.api.Assertions.*;

/** F-25c4he: after a death the iron goes into the chestplate first, and never a piece for a place it already has one for. */
class ChestplateFirstTest {
    /** At Prepare, the portal lit, with its blocks and a spare pickaxe: only its iron decides what it crafts. */
    private static StrongholdRunSnapshot at(int sword, int shields, int iron, int pieces, int slots) {
        return new StrongholdRunSnapshot(StrongholdRunSnapshot.Dimension.OVERWORLD, true, 0, 20, sword, 2, 2, pieces, shields, 48, iron,
                0, 0, 0, 0, false, false, false, false, 0, false, false, false, false, 0, 0, 0, 0, false, 3, 0, sword,
                0, false, true, slots);
    }

    private static StrongholdRunPlanner.Provisions kit(String... items) {
        return new StrongholdRunPlanner.Provisions(List.of(), Map.of(), Set.of(), Map.of(), false, List.of(items), false);
    }

    /** After a death, the kit holds it at the gate: the plan's crafts. */
    private static List<String> crafts(StrongholdRunSnapshot s, StrongholdRunPlanner.Provisions provisions) {
        return StrongholdRunPlanner.plan(s, provisions).stream().filter(step -> step.action() == StrongholdRunPlanner.Action.CRAFT)
                .map(StrongholdRunPlanner.Step::item).toList();
    }

    /** With nothing of the kit wanted, held at the gate for something else (its food, say): what it does meanwhile, Prepare's own crafts. */
    private static List<String> held(StrongholdRunSnapshot s) {
        return StrongholdRunPlanner.whileHeld(s, kit()).stream().filter(step -> step.action() == StrongholdRunPlanner.Action.CRAFT
                && !step.why().startsWith(StrongholdRunPlanner.HELD_WHY)).map(StrongholdRunPlanner.Step::item).toList();
    }

    @Test
    void withTheChestplateWantedNoSwordHelmetOrBootsComeFromItsEight() {
        var plate = kit("iron_chestplate");
        for (int iron : new int[]{2, 4, 5, 7, 8}) {
            var made = crafts(at(2, 1, iron, 0, 0), plate);
            assertFalse(made.contains("iron_sword") || made.contains("iron_helmet") || made.contains("iron_boots"), iron + " iron: " + made);
            assertTrue(made.contains("iron_chestplate"), iron + " iron: the chestplate still asked for: " + made);
            assertEquals(Math.min(iron, 8), StrongholdRunPlanner.ironHeldBack(at(2, 1, iron, 0, 0), plate) > 0 ? Math.min(iron, 8) : -1,
                    iron + " iron: held back, for its line");
        }
        // Beyond its eight, the pieces as before, the sword first.
        var twelve = crafts(at(2, 1, 12, 0, 0), plate);
        assertTrue(twelve.contains("iron_sword") && !twelve.contains("iron_helmet") && !twelve.contains("iron_boots"), "four over: a sword, " + twelve);
        assertTrue(crafts(at(3, 1, 12, 0, 0), plate).contains("iron_boots"), "four over and a sword held: boots");
        assertTrue(crafts(at(3, 1, 13, 0, 0), plate).contains("iron_helmet"), "five over: a helmet");
    }

    @Test
    void withAShieldWantedAsWellNineAreKept() {
        var both = kit("shield", "iron_chestplate");
        assertEquals(9, StrongholdRunPlanner.ironKept(both));
        assertFalse(crafts(at(3, 0, 12, 0, 0), both).contains("iron_boots"), "twelve, one for the shield: three over, no boots");
        assertTrue(crafts(at(3, 0, 13, 0, 0), both).contains("iron_boots"), "thirteen: four over");
        assertEquals(8, StrongholdRunPlanner.ironKept(kit("iron_chestplate")));
        assertEquals(0, StrongholdRunPlanner.ironKept(kit("shield")), "no chestplate wanted: nothing kept");
        assertEquals(0, StrongholdRunPlanner.ironHeldBack(at(2, 0, 4, 0, 0), kit()), "a first life, nothing kept: no line");
    }

    @Test
    void neverAPieceForAPlaceItAlreadyHasOneFor() {
        // One pair of boots held: no second, a helmet still; the same in any life.
        var boots = held(at(3, 1, 9, 1, FEET));
        assertFalse(boots.contains("iron_boots"), "a pair held: " + boots);
        assertTrue(boots.contains("iron_helmet"), "its head still free: " + boots);
        var both = held(at(3, 1, 9, 2, FEET | HEAD));
        assertFalse(both.contains("iron_boots") || both.contains("iron_helmet"), "both held: " + both);
        // The first life the lead read: a chestplate on and four iron, then four more: one pair, never two.
        assertTrue(held(at(3, 1, 4, 1, CHEST)).contains("iron_boots"), "a chestplate on, four iron: a pair");
        assertFalse(held(at(3, 1, 4, 2, CHEST | FEET)).contains("iron_boots"), "and four more: no second pair");
    }

    @Test
    void withThePlacesNotKnownItIsAsBefore() {
        assertTrue(held(at(3, 1, 4, 1, SLOTS_UNKNOWN)).contains("iron_boots"), "by the count, as before");
        assertTrue(held(at(3, 1, 4, 2, SLOTS_UNKNOWN)).contains("iron_boots"), "two pieces of whatever place: boots, as before");
        assertFalse(held(at(3, 1, 4, 3, SLOTS_UNKNOWN)).contains("iron_boots"));
        assertTrue(held(at(3, 1, 5, 1, SLOTS_UNKNOWN)).contains("iron_helmet"));
        assertFalse(held(at(3, 1, 5, 2, SLOTS_UNKNOWN)).contains("iron_helmet"));
    }

    @Test
    void withNoChestplateWantedTheShieldsIngotComesOffAsBefore() {
        // The lead's read of 62e4379ac: the shield's ingot was taken off the iron but not off what helmet and boots ask.
        for (var provisions : List.of(kit("shield"), kit())) {
            for (int iron : new int[]{4, 5}) {
                var s = at(3, 0, iron, 0, 0);
                assertEquals(StrongholdRunPlanner.ironPiecesBefore(s), StrongholdRunPlanner.ironPieces(s, provisions),
                        provisions.kit() + ", " + iron + " iron, no shield: as main");
                assertEquals(new StrongholdRunPlanner.Withheld(List.of(), List.of()), StrongholdRunPlanner.withheld(s, provisions));
            }
        }
        assertEquals(List.of("shield"), StrongholdRunPlanner.ironPieces(at(3, 0, 4, 0, 0), kit()), "four iron: the shield, no boots");
        assertEquals(List.of("shield", "iron_boots"), StrongholdRunPlanner.ironPieces(at(3, 0, 5, 0, 0), kit()), "five: the shield and boots");
    }

    @Test
    void whatItDoesNotAskForIsNamedForItsLines() {
        // Twelve iron, the chestplate wanted: the sword still, helmet and boots held back.
        var twelve = StrongholdRunPlanner.withheld(at(2, 1, 12, 0, 0), kit("iron_chestplate"));
        assertEquals(List.of("iron_helmet", "iron_boots"), twelve.forChestplate());
        assertEquals(List.of(), twelve.placeHeld());
        // A chestplate and boots on, four iron, nothing wanted: main's second pair, refused for its place.
        var pair = StrongholdRunPlanner.withheld(at(3, 1, 4, 2, CHEST | FEET), kit());
        assertEquals(List.of(), pair.forChestplate());
        assertEquals(List.of("iron_boots"), pair.placeHeld());
    }

    @Test
    void withAChestplateAndBootsOnAHelmetWhereMainAskedNone() {
        // Beyond rule (a) as first written (the lead, item 3): two pieces held stopped main's helmet; its head is free.
        var s = at(3, 1, 5, 2, CHEST | FEET);
        assertEquals(List.of("iron_boots"), StrongholdRunPlanner.ironPiecesBefore(s), "main: two pieces, no helmet, and a second pair");
        assertEquals(List.of("iron_helmet"), StrongholdRunPlanner.ironPieces(s, kit()));
    }
}
