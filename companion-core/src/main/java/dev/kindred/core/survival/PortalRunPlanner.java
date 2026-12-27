package dev.kindred.core.survival;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * In plain terms: the plan a player follows to build a Nether portal from an empty inventory: wood, stone
 * tools, iron, a water bucket, diamonds, obsidian and flint, then the frame lit with flint and steel. It
 * picks the cheapest way for the world it is in, such as making obsidian from lava and water when it has no
 * diamonds, and names only the next steps from what the player carries and has seen.
 *
 * Technical: Local, deterministic plan for earning a Nether portal from an empty inventory. It reads only the
 * player's own items and observations and names the next material step; the adapter turns a step into one
 * bounded, admitted skill and may skip steps it cannot act on yet (for example hunting with no animal in
 * sight).
 *
 * <p>Route: logs, wooden pickaxe, cobblestone, stone pickaxe and sword, furnace, fifteen iron (iron pickaxe,
 * bucket, chestplate, flint and steel), a water bucket, three diamonds and a diamond pickaxe, ten obsidian made by pouring
 * water onto lava sources and mining them, flint from gravel, then a ten-obsidian frame with cobblestone
 * corners, lit with the owned flint and steel.
 *
 * <p>That route is the cheapest in an ordinary world, not the only one. Where {@link WorldFacts} offers more than
 * one method for a sub-goal, the planner picks the cheapest from the player's items and what it has seen; the
 * adapter passes fresh facts on every pass, so the plan changes as soon as the world does. The first alternative
 * is the frame itself: obsidian mined with a diamond pickaxe, or cast in place from lava and water with a second
 * bucket and no diamonds at all. Where there is no ground to dig, as on a sky island, stone comes from a
 * cobblestone generator built from a bucket of lava and one of water, wood from saplings planted as the trees are
 * cut, and the chestplate kept for deep caves is not made.
 */
public final class PortalRunPlanner {
    public static final int PORTAL_OBSIDIAN = 10;
    public static final int PORTAL_CORNERS = 4;
    /** Cobblestone kept for tools, a furnace, portal corners and a few placement blocks. */
    public static final int COBBLE_TARGET = 24;
    /** Planks in a shield, with one iron ingot. */
    public static final int SHIELD_PLANKS = 6;
    /** Iron ingots in a chestplate. */
    static final int CHESTPLATE_IRON = 8;
    /** Trees this close are worth a detour for a shield's wood or spare sticks; farther ones are not. */
    public static final int TREE_RANGE = 24;
    /**
     * Before the work below, a tree this close is worth the walk for the stick reserve and the trip's wood: live run 68
     * went down a cave by spawn with two sticks, the nearest tree forty blocks off, and climbed fifty-five blocks for logs
     * from Y=19.
     */
    static final int TREE_PACK_RANGE = 64;
    /** Smelts still ahead for which a log is better made into charcoal than burnt as planks. */
    static final int CHARCOAL_SMELTS = 4;
    /**
     * Sticks kept beyond the pickaxes still to make: four replacements for ones that wear out, a log's worth.
     * Staircases and branch mines wear out a stone pickaxe every few minutes; live run 49 used three before its sixth
     * iron and was left at Y=19 with cobblestone, a table and no sticks, and run 53 used five before its third.
     */
    static final int SPARE_STICKS = 8;
    /**
     * Blocks dug for each iron the route still wants, all of the digging counted: the branch mine, the staircases down
     * and the climbs back. In E-40's iteration 13 (`e40a13-fe2ba3b`) the median player dug 1,853 blocks for its 19 iron
     * ores, about 90 an ore; 50, the figure before (from live run 58's branch mine, about 800 blocks for 14 iron),
     * packed sticks for half the stone pickaxes it wore out, and the players on the six seeds that lit no portal climbed
     * to the surface for logs again and again (F-25c4cj).
     */
    static final int BLOCKS_PER_IRON = 90;
    /**
     * Blocks dug looking for lava where the frame is cast, once its buckets are made: in iteration 13 the median player
     * casting a frame dug about 700 in its staircases down and branch mines toward lava (F-25c4cj).
     */
    static final int LAVA_SEARCH_BLOCKS = 700;
    /**
     * Blocks dug for each stick its torches take: in iteration 13 the players crafted four torches from a stick and a
     * coal about once every 310 blocks they dug (195 crafts over 61,143 blocks) (F-25c4cj).
     */
    static final int BLOCKS_PER_TORCH_STICK = 310;
    /** Blocks a stone pickaxe digs before it wears out. */
    static final int STONE_PICKAXE_USES = 131;
    public static final int DIAMONDS_NEEDED = 3;
    /**
     * Where there is no ground to dig, stone and leaves in sight count only this close: farther off they are likely
     * on another island across the void.
     */
    public static final int ISLAND_REACH = 8;
    /**
     * Planks kept back for another crafting table while there is work below ground, beyond the sticks: a table lost
     * or left behind down there cannot be replaced from trees (live run 57 left its table in a branch tunnel, then
     * wore out its last pickaxe at Y=54 with cobblestone and sticks in hand and no way to craft another).
     */
    static final int SPARE_TABLE_PLANKS = 4;
    /** Food items to carry before work takes the player away from animals. */
    public static final int FOOD_STOCK = 3;
    /**
     * The food floor (F-25c4ea): under this many edible items (since F-25c4ej, under {@link FoodStock#LOW} points), before going below for its work or through to the Nether,
     * it looks for food first. e40c10's five deaths that began hurt and out of food (deaths 1, 6, 9, 15, 20 of
     * {@code docs/evidence/e40c10-deaths.md}) went below or through with none.
     */
    public static final int FOOD_FLOOR = FOOD_STOCK;
    /** The first dig of a life, by its words: down for the stone of a stone pickaxe. */
    public static final String FIRST_DIG = "Mine cobblestone for a stone pickaxe";
    /** The food floor's step before going below (F-25c4ea); the adapter knows the step by these words. */
    public static final String FLOOR_BELOW = "Food before going below: look for animals";
    /** More food carried for the work below ground. */
    static final int BELOW_FOOD = 3;

    public enum Stage { WOOD, STONE, IRON, DIAMOND, OBSIDIAN, FLINT, PORTAL, DONE }

    public enum Action {
        DONE, COLLECT_SMELTED, HUNT, GATHER_LOGS, CRAFT, PLACE_TABLE, PLACE_FURNACE, GATHER_STONE,
        MINE_COAL, MINE_IRON, SMELT, AWAIT_SMELT, FILL_WATER, MINE_DIAMOND, MAKE_OBSIDIAN, GATHER_FLINT,
        BUILD_PORTAL, IGNITE_PORTAL,
        /** Cast the frame in place: lava poured into each frame cell and hardened with water. */
        CAST_PORTAL,
        /** Cook the raw meat or fish carried in its own furnace. */
        COOK,
        /** Fill an empty bucket at a lava source. */
        FILL_LAVA,
        /** Build a cobblestone generator: a short channel where lava flows into water. */
        BUILD_GENERATOR,
        /** Plant a carried sapling where it can grow. */
        PLANT_SAPLING,
        /** Wait by planted saplings for one to grow into a tree. */
        AWAIT_TREE,
        /** Break leaves left after the logs for the saplings they drop. */
        GATHER_SAPLINGS,
        /** Go and look for animals to hunt (out to the surface by day), when food comes first and none is in sight. */
        SEEK_FOOD,
        /** Cut a tree in sight, when wood comes first; never a search for one, which is the route's own business. */
        CUT_TREES,
        /** Wait for the portal a teammate builds for the team (E-40a). */
        AWAIT_TEAM_PORTAL,
        /**
         * Make room in the pack for a craft's result, {@link Step#item()}, before the craft: what the craft's own check asks
         * for and the counts alone do not show (F-25c4dn).
         */
        MAKE_ROOM
    }

    /**
     * The player's place in a team's run (E-40a): whether a teammate is building the team's one portal. Alone, or the
     * builder itself, it is {@link #ALONE} and the route is its own.
     */
    public record Team(boolean portalByTeammate) {
        public static final Team ALONE = new Team(false);
    }

    /** Food and wood (planks' worth) a player stocks the run with while a teammate builds the portal. */
    public static final int RUN_FOOD = 6, RUN_WOOD = 32;

    /**
     * @param item  recipe result for CRAFT ("planks" means any planks the owned logs make), item to smelt for
     *              SMELT, otherwise empty
     * @param count how many of the step's material are still wanted
     */
    public record Step(Action action, String item, int count, Stage stage, String why) {
        public Step {
            Objects.requireNonNull(action);
            Objects.requireNonNull(item);
            Objects.requireNonNull(stage);
            Objects.requireNonNull(why);
        }

        static Step of(Action action, Stage stage, String why) { return new Step(action, "", 0, stage, why); }
        static Step craft(String item, Stage stage, String why) { return new Step(Action.CRAFT, item, 1, stage, why); }
    }

    /** Logs fetched when its last pickaxe is all it has below: sticks for two more pickaxes and a table's planks (F-25c4cr1). */
    static final int RESERVE_LOGS = 2;
    /** The reserve turn's reason, by which the campaign knows the step to bound (F-25c4cr1). */
    public static final String RESERVE_WHY = "Up for wood while its last pickaxe still digs";

    private PortalRunPlanner() { }

    /**
     * The cast's own step, as the plan gives it once the frame's water and mould blocks are in hand; what the reserve turn
     * gives way to when the campaign sets it aside, its wood search having gained nothing (F-25c4cr1).
     */
    public static Step castStep(PortalRunSnapshot s) {
        return new Step(Action.CAST_PORTAL, "", PORTAL_OBSIDIAN - s.obsidian(), Stage.OBSIDIAN, "Cast the portal frame from lava and water");
    }

    /** {@link #plan(PortalRunSnapshot, WorldFacts)} in an ordinary world with nothing observed yet. */
    public static List<Step> plan(PortalRunSnapshot s) {
        return plan(s, WorldFacts.ordinary());
    }

    /** {@link #plan(PortalRunSnapshot, WorldFacts, PlanPreferences)} with no habits and no focus. */
    public static List<Step> plan(PortalRunSnapshot s, WorldFacts facts) {
        return plan(s, facts, PlanPreferences.NONE);
    }

    /**
     * Steps in priority order: a focus the player was given first, where it still has work to do; then opportunistic
     * upkeep; then the single next material step of the route. Habits change how much is packed, never the route.
     */
    public static List<Step> plan(PortalRunSnapshot s, WorldFacts facts, PlanPreferences prefs) {
        return plan(s, facts, prefs, Team.ALONE);
    }

    /**
     * As {@link #plan(PortalRunSnapshot, WorldFacts, PlanPreferences)}, in a team (E-40a): while a teammate builds the
     * team's one portal, a player gets its own iron as ever, then stocks the run with food and wood for the Nether and
     * the End instead of building a portal of its own, and waits for the team's.
     */
    public static List<Step> plan(PortalRunSnapshot s, WorldFacts facts, PlanPreferences prefs, Team team) {
        return roomFirst(s, steps(s, facts, prefs, team));
    }

    /**
     * Each craft whose result has no room in the pack made a step to make room for it (F-25c4dn): the plan offers a craft
     * only when the craft would find a place for what it makes. In E-40 iteration 27 (`claude/corpus-data-e40a27-consoles-1122`
     * at `7b930d48`) the plan offered "Craft a spare stone pickaxe" from counts alone to batch 1's 404 Kindred with its pack
     * full; the craft refused it, at the table and walked back to again and again between climbs, 136 times.
     */
    static List<Step> roomFirst(PortalRunSnapshot s, List<Step> steps) {
        var out = new ArrayList<Step>(steps.size());
        for (Step step : steps) {
            out.add(step.action() == Action.CRAFT && !s.roomFor(step.item())
                    ? new Step(Action.MAKE_ROOM, step.item(), 1, step.stage(), "Make room for " + step.item().replace('_', ' ') + ": " + step.why())
                    : step);
        }
        return out;
    }

    private static List<Step> steps(PortalRunSnapshot s, WorldFacts facts, PlanPreferences prefs, Team team) {
        Objects.requireNonNull(s);
        Objects.requireNonNull(facts);
        Objects.requireNonNull(prefs);
        Objects.requireNonNull(team);
        var steps = new ArrayList<Step>();
        if (s.portalLit()) {
            steps.add(Step.of(Action.DONE, Stage.DONE, "The Nether portal is built and lit"));
            return steps;
        }
        if (team.portalByTeammate() && gearIn(s, facts)) {
            int food = FOOD_STOCK + RUN_FOOD - s.edibleFood();
            if (food > 0) {
                steps.add(new Step(Action.HUNT, "", food, Stage.PORTAL, "Food for the run, while a teammate builds the portal"));
                steps.add(new Step(Action.SEEK_FOOD, "", food, Stage.PORTAL, "Food for the run: look for animals"));
            }
            if (s.woodUnits() < RUN_WOOD) {
                steps.add(new Step(Action.CUT_TREES, "", (RUN_WOOD - s.woodUnits() + 3) / 4, Stage.PORTAL, "Wood for the run"));
            }
            steps.add(Step.of(Action.AWAIT_TEAM_PORTAL, Stage.PORTAL, "Wait for the team's portal"));
            return steps;
        }
        // There are no animals deep underground: take some food while some are in sight, more before the work below,
        // where fights go on longer than the food did in live run 58, and more again where it learned it needs it.
        int foodStock = FOOD_STOCK + (belowGroundWork(s, facts, frameMethod(s, facts)) ? BELOW_FOOD : 0)
                + (prefs.has(PlanPreferences.Habit.MORE_FOOD) ? PlanPreferences.EXTRA_FOOD : 0);
        // Food first: hunt what is in sight, else go and look for animals, until well stocked.
        boolean foodFirst = prefs.focus() == PlanPreferences.Focus.FOOD && s.edibleFood() < foodStock + PlanPreferences.FOCUS_FOOD;
        if (foodFirst) {
            int wanted = foodStock + PlanPreferences.FOCUS_FOOD - s.edibleFood();
            steps.add(new Step(Action.HUNT, "", wanted, stage(s, facts), "Food first, as advised: hunt an animal in sight"));
            steps.add(new Step(Action.SEEK_FOOD, "", wanted, stage(s, facts), "Food first, as advised: look for animals"));
        }
        // Wood first: logs from a tree in sight until there is wood to spare beyond what is kept for a shield and a spare
        // table. Only a tree it knows of: a search would come before the route's every step and starve it (sky-island
        // run 11 cut its one tree, then explored for more over the void with four logs in hand and no table made).
        int woodWanted = woodKept(s, facts) + PlanPreferences.FOCUS_WOOD - s.woodUnits();
        if (prefs.focus() == PlanPreferences.Focus.WOOD && woodWanted > 0 && facts.knows(WorldFacts.Source.TREE)) {
            steps.add(new Step(Action.CUT_TREES, "", (woodWanted + 3) / 4, stage(s, facts), "Wood first, as advised"));
        }
        if (s.furnaceNearby() && s.furnaceOutput() > 0) {
            steps.add(Step.of(Action.COLLECT_SMELTED, Stage.IRON, "Collect smelted items from the furnace"));
        }
        // Raw meat cooked in its own furnace while it is at hand and idle, as players cook before a trip: cooked, it fills
        // more than twice as much (a raw porkchop three, a cooked one eight). B7's second pairs never cooked, and climbed
        // out for food again and again. Not while raw iron waits for the furnace, nor with only the kept wood to burn.
        if (s.furnaceNearby() && s.furnaceCooking()) {
            steps.add(Step.of(Action.AWAIT_SMELT, stage(s, facts), "Wait for the food to cook"));
        } else if (s.rawMeat() > 0 && s.furnaceNearby() && !s.furnaceSmelting() && s.furnaceOutput() == 0 && s.rawIron() == 0
                && (s.coal() > 0 || s.woodUnits() - woodKept(s, facts) >= 2)) {
            steps.add(new Step(Action.COOK, "", s.rawMeat(), stage(s, facts), "Cook the raw meat"));
        }
        if (!foodFirst && s.edibleFood() == 0 && s.foodLevel() <= 14) {
            steps.add(new Step(Action.HUNT, "", 1, stage(s, facts), "Out of food; hunt an animal in sight"));
        } else if (!foodFirst && s.edibleFood() < foodStock) {
            steps.add(new Step(Action.HUNT, "", foodStock - s.edibleFood(), stage(s, facts), "Stock some food while animals are around"));
        }
        // Where trees do not come back by themselves, every tree cut is replanted, as sky-island players do: saplings
        // go straight into the ground, and the leaves a cut tree leaves behind are broken for more before they decay.
        if (facts.can(WorldFacts.Method.REPLANT)) {
            if (s.saplings() > 0) {
                steps.add(new Step(Action.PLANT_SAPLING, "", s.saplings(), stage(s, facts), "Plant saplings to grow more wood"));
            } else if (!facts.knows(WorldFacts.Source.TREE) && !facts.knows(WorldFacts.Source.SAPLING)
                    && facts.distance(WorldFacts.Source.LEAVES).orElse(Integer.MAX_VALUE) <= ISLAND_REACH) {
                steps.add(Step.of(Action.GATHER_SAPLINGS, stage(s, facts), "Break the leaves left behind for saplings"));
            }
        }
        Step primary = primary(s, facts, prefs);
        // Under the food floor before its work below (F-25c4ea), the mining for ore that takes it down: none in sight, it
        // looks for some, while it can still go up to look. Not before a cast or the other steps of the stage: a fish at
        // a cast's own water left it in the cast's standing-water loop (corpus e40a20 404 kindred-127500). The adapter
        // offers the look only out of the ground, by day and not hurt; otherwise the step gives nothing, as before.
        // And before the first dig of a life, for its stone pickaxe (F-25c4ej, slice E): asked only at the ore, it was already
        // below ground, where the step gives nothing. In e40c14 none of 29 first lives was asked before it dug.
        // Not in a speedrun or a manhunt: three minutes of looking before the first stone is a loss there.
        boolean firstDig = !prefs.hurried() && primary.action() == Action.GATHER_STONE && primary.why().equals(FIRST_DIG) && caves(facts);
        if (!foodFirst && s.foodPoints() < FoodStock.LOW && (firstDig || belowGroundWork(s, facts, frameMethod(s, facts))
                && (primary.action() == Action.MINE_IRON || primary.action() == Action.MINE_DIAMOND))) {
            steps.add(new Step(Action.SEEK_FOOD, "", Math.max(1, FOOD_FLOOR - s.edibleFood()), stage(s, facts), FLOOR_BELOW));
        }
        steps.add(primary);
        return steps;
    }

    /** How far along the route the player is, in an ordinary world. */
    public static Stage stage(PortalRunSnapshot s) {
        return stage(s, WorldFacts.ordinary());
    }

    /** As {@link #stage(PortalRunSnapshot, WorldFacts)}; its own gear made, a player whose teammate builds the portal is at it too. */
    public static Stage stage(PortalRunSnapshot s, WorldFacts facts, Team team) {
        Stage own = stage(s, facts);
        return team.portalByTeammate() && own != Stage.DONE && gearIn(s, facts) ? Stage.PORTAL : own;
    }

    /**
     * Its own iron gear made, as a player whose teammate builds the portal reckons it (E-40a): an iron pickaxe, the
     * chestplate where there are caves to go down into, a shield when the wood for it is in hand. The buckets and the
     * flint and steel are the portal's, its builder's to make.
     */
    static boolean gearIn(PortalRunSnapshot s, WorldFacts facts) {
        if (s.pickaxeTier() < 3) return false;
        if (caves(facts) && s.chestArmorTier() < 3 && s.pickaxeTier() < 4) return false;
        return s.shields() > 0 || s.woodUnits() < SHIELD_PLANKS;
    }

    /**
     * How far along the route the player is: wood, stone, iron, diamonds, obsidian, flint, the portal, or
     * done.
     */
    public static Stage stage(PortalRunSnapshot s, WorldFacts facts) {
        if (s.portalLit()) return Stage.DONE;
        if (s.portalFramed() || s.obsidian() >= PORTAL_OBSIDIAN && s.flintAndSteel() > 0) return Stage.PORTAL;
        if (s.pickaxeTier() <= 0) return Stage.WOOD;
        if (s.pickaxeTier() == 1) return Stage.STONE;
        WorldFacts.Method frame = frameMethod(s, facts);
        if (s.pickaxeTier() == 2 && ironPickaxeWanted(s, facts, frame) || ironShortfall(s, frame, caves(facts)) > 0 && s.pickaxeTier() < 4) return Stage.IRON;
        if (frame == WorldFacts.Method.MINE_OBSIDIAN && s.pickaxeTier() == 3) return Stage.DIAMOND;
        if (s.obsidian() < PORTAL_OBSIDIAN) return Stage.OBSIDIAN;
        return Stage.FLINT;
    }

    /**
     * How the frame's obsidian will be got: the cheaper available method, in rough units of work. Mining needs a
     * diamond pickaxe (free once owned, cheap with diamonds in hand or in sight, a long search otherwise); casting
     * needs a second bucket, three more iron. Each obsidian costs about the same either way, a trip to the lava.
     */
    public static WorldFacts.Method frameMethod(PortalRunSnapshot s, WorldFacts facts) {
        boolean mine = facts.can(WorldFacts.Method.MINE_OBSIDIAN), cast = facts.can(WorldFacts.Method.CAST_OBSIDIAN);
        if (!cast) return WorldFacts.Method.MINE_OBSIDIAN;
        if (!mine) return WorldFacts.Method.CAST_OBSIDIAN;
        return castCost(s) < mineCost(s, facts) ? WorldFacts.Method.CAST_OBSIDIAN : WorldFacts.Method.MINE_OBSIDIAN;
    }

    private static double mineCost(PortalRunSnapshot s, WorldFacts facts) {
        if (s.pickaxeTier() >= 4) return 0;
        int missing = Math.max(0, DIAMONDS_NEEDED - s.diamonds());
        return 2 + missing * (facts.knows(WorldFacts.Source.DIAMOND_ORE) ? 2.0 : 8.0);
    }

    private static double castCost(PortalRunSnapshot s) {
        int buckets = s.emptyBuckets() + s.waterBuckets();
        return 2 + Math.max(0, 2 - buckets) * 3.0;
    }

    private static Step primary(PortalRunSnapshot s, WorldFacts facts, PlanPreferences prefs) {
        WorldFacts.Method frame = frameMethod(s, facts);
        // Wood: a crafting table and a wooden pickaxe, with logs to spare for sticks and fuel.
        if (s.pickaxeTier() <= 0) {
            // A worn-out or lost pickaxe with cobblestone already in hand goes straight back to stone. In hand: the corners
            // set in its frame make no pickaxe (F-25c4ci).
            if (s.cobble() >= 3) return craftAtTable(s, facts, "stone_pickaxe", 0, 2, Stage.WOOD);
            boolean haveTable = s.tableNearby() || s.craftingTables() > 0;
            int woodWanted = haveTable ? 6 : 12;
            if (s.woodUnits() < woodWanted) {
                return logs(facts, Math.max(1, (woodWanted - s.woodUnits() + 3) / 4), Stage.WOOD,
                        haveTable ? "Gather logs for a wooden pickaxe" : "Gather logs for a table and a wooden pickaxe");
            }
            return craftAtTable(s, facts, "wooden_pickaxe", 3, 2, Stage.WOOD);
        }
        // Stone: cobblestone for a stone pickaxe, sword, furnace and portal corners.
        if (s.pickaxeTier() == 1) {
            // The trip's wood first, while among the trees, as players take a stack of logs before going down: the first
            // cobblestone takes it below, out of sight of them, and the packing further on found no tree from there. In
            // the live runs that checked F-25c4b to h, three of five players ran out of sticks and wood below, and were
            // left with no pickaxe. From any tree in the packing range, not only one beside it: the tree it made its
            // pickaxe from is often cut by then, or a teammate's, and in E-40's iteration 15 six of the ten players who
            // climbed from deep down for logs for sticks had left for want of a tree within 24 blocks (F-25c4cr).
            int trip = tripWood(s, facts, frame);
            if (s.woodUnits() < trip && facts.distance(WorldFacts.Source.TREE).orElse(Integer.MAX_VALUE) <= TREE_PACK_RANGE) {
                return logs(facts, (trip - s.woodUnits() + 3) / 4, Stage.STONE, "Gather logs for the trip below");
            }
            if (s.cobble() < 3) return stone(s, facts, 3 - s.cobble(), Stage.STONE, FIRST_DIG);
            return craftAtTable(s, facts, "stone_pickaxe", 0, 2, Stage.STONE);
        }
        if (s.swordTier() < 2 && s.cobble() >= 2) {
            return craftAtTable(s, facts, "stone_sword", 0, 1, Stage.STONE);
        }
        // Sticks for the pickaxes still to make and spares for ones that wear out, made while trees are in sight
        // or from wood already carried: there are none deep below, and a climb back up costs more than the sticks.
        boolean treesNear = facts.distance(WorldFacts.Source.TREE).orElse(Integer.MAX_VALUE) <= TREE_RANGE;
        // Packing for the work below, as players do before a trip down: what it will use, and a little over for
        // what can go wrong there (a table lost, a pickaxe wearing out halfway up a climb).
        boolean below = belowGroundWork(s, facts, frame);
        int tableWood = below ? SPARE_TABLE_PLANKS : 0;
        int spareWood = s.woodUnits() - (s.shields() == 0 ? SHIELD_PLANKS : 0) - tableWood;
        boolean treeForPacking = below && facts.distance(WorldFacts.Source.TREE).orElse(Integer.MAX_VALUE) <= TREE_PACK_RANGE;
        if (s.sticks() < sticksReserved(s, frame, caves(facts)) && (treesNear || treeForPacking || spareWood >= 2)) {
            if (s.planks() >= 2 && spareWood >= 2) return Step.craft("stick", Stage.STONE, "Craft spare sticks for later pickaxes");
            if (s.logs() > 0 && spareWood >= 2) return Step.craft("planks", Stage.STONE, "Craft planks for spare sticks");
            return new Step(Action.GATHER_LOGS, "", 1, Stage.STONE, "Gather a log for spare sticks");
        }
        // Planks for a shield, taken while trees are in sight: arrows kill more players in caves than anything else.
        if (s.shields() == 0 && s.pickaxeTier() < 3 && s.woodUnits() < SHIELD_PLANKS
                && treesNear) {
            return new Step(Action.GATHER_LOGS, "", 2, Stage.STONE, "Gather logs for a shield");
        }
        // Kept until the pickaxe is final: diamond on the classic route, iron when the frame is cast. Not while no
        // more stone can be had (a limited world's few stone blocks used up, no generator yet): iron for the buckets
        // that build one comes first.
        if (s.cornerBlocks() < COBBLE_TARGET - 6 && s.pickaxeTier() < (frame == WorldFacts.Method.CAST_OBSIDIAN ? 3 : 4) && stoneAvailable(s, facts)) {
            return stone(s, facts, COBBLE_TARGET - s.cornerBlocks(), Stage.STONE, "Mine cobblestone for a furnace and portal corners");
        }

        // A spare pickaxe, made while it is cheap: one wearing out halfway up a climb never leaves the player with none.
        // Two spares where it learned that one is not enough.
        int pickaxesPacked = prefs.has(PlanPreferences.Habit.SPARE_PICKAXE) ? 3 : 2;
        // Only from sticks or wood in hand, or a tree close by: fetched from the surface, a spare sent the player up a
        // fresh staircase that wore out the pickaxe it had (two players in the runs that checked F-25c4b to h, from Y=8
        // and Y=18).
        // Not from the sticks the iron pickaxe still to make needs (or the planks for them): on the desert seed 31102026 in
        // the ten seeds on 84b331c, Sol made two spares from its last sticks and, with iron for the pickaxe, had none left
        // and no tree near, and looked for logs for the rest of the run (F-25c4ba).
        int sticksFree = s.sticks() - sticksKept(s, frame, caves(facts));
        int woodFree = spareWood - (sticksFree < 0 ? 2 : 0);
        boolean spareWithin = sticksFree >= 2 || woodFree >= 2 || treesNear;
        if (below && s.pickaxes() < pickaxesPacked && s.cobble() >= 3 && spareWithin) {
            return craftAtTable(s, facts, "stone_pickaxe", 0, 2, Stage.STONE, "Craft a spare stone pickaxe for the work below");
        }

        // Iron: pickaxe, bucket and flint and steel, smelted in an owned furnace.
        boolean caves = caves(facts);
        int ironWanted = ironShortfall(s, frame, caves);
        int ironHave = s.ironIngots() + s.rawIron();
        // With a shield's wood in hand, the first iron is smelted and made into one at once, as players do: the caves
        // where the rest of the iron is found are where skeletons end most runs.
        boolean shieldFirst = s.shields() == 0 && s.woodUnits() >= SHIELD_PLANKS;
        // Then the iron pickaxe as soon as there is iron for it: it lasts twice as long as stone, and staircases and
        // branch mines wear a stone one out every few minutes (live run 50 used six in one life before its iron).
        // Not where the frame is cast: there it is made with the rest, once all the route's iron is in hand, for the way
        // down to the lava. One made first wore out before the rest of the iron was found, and the next three went to
        // another: in the long run on a286cc8 Kindred made four that way, and never a bucket (F-25c4q).
        boolean pickaxeFirst = !shieldFirst && s.pickaxeTier() < 3 && ironHave >= 3 && ironPickaxeWanted(s, facts, frame)
                && frame != WorldFacts.Method.CAST_OBSIDIAN;
        // Then the chestplate, once there is iron for it, before the rest of the iron is looked for: that is where the
        // caves are. In the live runs from fb02bc3 to 458d192, 44 of 52 deaths came with no armour on, four of them
        // carrying twelve to sixteen iron that waited for the rest before any of it was made into gear (F-25c4x).
        boolean chestFirst = !shieldFirst && !pickaxeFirst && caves && s.chestArmorTier() < 3 && s.pickaxeTier() < 4
                && ironHave >= CHESTPLATE_IRON;
        // Where the frame is cast, then a first bucket from the next three iron, before the rest of the iron is looked for:
        // with a bucket in hand, water passed close by on the way is taken while it is close. Made with the rest, the
        // bucket came deep below by the lava with no water in reach, and the player dug a staircase to the surface for it
        // and back down: in E-40's iteration 6 (`e40a6-cb4a545`), filling that bucket took a tenth of the players' time
        // on the ten seeds, and up to a fifth on a seed (F-25c4bm). Not before the chestplate where there are caves.
        boolean bucketFirst = !shieldFirst && !pickaxeFirst && !chestFirst && frame == WorldFacts.Method.CAST_OBSIDIAN
                && s.emptyBuckets() + s.waterBuckets() + s.lavaBuckets() == 0 && ironHave >= 3
                && !(caves && s.chestArmorTier() < 3 && s.pickaxeTier() < 4);
        if (shieldFirst && s.ironIngots() >= 1) return craftAtTable(s, facts, "shield", SHIELD_PLANKS, 0, Stage.IRON);
        if (chestFirst && s.ironIngots() >= CHESTPLATE_IRON) return craftAtTable(s, facts, "iron_chestplate", 0, 0, Stage.IRON);
        if (bucketFirst && s.ironIngots() >= 3) return craftAtTable(s, facts, "bucket", 0, 0, Stage.IRON);
        // Wood for another table, should the carried one be lost below, taken while trees are in sight.
        if (below && s.woodUnits() < tableWood + (s.shields() == 0 ? SHIELD_PLANKS : 0) && treesNear) {
            return new Step(Action.GATHER_LOGS, "", 1, Stage.STONE, "Gather a log for a spare crafting table");
        }
        // Fuel for the smelting ahead, taken along while trees are in sight: coal below is found only by chance, and in
        // B7's second pairs a player with no wood to burn spent a sixth of its time looking for it.
        // A smelt it has the fuel for now goes first: the shield's first iron, the pickaxe's three.
        boolean smeltNow = s.rawIron() > 0 && (s.coal() > 0 || spareWood >= (s.rawIron() * 2 + 2) / 3);
        int packedFuel = below && !smeltNow ? fuelPlanks(s, ironWanted, caves) : 0;
        int woodPacked = tableWood + (s.shields() == 0 ? SHIELD_PLANKS : 0) + packedFuel;
        if (packedFuel > 0 && s.woodUnits() < woodPacked && treesNear) {
            return new Step(Action.GATHER_LOGS, "", (woodPacked - s.woodUnits() + 3) / 4, Stage.STONE, "Gather logs for fuel to smelt with below");
        }
        // Iron its furnace close by is smelting is waited for, not walked away from (F-28).
        if (ironHave < ironWanted && !(shieldFirst && s.rawIron() > 0) && !pickaxeFirst && !chestFirst && !bucketFirst && !ironSmelting(s)) {
            return new Step(Action.MINE_IRON, "", ironWanted - ironHave, Stage.IRON, "Mine iron ore (" + ironHave + "/" + ironWanted + ")");
        }
        if (s.rawIron() > 0) {
            if (s.furnaceSmelting()) return Step.of(Action.AWAIT_SMELT, Stage.IRON, "Wait for the furnace to smelt iron");
            // Where wood is grown and no coal is known, a spare log smelted with a plank becomes charcoal, which burns
            // for eight items where the log's four planks burn for six; worth it with several smelts still ahead.
            int smeltsAhead = s.rawIron() + Math.max(0, ironWanted - ironHave);
            if (s.coal() == 0 && facts.can(WorldFacts.Method.REPLANT) && !facts.knows(WorldFacts.Source.COAL_ORE)
                    && smeltsAhead >= CHARCOAL_SMELTS && s.logs() >= 1 && s.planks() >= 1 && spareWood >= 5) {
                if (!s.furnaceNearby() && s.furnaces() == 0) {
                    if (s.cobble() < 8) return stone(s, facts, 8 - s.cobble(), Stage.IRON, "Mine cobblestone for a furnace");
                    return craftAtTable(s, facts, "furnace", 0, 0, Stage.IRON);
                }
                return new Step(Action.SMELT, "log", 1, Stage.IRON, "Make charcoal to smelt with");
            }
            // Wood kept for a shield is not fuel.
            int fuelWood = (s.rawIron() * 2 + 2) / 3;
            if (s.coal() == 0 && spareWood < fuelWood) {
                // Where there is no coal and wood is grown, the fuel is wood.
                if (facts.can(WorldFacts.Method.REPLANT) && !facts.knows(WorldFacts.Source.COAL_ORE)) {
                    return logs(facts, (fuelWood - spareWood + 3) / 4, Stage.IRON, "Gather logs for fuel to smelt iron");
                }
                return new Step(Action.MINE_COAL, "", 1, Stage.IRON, "Find fuel to smelt iron");
            }
            // Burnt whole, a log smelts what one of the four planks it makes does.
            if (s.coal() == 0 && s.planks() < fuelWood && s.logs() > 0) return Step.craft("planks", Stage.IRON, "Craft planks to smelt with");
            if (!s.furnaceNearby() && s.furnaces() == 0) {
                if (s.cobble() < 8) return stone(s, facts, 8 - s.cobble(), Stage.IRON, "Mine cobblestone for a furnace");
                return craftAtTable(s, facts, "furnace", 0, 0, Stage.IRON);
            }
            return new Step(Action.SMELT, "raw_iron", s.rawIron(), Stage.IRON, "Smelt raw iron");
        }
        if (s.pickaxeTier() < 3 && ironPickaxeWanted(s, facts, frame)) return craftAtTable(s, facts, "iron_pickaxe", 0, 2, Stage.IRON);
        if (s.emptyBuckets() + s.waterBuckets() < bucketsWanted(frame)) return craftAtTable(s, facts, "bucket", 0, 0, Stage.IRON);
        // Caves below are full of skeletons and zombies: an iron chestplate before going deep.
        if (caves && s.chestArmorTier() < 3 && s.pickaxeTier() < 4) return craftAtTable(s, facts, "iron_chestplate", 0, 0, Stage.IRON);

        // Diamonds for a pickaxe that can mine obsidian, unless the frame is cast instead.
        if (frame == WorldFacts.Method.MINE_OBSIDIAN && s.pickaxeTier() < 4) {
            if (s.diamonds() < DIAMONDS_NEEDED) {
                return new Step(Action.MINE_DIAMOND, "", DIAMONDS_NEEDED - s.diamonds(), Stage.DIAMOND, "Strip-mine for diamonds (" + s.diamonds() + "/3)");
            }
            return craftAtTable(s, facts, "diamond_pickaxe", 0, 2, Stage.DIAMOND);
        }

        // Cast: the frame hardens in place from lava poured into it and water poured over it.
        if (frame == WorldFacts.Method.CAST_OBSIDIAN && !s.portalFramed() && s.obsidian() < PORTAL_OBSIDIAN) {
            if (s.waterBuckets() == 0) return Step.of(Action.FILL_WATER, Stage.OBSIDIAN, "Fill a bucket with water");
            int blocks = castBlocks(s);
            if (s.cobble() < blocks) return stone(s, facts, blocks - s.cobble(), Stage.OBSIDIAN, "Mine blocks for the casting mould");
            // Its last pickaxe, with no sticks and no wood for another, as it goes down for the cast's lava: up for wood
            // while it still digs. In E-40's iteration 25 (second batch) the players on seeds 101 and 31102026 dug down and
            // branch-mined for lava with their last pickaxe, wore it out at Y=-54 with no sticks or wood to make another,
            // and climbed for logs by hand for the rest of the run; two of the iteration's six portals not lit (F-25c4cr1).
            // Only on the cast's descent: at the iron stage, below with no sticks or wood, the pickaxe it has goes on (a
            // spare fetched from the surface wore out the one it had up the staircase, from Y=8 and Y=18, F-25c4b to h).
            // The reserve is a pickaxe and the sticks for another, not sized by depth or wear, which the plan does not see.
            // Only while it has the lava still to find, with a stone pickaxe: with its lava seen or in a bucket, or an iron
            // pickaxe in hand, the cast goes on now. On #455's CI the turn stood between the player and a cast at hand, and
            // the wood search it began never ended (NativeSnowSiteGameTests, NativeSpireGameTests).
            boolean seekingLava = !facts.knows(WorldFacts.Source.LAVA) && s.lavaBuckets() == 0 && s.pickaxeTier() < 3;
            if (caves && seekingLava && s.pickaxes() <= 1 && s.sticks() < 2 && s.woodUnits() < 2) {
                return logs(facts, RESERVE_LOGS, Stage.OBSIDIAN, RESERVE_WHY);
            }
            return castStep(s);
        }

        // Obsidian: water poured onto still lava, then mined with the diamond pickaxe.
        if (!s.portalFramed() && s.obsidian() < PORTAL_OBSIDIAN) {
            if (s.waterBuckets() == 0) return Step.of(Action.FILL_WATER, Stage.OBSIDIAN, "Fill a bucket with water");
            return new Step(Action.MAKE_OBSIDIAN, "", PORTAL_OBSIDIAN - s.obsidian(), Stage.OBSIDIAN, "Make and mine obsidian (" + s.obsidian() + "/10)");
        }

        // Flint and steel.
        if (s.flintAndSteel() == 0) {
            if (s.flint() == 0) return Step.of(Action.GATHER_FLINT, Stage.FLINT, "Dig gravel until it drops flint");
            if (s.ironIngots() == 0) return new Step(Action.MINE_IRON, "", 1, Stage.FLINT, "Mine iron for flint and steel");
            return Step.craft("flint_and_steel", Stage.FLINT, "Craft flint and steel");
        }

        if (!s.portalFramed()) {
            if (s.cornerBlocks() < PORTAL_CORNERS) return stone(s, facts, PORTAL_CORNERS - s.cornerBlocks(), Stage.PORTAL, "Mine corner blocks for the frame");
            return Step.of(Action.BUILD_PORTAL, Stage.PORTAL, "Build the obsidian portal frame");
        }
        return Step.of(Action.IGNITE_PORTAL, Stage.PORTAL, "Light the portal with flint and steel");
    }

    /**
     * The step toward {@code count} more cobblestone. Stone in sight or ground to dig is the ordinary way. With
     * neither, as on a sky island, a cobblestone generator: lava flowing into water in a short channel, mined again
     * and again, built from a bucket of each (water first, so the lava never meets a water source).
     */
    private static Step stone(PortalRunSnapshot s, WorldFacts facts, int count, Stage stage, String why) {
        if (stoneNear(facts) || facts.knows(WorldFacts.Source.GENERATOR) || !facts.can(WorldFacts.Method.COBBLE_GENERATOR)) {
            return new Step(Action.GATHER_STONE, "", count, stage, why);
        }
        int empty = s.emptyBuckets() - s.lavaBuckets();
        if (s.waterBuckets() == 0) {
            if (empty > 0 && facts.knows(WorldFacts.Source.WATER)) return Step.of(Action.FILL_WATER, stage, "Fill a bucket with water for a cobblestone generator");
        } else if (s.lavaBuckets() == 0) {
            if (empty > 0 && facts.knows(WorldFacts.Source.LAVA)) return Step.of(Action.FILL_LAVA, stage, "Fill a bucket with lava for a cobblestone generator");
        } else {
            return Step.of(Action.BUILD_GENERATOR, stage, "Build a cobblestone generator from lava and water");
        }
        return new Step(Action.GATHER_STONE, "", count, stage, why); // Nothing to build one with yet: look for stone.
    }

    /**
     * Some way to more stone right now: stone in sight, ground to dig, a generator built, or the buckets (or the
     * empty buckets and the sources) to build one.
     */
    static boolean stoneAvailable(PortalRunSnapshot s, WorldFacts facts) {
        if (stoneNear(facts) || facts.knows(WorldFacts.Source.GENERATOR)) return true;
        if (!facts.can(WorldFacts.Method.COBBLE_GENERATOR)) return true; // Nothing else to try: look for it, as ever.
        int empty = s.emptyBuckets() - s.lavaBuckets();
        boolean water = s.waterBuckets() > 0 || empty > 0 && facts.knows(WorldFacts.Source.WATER);
        boolean lava = s.lavaBuckets() > 0 || empty > (s.waterBuckets() > 0 ? 0 : 1) && facts.knows(WorldFacts.Source.LAVA);
        return water && lava;
    }

    /**
     * The step toward {@code count} more logs: trees in sight, else, where trees grow only from what is planted,
     * a wait by the saplings already in the ground.
     */
    private static Step logs(WorldFacts facts, int count, Stage stage, String why) {
        if (!facts.knows(WorldFacts.Source.TREE) && facts.can(WorldFacts.Method.REPLANT) && facts.knows(WorldFacts.Source.SAPLING)) {
            return new Step(Action.AWAIT_TREE, "", count, stage, "Wait for a planted sapling to grow: " + why);
        }
        return new Step(Action.GATHER_LOGS, "", count, stage, why);
    }

    /** Ground below to dig, or, where there is none, stone in sight close by. */
    private static boolean stoneNear(WorldFacts facts) {
        if (facts.can(WorldFacts.Method.DIG_FOR_STONE)) return true;
        return facts.distance(WorldFacts.Source.STONE).orElse(Integer.MAX_VALUE) <= ISLAND_REACH;
    }

    /**
     * Mining ahead below ground: where there is ground to dig, from the stone pickaxe until the final one (diamond
     * on the classic route, iron when the frame is cast) is in hand.
     */
    static boolean belowGroundWork(PortalRunSnapshot s, WorldFacts facts, WorldFacts.Method frame) {
        return caves(facts) && s.pickaxeTier() >= 2 && s.pickaxeTier() < (frame == WorldFacts.Method.CAST_OBSIDIAN ? 3 : 4);
    }

    /** Ground below to dig into, and so caves full of mobs: a sky island has neither. */
    private static boolean caves(WorldFacts facts) {
        return facts.can(WorldFacts.Method.DIG_FOR_STONE);
    }

    /**
     * Blocks a cast frame still needs: about two per obsidian left to cast, for the corners and the mould behind
     * the frame that each pour is aimed against.
     */
    static int castBlocks(PortalRunSnapshot s) {
        return 2 * Math.max(0, PORTAL_OBSIDIAN - s.obsidian());
    }

    /** {@link #sticksReserved(PortalRunSnapshot, WorldFacts.Method, boolean)} where there are caves to dig in. */
    public static int sticksReserved(PortalRunSnapshot s, WorldFacts.Method frame) {
        return sticksReserved(s, frame, true);
    }

    /**
     * Sticks packed and topped up near trees: those for the pickaxes still to make, and spares sized to the digging still
     * ahead, as a player packs for a trip down (torches may use the spares: {@link #sticksKeptFromTorches}). Where there
     * is ground to dig, two for each stone pickaxe the iron still wanted will wear out, at about {@link #BLOCKS_PER_IRON}
     * blocks an iron, and where the frame is cast and no lava is yet in hand, those its search for lava will wear out
     * ({@link #LAVA_SEARCH_BLOCKS}); and a pair over; and a stick for each four torches that digging lights
     * ({@link #BLOCKS_PER_TORCH_STICK}); never fewer than four spare pairs.
     */
    public static int sticksReserved(PortalRunSnapshot s, WorldFacts.Method frame, boolean caves) {
        int spares = SPARE_STICKS;
        if (caves) {
            int iron = Math.max(0, ironShortfall(s, frame, true) - s.ironIngots() - s.rawIron());
            int blocks = iron * BLOCKS_PER_IRON;
            if (frame == WorldFacts.Method.CAST_OBSIDIAN && s.lavaBuckets() == 0 && s.obsidian() < PORTAL_OBSIDIAN && !s.portalFramed()) {
                blocks += LAVA_SEARCH_BLOCKS;
            }
            int pickaxes = (blocks + STONE_PICKAXE_USES - 1) / STONE_PICKAXE_USES + 1;
            int torches = (blocks + BLOCKS_PER_TORCH_STICK - 1) / BLOCKS_PER_TORCH_STICK;
            spares = Math.max(SPARE_STICKS, 2 * pickaxes + torches);
        }
        return sticksKept(s, frame, caves) + spares;
    }

    /**
     * Sticks a torch may not be made from: those for the pickaxes still to make, and four spare pairs. Fewer than the
     * trip packs ({@link #sticksReserved(PortalRunSnapshot, WorldFacts.Method, boolean)}): a stick makes four torches, and
     * a tunnel left dark for want of the whole digging's spares would spawn the mobs that kill it (F-25c4cj).
     */
    public static int sticksKeptFromTorches(PortalRunSnapshot s, WorldFacts.Method frame, boolean caves) {
        return sticksKept(s, frame, caves) + SPARE_STICKS;
    }

    /** Planks held back from sticks, torches and fuel: a shield's still to make, and a spare table's for the work below. */
    public static int woodKept(PortalRunSnapshot s, WorldFacts facts) {
        return (s.shields() == 0 ? SHIELD_PLANKS : 0) + (belowGroundWork(s, facts, frameMethod(s, facts)) ? SPARE_TABLE_PLANKS : 0);
    }

    /** Sticks kept for pickaxes still to make: the iron one, and the diamond one only when the frame is mined. */
    public static int sticksKept(PortalRunSnapshot s, WorldFacts.Method frame) {
        return sticksKept(s, frame, true);
    }

    /** As above, with whether there are caves to dig in. */
    static int sticksKept(PortalRunSnapshot s, WorldFacts.Method frame, boolean caves) {
        return (ironPickaxeWanted(s, caves, frame) && s.pickaxeTier() < 3 ? 2 : 0) + (frame == WorldFacts.Method.MINE_OBSIDIAN && s.pickaxeTier() < 4 ? 2 : 0);
    }

    /**
     * An iron pickaxe is wanted for long digging, where there is ground to dig, or to mine diamonds for a mined frame.
     * Where there is neither, as on a sky island casting its frame, a stone pickaxe does: the generator's cobblestone
     * replaces it, and the island's few iron go to the buckets and the flint and steel (sky-island run 3 spent three of
     * six on a pickaxe and was left short).
     */
    static boolean ironPickaxeWanted(PortalRunSnapshot s, WorldFacts facts, WorldFacts.Method frame) {
        return ironPickaxeWanted(s, caves(facts), frame);
    }

    /**
     * As above, with whether there are caves to dig in. When the frame is cast, the pickaxe is made with the rest of
     * the route's iron, for the way down to the lava: one lost once both buckets are made is not made again, and stone
     * ones from the stone round it dig what is left. In the live runs on 10a60d5, Kindred's wore out by Y=-55 on its
     * way to the lava; the iron for another, and the coal to smelt it, took it back up sixty blocks.
     */
    static boolean ironPickaxeWanted(PortalRunSnapshot s, boolean caves, WorldFacts.Method frame) {
        if (frame == WorldFacts.Method.MINE_OBSIDIAN) return true;
        return caves && s.emptyBuckets() + s.waterBuckets() < bucketsWanted(frame);
    }

    /** Buckets the route needs: one for water when mining obsidian, a second for lava when casting it. */
    static int bucketsWanted(WorldFacts.Method frame) {
        return frame == WorldFacts.Method.CAST_OBSIDIAN ? 2 : 1;
    }

    /**
     * The next step to hold {@code wanted} iron ingots for work of its own beyond the run (E-45e: the rails and the
     * minecart that bring a villager home), as the run gets its iron: what a furnace near it has smelted collected once
     * it is done (or once what is in it makes the number); iron
     * ore mined until what it holds, raw and smelted, makes the number; then the raw iron smelted in a furnace of its
     * own, with coal, or with wood where it has none to hand (logs where trees are grown again and no coal is known);
     * stone for the furnace, and the furnace made, where it has none. Empty once it holds them, and where it has no
     * pickaxe that mines iron ore.
     */
    public static Optional<Step> ironFor(PortalRunSnapshot s, WorldFacts facts, int wanted) {
        Objects.requireNonNull(s);
        Objects.requireNonNull(facts);
        // Taken out once the furnace is done, or once what is in it makes the number: not an ingot at a time.
        boolean enough = s.ironIngots() >= wanted;
        if (s.furnaceNearby() && s.furnaceOutput() > 0 && (enough || !s.furnaceSmelting())) {
            return Optional.of(Step.of(Action.COLLECT_SMELTED, Stage.IRON, "Collect the smelted iron"));
        }
        if (enough) return Optional.empty();
        if (s.furnaceSmelting()) return Optional.of(Step.of(Action.AWAIT_SMELT, Stage.IRON, "Wait for the furnace to smelt iron"));
        int have = s.ironIngots() + s.rawIron();
        if (have < wanted) {
            if (s.pickaxeTier() < 2) return Optional.empty();
            return Optional.of(new Step(Action.MINE_IRON, "", wanted - have, Stage.IRON, "Mine iron ore (" + have + "/" + wanted + ")"));
        }
        int fuelWood = (s.rawIron() * 2 + 2) / 3;
        if (s.coal() == 0 && s.woodUnits() < fuelWood) {
            if (facts.can(WorldFacts.Method.REPLANT) && !facts.knows(WorldFacts.Source.COAL_ORE)) {
                return Optional.of(logs(facts, (fuelWood - s.woodUnits() + 3) / 4, Stage.IRON, "Gather logs for fuel to smelt iron"));
            }
            return Optional.of(new Step(Action.MINE_COAL, "", 1, Stage.IRON, "Find fuel to smelt iron"));
        }
        if (!s.furnaceNearby() && s.furnaces() == 0) {
            if (s.cobble() < 8) return Optional.of(stone(s, facts, 8 - s.cobble(), Stage.IRON, "Mine cobblestone for a furnace"));
            return Optional.of(craftAtTable(s, facts, "furnace", 0, 0, Stage.IRON));
        }
        // The smelt puts down a furnace it holds where none of its own is near, as the run's does.
        return Optional.of(new Step(Action.SMELT, "raw_iron", s.rawIron(), Stage.IRON, "Smelt raw iron"));
    }

    /**
     * Work below ground that takes no wood, for a night when the route's next step is logs from the surface: the iron
     * the route still needs, mined with the pickaxe in hand. Below ground the night changes nothing; only the climb out
     * to the trees waits for morning. Empty with no pickaxe that mines iron, or with the route's iron all in hand; a wait
     * by the furnace while its iron is smelting there.
     */
    public static Optional<Step> withoutWood(PortalRunSnapshot s, WorldFacts facts) {
        Objects.requireNonNull(s);
        Objects.requireNonNull(facts);
        if (s.pickaxeTier() < 2) return Optional.empty();
        int wanted = ironShortfall(s, frameMethod(s, facts), caves(facts));
        int have = s.ironIngots() + s.rawIron();
        if (have >= wanted) return Optional.empty();
        // Its iron in the furnace first: the night's mining is not a reason to walk off from it either.
        if (ironSmelting(s)) return Optional.of(Step.of(Action.AWAIT_SMELT, Stage.IRON, "Wait for the furnace to smelt iron"));
        return Optional.of(new Step(Action.MINE_IRON, "", wanted - have, Stage.IRON, "Mine iron ore while the night passes (" + have + "/" + wanted + ")"));
    }

    /**
     * Whether its furnace close by is smelting its iron. That iron is waited for, not walked away from: sixteen blocks
     * off it is no longer counted, and nothing brings the player back for it. Its first ingot made into a shield, it
     * went on for more ore with the rest still smelting; in the simulator's caving pack 55 runs of 100 left iron in a
     * furnace so, 214 iron in all (F-28).
     */
    static boolean ironSmelting(PortalRunSnapshot s) {
        return s.furnaceNearby() && s.furnaceSmelting() && !s.furnaceCooking() && s.rawIron() > 0;
    }

    /**
     * Planks that would smelt the iron still to be smelted, raw and still to mine, beyond what the coal carried smelts:
     * a plank smelts one and a half items, a coal eight. Where there are caves, the chestplate's iron is smelted on its
     * own before the rest (F-25c4x), and the plank part burnt for it is one more.
     */
    static int fuelPlanks(PortalRunSnapshot s, int ironWanted, boolean caves) {
        int smelts = Math.max(0, ironWanted - s.ironIngots()) - s.coal() * 8;
        if (smelts <= 0) return 0;
        boolean chestApart = caves && s.chestArmorTier() < 3 && s.pickaxeTier() < 4 && s.ironIngots() < CHESTPLATE_IRON
                && smelts > CHESTPLATE_IRON;
        return (smelts * 2 + 2) / 3 + (chestApart ? 1 : 0);
    }

    /**
     * The wood, in planks, that the trip below takes: sticks for the stone pickaxe, its spare and the sword still to
     * make and the stick reserve, beyond the sticks carried (two planks make four); a spare table's; a shield's still to
     * make; and the fuel for the route's iron beyond what its coal smelts. None where there is no ground to go down into.
     */
    static int tripWood(PortalRunSnapshot s, WorldFacts facts, WorldFacts.Method frame) {
        if (!caves(facts)) return 0;
        int sticks = (s.pickaxeTier() < 2 ? 4 : 0) + (s.swordTier() < 2 ? 1 : 0) + sticksReserved(s, frame, true);
        int stickPlanks = (Math.max(0, sticks - s.sticks()) + 3) / 4 * 2;
        return stickPlanks + SPARE_TABLE_PLANKS + (s.shields() == 0 ? SHIELD_PLANKS : 0) + fuelPlanks(s, ironShortfall(s, frame, true), true);
    }

    /** {@link #ironShortfall(PortalRunSnapshot, WorldFacts.Method, boolean)} where there are caves to go down into. */
    static int ironShortfall(PortalRunSnapshot s, WorldFacts.Method frame) {
        return ironShortfall(s, frame, true);
    }

    /**
     * Iron still needed for whatever iron items are missing: pickaxe 3, three per bucket still wanted, chestplate 8
     * where there are caves to go down into, flint and steel 1, and a shield's 1 when the wood for it is in hand.
     */
    static int ironShortfall(PortalRunSnapshot s, WorldFacts.Method frame, boolean caves) {
        int wanted = 0;
        if (s.pickaxeTier() < 3 && ironPickaxeWanted(s, caves, frame)) wanted += 3;
        wanted += Math.max(0, bucketsWanted(frame) - s.emptyBuckets() - s.waterBuckets()) * 3;
        if (caves && s.chestArmorTier() < 3 && s.pickaxeTier() < 4) wanted += CHESTPLATE_IRON;
        if (s.flintAndSteel() == 0) wanted += 1;
        if (s.shields() == 0 && s.woodUnits() >= SHIELD_PLANKS) wanted += 1; // Only with the wood for it in hand.
        return wanted;
    }

    /**
     * The next step toward {@code item} after the portal is lit (F-25c6k3j): this planner's own chain, as it earned the run's
     * first tools, for the End trip's Prepare stage, whose spare pickaxe and sword crafts gather nothing. Probe p11 on 303
     * and 707: all 14 latched "waiting for a feasible step (Prepare)" spells were those crafts with no makings or no table,
     * and {@link #plan} stops at a lit portal. A stone pickaxe or sword: logs, planks, sticks and a table placed
     * ({@link #craftAtTable}), a wooden pickaxe first with no pickaxe to mine stone, cobblestone, then the item. Logs and
     * stone with none seen are the same steps: {@code GATHER_LOGS} and {@code GATHER_STONE}, whose own realization looks
     * for them (an explore for logs, a search or a dig for stone), so never nothing. An iron sword's stick and table the same way, with two
     * ingots in hand, never its iron (F-25c6k3l). Empty for any other item.
     */
    public static Optional<Step> toward(PortalRunSnapshot s, WorldFacts facts, String item) {
        return toward(s, facts, item, false);
    }

    /**
     * As {@link #toward(PortalRunSnapshot, WorldFacts, String)}; for Prepare's spare pickaxe ({@code spare}), whose own give-up
     * F-25c6j5 keeps, its handle first: with no sticks, planks or log held, logs before any stone (no stone makes the pickaxe
     * without one), and with no tree seen either, nothing, so the spare's give-up decides as it would without this step. On
     * #747 merged with #733 its stone came first, mined through its own floor, and its look for logs never seen held the
     * give-up off: #733's Bare, 20 runs of 20.
     */
    public static Optional<Step> toward(PortalRunSnapshot s, WorldFacts facts, String item, boolean spare) {
        return toward(s, facts, item, spare, 0);
    }

    /** As above; an iron chestplate with {@code kept} ingots more than its own in hand, kept for what is made before it by day (F-25c4gg). */
    public static Optional<Step> toward(PortalRunSnapshot s, WorldFacts facts, String item, boolean spare, int kept) {
        Objects.requireNonNull(s);
        Objects.requireNonNull(facts);
        // An iron sword (F-25c6k3l): its stick and its table by the same chain, never its iron. Iron short, nothing here:
        // that is Prepare's own, which asks for the sword only with two ingots in hand.
        if (item.equals("iron_sword")) {
            if (s.ironIngots() < 2) return Optional.empty();
            return Optional.of(craftAtTable(s, facts, item, 0, 1, Stage.DONE, "Craft an iron sword for the End trip"));
        }
        // The Nether trip's kit after a death (F-25c6k7): a shield or an iron chestplate, by the Iron stage's own chain from
        // what it holds and its own memory: iron mined (a stone pickaxe first), smelted (a furnace, fuel), then made at a
        // table. The Iron stage, which made them on the way to the portal, is never entered again once the portal is lit.
        if (item.equals("shield") || item.equals("iron_chestplate")) return kitStep(s, facts, item, kept);
        int cobble = switch (item) {
            case "stone_pickaxe" -> 3;
            case "stone_sword" -> 2;
            default -> -1;
        };
        if (cobble < 0) return Optional.empty();
        int sticks = item.equals("stone_pickaxe") ? 2 : 1;
        String word = item.replace('_', ' ');
        if (spare && !(s.sticks() >= 2 || s.planks() >= 2 || s.logs() >= 1)) {
            if (!facts.knows(WorldFacts.Source.TREE)) return Optional.empty();
            if (s.pickaxeTier() > 0) return Optional.of(logs(facts, 1, Stage.DONE, "Gather a log for a " + word + "'s handle"));
        }
        if (s.cobble() >= cobble) return Optional.of(craftAtTable(s, facts, item, 0, sticks, Stage.DONE, "Craft a " + word + " for the End trip"));
        if (s.pickaxeTier() <= 0) {
            boolean haveTable = s.tableNearby() || s.craftingTables() > 0;
            int woodWanted = haveTable ? 6 : 12;
            if (s.woodUnits() < woodWanted) {
                return Optional.of(logs(facts, Math.max(1, (woodWanted - s.woodUnits() + 3) / 4), Stage.DONE,
                        (haveTable ? "Gather logs for a wooden pickaxe" : "Gather logs for a table and a wooden pickaxe") + ", toward a " + word));
            }
            return Optional.of(craftAtTable(s, facts, "wooden_pickaxe", 3, 2, Stage.DONE, "Craft a wooden pickaxe, toward a " + word));
        }
        return Optional.of(stone(s, facts, cobble - s.cobble(), Stage.DONE, "Mine cobblestone for a " + word));
    }

    /** The ingots a step of the End trip's Prepare spends on {@code item}; 0 for anything it spends none on (F-25c6k7b). */
    static int ironSpent(String item) {
        return switch (item) {
            case "shield" -> 1;
            case "iron_sword" -> 2;
            case "iron_boots" -> 4;
            case "iron_helmet" -> 5;
            case "iron_chestplate" -> CHESTPLATE_IRON;
            default -> 0;
        };
    }

    /**
     * Before the End trip's Prepare spends iron on {@code item}, what the furnace near it has finished taken out (F-25c6k7b).
     * {@link PortalRunSnapshot#ironIngots()} counts that iron as held, so the step looks ready and goes on to its wood and its
     * table, and the ingots stay behind: on e40c13, 18 lives after a death loaded iron 31 times and took it out 4. By
     * {@link #ironFor}'s rule, once the furnace is done, or once what is in it makes the number, not an ingot at a time; and only
     * while what it carries is short of the number, so iron in its pack is spent first. Empty for an item that takes no iron.
     * {@link PortalRunSnapshot#furnaceOutput()} counts whatever is in the slot: the caller sees that it is iron.
     */
    public static Optional<Step> smeltedFirst(PortalRunSnapshot s, String item) {
        int wanted = ironSpent(item);
        if (wanted == 0 || !s.furnaceNearby() || s.furnaceOutput() <= 0) return Optional.empty();
        if (s.ironIngots() - s.furnaceOutput() >= wanted) return Optional.empty();
        if (s.furnaceSmelting() && s.ironIngots() < wanted) return Optional.empty();
        return Optional.of(Step.of(Action.COLLECT_SMELTED, Stage.IRON, "Collect the smelted iron"));
    }

    /**
     * The next step toward a shield or an iron chestplate for the Nether trip's kit (F-25c6k7): its iron by {@link #ironFor}
     * (the furnace's iron collected, waited for, mined, fuelled, smelted), a stone pickaxe first with none that mines iron,
     * then the item made at a table.
     */
    private static Optional<Step> kitStep(PortalRunSnapshot s, WorldFacts facts, String item, int kept) {
        boolean shield = item.equals("shield");
        int iron = shield ? 1 : CHESTPLATE_IRON + kept;
        if (s.ironIngots() >= iron) {
            return Optional.of(craftAtTable(s, facts, item, shield ? SHIELD_PLANKS : 0, 0, Stage.DONE,
                    "Craft " + (shield ? "a shield" : "an iron chestplate") + " for the Nether trip"));
        }
        if (s.pickaxeTier() < 2) return toward(s, facts, "stone_pickaxe", false);
        return ironFor(s, facts, iron);
    }

    /**
     * The wood for the Nether trip's shield before its iron, while a tree stands within {@link #TREE_RANGE} (F-25c4gy), as the Iron stage
     * takes it above: with a pickaxe that mines iron and no iron yet, the shield's planks, a table's where it carries none, and with no coal
     * the one plank that smelts one iron. In thirty games 135 of 143 lives after a death went for that iron with too little wood for the
     * shield; it was then smelted far from any tree, and in 16 of the 23 that never made one they had gone back for logs. Empty with that
     * wood in hand, with iron, or with no tree so near. By day only, and its end, are the caller's.
     */
    public static Optional<Step> shieldWood(PortalRunSnapshot s, WorldFacts facts) {
        Objects.requireNonNull(s);
        Objects.requireNonNull(facts);
        if (!shieldWoodShort(s) || facts.distance(WorldFacts.Source.TREE).orElse(Integer.MAX_VALUE) > TREE_RANGE) return Optional.empty();
        return Optional.of(new Step(Action.GATHER_LOGS, "", (shieldWoodWanted(s) - s.woodUnits() + 3) / 4, Stage.DONE, "Gather logs for a shield before its iron"));
    }

    /** Whether it lacks that wood, wherever the trees are: begun, it goes on by this alone, for under a tree's own trunk no tree is in sight. */
    public static boolean shieldWoodShort(PortalRunSnapshot s) {
        return s.shields() == 0 && s.pickaxeTier() >= 2 && s.ironIngots() + s.rawIron() == 0 && s.woodUnits() < shieldWoodWanted(s);
    }

    /** The planks' worth {@link #shieldWood} asks for. */
    public static int shieldWoodWanted(PortalRunSnapshot s) {
        return SHIELD_PLANKS + (s.craftingTables() > 0 ? 0 : SPARE_TABLE_PLANKS) + (s.coal() > 0 ? 0 : 1);
    }

    /**
     * The step toward crafting {@code item}: planks and sticks first, then a reachable crafting table.
     * {@code planksNeeded} and {@code sticksNeeded} are the recipe's own wood inputs.
     */
    private static Step craftAtTable(PortalRunSnapshot s, WorldFacts facts, String item, int planksNeeded, int sticksNeeded, Stage stage) {
        return craftAtTable(s, facts, item, planksNeeded, sticksNeeded, stage, "Craft " + item.replace('_', ' '));
    }

    private static Step craftAtTable(PortalRunSnapshot s, WorldFacts facts, String item, int planksNeeded, int sticksNeeded, Stage stage, String why) {
        if (s.sticks() < sticksNeeded) {
            if (s.planks() >= 2) return Step.craft("stick", stage, "Craft sticks");
            if (s.logs() > 0) return Step.craft("planks", stage, "Craft planks");
            return logs(facts, 2, stage, "Gather logs for sticks");
        }
        if (s.planks() < planksNeeded) {
            if (s.logs() > 0) return Step.craft("planks", stage, "Craft planks");
            return logs(facts, 2, stage, "Gather logs for planks");
        }
        if (!s.tableNearby()) {
            if (s.craftingTables() > 0) return Step.of(Action.PLACE_TABLE, stage, "Place a crafting table");
            if (s.planks() >= 4) return Step.craft("crafting_table", stage, "Craft a crafting table");
            if (s.logs() > 0) return Step.craft("planks", stage, "Craft planks for a crafting table");
            return logs(facts, 1, stage, "Gather logs for a crafting table");
        }
        return Step.craft(item, stage, why);
    }
}
