package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * In plain terms: the obsidian a player mined, carried off by the water it poured itself, is still fetched; a drop it can't get to for other water is still let be.
 *
 * Technical: F-22c256, STAGED, every case: a stone floor under the open sky, by day, the portal goal with nine obsidian. CARRIED: a lava source in the floor, a water bucket; as its obsidian
 * is mined, the drop is set down where #1187's CI had it, five along and three across from the lava's cell, the poured water standing. As it sets
 * out for it, {@value #DIPS} times, the player is put in the cell it mined, that water over it, where it had slipped there. It passes with ten in its pack within
 * {@value #WITHIN} ticks, and fails as the drop's cell is set aside, though it may come by it later. BARRED, a guard: the same, but put there each time it sets out. It passes when the drop's cell is set aside, so that it ends. POND, a guard: the tenth lies on a block in the middle of a pond of still water, three deep and {@value #POND} to each side, and there is no lava; {@value #DIPS} times as it sets out, and each time
 * it comes within five of the drop, it is put under the pond by the near bank. It passes when the drop's cell is set aside.
 */
public final class NativeCarriedObsidianGameTests implements FabricGameTest {
    static final int WITHIN = 700, DEEP = 6, POND = 9, DIPS = 3;

    enum Scene { CARRIED, BARRED, POND;

        boolean poured() { return this != POND; }
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "carriedObsidian", tickLimit = WITHIN + 500)
    public void theObsidianItsOwnWaterCarriedOffIsFetched(TestContext context) { run(context, "Carrier", Scene.CARRIED); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "carriedBarred", tickLimit = WITHIN + 500)
    public void itsOwnWaterInItsWayEachTimeItLetsTheObsidianBeInTheEnd(TestContext context) { run(context, "Barrier", Scene.BARRED); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "carriedPond", tickLimit = WITHIN + 500)
    public void aDropAcrossOtherWaterIsStillSetAside(TestContext context) { run(context, "Ponder", Scene.POND); }

    private static void run(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WITHIN + 400);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_", " picked up", "F-22c256", " goal at");
        BlockPos o = context.getAbsolutePos(new BlockPos(36, DEEP + 1, 40)).toImmutable(), lava = o.add(3, -1, 0), island = o.add(POND + 3, 0, 0);
        long[] began = {-1};
        boolean[] carried = {false}, ashore = {true};
        int[] dips = {0};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos low = o.add(-24, -DEEP, -24), high = o.add(28, 8, 24);
                    FixtureGround.keep(context, low, high);
                    for (BlockPos p : BlockPos.iterate(low, high)) world.setBlockState(p, (p.getY() < o.getY() ? Blocks.STONE : Blocks.AIR).getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
                    if (scene.poured()) world.setBlockState(lava, Blocks.LAVA.getDefaultState());
                    else {
                        for (BlockPos p : BlockPos.iterate(island.add(-POND, -3, -POND), island.add(POND, -1, POND))) world.setBlockState(p, Blocks.WATER.getDefaultState());
                        for (int y = 1; y <= 3; y++) world.setBlockState(island.down(y), Blocks.STONE.getDefaultState());
                        var drop = new ItemEntity(world, island.getX() + 0.5, island.getY(), island.getZ() + 0.5, new ItemStack(Items.OBSIDIAN), 0, 0, 0);
                        world.spawnEntity(drop);
                    }
                    f.player().requestTeleport(o.getX() + 0.5, o.getY(), o.getZ() + 0.5); // STAGED.
                    world.setTimeOfDay(1000);
                    var inventory = f.player().getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.DIAMOND_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.IRON_SWORD));
                    inventory.setStack(2, new ItemStack(Items.OBSIDIAN, 9));
                    inventory.setStack(3, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.setStack(4, new ItemStack(Items.BREAD, 16));
                    inventory.setStack(5, new ItemStack(Items.WATER_BUCKET));
                    inventory.setStack(6, new ItemStack(Items.FLINT_AND_STEEL));
                    inventory.setStack(7, new ItemStack(Items.CRAFTING_TABLE));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(o), "On its floor"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.assertTrue(verdict[0] == null, verdict[0]); // Once it has failed, it has failed.
                    var player = f.player();
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    if (began[0] < 0) began[0] = context.getTick();
                    long ticks = context.getTick() - began[0];
                    if (scene.poured() && !carried[0]) for (var item : world.getEntitiesByClass(ItemEntity.class, new Box(lava).expand(2, 2, 2), i -> i.isAlive() && i.getStack().isOf(Items.OBSIDIAN))) {
                        // STAGED: carried off, as #1187's CI had it: past the water's end, at rest.
                        item.setPosition(lava.getX() + 5.02, lava.getY() + 1, lava.getZ() - 2.48);
                        item.setVelocity(Vec3d.ZERO);
                        carried[0] = true;
                    }
                    // STAGED: as it sets out for the drop it is in the water, its own over the cell it mined, or the pond's; once for each such walk.
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    boolean over = scene == Scene.POND && player != null && player.squaredDistanceTo(island.toCenterPos()) < 5 * 5;
                    boolean setsOut = progress.contains("Pick up obsidian");
                    if (!setsOut) ashore[0] = true;
                    if (over || setsOut && ashore[0] && (dips[0] < DIPS || scene == Scene.BARRED) && player != null && (scene == Scene.POND || carried[0])) {
                        ashore[0] = false;
                        dips[0]++;
                        BlockPos in = scene == Scene.POND ? o.add(5, -3, 0) : lava;
                        player.refreshPositionAndAngles(in.getX() + 0.5, in.getY(), in.getZ() + 0.5, player.getYaw(), player.getPitch());
                    }
                    int held = player == null ? 0 : player.getInventory().count(Items.OBSIDIAN);
                    var campaign = f.runtime.campaignForTest(f.id);
                    boolean aside = campaign != null && campaign.blocked(!scene.poured() ? island : lava.add(5, 1, -3));
                    String failure = player == null || !player.isAlive() ? "The player died"
                            : scene == Scene.CARRIED ? aside ? "The obsidian its own water carried off set aside" : held >= 10 ? carried[0] ? "" : "Staging: in its pack before it was carried off" : ticks >= WITHIN ? "The obsidian its own water carried off let be" : null
                            : aside ? "" : held >= 10 ? "Staging: the water kept it from nothing" : ticks >= WITHIN ? "Never set aside" : null;
                    if (failure == null) throw new GameTestException("Watching: " + ticks);
                    if (failure.isEmpty() && dips[0] < DIPS) failure = "Staging: in the water " + dips[0] + " times";
                    String told = scene + ": " + ticks + " ticks after its goal, obsidian " + held + ", carried off " + carried[0] + ", put in the water " + dips[0] + " times, set aside " + aside;
                    KindredMod.LOGGER.info("Carried-obsidian fixture: {}: {}", failure.isEmpty() ? "AS MEANT" : failure, told);
                    if (!failure.isEmpty()) verdict[0] = GameTestMessages.cap(failure + ": " + told + "; " + String.join("; ", lines.subList(Math.max(0, lines.size() - 8), lines.size())));
                    context.assertTrue(failure.isEmpty(), verdict[0]);
                })
                .createAndAdd(f.runtime::stop)
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
