package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;

/** Room made in a full pack for what a craft makes, whatever fills it (F-25c4dn1). */
public final class NativeRoomForCraftGameTests implements FabricGameTest {
    private static final int WATCH = 1200;
    /** Sol's pack at its spell of tick 148,900 on e40c12r's 404, slot by slot, from the game's own replay. */
    private static final String[] SOLS = {
            "flowering_azalea 1", "bamboo 61", "cobbled_deepslate 9", "water_bucket 1", "lava_bucket 1", "clay_ball 64",
            "clay_ball 64", "jungle_log 5", "cobblestone 5", "stick 28", "oak_sapling 10", "flint 18",
            "iron_ingot 1", "clay_ball 64", "clay_ball 64", "clay_ball 64", "clay_ball 64", "moss_block 8",
            "clay_ball 64", "gravel 8", "clay_ball 64", "clay_ball 64", "clay_ball 64", "arrow 2",
            "clay_ball 64", "cobbled_deepslate 2", "clay_ball 64", "furnace 1", "lapis_lazuli 18", "clay_ball 64",
            "clay_ball 64", "clay_ball 64", "clay_ball 64", "coal 1", "clay_ball 64", "jungle_planks 5"};

    /**
     * In plain terms: with its pack full of clay and the wood for a crafting table in hand, a player throws some of the clay
     * down and makes the table, rather than standing about for want of a slot.
     *
     * Technical: F-25c4dn1, e40c12r's 404 Sol: 36 slots of 36, 17 of them full of clay balls, five planks and five logs; six
     * spells of "Make room for crafting table: no task". STAGED: that pack, given once its goal has been under way 60 ticks, on a bare field by day, the End goal. Passes once a
     * table has been made in {@value #WATCH} ticks, with a stack of clay still held and nothing else of the pack thrown away but
     * what was junk before (stone kept to sixteen).
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "roomForCraftClay", tickLimit = WATCH + 200)
    public void withItsPackFullOfClayItMakesRoomForItsTable(TestContext context) {
        run(context, "Clayer", SOLS, true);
    }

    /**
     * In plain terms: with 36 different things in its pack and no more than a stack of any, a player throws none of them away.
     *
     * Technical: F-25c4dn1's guard. Nothing over a stack and nothing on the junk list; planks for a table in hand. Passes when
     * after {@value #WATCH} ticks all is still held but the wood it may craft with.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "roomForCraftVaried", tickLimit = WATCH + 200)
    public void withNoMoreThanAStackOfAnythingItThrowsNothingAway(TestContext context) {
        run(context, "Varied", varied("clay_ball 64", "iron_ingot 64"), false);
    }

    /**
     * In plain terms: with a stack and a part of one of the same thing, a player throws the part down, not the same number out
     * of the full stack, so that a slot is free.
     *
     * Technical: F-25c4dn1, the lead's case. 64 and 36 clay balls and 34 single stacks of nothing it throws. A rule that took
     * what is over a stack from the first slot threw 36 of the 64: no slot free, and nothing left over a stack. Passes once a
     * table has been made with a stack of clay still held.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "roomForCraftPart", tickLimit = WATCH + 200)
    public void withAStackAndAPartOfOneThingItThrowsThePart(TestContext context) {
        run(context, "Parter", varied("clay_ball 64", "clay_ball 36"), true);
    }

    /**
     * In plain terms: with stacks of iron, gold, coal and redstone filling its pack, a player throws none of them away.
     *
     * Technical: F-25c4dn1's other guard, at the lead's word. Three stacks of each and no more than a stack of the rest; passes
     * when after {@value #WATCH} ticks every one is still held.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "roomForCraftValuable", tickLimit = WATCH + 200)
    public void withStacksOfOreAndCoalItThrowsNoneAway(TestContext context) {
        String[] pack = varied("clay_ball 64", "flint 1");
        String[] ores = {"raw_gold", "gold_ingot", "coal", "redstone"};
        for (int i = 0; i < 12; i++) pack[i] = ores[i % 4] + " 64";
        run(context, "Miser", pack, false);
    }

    /** 34 single stacks of what it neither throws nor crafts with, wood for a table and a sword among them, and these two. */
    private static String[] varied(String one, String other) {
        String[] pack = new String[36];
        String[] colours = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};
        for (int i = 0; i < 16; i++) pack[i] = colours[i] + "_terracotta 64";
        for (int i = 0; i < 14; i++) pack[16 + i] = colours[i] + "_dye 64";
        // Sol's own wood: with planks alone it went for logs and never came to want room.
        pack[30] = "jungle_log 5";
        pack[31] = "stick 28";
        pack[32] = one;
        pack[33] = other;
        pack[34] = "jungle_planks 5";
        pack[35] = "stone_sword 1";
        return pack;
    }

    private static void run(TestContext context, String name, String[] pack, boolean made) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 100);
        int[] ticks = new int[1];
        boolean[] table = new boolean[1], asked = new boolean[1];
        Map<Item, Integer> before = new HashMap<>();
        StringBuilder trace = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = context.getAbsolutePos(new BlockPos(40, 6, 40)).toImmutable();
                    FixtureGround.keep(context, o.add(-12, -4, -12), o.add(12, 6, 12));
                    for (BlockPos p : BlockPos.iterate(o.add(-12, -4, -12), o.add(12, 6, 12))) {
                        int y = p.getY() - o.getY();
                        world.setBlockState(p, (y >= 0 ? Blocks.AIR : y == -1 ? Blocks.GRASS_BLOCK : Blocks.STONE).getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
                    }
                    var player = f.player();
                    world.setTimeOfDay(1000);
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.getInventory().clear();
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                // Its goal under way first, so that it knows what its tasks ahead want: Sol had had it for hours. Filled before
                // its first look, a pack's two arrows went as junk, and there was the slot.
                .createAndAdd(() -> context.assertTrue(ticks[0]++ >= 60, "Under way"))
                .createAndAdd(() -> {
                    ticks[0] = 0;
                    var player = f.player();
                    player.getInventory().clear();
                    for (int i = 0; i < pack.length; i++) {
                        String[] of = pack[i].split(" ");
                        Item item = Registries.ITEM.get(Identifier.ofVanilla(of[0]));
                        context.assertTrue(item != Items.AIR, "Known: " + of[0]);
                        player.getInventory().setStack(i, new ItemStack(item, Integer.parseInt(of[1])));
                        before.merge(item, Integer.parseInt(of[1]), Integer::sum);
                    }
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Not by the watch's end: a table made " + table[0] + "; " + trace);
                    table[0] |= player.getInventory().count(Items.CRAFTING_TABLE) > 0;
                    // A guard is one only where room was wanted and none made: its goal then waits, the console naming the step.
                    asked[0] |= f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains("waiting for a feasible step");
                    if (ticks[0]++ % 200 == 0) trace.append(ticks[0] - 1).append(": ").append(f.runtime.panelBots(Actor.console()).getFirst().goalProgress()).append("; ");
                    context.assertTrue(made ? table[0] : ticks[0] >= WATCH, "A crafting table made in " + WATCH + " ticks; " + trace);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("ROOMFOR {} a table made {} in {} ticks, waiting {}", name, table[0], ticks[0], asked[0]);
                    context.assertTrue(made || asked[0], "Room wanted for its table; " + trace);
                    var inventory = f.player().getInventory();
                    for (var had : before.entrySet()) {
                        var stack = new ItemStack(had.getKey());
                        boolean wood = stack.isIn(net.minecraft.registry.tag.ItemTags.PLANKS) || stack.isIn(net.minecraft.registry.tag.ItemTags.LOGS) || stack.isOf(Items.STICK);
                        boolean junk = stack.isIn(net.minecraft.registry.tag.ItemTags.STONE_TOOL_MATERIALS) || stack.isOf(Items.ARROW) || stack.isOf(Items.GRAVEL);
                        if (wood || junk) continue;
                        int kept = made ? Math.min(had.getValue(), 64) : had.getValue(), now = inventory.count(had.getKey());
                        context.assertTrue(now >= kept, "Still held: " + kept + " of " + Registries.ITEM.getId(had.getKey()).getPath() + ", now " + now);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
