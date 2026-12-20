package dev.kindred.fabric;

import dev.kindred.core.Capabilities;
import dev.kindred.core.VanillaIds;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.registry.Registries;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

import java.util.ArrayList;
import java.util.Map;
import java.util.TreeSet;

/**
 * In plain terms: what the AI players believe about food and fuel (how filling each food is, how long each fuel burns) is
 * what this server's game says, and for vanilla's own items it is exactly what was written down before.
 *
 * Technical: F-38f. Not STAGED: nothing is placed; it reads the snapshot {@link KindredCapabilities} installed at the
 * server's start. Passes if (1) the snapshot is installed, (2) for every item the game itself gives the same food
 * (nutrition, saturation) and fuel time as the snapshot holds (each item's default food component; the furnace's fuel map),
 * and (3) for every vanilla item, {@link VanillaIds}' written foods and fuels agree with the snapshot: the differences are
 * listed and logged, and there must be none, so switching a reader from the written values to the server's changes
 * nothing for vanilla.
 */
public final class NativeFoodFuelFactsGameTests implements FabricGameTest {
    @GameTest(templateName = FixtureGround.FIELD, batchId = "foodFuelFacts")
    public void theFoodAndFuelFactsAreTheGamesAndVanillasAreAsWritten(TestContext context) {
        var facts = Capabilities.current();
        context.assertTrue(facts != Capabilities.vanilla(), "The server's facts are installed");
        // (2) The snapshot is the game's own.
        var live = new ArrayList<String>();
        for (var item : Registries.ITEM) {
            String id = Registries.ITEM.getId(item).toString();
            var food = item.getComponents().get(DataComponentTypes.FOOD);
            var held = facts.food(id);
            if (food == null ? held.isPresent()
                    : held.isEmpty() || held.get().nutrition() != food.nutrition() || held.get().saturation() != food.saturation()) {
                live.add(id + " food " + held + " against the game's " + (food == null ? "none" : food.nutrition() + "/" + food.saturation()));
            }
        }
        Map<net.minecraft.item.Item, Integer> fuelMap = net.minecraft.block.entity.AbstractFurnaceBlockEntity.createFuelTimeMap();
        for (var item : Registries.ITEM) {
            String id = Registries.ITEM.getId(item).toString();
            int game = fuelMap.getOrDefault(item, 0);
            if (facts.fuelTicks(id) != game) live.add(id + " fuel " + facts.fuelTicks(id) + " against the game's " + game);
        }
        // (3) Vanilla's written values against the snapshot, for every vanilla item either names.
        var differences = new ArrayList<String>();
        var foodIds = new TreeSet<String>(VanillaIds.foods().keySet());
        for (String id : facts.foods().keySet()) if (id.startsWith(VanillaIds.NAMESPACE)) foodIds.add(id);
        for (String id : foodIds) {
            var written = VanillaIds.foods().get(id);
            var installed = facts.foods().get(id);
            if (written == null || !written.equals(installed)) differences.add(id + " food written " + written + ", installed " + installed);
        }
        var fuelIds = new TreeSet<String>(VanillaIds.fuels().keySet());
        for (String id : facts.fuels().keySet()) if (id.startsWith(VanillaIds.NAMESPACE)) fuelIds.add(id);
        for (String id : fuelIds) {
            Integer written = VanillaIds.fuels().get(id), installed = facts.fuels().get(id);
            if (written == null || !written.equals(installed)) differences.add(id + " fuel written " + written + ", installed " + installed);
        }
        KindredMod.LOGGER.info("F-38f vanilla check: foods {} written, {} installed; fuels {} written, {} installed; {} differences{}; {} against the game",
                VanillaIds.foods().size(), facts.foods().size(), VanillaIds.fuels().size(), facts.fuels().size(), differences.size(),
                differences.isEmpty() ? "" : ": " + differences, live.size());
        context.assertTrue(live.isEmpty(), "The snapshot is the game's own: " + live);
        context.assertTrue(differences.isEmpty(), "Vanilla's written foods and fuels as installed: " + differences);
        context.complete();
    }
}
