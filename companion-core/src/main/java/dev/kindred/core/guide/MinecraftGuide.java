package dev.kindred.core.guide;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * In plain terms: what the game says about the things a player may need: how each crafted one is made, where
 * each gathered one comes from, and what each larger task needs in hand before it starts, such as food and
 * blocks for the Nether or a bow and arrows for the End.
 *
 * Technical: What vanilla 1.21.1 says about the needs: how each crafted one is made, where each gathered one
 * comes from, and what each larger objective needs in hand before it begins. The local planner reads it to
 * break an objective into the gathering and crafting it takes ({@link NeedsAssessment}); the strategist's
 * guide says the same in words. Pure data.
 */
public final class MinecraftGuide {
    /**
     * A recipe: {@code yield} of the result from one craft of {@code inputs} and {@code others}. {@code inputs} are needs;
     * {@code others} are the rest, by item id or tag ({@code #minecraft:planks}), which are no needs and so are the
     * adapter's to find from what the player carries (F-25c7a: the bed's three planks were left out, and a player with the
     * wool and only logs set its table down for a bed it could not make). Together they are vanilla's recipe exactly, as
     * the native guard checks against the server's own (NativeRecipeGuardGameTests). The planner breaks a need down by
     * {@code inputs} alone.
     */
    public record Recipe(Need result, int yield, Map<Need, Integer> inputs, boolean table, Map<String, Integer> others) {
        public Recipe {
            Objects.requireNonNull(result);
            if (yield < 1) throw new IllegalArgumentException("yield " + yield);
            inputs = Map.copyOf(inputs);
            others = Map.copyOf(others);
        }

        /** A recipe of needs alone. */
        public Recipe(Need result, int yield, Map<Need, Integer> inputs, boolean table) {
            this(result, yield, inputs, table, Map.of());
        }
    }

    /** Planks of any wood, as vanilla's tag names them. */
    public static final String PLANKS = dev.kindred.core.VanillaIds.PLANKS.tag();

    /** At least {@code count} of a need in hand when an objective begins, and why. */
    public record Requirement(Need need, int count, String why) { }

    private static final Map<Need, Recipe> RECIPES = ordered(Map.of(
            Need.BOW, new Recipe(Need.BOW, 1, Map.of(Need.STRING, 3, Need.STICKS, 3), true),
            Need.ARROWS, new Recipe(Need.ARROWS, 4, Map.of(Need.FLINT, 1, Need.STICKS, 1, Need.FEATHERS, 1), true),
            Need.STICKS, new Recipe(Need.STICKS, 4, Map.of(), false, Map.of(PLANKS, 2)),
            Need.SHIELD, new Recipe(Need.SHIELD, 1, Map.of(), true, Map.of(PLANKS, 6, dev.kindred.core.VanillaIds.IRON_INGOT, 1)),
            // Vanilla's sword takes a stick too, and STICKS is a need: left out of `inputs` for now (F-25c7a's evidence), as
            // putting it there would have the planner queue sticks for every iron sword.
            Need.IRON_SWORD, new Recipe(Need.IRON_SWORD, 1, Map.of(), true, Map.of(dev.kindred.core.VanillaIds.IRON_INGOT, 2)),
            Need.BED, new Recipe(Need.BED, 1, Map.of(Need.WOOL, 3), true, Map.of(PLANKS, 3)),
            // A piece of gold armour: golden boots at four ingots (F-25c6p4), a helmet at five, which guards as well as iron's.
            Need.GOLD_ARMOR, new Recipe(Need.GOLD_ARMOR, 1, Map.of(Need.GOLD, 4), true)));

    private static final Map<Need, String> SOURCES = ordered(Map.ofEntries(
            Map.entry(Need.STRING, "spiders (none to two a kill; calm in daylight) and cobwebs broken with a sword"),
            Map.entry(Need.FEATHERS, "chickens (none to two a kill)"),
            Map.entry(Need.FLINT, "gravel dug up (one in ten; gravel set down and dug again until it drops)"),
            Map.entry(Need.ARROWS, "crafted, four at a time; skeletons drop none to two"),
            Map.entry(Need.WATER_BUCKET, "an iron bucket (three ingots) filled at still water"),
            Map.entry(Need.BLOCKS, "stone dug with a pickaxe (it drops cobblestone), or netherrack"),
            Map.entry(Need.FOOD, "animals hunted: cows, pigs, sheep, chickens, rabbits"),
            Map.entry(Need.STICKS, "two planks make four"),
            Map.entry(Need.SHIELD, "six planks and an iron ingot at a crafting table"),
            Map.entry(Need.IRON_SWORD, "two iron ingots and a stick at a crafting table"),
            Map.entry(Need.BOW, "three string and three sticks at a crafting table"),
            Map.entry(Need.WOOL, "sheep: one from each kill, one to three shorn with shears"),
            Map.entry(Need.BED, "three wool of one colour and three planks at a crafting table; used, it sets where the player wakes after a death (in the Nether and the End it explodes)"),
            Map.entry(Need.GOLD_ARMOR, "four gold ingots make boots, five a helmet as good as iron's; one piece of gold worn keeps piglins from attacking (gold does not calm hoglins)"),
            Map.entry(Need.GOLD, "nether gold ore mined with any pickaxe (two to six nuggets, nine to an ingot); gold ore mined with an iron pickaxe and smelted")));

    private static final Map<Objective, List<Requirement>> REQUIREMENTS = new EnumMap<>(Map.of(
            Objective.NETHER_TRIP, List.of(
                    new Requirement(Need.FOOD, 12, "the Nether has little to eat"),
                    new Requirement(Need.BLOCKS, 48, "to bridge lava and wall off")),
            Objective.END_FIGHT, List.of(
                    new Requirement(Need.BOW, 1, "to shoot the End crystals off their pillars; they heal the dragon"),
                    new Requirement(Need.ARROWS, 32, "a few for each of the ten crystals, and for the dragon in flight"),
                    new Requirement(Need.BLOCKS, 64, "to pillar up to the two caged crystals and wall off endermen"),
                    new Requirement(Need.WATER_BUCKET, 1, "to break a fall from a pillar; endermen keep out of water"),
                    new Requirement(Need.FOOD, 16, "there is nothing to eat in the End"),
                    new Requirement(Need.BED, 1, "set down by the End portal and used, so a death in the End starts again close by"))));

    private MinecraftGuide() { }

    /** How a need is crafted, or nothing for one that is gathered. */
    public static Optional<Recipe> recipe(Need need) {
        return Optional.ofNullable(RECIPES.get(Objects.requireNonNull(need)));
    }

    /** Where a need comes from, in words. */
    public static String source(Need need) {
        return SOURCES.getOrDefault(Objects.requireNonNull(need), "");
    }

    /** What an objective needs in hand before it begins; empty for those the route's own stages provide for. */
    public static List<Requirement> requirements(Objective objective) {
        return REQUIREMENTS.getOrDefault(Objects.requireNonNull(objective), List.of());
    }

    /** A map in the needs' own order, as the enum map kept it. */
    private static <V> Map<Need, V> ordered(Map<Need, V> entries) {
        var map = new java.util.TreeMap<Need, V>(Need::compare);
        map.putAll(entries);
        return java.util.Collections.unmodifiableMap(map);
    }
}
