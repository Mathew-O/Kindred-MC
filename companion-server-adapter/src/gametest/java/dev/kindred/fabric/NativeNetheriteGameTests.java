package dev.kindred.fabric;

import dev.kindred.core.ActionRecord;
import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.test.GameTestException;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: a GameTest: in a real test world, a player given ancient debris, gold, coal, an upgrade
 * template, a furnace, a crafting table and a smithing table is checked to smelt the debris, make a netherite
 * ingot and upgrade its enchanted diamond sword to netherite, keeping the enchantment, using up exactly those
 * materials and saying it did so.
 *
 * Technical: Netherite (E-16c): a player holding a diamond sword enchanted with Sharpness III, an upgrade
 * template, four ancient debris, four gold ingots, coal, and a furnace, a crafting table and a smithing
 * table, smelts the debris into scrap in a furnace it puts down, makes the scrap and gold into an ingot at a
 * table it puts down, puts its smithing table down and upgrades the sword: a netherite sword, its Sharpness
 * III kept, the template and the ingot spent, and it says so.
 */
public final class NativeNetheriteGameTests implements FabricGameTest {
    private static int count(net.minecraft.inventory.Inventory inventory, Item item) {
        int total = 0;
        for (int slot = 0; slot < inventory.size(); slot++) if (inventory.getStack(slot).isOf(item)) total += inventory.getStack(slot).getCount();
        return total;
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherite", tickLimit = 4500)
    public void itSmeltsDebrisMakesAnIngotAndUpgradesItsSwordKeepingItsEnchantment(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 4400);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Hal"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
                    for (int x = -2; x <= 10; x++) for (int z = -2; z <= 10; z++) {
                        world.setBlockState(o.add(x, 1, z), Blocks.STONE.getDefaultState());
                        for (int y = 2; y <= 5; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
                    }
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = o.add(4, 2, 4);
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    var sword = new ItemStack(Items.DIAMOND_SWORD);
                    sword.addEnchantment(world.getRegistryManager().get(RegistryKeys.ENCHANTMENT).getEntry(Enchantments.SHARPNESS).orElseThrow(), 3);
                    inventory.setStack(0, sword);
                    inventory.setStack(1, new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
                    inventory.setStack(2, new ItemStack(Items.ANCIENT_DEBRIS, 4));
                    inventory.setStack(3, new ItemStack(Items.GOLD_INGOT, 4));
                    inventory.setStack(4, new ItemStack(Items.COAL, 8));
                    inventory.setStack(5, new ItemStack(Items.FURNACE));
                    inventory.setStack(6, new ItemStack(Items.SMITHING_TABLE));
                    inventory.setStack(7, new ItemStack(Items.CRAFTING_TABLE));
                    inventory.setStack(8, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                })
                .createAndAdd(() -> {
                    var inventory = f.player().getInventory();
                    if (context.getWorld().getTime() % 100 == 0) {
                        KindredMod.LOGGER.info("Netherite fixture: debris {}, scrap {}, gold {}, ingots {}; {}", count(inventory, Items.ANCIENT_DEBRIS),
                                count(inventory, Items.NETHERITE_SCRAP), count(inventory, Items.GOLD_INGOT), count(inventory, Items.NETHERITE_INGOT),
                                f.runtime.nativeLastResult(f.id));
                    }
                    context.assertTrue(count(inventory, Items.NETHERITE_SWORD) == 1, "A netherite sword: " + inventory.main);
                })
                .createAndAdd(() -> {
                    var inventory = f.player().getInventory();
                    ItemStack sword = ItemStack.EMPTY;
                    for (int slot = 0; slot < 36; slot++) if (inventory.getStack(slot).isOf(Items.NETHERITE_SWORD)) sword = inventory.getStack(slot);
                    var sharpness = context.getWorld().getRegistryManager().get(RegistryKeys.ENCHANTMENT).getEntry(Enchantments.SHARPNESS).orElseThrow();
                    context.assertTrue(sword.getEnchantments().getLevel(sharpness) == 3, "Its Sharpness III kept: " + sword.getEnchantments());
                    context.assertTrue(count(inventory, Items.DIAMOND_SWORD) == 0 && count(inventory, Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE) == 0
                            && count(inventory, Items.NETHERITE_INGOT) == 0 && count(inventory, Items.ANCIENT_DEBRIS) == 0
                            && count(inventory, Items.GOLD_INGOT) == 0 && count(inventory, Items.NETHERITE_SCRAP) == 0
                            && count(inventory, Items.BREAD) == 8, "Spent as it was made, nothing else: " + inventory.main);
                    context.assertTrue(f.runtime.said(f.id).stream().anyMatch(line -> line.equals("I upgraded my diamond sword to netherite.")), "Said: " + f.runtime.said(f.id));
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    context.assertTrue(record == null || record.state() != ActionRecord.State.UNCERTAIN, "No uncertain action: " + record);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** What a case below holds and asks (F-22c125). */
    private enum Case { TABLE, FURNACE, EMPTY }

    static final int INGOT_WITHIN = 600, MADE_WITHIN = 3000, EMPTY_WATCH = 1200;

    /**
     * STAGED: 4 scrap, 4 gold, a crafting table and a diamond sword; carpet on the eight cells round it, so that its table goes
     * two off, and the player in the middle of a chunk, so that one ask of the craft spends 114 of the tick's 128 searches (a
     * neighbouring chunk's section with no table in it is searched for nothing); and two more asks of its routine, by the
     * operator's resume, on the first tick its table stands with the placement still running, as in CI run 51101708151. Asked:
     * an ingot within {@value #INGOT_WITHIN} ticks, half of the hold an empty answer sets.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "netheriteTable", tickLimit = INGOT_WITHIN + 900)
    public void itsTableAskedAboutAsItGoesDownIsStillItsOwnToCraftAt(TestContext context) {
        placedThenAsked(context, "Tabler", Case.TABLE);
    }

    /** As the table case, with 4 debris, coal and a furnace. Asked: 4 scrap in hand. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "netheriteFurnace", tickLimit = MADE_WITHIN + 900)
    public void itsFurnaceAskedAboutAsItGoesDownIsStillItsOwnToSmeltAt(TestContext context) {
        placedThenAsked(context, "Furnacer", Case.FURNACE);
    }

    /**
     * STAGED: beside a furnace with nothing in it, holding coal and nothing to smelt. Asked, over {@value #EMPTY_WATCH} ticks:
     * no coal put in it, and no smelt ended with nothing put in or taken out.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "netheriteEmpty", tickLimit = EMPTY_WATCH + 900)
    public void withNothingToSmeltItPutsNoFuelInAnEmptyFurnace(TestContext context) {
        placedThenAsked(context, "Emptier", Case.EMPTY);
    }

    private static void placedThenAsked(TestContext context, String name, Case kase) {
        int watch = kase == Case.EMPTY ? EMPTY_WATCH : kase == Case.TABLE ? INGOT_WITHIN : MADE_WITHIN;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, watch + 800);
        BlockPos[] at = new BlockPos[1];
        long[] set = {-1}, stood = {-1};
        int[] emptySmelts = {0};
        boolean[] decided = {false};
        String[] failure = {null};
        Block block = kase == Case.FURNACE ? Blocks.FURNACE : Blocks.CRAFTING_TABLE;
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos mid = context.getAbsolutePos(new BlockPos(32, 2, 32));
                    at[0] = new BlockPos((mid.getX() & ~15) + 8, mid.getY(), (mid.getZ() & ~15) + 8);
                    FixtureGround.keep(context, at[0].add(-6, -1, -6), at[0].add(6, 3, 6));
                    for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
                        world.setBlockState(at[0].add(x, -1, z), Blocks.STONE.getDefaultState());
                        for (int y = 0; y <= 3; y++) world.setBlockState(at[0].add(x, y, z), Blocks.AIR.getDefaultState());
                    }
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    player.refreshPositionAndAngles(at[0].getX() + 0.5, at[0].getY(), at[0].getZ() + 0.5, 0, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.DIAMOND_SWORD));
                    inventory.setStack(8, new ItemStack(Items.BREAD, 8));
                    if (kase != Case.EMPTY) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                        if (x != 0 || z != 0) world.setBlockState(at[0].add(x, 0, z), Blocks.WHITE_CARPET.getDefaultState());
                    }
                    switch (kase) {
                        case TABLE -> {
                            inventory.setStack(1, new ItemStack(Items.NETHERITE_SCRAP, 4));
                            inventory.setStack(2, new ItemStack(Items.GOLD_INGOT, 4));
                            inventory.setStack(3, new ItemStack(Items.CRAFTING_TABLE));
                        }
                        case FURNACE -> {
                            inventory.setStack(1, new ItemStack(Items.ANCIENT_DEBRIS, 4));
                            inventory.setStack(2, new ItemStack(Items.COAL, 8));
                            inventory.setStack(3, new ItemStack(Items.FURNACE));
                        }
                        case EMPTY -> {
                            inventory.setStack(2, new ItemStack(Items.COAL, 8));
                            world.setBlockState(at[0].add(1, 0, 0), Blocks.FURNACE.getDefaultState());
                        }
                    }
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                    set[0] = context.getTick();
                    context.runAtEveryTick(() -> {
                        if (decided[0] || f.player() == null) return;
                        var last = f.runtime.nativeLastResult(f.id);
                        if (kase == Case.EMPTY) {
                            if ("0".equals(last.get("inputCount")) && "false".equals(last.get("extracted"))) emptySmelts[0]++;
                            return;
                        }
                        if (stood[0] >= 0) return;
                        for (BlockPos p : BlockPos.iterate(at[0].add(-5, -1, -5), at[0].add(5, 3, 5))) {
                            if (!context.getWorld().getBlockState(p).isOf(block)) continue;
                            stood[0] = context.getTick();
                            // STAGED: two asks more in one tick, as the block stands and before its placement reports done.
                            for (int ask = 0; ask < 2; ask++) f.runtime.nativeLifecycle(f.source, "resume", f.id);
                            KindredMod.LOGGER.info("Netherite placed fixture ({}): {} stands at {}, asked twice more; its placement {}", kase, block, p.toShortString(), last);
                            break;
                        }
                    });
                })
                .createAndAdd(() -> {
                    if (!decided[0]) {
                        var player = f.player();
                        context.assertTrue(player != null && player.isAlive(), name + " died");
                        var inventory = player.getInventory();
                        long watched = context.getTick() - set[0];
                        Item wanted = kase == Case.TABLE ? Items.NETHERITE_INGOT : Items.NETHERITE_SCRAP;
                        int made = count(inventory, wanted), coal = count(inventory, Items.COAL);
                        boolean done = kase == Case.TABLE ? made >= 1 : kase == Case.FURNACE && made >= 4;
                        if (!done && watched < watch) throw new GameTestException("Watching: " + inventory.main);
                        decided[0] = true;
                        if (kase == Case.EMPTY) {
                            if (emptySmelts[0] > 0 || coal != 8) failure[0] = "EMPTY: a smelt with nothing in it seen on " + emptySmelts[0] + " tick(s), coal " + coal + " of 8";
                        } else if (stood[0] < 0) failure[0] = kase + ": it never put its block down";
                        else if (!done) failure[0] = kase + ": " + made + " made in " + watch + " ticks";
                        KindredMod.LOGGER.info("Netherite placed fixture ({}): {} after {} ticks; {} made, coal {}, empty smelts seen on {} tick(s); block stood at {}", kase,
                                failure[0] == null ? "passed" : "failed", watched, made, coal, emptySmelts[0], stood[0] < 0 ? "never" : stood[0] - set[0]);
                        f.runtime.stop();
                    }
                    if (failure[0] != null) throw new GameTestException(failure[0]);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
