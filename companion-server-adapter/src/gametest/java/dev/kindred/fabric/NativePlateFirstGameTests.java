package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/**
 * In plain terms: after a death an AI player makes its iron chestplate before it spends iron on a helmet or boots, and never
 * makes a second pair of boots (F-25c4he).
 *
 * Technical: F-25c4he, STAGED on {@link NativeTripKitGameTests}' respawn scene: its lit portal, its own table on the plot, the
 * stronghold goal; killed with nothing held, respawned on the plot, then given its pack: an iron sword, a shield, two stone
 * pickaxes, a crafting table, a furnace, coal, food, blocks, four logs and four iron ingots. The other four iron as ore set in
 * sight on the plot before the death, so it knows them. The criteria are in F-25c4he's evidence, committed before any counted run.
 * <ul>
 *   <li>PLATE: met when an iron chestplate is made before any iron helmet or boots, within {@value #WATCH} ticks. Main is to make
 *   boots and no chestplate at least 7 of 10; the change 40 of 40.</li>
 *   <li>WORN: as PLATE with an iron chestplate worn and no food in its pack (the plot has no animals), so the trip's food holds
 *   it at the gate while it has the iron; with its kit whole and food in hand it goes through at once and makes no piece (the
 *   first staging, on the base, before any count). Its four ingots make one pair on main as on the change, so once it holds
 *   its first pair it is handed four more (STAGED, the lead's read of 2026-12-27). Met when it made its first pair and never
 *   holds more than one, worn or carried, within {@value #WATCH} ticks. Main is to make the second pair at least 7 of 10; the
 *   change 40 of 40.</li>
 * </ul>
 */
public final class NativePlateFirstGameTests implements FabricGameTest {
    static final int WATCH = 8_000;
    /** The four iron ore, on the plot's floor, in sight. */
    private static final List<BlockPos> ORE = List.of(new BlockPos(0, 2, 5), new BlockPos(0, 2, 6), new BlockPos(1, 2, 6), new BlockPos(0, 3, 6));

    enum Scene { PLATE, WORN }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "plateFirst", tickLimit = WATCH + 1_600)
    public void afterADeathItsIronGoesIntoTheChestplateBeforeBoots(TestContext context) { run(context, "Platefirst", Scene.PLATE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "plateWorn", tickLimit = WATCH + 1_600)
    public void withItsChestplateOnItMakesOnePairOfBootsAtMost(TestContext context) { run(context, "Plateworn", Scene.WORN); }

    /** Pieces held, worn or carried: the inventory's count covers its armour slots too, so a worn piece is not counted twice. */
    private static int count(ServerPlayerEntity player, Item item) {
        return player.getInventory().count(item);
    }

    private static void stage(ServerPlayerEntity player, Scene scene) {
        var inventory = player.getInventory();
        inventory.clear();
        ItemStack[] kit = {new ItemStack(Items.IRON_SWORD), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_PICKAXE), scene == Scene.WORN ? ItemStack.EMPTY : new ItemStack(Items.COOKED_BEEF, 12),
                new ItemStack(Items.COBBLESTONE, 56), new ItemStack(Items.OAK_LOG, 4), new ItemStack(Items.SHIELD), new ItemStack(Items.CRAFTING_TABLE),
                new ItemStack(Items.FURNACE), new ItemStack(Items.COAL, 8), new ItemStack(Items.IRON_INGOT, 4)};
        for (int slot = 0; slot < kit.length; slot++) inventory.setStack(slot, kit[slot]);
        if (scene == Scene.WORN) player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
    }

    private static void run(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 900);
        int[] ticks = {0}, plate = {-1}, piece = {-1}, boots = {0}, helmets = {0}, held = {0}, handed = {-1};
        String[] last = {""}, firstPiece = {""}, said = {null}, told = {null};
        ServerPlayerEntity[] dead = new ServerPlayerEntity[1];
        StringBuilder trail = new StringBuilder();
        List<String> lines = new java.util.concurrent.CopyOnWriteArrayList<>();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("plateFirst" + name, null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith("F-25c4he: " + name + " ")) lines.add("@" + ticks[0] + " " + line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    NativeStrongholdGameTests.litPortal(context);
                    world.setBlockState(context.getAbsolutePos(new BlockPos(7, 2, 6)), Blocks.CRAFTING_TABLE.getDefaultState());
                    for (BlockPos at : ORE) world.setBlockState(context.getAbsolutePos(at), Blocks.IRON_ORE.getDefaultState());
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    player.setSpawnPoint(world.getRegistryKey(), stand, 180, true, false);
                    player.getInventory().clear();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).placedWorkstation(context.getAbsolutePos(new BlockPos(7, 2, 6)));
                })
                // A look at the plot before the death: its portal, its table and the ore in its memory.
                .createAndAdd(() -> context.assertTrue(++ticks[0] >= 20, "Twenty ticks before the death"))
                .createAndAdd(() -> {
                    dead[0] = f.player();
                    dead[0].getInventory().clear();
                    dead[0].kill();
                    context.assertFalse(dead[0].isAlive(), "Killed");
                })
                .createAndAdd(() -> {
                    ticks[0] = 0;
                    var fresh = f.player();
                    context.assertTrue(fresh != null && fresh != dead[0] && fresh.isAlive(), "Respawned as a fresh body");
                    stage(fresh, scene);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(1000);
                    int t = ticks[0]++;
                    var bots = f.runtime.panelBots(dev.kindred.core.Actor.console());
                    String progress = bots.isEmpty() ? last[0] : bots.getFirst().goalProgress();
                    if (!progress.equals(last[0]) && trail.length() < 1_600) {
                        last[0] = progress;
                        trail.append(" @").append(t).append(' ').append(progress).append(';');
                    }
                    if (player != null) {
                        int b = count(player, Items.IRON_BOOTS), h = count(player, Items.IRON_HELMET);
                        int c = count(player, Items.IRON_CHESTPLATE);
                        if (piece[0] < 0 && (b > 0 || h > 0)) {
                            piece[0] = t;
                            firstPiece[0] = b > 0 ? "boots" : "a helmet";
                        }
                        boots[0] = Math.max(boots[0], b);
                        // WORN: its first pair held, four more ingots handed (STAGED), so a second pair is in its reach.
                        if (scene == Scene.WORN && handed[0] < 0 && b >= 1) {
                            handed[0] = t;
                            player.getInventory().insertStack(new ItemStack(Items.IRON_INGOT, 4));
                        }
                        helmets[0] = Math.max(helmets[0], h);
                        if (scene == Scene.PLATE && plate[0] < 0 && c > 0) plate[0] = t;
                        held[0] = player.getInventory().count(Items.IRON_INGOT) + player.getInventory().count(Items.RAW_IRON);
                        if (!player.isAlive() || player.getServerWorld() != context.getWorld()) said[0] = (player.isAlive() ? "out of the Overworld" : "dead") + " at " + t;
                    }
                    boolean done = scene == Scene.PLATE ? plate[0] >= 0 : boots[0] > 1;
                    context.assertTrue(said[0] != null || done || t >= WATCH, "Watching: " + t);
                })
                .createAndAdd(() -> {
                    // Tried again after its verdict (F-22c181): that verdict, kept.
                    if (told[0] != null) {
                        context.assertTrue(false, told[0]);
                        return;
                    }
                    String summary = String.format(java.util.Locale.ROOT, "%s: a chestplate at %d, its first helmet or boots at %d (%s), most pairs of boots held %d, helmets %d, iron left %d, four more handed at %d%s; its lines %s; its steps:%s",
                            scene, plate[0], piece[0], firstPiece[0].isEmpty() ? "none" : firstPiece[0], boots[0], helmets[0], held[0], handed[0], said[0] == null ? "" : "; " + said[0], lines, trail);
                    KindredMod.LOGGER.info("Plate first fixture {}: {}", name, GameTestMessages.cap(summary));
                    // Checked before its runtime is stopped: a failure leaves the stop to the harness, once. NativeTripKitGameTests checks
                    // after its own stop, and its failures read as the harness's second stop (a RejectedExecutionException).
                    boolean met = scene == Scene.PLATE ? plate[0] >= 0 && (piece[0] < 0 || piece[0] > plate[0]) : handed[0] >= 0 && boots[0] <= 1;
                    if (!met) {
                        told[0] = (scene == Scene.PLATE ? "F-25c4he PLATE: its chestplate before any helmet or boots: " : "F-25c4he WORN: its first pair, then no second: ")
                                + GameTestMessages.cap(summary);
                        context.assertTrue(false, told[0]);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
