package dev.kindred.fabric;

import dev.kindred.core.Capabilities;
import dev.kindred.core.VanillaIds;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.item.AxeItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.Item;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

/**
 * In plain terms: tells core what this server's game says things are (F-38): which items its tags call logs,
 * planks or saplings, and how good each tool is, so a mod's tagged log or new pickaxe is understood on sight.
 *
 * Technical: Builds a {@link Capabilities} snapshot from the server's registries and tags. Called on the server
 * thread once the server has started and again after every datapack reload, and installed whole; core reads only
 * the plain strings and numbers it holds (foods' nutrition and fuels' burn ticks among them, F-38f). For each exact {@link VanillaIds.Group} the item tag of that name is resolved (the
 * block tag where no item tag exists); tools are read from each tool item's class and material, a vanilla tool
 * keeping the tier {@link VanillaIds} gives it.
 */
final class KindredCapabilities {

    private KindredCapabilities() { }

    /** For each server wood's planks, the id of the recipe that makes them from its log; replaced whole at refresh. */
    private static volatile Map<String, String> plankRecipes = Map.of();

    /** The recipe that makes these planks from their wood's log, as this server read it, if one was found. */
    static java.util.Optional<String> plankRecipe(String planks) {
        return java.util.Optional.ofNullable(plankRecipes.get(planks));
    }

    /** Builds the snapshot from the server's current tags, tools and recipes, and installs it. Server thread only. */
    static Capabilities refresh(net.minecraft.server.MinecraftServer server) {
        var tags = tagMembers();
        Capabilities facts = Capabilities.fromServer(tags, tools(), woods(server, tags), recipes(server), foods(), fuels(),
                entityTypes(VanillaIds.BOSSES_TAG), entityTypes(VanillaIds.EXPLODES_TAG));
        Capabilities.install(facts);
        return facts;
    }

    /** Back to the vanilla facts once the server has stopped. */
    static void clear() {
        plankRecipes = Map.of();
        Capabilities.reset();
    }

    private static Map<String, Set<String>> tagMembers() {
        Map<String, Set<String>> out = new HashMap<>();
        for (VanillaIds.Group group : VanillaIds.groups()) {
            if (!group.exact()) continue;
            Identifier id = Identifier.tryParse(group.tag().substring(1));
            if (id == null) continue;
            Set<String> ids = new LinkedHashSet<>();
            var itemTag = TagKey.of(RegistryKeys.ITEM, id);
            Registries.ITEM.iterateEntries(itemTag).forEach(e -> ids.add(Registries.ITEM.getId(e.value()).toString()));
            if (ids.isEmpty()) {
                var blockTag = TagKey.of(RegistryKeys.BLOCK, id);
                Registries.BLOCK.iterateEntries(blockTag).forEach(e -> ids.add(Registries.BLOCK.getId(e.value()).toString()));
            }
            // A tag the server lacks altogether (none bound) leaves the vanilla members in place.
            if (!ids.isEmpty()) out.put(group.tag(), ids);
        }
        return out;
    }

    /** The entity types in an entity-type tag ("#c:bosses"), as this server has it bound (F-38g); none for one it lacks. */
    static Set<String> entityTypes(String tag) {
        Identifier id = Identifier.tryParse(tag.substring(1));
        if (id == null) return Set.of();
        Set<String> ids = new LinkedHashSet<>();
        Registries.ENTITY_TYPE.iterateEntries(TagKey.of(RegistryKeys.ENTITY_TYPE, id))
                .forEach(e -> ids.add(Registries.ENTITY_TYPE.getId(e.value()).toString()));
        return ids;
    }

    /** Every item with a food component by default, as its nutrition and saturation (F-38f). Server thread only. */
    static Map<String, Capabilities.Food> foods() {
        Map<String, Capabilities.Food> out = new HashMap<>();
        for (Item item : Registries.ITEM) {
            var food = item.getComponents().get(net.minecraft.component.DataComponentTypes.FOOD);
            if (food != null) out.put(Registries.ITEM.getId(item).toString(), new Capabilities.Food(food.nutrition(), food.saturation()));
        }
        return out;
    }

    /**
     * Every furnace fuel and its burn ticks, as the furnace's own fuel map gives them (F-38f): built from the item tags, so
     * read once the server's are bound, at start and after each reload. Server thread only.
     */
    static Map<String, Integer> fuels() {
        Map<String, Integer> out = new HashMap<>();
        net.minecraft.block.entity.AbstractFurnaceBlockEntity.createFuelTimeMap()
                .forEach((item, ticks) -> out.put(Registries.ITEM.getId(item).toString(), ticks));
        return out;
    }

    private static Map<String, Capabilities.Tool> tools() {
        Map<String, Capabilities.Tool> out = new HashMap<>();
        for (Item item : Registries.ITEM) {
            String kind = kind(item);
            if (kind == null || !(item instanceof ToolItem tool)) continue;
            out.put(Registries.ITEM.getId(item).toString(), new Capabilities.Tool(kind, tier(tool.getMaterial())));
        }
        return out;
    }

    /**
     * Each planks the server's #minecraft:planks holds, as a wood: the #minecraft:logs item its crafting recipe
     * takes, and the wooden stairs, slab, fence, gate, door and trapdoor its planks make, by their tags. Planks no
     * log makes are left out; Capabilities keeps vanilla's written families and drops the woods builds never used.
     */
    private static java.util.List<Capabilities.Wood> woods(net.minecraft.server.MinecraftServer server,
                                                           Map<String, Set<String>> tags) {
        Set<String> planksIds = tags.getOrDefault(VanillaIds.PLANKS.tag(), VanillaIds.PLANKS.ids());
        Set<String> logIds = tags.getOrDefault(VanillaIds.LOGS.tag(), VanillaIds.LOGS.ids());
        var registries = server.getRegistryManager();
        var recipes = server.getRecipeManager().listAllOfType(net.minecraft.recipe.RecipeType.CRAFTING);
        Map<String, String> logOf = new HashMap<>();
        Map<String, String> recipeOf = new HashMap<>();
        Map<String, Map<String, String>> parts = new HashMap<>();
        Map<TagKey<Item>, String> partTags = new java.util.LinkedHashMap<>();
        partTags.put(net.minecraft.registry.tag.ItemTags.WOODEN_STAIRS, "stairs");
        partTags.put(net.minecraft.registry.tag.ItemTags.WOODEN_SLABS, "slab");
        partTags.put(net.minecraft.registry.tag.ItemTags.WOODEN_FENCES, "fence");
        partTags.put(net.minecraft.registry.tag.ItemTags.FENCE_GATES, "fenceGate");
        partTags.put(net.minecraft.registry.tag.ItemTags.WOODEN_DOORS, "door");
        partTags.put(net.minecraft.registry.tag.ItemTags.WOODEN_TRAPDOORS, "trapdoor");
        for (var entry : recipes) {
            var result = entry.value().getResult(registries);
            if (result.isEmpty()) continue;
            String out = Registries.ITEM.getId(result.getItem()).toString();
            var inputs = new LinkedHashSet<String>();
            for (var ingredient : entry.value().getIngredients()) {
                for (var stack : ingredient.getMatchingStacks()) inputs.add(Registries.ITEM.getId(stack.getItem()).toString());
            }
            if (planksIds.contains(out)) {
                for (String in : inputs) {
                    if (logIds.contains(in) && logOf.putIfAbsent(out, in) == null) { recipeOf.put(out, entry.id().toString()); break; }
                }
                continue;
            }
            for (var tag : partTags.entrySet()) {
                if (!result.isIn(tag.getKey())) continue;
                for (String in : inputs) {
                    if (planksIds.contains(in)) parts.computeIfAbsent(in, k -> new HashMap<>()).putIfAbsent(tag.getValue(), out);
                }
            }
        }
        var woods = new java.util.ArrayList<Capabilities.Wood>();
        for (String planks : new java.util.TreeSet<>(planksIds)) {
            String log = logOf.get(planks);
            if (log == null) continue;
            var p = parts.getOrDefault(planks, Map.of());
            String name = planks.endsWith("_planks") ? planks.substring(0, planks.length() - "_planks".length()) : planks;
            woods.add(new Capabilities.Wood(name, log, planks, p.get("stairs"), p.get("slab"), p.get("fence"),
                    p.get("fenceGate"), p.get("door"), p.get("trapdoor")));
        }
        plankRecipes = Map.copyOf(recipeOf);
        return woods;
    }

    /**
     * The server's crafting and smelting recipes that make or take an item outside vanilla's namespace, as plain values:
     * each ingredient by its first matching item, counted. Core works a mod's item's worth out of these, from what it is
     * made of or what it is turned into (vanilla's items keep their written worth).
     */
    private static java.util.List<Capabilities.Recipe> recipes(net.minecraft.server.MinecraftServer server) {
        var registries = server.getRegistryManager();
        var out = new java.util.ArrayList<Capabilities.Recipe>();
        for (var entry : server.getRecipeManager().values()) {
            var recipe = entry.value();
            if (recipe.getType() != net.minecraft.recipe.RecipeType.CRAFTING && recipe.getType() != net.minecraft.recipe.RecipeType.SMELTING) continue;
            var result = recipe.getResult(registries);
            if (result.isEmpty()) continue;
            String output = Registries.ITEM.getId(result.getItem()).toString();
            Map<String, Integer> inputs = new java.util.TreeMap<>();
            boolean whole = true;
            for (var ingredient : recipe.getIngredients()) {
                if (ingredient.isEmpty()) continue;
                var stacks = ingredient.getMatchingStacks();
                if (stacks.length == 0) { whole = false; break; }
                inputs.merge(Registries.ITEM.getId(stacks[0].getItem()).toString(), 1, Integer::sum);
            }
            // Vanilla's own recipes are left out: vanilla's items keep their written worth. One that makes or takes another
            // namespace's item is kept (a mod's raw ore smelted to a vanilla ingot is worth that ingot).
            boolean foreign = !output.startsWith(VanillaIds.NAMESPACE) || inputs.keySet().stream().anyMatch(i -> !i.startsWith(VanillaIds.NAMESPACE));
            if (whole && foreign && !inputs.isEmpty()) out.add(new Capabilities.Recipe(output, result.getCount(), inputs));
        }
        return out;
    }

    private static String kind(Item item) {
        if (item instanceof PickaxeItem) return Capabilities.Tool.PICKAXE;
        if (item instanceof AxeItem) return Capabilities.Tool.AXE;
        if (item instanceof ShovelItem) return Capabilities.Tool.SHOVEL;
        if (item instanceof HoeItem) return Capabilities.Tool.HOE;
        if (item instanceof SwordItem) return Capabilities.Tool.SWORD;
        return null;
    }

    /** A material's tier by the blocks it cannot mine: the vanilla ladder, gold at 0 as in {@link VanillaIds}. */
    static int tier(ToolMaterial material) {
        TagKey<net.minecraft.block.Block> cannot = material.getInverseTag();
        if (cannot.equals(BlockTags.INCORRECT_FOR_NETHERITE_TOOL)) return 5;
        if (cannot.equals(BlockTags.INCORRECT_FOR_DIAMOND_TOOL)) return 4;
        if (cannot.equals(BlockTags.INCORRECT_FOR_IRON_TOOL)) return 3;
        if (cannot.equals(BlockTags.INCORRECT_FOR_STONE_TOOL)) return 2;
        if (cannot.equals(BlockTags.INCORRECT_FOR_GOLD_TOOL)) return 0;
        return 1;
    }
}
