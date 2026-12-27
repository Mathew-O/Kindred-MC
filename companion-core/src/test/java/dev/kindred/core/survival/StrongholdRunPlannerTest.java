package dev.kindred.core.survival;

import dev.kindred.core.guide.Need;
import dev.kindred.core.guide.Objective;
import dev.kindred.core.guide.TaskQueue;
import dev.kindred.core.survival.StrongholdRunPlanner.Action;
import dev.kindred.core.survival.StrongholdRunPlanner.Provisions;
import dev.kindred.core.survival.StrongholdRunPlanner.Stage;
import dev.kindred.core.survival.StrongholdRunSnapshot.Dimension;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * In plain terms: checks the player's plan from a lit portal to the stronghold's portal room: stock up first,
 * get blaze rods at a fortress and ender pearls, make and throw eyes back home, follow them and dig down, and
 * pick up what the End fight needs along the way without stopping the trip.
 */
class StrongholdRunPlannerTest {
    /** A player just through lighting its portal: a stone sword and pickaxe, little food, few blocks. */
    private static Builder justLit() {
        return new Builder();
    }

    private static final class Builder {
        Dimension dimension = Dimension.OVERWORLD;
        boolean portalKnown = true, fortressSeen, blazeSeen, endermanSeen, stalled, estimate, near, strongholdSeen, roomSeen, hurt, rodsHome, unfit;
        int food = 3, foodLevel = 20, sword = 2, pickaxe = 2, pickaxes = 1, armor = 1, shields = 0, blocks = 10, iron = 0, pickaxeStone = 10;
        int weapon = -1;
        int rods, powder, pearls, eyes, throwsRecorded, filled, boats, planks, logs, sticks;

        Builder in(Dimension d) { dimension = d; return this; }
        Builder food(int n, int level) { food = n; foodLevel = level; return this; }
        Builder iron(int n) { iron = n; return this; }
        Builder rods(int n) { rods = n; return this; }
        Builder powder(int n) { powder = n; return this; }
        Builder pearls(int n) { pearls = n; return this; }
        Builder eyes(int n) { eyes = n; return this; }
        Builder throwsRecorded(int n) { throwsRecorded = n; return this; }
        Builder fortress() { fortressSeen = true; return this; }
        Builder blaze() { blazeSeen = true; return this; }
        Builder hurt() { hurt = true; return this; }
        Builder rodsHome() { rodsHome = true; return this; }
        Builder noPortal() { portalKnown = false; return this; }
        Builder enderman() { endermanSeen = true; return this; }
        /** F-25c6i17: under the health a pearl hunt is begun at, and in none. */
        Builder unfit() { unfit = true; return this; }
        Builder stalled() { stalled = true; return this; }
        Builder estimate() { estimate = true; return this; }
        Builder near() { near = true; return this; }
        Builder stronghold() { strongholdSeen = true; return this; }
        Builder room() { roomSeen = true; return this; }
        Builder ready() { food = 12; blocks = 48; pickaxes = 2; return this; }
        Builder wood(int planks, int logs) { this.planks = planks; this.logs = logs; return this; }
        Builder boat() { boats = 1; return this; }
        /** F-25c6j6: the sword's tier and the best weapon's tier (a sword or an axe). */
        Builder weapon(int sword, int weapon) { this.sword = sword; this.weapon = weapon; return this; }
        Builder pickaxeStone(int n) { pickaxeStone = n; return this; }

        StrongholdRunSnapshot build() {
            return new StrongholdRunSnapshot(dimension, portalKnown, food, foodLevel, sword, pickaxe, pickaxes, armor, shields, blocks, iron,
                    rods, powder, pearls, eyes, fortressSeen, blazeSeen, endermanSeen, stalled, throwsRecorded, estimate, near,
                    strongholdSeen, roomSeen, filled, boats, planks, logs, hurt, pickaxeStone, sticks, weapon < 0 ? sword : weapon,
                    food * PortalRunSnapshot.POINTS_AN_ITEM, rodsHome, !unfit);
        }
    }

    private static List<Action> actions(StrongholdRunSnapshot s) {
        return StrongholdRunPlanner.plan(s).stream().map(StrongholdRunPlanner.Step::action).toList();
    }

    /**
     * F-25c6j6: the sword step, the gate and the fights agree on what a weapon is. A sword or an axe of stone or better is one
     * (the adapter counts both into the weapon tier); a wooden one is not, and a pickaxe is no weapon at any tier.
     */
    @Test
    void theSwordStepTheGateAndTheFightsAgreeOnAWeapon() {
        String[] kinds = {"sword", "axe", "pickaxe", "nothing"};
        int[] tiers = {1, 2, 3};
        for (String kind : kinds) {
            for (int tier : tiers) {
                int sword = kind.equals("sword") ? tier : 0;
                int weapon = kind.equals("sword") || kind.equals("axe") ? tier : 0;
                var b = justLit().ready().weapon(sword, weapon).enderman();
                if (kind.equals("pickaxe")) b.pickaxe = Math.max(b.pickaxe, tier);
                var s = b.build();
                boolean expected = weapon >= 2;
                String at = kind + " tier " + tier;
                assertEquals(expected, StrongholdRunPlanner.armed(s), at);
                assertEquals(expected, actions(s).contains(Action.FIGHT_ENDERMAN), "the enderman fight, " + at);
                boolean swordStep = StrongholdRunPlanner.plan(s).stream().anyMatch(step -> step.why().equals(StrongholdRunPlanner.SWORD));
                assertEquals(!expected, swordStep, "the sword step, " + at);
                assertEquals(expected ? Stage.NETHER : Stage.PREPARE, StrongholdRunPlanner.stage(s), "the gate, " + at);
                // The blaze fight, in the Nether with one in sight.
                var nether = justLit().ready().weapon(sword, weapon).in(Dimension.NETHER).fortress().blaze().build();
                assertEquals(expected, actions(nether).contains(Action.FIGHT_BLAZE), "the blaze fight, " + at);
            }
        }
    }

    /** F-25c6j6: its weapon given up, no sword step, and through the gate it goes; armed, the give-up changes nothing. */
    @Test
    void itGoesThroughUnarmedOnceItsWeaponIsGivenUp() {
        var bare = justLit().ready().weapon(0, 0).build();
        var base = Provisions.of(bare);
        assertEquals(Stage.PREPARE, StrongholdRunPlanner.stage(bare, base));
        var givenUp = new Provisions(base.chunks(), base.gated(), base.atHand(), base.held(), false, List.of(), true);
        assertEquals(Stage.NETHER, StrongholdRunPlanner.stage(bare, givenUp));
        assertFalse(StrongholdRunPlanner.plan(bare, givenUp).stream().anyMatch(step -> step.why().equals(StrongholdRunPlanner.SWORD)));
        assertFalse(StrongholdRunPlanner.armed(bare), "given up is not armed: no fights picked");
        var axe = justLit().ready().weapon(0, 2).build();
        assertEquals(StrongholdRunPlanner.stage(axe, Provisions.of(axe)), StrongholdRunPlanner.stage(axe,
                new Provisions(Provisions.of(axe).chunks(), Provisions.of(axe).gated(), Provisions.of(axe).atHand(), Provisions.of(axe).held(), false, List.of(), true)));
        // The gate's line: as before while its weapon is wanted, and says so once it is given up.
        assertEquals("gate: portal t, spare t (pickaxes 2, given up f), sword f (tier 0), trip due f", StrongholdRunPlanner.gate(bare, base).text());
        assertEquals("gate: portal t, spare t (pickaxes 2, given up f), sword t (tier 0, given up t), trip due f", StrongholdRunPlanner.gate(bare, givenUp).text());
        // With the kit still wanted after a death, its weapon given up does not open the gate (F-25c6k7).
        assertEquals(Stage.PREPARE, StrongholdRunPlanner.stage(bare, new Provisions(base.chunks(), base.gated(), base.atHand(), base.held(), false, List.of("shield"), true)));
    }

    /**
     * F-25c6k3j1: {@code prepared()} through {@code gate()} is the same expression as before, term for term, on every
     * combination of its inputs; and the line names each term.
     */
    @Test
    void theGatesTermsAreThePreparedExpressionAndItsLineNamesEach() {
        var trip = List.of(new dev.kindred.core.guide.NeedsAssessment.Chunk(Need.FOOD, dev.kindred.core.guide.NeedsAssessment.Kind.GATHER,
                12, Objective.NETHER_TRIP, "food"));
        int checked = 0;
        for (boolean portal : new boolean[] {false, true}) for (int pickaxes : new int[] {1, 2}) for (boolean givenUp : new boolean[] {false, true})
            for (int sword : new int[] {1, 2}) for (boolean due : new boolean[] {false, true}) {
                Builder b = justLit();
                b.portalKnown = portal;
                b.pickaxes = pickaxes;
                b.sword = sword;
                var s = b.build();
                var provisions = new StrongholdRunPlanner.Provisions(List.of(), due ? Map.of(Objective.NETHER_TRIP, trip) : Map.of(), Set.of(), Map.of(), givenUp);
                boolean before = s.portalKnown() && (s.pickaxes() >= 2 || provisions.spareGivenUp()) && s.swordTier() >= 2
                        && !provisions.due(Objective.NETHER_TRIP);
                var gate = StrongholdRunPlanner.gate(s, provisions);
                String at = "portal " + portal + " pickaxes " + pickaxes + " given up " + givenUp + " sword " + sword + " due " + due;
                assertEquals(before, StrongholdRunPlanner.prepared(s, provisions), at);
                assertEquals(before, gate.open(), at);
                assertEquals(portal, gate.portal(), at);
                assertEquals(pickaxes >= 2 || givenUp, gate.spare(), at);
                assertEquals(sword >= 2, gate.sword(), at);
                assertEquals(due, gate.tripDue(), at);
                checked++;
            }
        assertEquals(32, checked);
        var held = StrongholdRunPlanner.gate(justLit().build(),
                new StrongholdRunPlanner.Provisions(List.of(), Map.of(Objective.NETHER_TRIP, trip), Set.of(), Map.of(), false));
        assertEquals("gate: portal t, spare f (pickaxes 1, given up f), sword t (tier 2), trip due t", held.text());
    }

    /** F-25c6j5: the spare pickaxe's stone first when too little is held, and the spare given up lets it go through. */
    @Test
    void itGetsStoneForItsSparePickaxeAndGoesWithoutItOnceItIsGivenUp() {
        // Netherrack or dirt counts as blocks, but no stone pickaxe is made of it.
        var noStone = justLit().ready().pickaxeStone(0).wood(2, 0).build();
        var oneShort = new StrongholdRunSnapshot(noStone.dimension(), noStone.portalKnown(), noStone.edibleFood(), noStone.foodLevel(),
                noStone.swordTier(), noStone.pickaxeTier(), 1, noStone.armorPieces(), noStone.shields(), 64, noStone.ironIngots(),
                0, 0, 0, 0, false, false, false, false, 0, false, false, false, false, 0, noStone.boats(), noStone.planks(),
                noStone.logs(), false, 0, 0);
        var whys = StrongholdRunPlanner.plan(oneShort).stream().map(StrongholdRunPlanner.Step::why).toList();
        assertEquals(StrongholdRunPlanner.SPARE_STONE, whys.get(whys.indexOf(StrongholdRunPlanner.SPARE_PICKAXE) - 1),
                "the stone, then the pickaxe: " + whys);
        assertEquals(Stage.PREPARE, StrongholdRunPlanner.stage(oneShort));
        // Three stone held: the craft only.
        var held = new StrongholdRunSnapshot(oneShort.dimension(), true, oneShort.edibleFood(), oneShort.foodLevel(), oneShort.swordTier(),
                oneShort.pickaxeTier(), 1, oneShort.armorPieces(), oneShort.shields(), 64, 0, 0, 0, 0, 0, false, false, false, false, 0,
                false, false, false, false, 0, oneShort.boats(), oneShort.planks(), oneShort.logs(), false, 3, 0);
        assertFalse(StrongholdRunPlanner.plan(held).stream().anyMatch(step -> step.why().equals(StrongholdRunPlanner.SPARE_STONE)));
        // Given up: no spare steps, and through it goes.
        var base = StrongholdRunPlanner.Provisions.of(oneShort);
        var givenUp = new StrongholdRunPlanner.Provisions(base.chunks(), base.gated(), base.atHand(), base.held(), true);
        assertEquals(Stage.NETHER, StrongholdRunPlanner.stage(oneShort, givenUp));
        assertFalse(StrongholdRunPlanner.plan(oneShort, givenUp).stream().anyMatch(step -> step.why().equals(StrongholdRunPlanner.SPARE_PICKAXE)
                || step.why().equals(StrongholdRunPlanner.SPARE_STONE)));
    }

    /** F-25c6j5: no stone is gathered for a spare it holds no handle for; with sticks, planks or a log, it is. */
    @Test
    void itGathersNoStoneForASpareWithNoPickaxeToMineIt() {
        // F-25c6k3j with F-25c6j5: no pickaxe at all, a log in hand. The spare's stone cannot be mined, so the craft comes first
        // (Prepare's makings make the wooden pickaxe); with a pickaxe, the stone first, as before.
        for (int tier : new int[] {0, 1, 2}) {
            var s = new StrongholdRunSnapshot(Dimension.OVERWORLD, true, 3, 20, 2, tier, tier >= 2 ? 1 : 0, 1, 0, 64, 0, 0, 0, 0, 0,
                    false, false, false, false, 0, false, false, false, false, 0, 0, 0, 1, false, 0, 0);
            var whys = StrongholdRunPlanner.plan(s).stream().map(StrongholdRunPlanner.Step::why).toList();
            assertEquals(tier >= 1, whys.contains(StrongholdRunPlanner.SPARE_STONE), "pickaxe tier " + tier + ": " + whys);
            assertTrue(whys.contains(StrongholdRunPlanner.SPARE_PICKAXE), "the craft, tier " + tier + ": " + whys);
        }
    }

    @Test
    void itGathersNoStoneForASpareItHasNoHandleFor() {
        var bare = justLit().ready().pickaxeStone(0).build();
        var bareOne = new StrongholdRunSnapshot(bare.dimension(), true, bare.edibleFood(), bare.foodLevel(), bare.swordTier(),
                bare.pickaxeTier(), 1, bare.armorPieces(), bare.shields(), 64, 0, 0, 0, 0, 0, false, false, false, false, 0,
                false, false, false, false, 0, bare.boats(), 0, 0, false, 0, 0);
        var whys = StrongholdRunPlanner.plan(bareOne).stream().map(StrongholdRunPlanner.Step::why).toList();
        assertFalse(whys.contains(StrongholdRunPlanner.SPARE_STONE), "no handle, no stone: " + whys);
        assertTrue(whys.contains(StrongholdRunPlanner.SPARE_PICKAXE), "the craft stays, for the idle clock: " + whys);
        assertEquals(Stage.PREPARE, StrongholdRunPlanner.stage(bareOne));
        for (int[] wood : new int[][] {{2, 0, 0}, {0, 1, 0}, {0, 0, 2}}) {
            var handle = new StrongholdRunSnapshot(bare.dimension(), true, bare.edibleFood(), bare.foodLevel(), bare.swordTier(),
                    bare.pickaxeTier(), 1, bare.armorPieces(), bare.shields(), 64, 0, 0, 0, 0, 0, false, false, false, false, 0,
                    false, false, false, false, 0, bare.boats(), wood[0], wood[1], false, 0, wood[2]);
            assertTrue(StrongholdRunPlanner.plan(handle).stream().anyMatch(step -> step.why().equals(StrongholdRunPlanner.SPARE_STONE)),
                    "planks/logs/sticks " + java.util.Arrays.toString(wood));
        }
        // One plank or one stick is not a handle.
        var short1 = new StrongholdRunSnapshot(bare.dimension(), true, bare.edibleFood(), bare.foodLevel(), bare.swordTier(),
                bare.pickaxeTier(), 1, bare.armorPieces(), bare.shields(), 64, 0, 0, 0, 0, 0, false, false, false, false, 0,
                false, false, false, false, 0, bare.boats(), 1, 0, false, 0, 1);
        assertFalse(StrongholdRunPlanner.plan(short1).stream().anyMatch(step -> step.why().equals(StrongholdRunPlanner.SPARE_STONE)));
    }

    @Test
    void itStocksUpBeforeGoingThroughAndPutsIronIntoWhatKeepsItAlive() {
        var s = justLit().iron(9).build();
        assertEquals(Stage.PREPARE, StrongholdRunPlanner.stage(s));
        var crafts = StrongholdRunPlanner.plan(s).stream().filter(step -> step.action() == Action.CRAFT)
                .map(StrongholdRunPlanner.Step::item).toList();
        assertEquals(List.of("iron_sword", "shield", "iron_helmet", "stone_pickaxe"), crafts,
                "nine iron: a sword, a shield, a helmet, in that order; and a spare pickaxe");
        // Food and blocks are the Nether trip's needs in the queue, gathered at its gate.
        var followUps = StrongholdRunPlanner.plan(s).stream().filter(step -> step.action() == Action.FOLLOW_UP).toList();
        assertEquals(List.of("BLOCKS", "FOOD"), followUps.stream().map(StrongholdRunPlanner.Step::item).toList());
        assertEquals("Gather 9 food for the Nether trip", followUps.getLast().why());
        var ready = justLit().ready().build();
        assertEquals(Stage.NETHER, StrongholdRunPlanner.stage(ready));
        assertEquals(List.of(Action.ENTER_PORTAL), actions(ready));
    }

    @Test
    void underTheFoodFloorBeforeTheTripsWorkOrItsCrossingItLooksForFoodFirst() {
        // F-25c4ea: under three edible items in the Overworld, at the trip's gate or its crossing, food in sight then a look.
        for (int food = 0; food < dev.kindred.core.survival.PortalRunPlanner.FOOD_FLOOR; food++) {
            var s = justLit().ready().food(food, 20).build();
            var stage = StrongholdRunPlanner.stage(s);
            assertTrue(stage == Stage.PREPARE || stage == Stage.NETHER, "stage " + stage);
            var steps = StrongholdRunPlanner.plan(s);
            assertEquals(StrongholdRunPlanner.FLOOR_THROUGH_HUNT, steps.get(0).why(), food + " food: " + steps);
            assertEquals(Action.HUNT, steps.get(0).action());
            assertEquals(StrongholdRunPlanner.FLOOR_THROUGH, steps.get(1).why());
            assertEquals(Action.SEEK_FOOD, steps.get(1).action());
        }
        // At the floor, none; in the Nether, none.
        var held = justLit().ready().food(dev.kindred.core.survival.PortalRunPlanner.FOOD_FLOOR, 20).build();
        assertTrue(StrongholdRunPlanner.plan(held).stream().noneMatch(step -> step.why().startsWith("Food before going through")));
        var over = justLit().ready().food(0, 20).in(Dimension.NETHER).build();
        assertTrue(StrongholdRunPlanner.plan(over).stream().noneMatch(step -> step.why().startsWith("Food before going through")));
    }

    @Test
    void itMakesABoatFromWoodItCarriesButDoesNotWaitForOne() {
        var planks = justLit().wood(6, 0).build();
        assertTrue(StrongholdRunPlanner.plan(planks).stream().anyMatch(step -> step.action() == Action.CRAFT && step.item().equals("boat")),
                "five planks or more: a boat");
        var logs = justLit().wood(1, 1).build();
        assertTrue(StrongholdRunPlanner.plan(logs).stream().anyMatch(step -> step.action() == Action.CRAFT && step.item().equals("planks")),
                "a log and a plank make five planks: planks first");
        var bare = justLit().wood(2, 0).build();
        assertTrue(StrongholdRunPlanner.plan(bare).stream().noneMatch(step -> step.item().equals("boat") || step.item().equals("planks")),
                "too little wood: no boat");
        var has = justLit().wood(10, 4).boat().build();
        assertTrue(StrongholdRunPlanner.plan(has).stream().noneMatch(step -> step.item().equals("boat")), "one boat is enough");
        // Ready otherwise, with wood and no boat: through the portal all the same.
        assertEquals(Stage.NETHER, StrongholdRunPlanner.stage(justLit().ready().wood(8, 0).build()));
    }

    @Test
    void inTheNetherItFindsAFortressTakesRodsThenPearlsThenGoesBack() {
        var arrived = justLit().ready().in(Dimension.NETHER).build();
        assertEquals(Stage.FORTRESS, StrongholdRunPlanner.stage(arrived));
        assertEquals(List.of(Action.FIND_FORTRESS), actions(arrived));
        var atFortress = justLit().ready().in(Dimension.NETHER).fortress().blaze().rods(2).build();
        assertEquals(Stage.BLAZE_RODS, StrongholdRunPlanner.stage(atFortress));
        assertEquals(List.of(Action.FIGHT_BLAZE, Action.SEEK_BLAZE), actions(atFortress));
        var rods = justLit().ready().in(Dimension.NETHER).fortress().rods(6).pearls(3).build();
        assertEquals(Stage.PEARLS, StrongholdRunPlanner.stage(rods));
        assertEquals(List.of(Action.SEEK_ENDERMAN), actions(rods));
        var done = justLit().ready().in(Dimension.NETHER).fortress().rods(6).pearls(12).build();
        assertEquals(Stage.RETURN, StrongholdRunPlanner.stage(done));
        assertEquals(List.of(Action.ENTER_PORTAL), actions(done));
        // Powder and eyes already made count toward the rods.
        assertEquals(Stage.PEARLS, StrongholdRunPlanner.stage(justLit().in(Dimension.NETHER).rods(3).powder(4).eyes(2).pearls(1).build()));
    }

    @Test
    void inAHurtSpellTheBlazeFightIsNotGiven() {
        // F-25c6i3: e40c8 606 Echo, badly hurt and out of food, was given the blaze fight and broke it off 108 times.
        var hurt = justLit().ready().in(Dimension.NETHER).fortress().blaze().rods(2).hurt().build();
        // Nor the search for blazes (F-25c6i3a): it walked straight back into the fire.
        assertEquals(List.of(), actions(hurt));
        var well = justLit().ready().in(Dimension.NETHER).fortress().blaze().rods(2).build();
        assertEquals(List.of(Action.FIGHT_BLAZE, Action.SEEK_BLAZE), actions(well), "out of it, the fight as before");
    }

    @Test
    void inAHurtSpellNoBlazeIsSoughtAndUnfedItGoesHomeForFood() {
        // F-25c6i3a: hurt with food, no search for blazes (it rests where F-25c6i3 put it).
        var fed = justLit().ready().in(Dimension.NETHER).fortress().rods(2).hurt().build();
        assertEquals(List.of(), actions(fed));
        // Hurt with nothing to eat and too little food to heal: home through its own portal for food.
        var unfed = justLit().in(Dimension.NETHER).fortress().blaze().rods(2).hurt().food(0, 16).build();
        assertEquals(List.of(Action.ENTER_PORTAL), actions(unfed));
        // Home, hurt and unfed: food, and not straight back through to the Nether; an animal in sight, else a look for one
        // (F-25c6k3j).
        var home = justLit().hurt().food(0, 16).build();
        assertEquals(List.of(Action.HUNT, Action.SEEK_FOOD), actions(home));
        // Unhurt, as before: no hunt for being out of food at 16. Under the food floor its hunt is the floor's, food in sight
        // before going through, and only that (F-25c4ea).
        var unhurt = StrongholdRunPlanner.plan(justLit().food(0, 16).build());
        assertFalse(unhurt.stream().anyMatch(step -> step.action() == Action.HUNT && !step.why().equals(StrongholdRunPlanner.FLOOR_THROUGH_HUNT)),
                "no hunt but the floor's: " + unhurt);
        assertTrue(unhurt.stream().anyMatch(step -> step.why().equals(StrongholdRunPlanner.FLOOR_THROUGH_HUNT)), "the floor's: " + unhurt);
    }

    @Test
    void inAHurtSpellTheEndermanFightIsNotGivenAndUnfedInTheNetherItGoesHome() {
        // F-25c6k3i: e40c10 606 Echo, badly hurt in the Nether at food 15 with nothing to eat, was given the enderman fight
        // ahead of the way home for food and broke it off "Badly hurt" 7,247 times.
        var unfed = justLit().in(Dimension.NETHER).rods(6).enderman().hurt().food(0, 15).build();
        assertEquals(List.of(Action.ENTER_PORTAL), actions(unfed), "home for food, no fight");
        var fed = justLit().ready().in(Dimension.NETHER).rods(6).enderman().hurt().build();
        assertFalse(actions(fed).contains(Action.FIGHT_ENDERMAN), "hurt with food: no fight either");
        var well = justLit().ready().in(Dimension.NETHER).rods(6).enderman().build();
        assertEquals(Action.FIGHT_ENDERMAN, actions(well).getFirst(), "out of it, the fight as before");
    }

    @Test
    void underTheHealthToBeginAtTheHuntIsLeftAndTheStagesNextStepHasTheTurn() {
        // F-25c6i17: e40c14 606 Kindred was given the hunt at 12.3 health, e40c13 20261030 Echo at 14.2, 10.4, 10.4 and 6.5.
        for (var b : List.of(justLit().ready().in(Dimension.NETHER), justLit().ready().in(Dimension.NETHER).rods(6), justLit().ready(), justLit().rods(6).pearls(8))) {
            var well = actions(b.enderman().build());
            var unfit = actions(b.unfit().build());
            assertEquals(Action.FIGHT_ENDERMAN, well.getFirst(), "well enough: as before");
            assertEquals(well.subList(1, well.size()), unfit, "all else the same, in the same order");
            assertFalse(unfit.isEmpty(), "and there is a next step");
        }
    }

    @Test
    void anEndermanAnywhereIsWorthTheFightWhilePearlsAreShort() {
        var s = justLit().ready().in(Dimension.NETHER).enderman().blaze().build();
        assertEquals(List.of(Action.FIGHT_ENDERMAN, Action.FIGHT_BLAZE, Action.FIND_FORTRESS), actions(s));
        var overworld = justLit().rods(6).pearls(8).enderman().build();
        assertEquals(Action.FIGHT_ENDERMAN, actions(overworld).getFirst(), "on the way, too");
        assertFalse(actions(justLit().rods(6).pearls(12).enderman().build()).contains(Action.FIGHT_ENDERMAN), "not with pearls enough");
    }

    @Test
    void aStalledPearlHuntMovesOnWithEnoughForTheSearch() {
        // F-25c6e (the lead, 2026-11-23): with the rods done, a stalled hunt goes home whatever the pearls, and the
        // rest are hunted in the Overworld (below). Before, four pearls stalled stayed in the Nether ("four eyes are not
        // enough to find it"), and with none it never went home.
        var four = justLit().in(Dimension.NETHER).rods(6).pearls(4).stalled().build();
        assertEquals(Stage.RETURN, StrongholdRunPlanner.stage(four), "rods done and the hunt stalled: home with four");
        var six = justLit().in(Dimension.NETHER).rods(6).pearls(6).stalled().build();
        assertEquals(Stage.RETURN, StrongholdRunPlanner.stage(six));
    }

    /**
     * F-25c6e: with the rods in hand and no pearl coming, home through its portal, not left in the Nether (e40c4's
     * 31102026 Sol: seven rods, then some 135 game minutes in PEARLS with one enderman seen, no pearl, no return).
     */
    @Test
    void withTheRodsAndNoPearlComingItGoesHome() {
        var none = justLit().ready().in(Dimension.NETHER).fortress().rods(7).stalled().build();
        assertEquals(Stage.RETURN, StrongholdRunPlanner.stage(none), "rods done, no pearl, the hunt stalled: home");
        assertEquals(List.of(Action.ENTER_PORTAL), actions(none));
        var hunting = justLit().ready().in(Dimension.NETHER).fortress().rods(7).build();
        assertEquals(Stage.PEARLS, StrongholdRunPlanner.stage(hunting), "not stalled yet: still hunting there");
        var short_ = justLit().ready().in(Dimension.NETHER).fortress().rods(3).stalled().build();
        assertEquals(Stage.BLAZE_RODS, StrongholdRunPlanner.stage(short_), "rods short: never home for a stalled pearl hunt");
        var done = justLit().ready().in(Dimension.NETHER).fortress().rods(6).pearls(12).build();
        assertEquals(Stage.RETURN, StrongholdRunPlanner.stage(done), "with the pearls, as before");
    }

    /**
     * F-25c6i8: sent home hurt with a rod in its bag, in the Nether it goes home, whatever it still wants there: no new fight,
     * blaze or enderman, no detour. Without that, a rod or none, it stays for more as before; and at home it is as before.
     */
    @Test
    void sentHomeWithItsRodsItGoesHomeAndPicksNoFight() {
        for (int rods : new int[] {1, 3, 6, 9}) {
            var home = justLit().ready().in(Dimension.NETHER).fortress().blaze().enderman().rods(rods).rodsHome().build();
            assertEquals(Stage.RETURN, StrongholdRunPlanner.stage(home), rods + " rods");
            assertEquals(List.of(Action.ENTER_PORTAL), actions(home), rods + " rods: home, and nothing before it");
            assertEquals(StrongholdRunPlanner.RODS_HOME, StrongholdRunPlanner.plan(home).getFirst().why());
        }
        // No portal known here: no way home to give, so it does as without.
        var lost = justLit().ready().in(Dimension.NETHER).fortress().blaze().enderman().rods(1).rodsHome().noPortal().build();
        var asBefore = justLit().ready().in(Dimension.NETHER).fortress().blaze().enderman().rods(1).noPortal().build();
        assertEquals(Stage.BLAZE_RODS, StrongholdRunPlanner.stage(lost));
        assertEquals(StrongholdRunPlanner.plan(asBefore), StrongholdRunPlanner.plan(lost), "no portal known: as without");
        var well = justLit().ready().in(Dimension.NETHER).fortress().blaze().rods(1).build();
        assertEquals(Stage.BLAZE_RODS, StrongholdRunPlanner.stage(well), "one rod and well: stays for more");
        assertEquals(Action.FIGHT_BLAZE, actions(well).getFirst());
        assertEquals(Stage.NETHER, StrongholdRunPlanner.stage(justLit().ready().rods(1).build()), "at home with one: back for more, as before");
        assertTrue(justLit().rods(1).build().carriesRod() && justLit().powder(2).build().carriesRod());
        assertFalse(justLit().powder(1).build().carriesRod() || justLit().build().carriesRod());
    }

    /**
     * F-25c6e: back in the Overworld with the rods and short of pearls, it hunts endermen there: PEARLS, never NETHER
     * again (no going back and forth); with the rods short, back to the Nether as before; with enough, the eyes.
     */
    @Test
    void backHomeWithTheRodsAndShortOfPearlsItHuntsThemThereNotTheNetherAgain() {
        var none = justLit().ready().rods(7).build();
        assertEquals(Stage.PEARLS, StrongholdRunPlanner.stage(none), "rods, no pearl: hunt them here");
        assertEquals(List.of(Action.SEEK_ENDERMAN), actions(none));
        assertEquals(Stage.PEARLS, StrongholdRunPlanner.stage(justLit().ready().rods(7).pearls(4).build()), "four: still short of six");
        assertEquals(Stage.PEARLS, StrongholdRunPlanner.stage(justLit().ready().rods(7).stalled().build()), "a stalled hunt here stays here");
        assertEquals(Stage.NETHER, StrongholdRunPlanner.stage(justLit().ready().rods(2).build()), "rods short: the Nether, as before");
        assertEquals(Stage.EYES, StrongholdRunPlanner.stage(justLit().ready().rods(6).pearls(6).build()), "enough: the eyes, as before");
    }

    @Test
    void backInTheOverworldItMakesEyesThrowsFollowsDigsAndFindsTheRoom() {
        var back = justLit().rods(6).pearls(12).build();
        assertEquals(Stage.EYES, StrongholdRunPlanner.stage(back));
        var steps = StrongholdRunPlanner.plan(back);
        assertEquals("blaze_powder", steps.get(0).item());
        assertEquals("ender_eye", steps.get(1).item());
        assertEquals(12, steps.get(1).count());
        var eyes = justLit().eyes(12).build();
        assertEquals(Stage.LOCATE, StrongholdRunPlanner.stage(eyes));
        assertEquals(List.of(Action.THROW_EYE), actions(eyes));
        assertEquals(Stage.TRAVEL, StrongholdRunPlanner.stage(justLit().eyes(10).throwsRecorded(2).estimate().build()));
        assertEquals(Stage.DESCEND, StrongholdRunPlanner.stage(justLit().eyes(10).throwsRecorded(2).estimate().near().build()));
        assertEquals(Stage.PORTAL_ROOM, StrongholdRunPlanner.stage(justLit().eyes(10).estimate().near().stronghold().build()));
        var found = justLit().eyes(10).estimate().near().stronghold().room().build();
        assertEquals(Stage.DONE, StrongholdRunPlanner.stage(found));
        assertEquals(List.of(Action.DONE), actions(found));
    }

    @Test
    void anEyeLostInFlightNeverSendsItBackWhileItCanStillFindThePlace() {
        // Six made, one thrown and broken: five left, below the six wanted before the search, yet the search goes on.
        assertEquals(Stage.LOCATE, StrongholdRunPlanner.stage(justLit().eyes(5).throwsRecorded(1).build()));
        // With the crossing known, none are needed to get there.
        assertEquals(Stage.TRAVEL, StrongholdRunPlanner.stage(justLit().eyes(0).throwsRecorded(2).estimate().build()));
        // Out of eyes before a second flight: back for more.
        assertEquals(Stage.PREPARE, StrongholdRunPlanner.stage(justLit().eyes(0).throwsRecorded(1).build()));
        assertEquals(Stage.NETHER, StrongholdRunPlanner.stage(justLit().ready().eyes(0).throwsRecorded(1).build()));
    }

    /** F-25c4ea1: with nothing to eat and too hungry to heal, home before a blaze or a pearl; its work after it, for when there is no way. */
    @Test
    void hungryInTheNetherItGoesHomeWellAndHasItsWorkAfter() {
        var s = justLit().ready().in(Dimension.NETHER).food(0, 15).fortress().blaze().enderman().build();
        assertEquals(Action.FIGHT_ENDERMAN, actions(s).getFirst());
        var home = StrongholdRunPlanner.plan(s, Provisions.of(s), true);
        assertEquals(Action.ENTER_PORTAL, home.getFirst().action());
        assertEquals(StrongholdRunPlanner.HOME_FOR_FOOD, home.getFirst().why());
        assertTrue(home.stream().anyMatch(step -> step.action() == Action.SEEK_BLAZE));
        // Never on the Overworld's side of it.
        var above = justLit().ready().food(0, 15).build();
        assertEquals(StrongholdRunPlanner.plan(above), StrongholdRunPlanner.plan(above, Provisions.of(above), true));
    }

    /** F-25c4ea1: only the crossing is held: the kit it lacks is worked on meanwhile, and never the way through. */
    @Test
    void heldForFoodItWorksOnTheKitItLacks() {
        var bare = justLit().ready().food(0, 20).build();
        var steps = StrongholdRunPlanner.whileHeld(bare, Provisions.NONE);
        assertTrue(steps.stream().anyMatch(step -> step.item().equals("shield")));
        assertTrue(steps.stream().noneMatch(step -> step.action() == Action.ENTER_PORTAL));
        assertTrue(steps.stream().noneMatch(step -> step.item().equals("iron_chestplate")), "it has a piece of armour");
    }

    @Test
    void outOfFoodComesFirstAboveGround() {
        assertEquals(Action.HUNT, actions(justLit().eyes(12).food(0, 10).build()).getFirst());
        assertEquals(List.of(Action.THROW_EYE), actions(justLit().eyes(12).food(0, 20).build()), "a full stomach can wait");
        assertFalse(actions(justLit().ready().in(Dimension.NETHER).food(0, 10).build()).contains(Action.HUNT),
                "nothing to hunt in the Nether");
    }

    private static Provisions endFight(Map<Need, Integer> held, Set<Need> atHand, boolean due) {
        var chunks = TaskQueue.EMPTY.chunks(Set.of(Objective.END_FIGHT), held);
        return new Provisions(chunks, due && !chunks.isEmpty() ? Map.of(Objective.END_FIGHT, chunks) : Map.of(), atHand, held);
    }

    @Test
    void theEndFightsNeedsAreTakenAsTheChanceComesWithoutStoppingTheRoute() {
        var travelling = justLit().eyes(10).throwsRecorded(2).estimate().build();
        // Nothing at hand: the route goes on.
        assertEquals(List.of(Action.TRAVEL_TO_STRONGHOLD), StrongholdRunPlanner.plan(travelling, endFight(Map.of(), Set.of(), false))
                .stream().map(StrongholdRunPlanner.Step::action).toList());
        // A chicken in sight while feathers are wanted: a short detour first, then the route.
        var steps = StrongholdRunPlanner.plan(travelling, endFight(Map.of(), Set.of(Need.FEATHERS), false));
        assertEquals(Action.FOLLOW_UP, steps.getFirst().action());
        assertEquals("FEATHERS", steps.getFirst().item());
        assertEquals("Gather 8 feathers for the End fight", steps.getFirst().why());
        assertEquals(Action.TRAVEL_TO_STRONGHOLD, steps.getLast().action());
        // String and sticks in hand: the bow is made on the way.
        var bow = StrongholdRunPlanner.plan(travelling, endFight(Map.of(Need.STRING, 3, Need.STICKS, 3), Set.of(), false));
        assertEquals("BOW", bow.getFirst().item());
    }

    @Test
    void whatIsStillMissingIsGatheredBeforeGoingDownToTheStronghold() {
        var there = justLit().eyes(10).throwsRecorded(2).estimate().near().build();
        assertEquals(Stage.PROVISION, StrongholdRunPlanner.stage(there, endFight(Map.of(), Set.of(), true)));
        var steps = StrongholdRunPlanner.plan(there, endFight(Map.of(), Set.of(), true));
        assertTrue(steps.stream().allMatch(step -> step.action() == Action.FOLLOW_UP));
        assertEquals("STRING", steps.stream().filter(step -> step.item().equals("STRING")).findFirst().orElseThrow().item());
        // All in hand, or no longer due (the gathering stalled, or the descent has begun): down it goes.
        var all = Map.of(Need.BOW, 1, Need.ARROWS, 32, Need.BLOCKS, 64, Need.WATER_BUCKET, 1, Need.FOOD, 16, Need.BED, 1);
        assertEquals(Stage.DESCEND, StrongholdRunPlanner.stage(there, endFight(all, Set.of(), true)));
        assertEquals(Stage.DESCEND, StrongholdRunPlanner.stage(there, endFight(Map.of(), Set.of(), false)));
        assertEquals(Stage.DESCEND, StrongholdRunPlanner.stage(there), "with nothing queued, as before");
    }

    @Test
    void whatTheStrategistQueuesForTheNetherTripIsDueBeforeGoingThrough() {
        var ready = justLit().ready().build();
        var held = Map.of(Need.FOOD, 12, Need.BLOCKS, 48);
        var queue = TaskQueue.EMPTY.advise(List.of(new dev.kindred.core.guide.Want(Need.SHIELD, 1, Objective.NETHER_TRIP, "ghasts")));
        var trip = queue.chunks(Set.of(Objective.NETHER_TRIP), held);
        var provisions = new Provisions(trip, Map.of(Objective.NETHER_TRIP, trip), Set.of(), held);
        assertEquals(Stage.PREPARE, StrongholdRunPlanner.stage(ready, provisions), "a shield queued for the trip holds it back");
        assertTrue(StrongholdRunPlanner.plan(ready, provisions).stream().anyMatch(step -> step.item().equals("SHIELD")));
        // The gathering stalled (nothing gated): through it goes.
        assertEquals(Stage.NETHER, StrongholdRunPlanner.stage(ready, new Provisions(trip, Map.of(), Set.of(), held)));
    }

    /** The guide's list of what a Nether trip needs uses the same amounts as the plan. */
    @Test
    void theGuidesNetherTripNeedsAreThePlannersOwn() {
        var needs = dev.kindred.core.guide.MinecraftGuide.requirements(Objective.NETHER_TRIP);
        assertTrue(needs.contains(new dev.kindred.core.guide.MinecraftGuide.Requirement(Need.FOOD, StrongholdRunPlanner.PREP_FOOD, "the Nether has little to eat")));
        assertEquals(StrongholdRunPlanner.PREP_BLOCKS, needs.stream().filter(r -> r.need() == Need.BLOCKS).findFirst().orElseThrow().count());
    }

    /** Every part of the provisions but the spare comes through its giving up (F-25c6k6), one added later too. */
    @Test void theSpareGivenUpChangesNothingElse() throws Exception {
        var trip = TaskQueue.EMPTY.chunks(Set.of(Objective.NETHER_TRIP), Map.of());
        var before = new StrongholdRunPlanner.Provisions(trip, Map.of(Objective.NETHER_TRIP, trip), Set.of(Need.FLINT), Map.of(Need.FOOD, 3), false, List.of("shield"), true);
        var after = before.withSpareGivenUp();
        var empty = StrongholdRunPlanner.Provisions.NONE;
        for (var part : StrongholdRunPlanner.Provisions.class.getRecordComponents()) {
            Object was = part.getAccessor().invoke(before), now = part.getAccessor().invoke(after);
            if (part.getName().equals("spareGivenUp")) {
                assertEquals(true, now);
                continue;
            }
            assertEquals(was, now, part.getName());
            org.junit.jupiter.api.Assertions.assertNotEquals(part.getAccessor().invoke(empty), was, part.getName() + " is set in this case, so that its loss shows");
        }
    }
}
