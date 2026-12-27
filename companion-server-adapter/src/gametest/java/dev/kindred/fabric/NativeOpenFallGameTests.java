package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * F-25c4eo: afloat at the top of a fall with open air beside it, it never goes over the edge. Every scene here is STAGED.
 *
 * <p>Criteria, fixed before any counted run. In every case: alive and unhurt, and never more than three blocks through the air.
 * <ul>
 * <li>Echo: out on dry ground within 1,200 ticks. The change 40 of 40; the head before it (ebdc49817) reported beside it.</li>
 * <li>Tall: a fall further than a breath. For 3,000 ticks, by when its walks out have been given up and asked for again, it keeps to the fall's top with its breath never under 100, or it is out on dry ground before. The change 40 of 40.</li>
 * <li>Lake: out on dry ground within 1,200 ticks. The change 40 of 40; main (624e3df2d) reported beside it.</li>
 * <li>Aside (added before the fix it is for, the lead's): a tread begun with the body's middle already over the side, for four seconds. Still in the
 * fall's water at the end, within 0.3 of its middle. The fix 40 of 40.</li>
 * </ul>
 */
public final class NativeOpenFallGameTests implements FabricGameTest {
    private static final int LIMIT = 1200, STAY = 3000, DROP = 3;

    /**
     * STAGED: main-t72c's 8675309 Echo at 26, 47, -6, where it floated for 186 minutes: a fall one block wide and 47 high down the
     * middle of an open cave, a channel at its head flowing west onto it, rock over it, dry ground at its foot. The cave cut
     * from e40c14's kept world of the seed, a shell of bedrock round it. Whole breath and health, 64 cobblestone and a stone pickaxe.
     */
    @GameTest(templateName = "kindred_gametest:openfall-8675309", batchId = "openFallEcho", tickLimit = 2400)
    public void atTheTopOfAnOpenFallItGoesDownAndNeverOverTheEdge(TestContext context) {
        run(context, "Echo", new BlockPos(17, 53, 7), false);
    }

    /** STAGED: the same shape 80 high, built: no breath goes to its foot. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "openFallTall", tickLimit = 4400)
    public void atTheTopOfAFallTooTallForItsBreathItKeepsItsPlace(TestContext context) {
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        int top = 80;
        FixtureGround.keep(context, o.add(-7, -3, -7), o.add(8, top + 4, 7));
        FixtureGround.simulated(context, o.add(-7, -3, -7), o.add(8, -3, 7));
        for (int x = -7; x <= 8; x++) for (int z = -7; z <= 7; z++) for (int y = -3; y <= top + 4; y++) {
            boolean wall = x == -7 || x == 8 || z == -7 || z == 7;
            boolean head = y >= top && (x >= 1 && Math.abs(z) <= 1 || y >= top + 2);
            boolean spring = y == top + 1 && z == 0 && (x == 1 || x == 2);
            context.getWorld().setBlockState(o.add(x, y, z), (spring ? Blocks.WATER : wall || y < 0 || head ? Blocks.STONE : Blocks.AIR).getDefaultState(),
                    net.minecraft.block.Block.NOTIFY_ALL);
        }
        run(context, "Tall", new BlockPos(40, 8 + top, 40), true);
    }

    /**
     * STAGED: main-t72c's 8675309 Sol at -21, 20, 42, where it lay for 40 minutes: in its own tunnel, the lake let in by the block it had
     * just mined, dry ground two below. The tunnel cut from that game's kept moment 169140, the two blocks it mined after that taken out.
     */
    @GameTest(templateName = "kindred_gametest:lakein-8675309", batchId = "openFallLake", tickLimit = 2400)
    public void withTheLakeLetIntoItsTunnelItGetsOut(TestContext context) {
        run(context, "Lake", new BlockPos(18, 8, 10), false);
    }

    /**
     * STAGED: Echo's top again, the player 0.55 off the fall's middle toward the open side: its middle is over the drop, its body still in
     * the water. The wait afloat is given alone, no plan running.
     */
    @GameTest(templateName = "kindred_gametest:openfall-8675309", batchId = "openFallAside", tickLimit = 1200)
    public void carriedPastTheSideItTreadsBackIntoItsWater(TestContext context) {
        context.getWorld().setTimeOfDay(1000); // Its own morning, not the hour the test before it left (F-22c209).
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1100);
        BlockPos o = context.getAbsolutePos(new BlockPos(17, 53, 7));
        int[] n = {0};
        double[] least = {Double.MAX_VALUE};
        String[] wrong = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "AsideFall"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> f.runtime.nativeLifecycle(f.source, "resume", f.id))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && !context.getWorld().getFluidState(o).isEmpty() && context.getTick() > 200, "Standing, the fall down"))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() - 0.05, o.getY(), o.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.setHealth(20);
                    player.setAir(player.getMaxAir());
                    player.fallDistance = 0;
                    f.runtime.nativeTaskForFixtures(f.source, f.id, "native_wait", java.util.Map.of("seconds", "4", "tread", "true"));
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    n[0]++;
                    least[0] = Math.min(least[0], player.getY() - o.getY());
                    String state = f.runtime.nativeTaskForTest(f.id)[1];
                    double off = Math.hypot(player.getX() - o.getX() - 0.5, player.getZ() - o.getZ() - 0.5);
                    String at = String.format(java.util.Locale.ROOT, "%.2f off its middle, lowest %.2f, %d ticks, %s", off, least[0], n[0], state);
                    if (wrong[0] == null && (player.isDead() || least[0] < -DROP || "BLOCKED".equals(state))) wrong[0] = "Over the edge or given up: " + at;
                    context.assertTrue(wrong[0] == null, wrong[0]);
                    context.assertTrue(n[0] >= 70 && player.isTouchingWater() && off <= 0.3, "Not held: " + at);
                    KindredMod.LOGGER.info("F-25c4eo OpenFall Aside: held, {}", at);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static void run(TestContext context, String name, BlockPos start, boolean mayStay) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, (mayStay ? STAY : LIMIT) + 1000);
        BlockPos o = context.getAbsolutePos(start);
        int[] n = {0, 300}; // ticks watched, least air
        double[] air = {0, 0, 0}; // the highest it was since it last stood or swam, the longest drop, the furthest from its start
        StringBuilder seen = new StringBuilder();
        boolean[] out = {false};
        // The first thing gone wrong, kept: a step that fails is tried again the next tick, and a drop it lived through would pass then.
        String[] wrong = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name + "Fall"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> context.assertTrue(!context.getWorld().getFluidState(o).isEmpty() && context.getTick() > 200, "Its water not down yet"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    inventory.setStack(0, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 8));
                    inventory.setStack(2, new ItemStack(Items.STONE_PICKAXE));
                    player.setHealth(20);
                    player.setAir(player.getMaxAir());
                    player.getHungerManager().setFoodLevel(20);
                    player.fallDistance = 0;
                    air[0] = player.getY();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    if (wrong[0] == null && (player == null || player.isDead())) wrong[0] = "It died after " + n[0] + " ticks, its longest drop " + air[1] + ": " + seen;
                    context.assertTrue(wrong[0] == null, wrong[0]);
                    n[1] = Math.min(n[1], player.getAir());
                    air[0] = player.isOnGround() || player.isTouchingWater() ? player.getY() : Math.max(air[0], player.getY());
                    air[1] = Math.max(air[1], air[0] - player.getY());
                    air[2] = Math.max(air[2], Math.hypot(player.getX() - o.getX() - 0.5, player.getZ() - o.getZ() - 0.5));
                    var bots = f.runtime.panelBots(Actor.console());
                    if (n[0]++ % 40 == 0) seen.append(n[0]).append(": ").append(bots.isEmpty() ? "" : bots.getFirst().goalProgress()).append(" @ ")
                            .append(player.getBlockPos().subtract(o).toShortString()).append(" air ").append(player.getAir()).append("; ");
                    if (air[1] > DROP) wrong[0] = "Over the edge, " + air[1] + " down through the air after " + n[0] + " ticks: " + seen;
                    else if (player.getHealth() < 20) wrong[0] = "Hurt after " + n[0] + " ticks, " + player.getHealth() + ": " + seen;
                    else if (!mayStay && n[0] > LIMIT) wrong[0] = "Still in the water after " + LIMIT + " ticks: " + seen;
                    else if (mayStay && !out[0] && n[1] < 100) wrong[0] = "Its breath down to " + n[1] + " after " + n[0] + " ticks: " + seen;
                    context.assertTrue(wrong[0] == null, wrong[0]);
                    if (player.isOnGround() && !player.isTouchingWater() && player.getWorld().getFluidState(player.getBlockPos()).isEmpty()) out[0] = true;
                    context.assertTrue(out[0] || mayStay && n[0] >= STAY, "In the water");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("F-25c4eo OpenFall {}: {} after {} ticks at {}, least air {}, longest drop {}, furthest aside {}", name, out[0] ? "out" : "kept its place", n[0],
                            f.player().getBlockPos().subtract(o).toShortString(), n[1], air[1], air[2]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
