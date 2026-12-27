package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Map;
import java.util.Set;

/**
 * In plain terms: in the Nether, high over lava, an AI player with a water bucket keeps crouched as it bridges, as water would not save it there.
 *
 * Technical: F-25c6n23. {@code native_bridge} takes a drop it does not see the bottom of for safe with a water bucket in the hotbar, in the Nether too,
 * and crouched only at each edge: two players slipped off so, into lava some {@value #DEEP} down. STAGED: {@value #GAP} blocks between two pads
 * in a sealed shaft, the player set on the first with cobblestone and a water bucket in its hotbar.
 * <ul>
 * <li>Boils: in the Nether, lava {@value #DEEP} down. Across, crouched on every tick of the run but one.</li>
 * <li>Pours, the guard: in the Overworld, stone {@value #DEEP} down. Across, crouched for under half of it, as before.</li>
 * </ul>
 * Each says its ticks and how many of them it was crouched.
 */
public final class BridgeSidesTrial implements FabricGameTest {
    private static final int GAP = 12, DEEP = 37;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "bsideSided", tickLimit = 3000)
    public void sided(TestContext context) { run(context, "Sided", true, true, false); }
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "bsideUnsided", tickLimit = 3000)
    public void unsided(TestContext context) { run(context, "Unsided", true, false, false); }
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "bsideGhastsided", tickLimit = 3000)
    public void ghastsided(TestContext context) { run(context, "Ghastsided", true, true, true); }
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "bsideGhastbare", tickLimit = 3000)
    public void ghastbare(TestContext context) { run(context, "Ghastbare", true, false, true); }

    private static void run(TestContext context, String name, boolean nether, boolean sides, boolean ghast) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] o = {null};
        String[] before = {""}, task = {null}, state = {null};
        int[] ticks = {0}, crouched = {0}, balls = {0}, hits = {0}, n = {0}, again = {0};
        net.minecraft.entity.mob.GhastEntity[] gh = {null};
        var known = new java.util.HashSet<Integer>();
        Vec3d[] end = {null};
        boolean[] said = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld home = context.getWorld(), world = nether ? home.getServer().getWorld(World.NETHER) : home;
                    BlockPos at = player.getBlockPos();
                    o[0] = nether ? NativeFortressWalkGameTests.standFor(at).withY(90) : at.up(DEEP + 6);
                    BlockPos origin = o[0];
                    FixtureGround.keep(context, world, origin.add(-5, -DEEP - 2, ghast ? -34 : -4), origin.add(GAP + 6, ghast ? 14 : 5, ghast ? 34 : 4));
                    course(world, origin, nether, true, ghast);
                    if (nether) FixtureGround.whenDone(context, () -> course(world, origin, true, false, ghast));
                    player.teleport(world, origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    player.setHealth(player.getMaxHealth());
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.COBBLESTONE, sides ? 64 : GAP + 4));
                    player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.getHungerManager().setFoodLevel(20);
                    player.getInventory().setStack(2, new ItemStack(Items.WATER_BUCKET));
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(o[0]), "On the pad: " + f.player().getPos()))
                .createAndAdd(() -> {
                    before[0] = f.runtime.nativeTaskForTest(f.id)[0];
                    context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_bridge", Map.of("x", String.valueOf(o[0].getX()), "y", String.valueOf(o[0].getY()),
                            "z", String.valueOf(o[0].getZ()), "dir", "east", "n", String.valueOf(GAP), "slot", "0")) == 1, "The bridge taken up");
                    if (ghast) {
                        var g = net.minecraft.entity.EntityType.GHAST.create(f.player().getServerWorld());
                        g.refreshPositionAndAngles(o[0].getX() + GAP / 2.0, o[0].getY() + 4, o[0].getZ() + 25, 180, 0);
                        g.setPersistent();
                        f.player().getServerWorld().spawnEntity(g);
                        g.setTarget(f.player());
                        gh[0] = g;
                    }
                })
                .createAndAdd(() -> {
                    if (state[0] == null) {
                        var player = f.player();
                        String[] now = f.runtime.nativeTaskForTest(f.id);
                        if (gh[0] != null) {
                            gh[0].setTarget(player);
                            n[0]++;
                            // Kept 25 off to the side, as one that drifts there: free, it flew off behind the wall of the stage.
                            for (var b : player.getServerWorld().getEntitiesByClass(net.minecraft.entity.projectile.FireballEntity.class, player.getBoundingBox().expand(40), e -> true)) if (known.add(b.getId())) balls[0]++;
                            if (player.hurtTime == player.maxHurtTime && player.maxHurtTime > 0) hits[0]++;
                            if (n[0] % 60 == 1) KindredMod.LOGGER.info("Ghast ({}): {} off, sees {}, alive {}, shots {}", name, Math.round(gh[0].distanceTo(player)), gh[0].canSee(player), gh[0].isAlive(), balls[0]);
                        }
                        if (task[0] == null && !now[0].isEmpty() && !now[0].equals(before[0])) task[0] = now[0];
                        boolean over = task[0] != null && (now[0].isEmpty() || task[0].equals(now[0])) && Set.of("COMPLETED", "BLOCKED", "CANCELLED").contains(now[1]);
                        // Counted from its first step off the pad's middle to its last block in, stood on and still.
                        double along = player.getX() - o[0].getX();
                        boolean still = player.getVelocity().horizontalLengthSquared() < 1e-6;
                        if (!over && along >= 0.55 && !(along > GAP - 0.5 && still)) {
                            ticks[0]++;
                            if (player.isSneaking()) crouched[0]++;
                        }
                        boolean fell = player.getY() < o[0].getY() - 2;
                        // Whatever ended it, still up there: taken up again from where it stands until it is across, as its campaign would.
                        int done = SupportLevel.standsIn(player).getX() - o[0].getX();
                        boolean idle = !Set.of("RUNNING", "PAUSING", "PAUSED", "COMPLETING").contains(now[1]);
                        over = done >= GAP && idle && player.isOnGround();
                        if (task[0] != null && idle && !over && !fell && player.isAlive() && player.isOnGround() && done >= 0
                                && f.runtime.nativeTaskForFixtures(f.source, f.id, "native_bridge", Map.of("x", String.valueOf(o[0].getX() + done), "y", String.valueOf(o[0].getY()),
                                "z", String.valueOf(o[0].getZ()), "dir", "east", "n", String.valueOf(GAP - done), "slot", "0")) == 1) again[0]++;
                        if (over || fell || !player.isAlive()) {
                            state[0] = fell ? "FELL" : now[1];
                            end[0] = player.getPos();
                        }
                    }
                    context.assertTrue(state[0] != null, "Bridging: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    boolean across = !"FELL".equals(state[0]) && f.player() != null && f.player().isAlive() && end[0].x - o[0].getX() > GAP - 0.5;
                    String told = String.format(java.util.Locale.ROOT, "%s, %d ticks for %d blocks, crouched %d, upright %d", across ? "across" : state[0] + " at " + (end[0].x - o[0].getX()),
                            ticks[0], GAP, crouched[0], ticks[0] - crouched[0]);
                    if (!said[0]) {
                        said[0] = true;
                        KindredMod.LOGGER.info("Bridge boils ({}): {}; shots {}, hits {}, taken up again {}, health {}", name, told, balls[0], hits[0], again[0], f.player() == null ? 0 : f.player().getHealth());
                        if (gh[0] != null) gh[0].discard();
                    }
                    
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The pads and the shaft between them, sealed in bedrock; with {@code build} false its chunks are let go. */
    private static void course(ServerWorld world, BlockPos o, boolean lava, boolean build, boolean wide) {
        int w = wide ? 34 : 4, up = wide ? 14 : 5;
        // Only in the Nether: in the Overworld they are the plot's, and let go of here the next test never began.
        if (lava) for (int x = (o.getX() - 5) >> 4; x <= (o.getX() + GAP + 6) >> 4; x++) for (int z = (o.getZ() - w) >> 4; z <= (o.getZ() + w) >> 4; z++) world.setChunkForced(x, z, build);
        if (!build) return;
        for (int x = -5; x <= GAP + 6; x++) for (int y = -DEEP - 2; y <= up; y++) for (int z = -w; z <= w; z++) {
            boolean shell = x == -5 || x == GAP + 6 || y == -DEEP - 2 || y == up || Math.abs(z) == w;
            boolean pad = y == -1 && Math.abs(z) <= 1 && (x >= -3 && x <= 0 || x >= GAP + 1 && x <= GAP + 4);
            BlockState state = shell ? Blocks.BEDROCK.getDefaultState() : y == -DEEP - 1 ? (lava ? Blocks.LAVA : Blocks.STONE).getDefaultState()
                    : pad ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState();
            world.setBlockState(o.add(x, y, z), state, Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        }
    }
}
