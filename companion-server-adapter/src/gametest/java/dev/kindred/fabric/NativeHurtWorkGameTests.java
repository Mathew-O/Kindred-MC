package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms: an AI player badly hurt, with mobs it can see coming for it, does not walk back to its work among them.
 *
 * Technical: F-25c4dh10. e40c10 (main 5de0ed68) 303 Sol, at 1.8 health, armour 6, a stone sword, food 12 and nothing to
 * eat, with five or six magma cubes within 8, broke off a fight ("Badly hurt") and went straight back to "Mine nether gold
 * ore (tried elsewhere 12 times)" with a cube 4.8 off; attacked again, it died within the second. STAGED from that: a sealed
 * netherrack hall in the Nether (x -10..10, z -4..4, y 1..5); a seam of nether gold ore in its west wall (x -11, z -1..1,
 * y 1..3); five medium magma cubes beside the seam (x -9, z -2..2), their AI on and the player their target from the start. The
 * player at the middle facing west, 9 from them, at 1.8 health, iron chestplate and boots (6 points), a stone sword and an
 * iron pickaxe, food 12, saturation 0, its kit's bread carried (303 Sol carried food: with none it is sent home for food
 * first), the stronghold goal (its gold step due). Each tick it is watched for a work step (the goal's own steps and
 * follow-ups, not a survival step) under way while below 6 health with a hostile after it seen within 8 (its own eyes),
 * and for ore of the seam mined below 6 health with one seen in the last second. Controls: the same at 20 health (the seam
 * is mined), and at 1.8 with the cubes walled into a cell of their own south of the hall, out of its sight (the seam is
 * mined). Deaths are recorded, not asserted.
 */
public final class NativeHurtWorkGameTests implements FabricGameTest {
    private static final int WATCH = 1800;
    /** Ticks of work under way, badly hurt with a hostile after it seen within 8, that are going back to its work. */
    private static final int WORKED = 20;
    /** Survival and defence steps, not work: the goal's labels for them, as the campaign gives them. */
    private static final java.util.List<String> NOT_WORK = java.util.List.of("fight back", "hurt", "heal", "outmatched", "hole up",
            "take cover", "keep behind cover", "back off", "run from", "retreat", "waiting", "badly hurt", "out of its fire", "eat");

    /** Badly hurt, magma cubes in sight coming for it: its gold work waits; it does not go back to the seam among them. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hurtWorkCubes", tickLimit = 2600)
    public void badlyHurtWithCubesInSightItDoesNotGoBackToItsWorkAmongThem(TestContext context) {
        run(context, "Hurtworker", 1.8f, false);
    }

    /** Control: at full health the same scene's seam is mined, as before. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hurtWorkHealthy", tickLimit = 2600)
    public void atFullHealthItMinesTheSeamAsBefore(TestContext context) {
        run(context, "Wholeworker", 20f, false);
    }

    /** Control: badly hurt with the cubes walled out of its sight, the seam is mined, as before. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hurtWorkHidden", tickLimit = 2600)
    public void badlyHurtWithTheCubesOutOfSightItMinesTheSeamAsBefore(TestContext context) {
        run(context, "Hiddenworker", 1.8f, true);
    }

    private static void run(TestContext context, String name, float health, boolean hidden) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2300);
        BlockPos[] hall = {null};
        MagmaCubeEntity[] cubes = new MagmaCubeEntity[5];
        int[] ticks = {0}, worked = {0}, switches = {0}, oreBefore = {0}, seenTicks = {0}, lastSeen = {-100}, oreNow = {0}, minedHurt = {0};
        boolean[] lastWork = {false}, died = {false};
        StringBuilder trail = new StringBuilder();
        String[] last = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    hall[0] = hall(context, f, health, hidden);
                    ServerWorld nether = nether(context);
                    for (int i = 0; i < 5; i++) {
                        BlockPos at = hidden ? hall[0].add(-9 + i % 3, 1, 7 + i / 3) : hall[0].add(-9, 1, -2 + i);
                        cubes[i] = cube(nether, at, f.player());
                    }
                    oreBefore[0] = ore(nether, hall[0]);
                    oreNow[0] = oreBefore[0];
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ticks[0]++;
                    if (!player.isAlive() || player.getWorld().getRegistryKey() != World.NETHER) died[0] = true;
                    boolean seen = false;
                    if (!died[0]) for (var c : cubes) seen |= c != null && c.isAlive() && c.getTarget() == player && within(player, c) && player.canSee(c);
                    if (seen) {
                        seenTicks[0]++;
                        lastSeen[0] = ticks[0];
                    }
                    int ore = ore(nether(context), hall[0]);
                    if (ore < oreNow[0] && !died[0] && player.getHealth() < 6 && ticks[0] - lastSeen[0] <= 20) minedHurt[0] += oreNow[0] - ore;
                    oreNow[0] = ore;
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    boolean work = work(progress);
                    if (!died[0] && player.getHealth() < 6 && seen && work) worked[0]++;
                    if (work != lastWork[0]) {
                        if (lastWork[0]) switches[0]++;
                        lastWork[0] = work;
                    }
                    if (!progress.equals(last[0]) && trail.length() < 900) {
                        last[0] = progress;
                        trail.append(" @").append(ticks[0]).append(' ').append(progress).append(seen ? " (seen" : " (unseen")
                                .append(String.format(", %.1f)", player.getHealth())).append(';');
                    }
                    context.assertTrue(ticks[0] >= WATCH, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    ServerWorld nether = nether(context);
                    int mined = oreBefore[0] - ore(nether, hall[0]);
                    String done = "worked " + worked[0] + " ticks badly hurt with a cube after it seen within 8; seen " + seenTicks[0]
                            + " ticks; work to other switches " + switches[0] + "; seam mined " + mined + " (below 6 with a cube seen in the last second " + minedHurt[0] + "); died " + died[0] + "; its steps:" + trail;
                    KindredMod.LOGGER.info("{} hurt work (F-25c4dh10 fixture): {}", name, done);
                    if (health < 6 && !hidden) {
                        context.assertTrue(worked[0] < WORKED, "Badly hurt with cubes in sight, its work waits: " + done);
                        context.assertTrue(minedHurt[0] == 0, "The seam among the cubes not mined while badly hurt and seeing them: " + done);
                    } else {
                        context.assertTrue(mined > 0, "The seam mined, as before: " + done);
                    }
                    for (var c : cubes) if (c != null) c.discard();
                    forced(nether, hall[0], false);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** A step of the goal's own work: a stage step or a follow-up, not one of survival or defence. */
    static boolean work(String progress) {
        if (progress == null || progress.isEmpty() || progress.startsWith("Starting")) return false;
        String lower = progress.toLowerCase(java.util.Locale.ROOT);
        for (String word : NOT_WORK) if (lower.contains(": " + word) || lower.contains("- " + word)) return false;
        return true;
    }

    private static boolean within(net.minecraft.entity.player.PlayerEntity player, MobEntity mob) {
        double dx = mob.getX() - player.getX(), dz = mob.getZ() - player.getZ();
        return dx * dx + dz * dz <= 64 && Math.abs(mob.getY() - player.getY()) <= 4;
    }

    private static ServerWorld nether(TestContext context) {
        return context.getWorld().getServer().getWorld(World.NETHER);
    }

    /**
     * The hall (STAGED), in the Nether at this test's own spot: air at x -10..10, z -4..4, y 1..5 over a netherrack floor,
     * sealed in netherrack to x ±12, z ±11, y -1..7; nether gold ore in the west wall (x -11, z -1..1, y 1..3); with
     * {@code hidden} a sealed cell of its own south of the hall (x -10..-6, z 6..9, y 1..4) behind a wall, for the cubes.
     * The player at the middle facing west, at {@code health}, food 12, saturation 0, the kit's bread.
     */
    private static BlockPos hall(TestContext context, NativePaidSkillsGameTests.Fixture f, float health, boolean hidden) {
        ServerWorld nether = nether(context);
        BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
        BlockPos c = new BlockPos(o.getX() / 8, 100, o.getZ() / 8);
        forced(nether, c, true);
        nether.getEntitiesByClass(MobEntity.class, new net.minecraft.util.math.Box(c).expand(40), e -> true)
                .forEach(net.minecraft.entity.Entity::discard);
        FixtureGround.keep(context, nether, c.add(-12, -1, -11), c.add(12, 7, 11));
        for (int x = -12; x <= 12; x++) for (int z = -11; z <= 11; z++) for (int y = -1; y <= 7; y++) {
            boolean inside = Math.abs(x) <= 10 && Math.abs(z) <= 4 && y >= 1 && y <= 5
                    || hidden && x >= -10 && x <= -6 && z >= 6 && z <= 9 && y >= 1 && y <= 4;
            nether.setBlockState(c.add(x, y, z), inside ? Blocks.AIR.getDefaultState() : Blocks.NETHERRACK.getDefaultState());
        }
        for (int z = -1; z <= 1; z++) for (int y = 1; y <= 3; y++) nether.setBlockState(c.add(-11, y, z), Blocks.NETHER_GOLD_ORE.getDefaultState());
        var player = f.player();
        var inventory = player.getInventory();
        inventory.clear();
        NativeStrongholdGameTests.stockedForTheNether(player);
        inventory.setStack(1, new ItemStack(Items.IRON_PICKAXE));
        inventory.setStack(5, new ItemStack(Items.CRAFTING_TABLE));
        player.equipStack(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        player.equipStack(EquipmentSlot.LEGS, ItemStack.EMPTY);
        player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        player.setHealth(health);
        player.getHungerManager().setFoodLevel(12);
        player.getHungerManager().setSaturationLevel(0);
        player.teleport(nether, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, java.util.Set.of(), 90, 0);
        f.runtime.syncNativeDimensionAfterTransit(f.id);
        return c;
    }

    /** A medium magma cube, its AI on, the player its target from the start (STAGED). */
    private static MagmaCubeEntity cube(ServerWorld nether, BlockPos at, net.minecraft.server.network.ServerPlayerEntity player) {
        var cube = net.minecraft.entity.EntityType.MAGMA_CUBE.create(nether);
        cube.setSize(2, true);
        cube.setTarget(player);
        cube.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 270, 0);
        cube.setPersistent();
        nether.spawnEntity(cube);
        return cube;
    }

    private static void forced(ServerWorld nether, BlockPos hall, boolean forced) {
        for (int x = (hall.getX() - 28) >> 4; x <= (hall.getX() + 28) >> 4; x++)
            for (int z = (hall.getZ() - 27) >> 4; z <= (hall.getZ() + 27) >> 4; z++) nether.setChunkForced(x, z, forced);
    }

    /** The gold ore left in the west wall's seam, beside the cubes. */
    private static int ore(ServerWorld nether, BlockPos hall) {
        int n = 0;
        for (int z = -1; z <= 1; z++) for (int y = 1; y <= 3; y++) if (nether.getBlockState(hall.add(-11, y, z)).isOf(Blocks.NETHER_GOLD_ORE)) n++;
        return n;
    }
}
