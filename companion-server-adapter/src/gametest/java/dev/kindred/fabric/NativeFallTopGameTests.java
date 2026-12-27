package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** F-25c4eo: afloat where the walk to dry ground is refused, it gets out all the same. Every scene here is STAGED. */
public final class NativeFallTopGameTests implements FabricGameTest {
    private static final int R = 9, FAR = 18;

    /**
     * STAGED as e40c13's 606 Sol stood at 280, 12, -8 for 228 minutes: afloat in the top cell but one of a one-block fall
     * down the rock wall of an open shaft, a spring in the wall at its head, rock over it; dry ground 15 below beside the
     * fall, the fall going on 5 more. Out on dry ground, unhurt, within 600 ticks.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "fallTopDeep", tickLimit = 1200)
    public void atTheTopOfADeepFallItGoesDownToDryGround(TestContext context) {
        run(context, "Deep", 20, 600, true, (world, o) -> fall(world, o, 20, 5));
    }

    /** STAGED as e40c13's 707 Kindred stood at -7, 61, 34, 53 and 38 minutes: the same, the dry ground 2 below. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "fallTopLow", tickLimit = 1000)
    public void atTheTopOfALowFallItGoesDownToDryGround(TestContext context) {
        run(context, "Low", 4, 400, true, (world, o) -> fall(world, o, 4, 2));
    }

    /**
     * STAGED: afloat in a well walled all round, the only dry ground its search finds up the far end of a flooded bend
     * 6 down, 14 along and 6 up, too long for one breath, so every walk there is refused. No pickaxe, 8 cobblestone. Out
     * on dry ground, unhurt, within 1,800 ticks: a block to stand on, and a step dug out of the wall by hand.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "fallTopWell", tickLimit = 2400)
    public void whereNoWalkGetsItOutItStandsOnABlockAndDigsOut(TestContext context) {
        run(context, "Well", 6, 1800, false, (world, o) -> well(world, o, Blocks.STONE));
    }

    /**
     * STAGED: the same well with walls of obsidian and nothing to put down: no way out at all. It waits with its head out,
     * its breath full and unhurt, on one step for at least 600 ticks, taking no more than 12 steps in all until then, and
     * asks for a walk again once the hold is over, within 3,200 ticks.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "fallTopShut", tickLimit = 3800)
    public void withNoWayOutAtAllItWaitsWithItsHeadOutAndLooksAgain(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 700);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        int[] n = new int[3]; // ticks watched, ticks on the waiting step, steps before it
        String[] last = {""};
        begin(context, f, o, 6, false, false, (world, at) -> well(world, at, Blocks.OBSIDIAN))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    context.assertTrue(player != null && !player.isDead() && player.getHealth() >= 20, "Hurt or gone");
                    var bots = f.runtime.panelBots(Actor.console());
                    String step = bots.isEmpty() ? "" : bots.getFirst().goalProgress();
                    n[0]++;
                    boolean waits = step.contains(PortalRunCampaign.AFLOAT_LABEL);
                    if (waits) {
                        n[1]++;
                        context.assertTrue(player.getAir() >= 200, "Its head under as it waits, air " + player.getAir());
                    } else if (n[1] == 0 && !step.equals(last[0])) n[2]++;
                    last[0] = step;
                    context.assertTrue(n[2] <= 12, n[2] + " steps before it waits: " + step);
                    context.assertTrue(n[0] <= 3200, "Waited " + n[1] + " ticks of " + n[0] + ", " + n[2] + " steps before; now " + step);
                    context.assertTrue(n[1] >= 600 && step.contains(PortalRunCampaign.WALK_OUT_LABEL), "Not looking again yet");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("F-25c4eo Shut: waited {} ticks, looked again at {}, {} steps before", n[1], n[0], n[2]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * STAGED: the obsidian well again, a stone sword in its bag, and once it waits a drowned let in at the well's foot, after it.
     * It hits the drowned within 100 ticks and is alive 600 ticks after it came.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "fallTopDrowned", tickLimit = 3200)
    public void waitingAfloatItFightsTheDrownedThatComesForIt(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 700);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        var mob = new net.minecraft.entity.mob.DrownedEntity[1];
        int[] n = {0, 0, -1}; // ticks watched, ticks since the drowned came, when it was first hit
        begin(context, f, o, 6, false, false, (world, at) -> well(world, at, Blocks.OBSIDIAN))
                .createAndAdd(() -> f.player().getInventory().setStack(0, new ItemStack(Items.STONE_SWORD)))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(6000);
                    var player = f.player();
                    context.assertTrue(player != null && !player.isDead(), "It died " + n[1] + " ticks after the drowned came, first hit at " + n[2]);
                    var bots = f.runtime.panelBots(Actor.console());
                    String step = bots.isEmpty() ? "" : bots.getFirst().goalProgress();
                    n[0]++;
                    // Main has no such wait: there the drowned comes at 900.
                    if (mob[0] == null) {
                        context.assertTrue(step.contains(PortalRunCampaign.AFLOAT_LABEL) || n[0] >= 900, "Not waiting yet: " + step);
                        mob[0] = net.minecraft.entity.EntityType.DROWNED.create(world);
                        mob[0].refreshPositionAndAngles(o.getX() + 0.5, o.getY() + 2, o.getZ() + 0.5, 0, 0);
                        mob[0].setPersistent();
                        world.spawnEntity(mob[0]);
                        mob[0].setTarget(player);
                    }
                    n[1]++;
                    if (n[2] < 0 && mob[0].getAttacker() == player) n[2] = n[1];
                    context.assertTrue(n[2] >= 0 || n[1] <= 100, "The drowned not hit in 100 ticks: " + step + ", health " + player.getHealth());
                    context.assertTrue(n[2] >= 0 && n[1] >= 600, "Watching: " + step);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("F-25c4eo Drowned: hit after {} ticks, alive at {}, health {}, the drowned {}", n[2], n[1], f.player().getHealth(),
                            mob[0].isAlive() ? "alive" : "dead");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * STAGED, for the two changes together (F-25c4eo with F-25c4et): the well in stone, nothing to put down and no pickaxe,
     * with an alcove of water beside it a block under its top, rock over that. Once its walks are held and it digs its step out
     * by hand, it is put in the alcove, its head under rock, as a current would carry it. Its head out within 260 ticks, its
     * breath never under 60, and alive at 600: to the air beside it, not digging on under the rock because its walks are held.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "fallTopSunk", tickLimit = 3200)
    public void itsWalksHeldAndItsHeadUnderRockItGoesToAirFirst(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 700);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        int[] n = {0, -1, -1, 300}; // ticks watched, ticks since it was put under, when its head came out, least air
        StringBuilder seen = new StringBuilder();
        begin(context, f, o, 6, false, false, (world, at) -> {
            well(world, at, Blocks.STONE);
            for (int y = 4; y <= 5; y++) world.setBlockState(at.add(0, y, 1), Blocks.WATER.getDefaultState());
        })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    context.assertTrue(player != null && !player.isDead(), "It drowned: " + seen);
                    var bots = f.runtime.panelBots(Actor.console());
                    String step = bots.isEmpty() ? "" : bots.getFirst().goalProgress();
                    n[0]++;
                    if (n[1] < 0) {
                        context.assertTrue(step.contains("Climb out of the water: clear"), "Not digging yet: " + step);
                        player.refreshPositionAndAngles(o.getX() + 0.5, o.getY() + 4, o.getZ() + 1.5, 0, 0);
                        player.setVelocity(Vec3d.ZERO);
                        player.setAir(player.getMaxAir());
                        n[1] = 0;
                        context.assertTrue(false, "Put under the rock");
                    }
                    n[1]++;
                    n[3] = Math.min(n[3], player.getAir());
                    if (n[1] % 30 == 1) seen.append(n[1]).append(": ").append(step).append(" @ ").append(player.getBlockPos().subtract(o).toShortString()).append(" air ").append(player.getAir()).append("; ");
                    if (n[2] < 0 && n[1] > 5 && !player.isSubmergedInWater()) n[2] = n[1];
                    context.assertTrue(n[3] >= 60, "Down to " + n[3] + " air: " + seen);
                    context.assertTrue(n[2] >= 0 || n[1] <= 260, "Its head still under after 260 ticks: " + seen);
                    context.assertTrue(n[2] >= 0 && n[1] >= 600, "Watching");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("F-25c4eo Sunk: head out after {} ticks, least air {}", n[2], n[3]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * STAGED as CI SPEED's kept world 707 has it at -14, 62, 62, by its table: the foot of a fall eight high, two cells of
     * falling water with solid floor under one of them, and beside it a dry way two high, its lintel level with the water over
     * the player's head. Set at the foot, it is on dry ground, unhurt, within 120 ticks: through the way at its floor's level,
     * not floated up against the lintel.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "fallFoot", tickLimit = 1000)
    public void atAFallsFootItGoesOutByTheLowWayBesideIt(TestContext context) {
        run(context, "Foot", 0, 120, true, NativeFallTopGameTests::foot);
    }

    /** STAGED: the same foot, with 60 ticks of breath left as its walk is under way. On dry ground, unhurt, within 120 ticks. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "fallFootShort", tickLimit = 1000)
    public void atAFallsFootWithLittleBreathItGoesOutByTheLowWay(TestContext context) {
        run(context, "FootShort", 0, 120, true, NativeFallTopGameTests::foot);
    }

    /** The foot at {@code o}: x and z by the table's -14 and 62, a fall down x 0 at z 1, and one from three up at z 0. */
    private static void foot(ServerWorld world, BlockPos o) {
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) for (int y = -4; y <= 14; y++) world.setBlockState(o.add(x, y, z), Blocks.STONE.getDefaultState());
        for (int y = 0; y <= 8; y++) world.setBlockState(o.add(0, y, 1), Blocks.AIR.getDefaultState());
        for (int y = 0; y <= 3; y++) world.setBlockState(o.add(0, y, 0), Blocks.AIR.getDefaultState());
        for (int z = 0; z <= 1; z++) for (int y = -1; y <= 1; y++) world.setBlockState(o.add(1, y, z), Blocks.AIR.getDefaultState());
        for (int x = 0; x <= 1; x++) for (int y = 0; y <= 1; y++) for (int z = -5; z <= -1; z++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
        world.setBlockState(o.add(1, -1, -1), Blocks.AIR.getDefaultState());
        world.setBlockState(o.add(0, 8, 1), Blocks.WATER.getDefaultState());
        world.setBlockState(o.add(0, 3, 0), Blocks.WATER.getDefaultState());
    }

    private interface Scene { void build(ServerWorld world, BlockPos o); }

    /** A shaft open to the west of a rock wall, the fall down the wall at {@code o}, dry ground from {@code ledge} up west of it. */
    private static void fall(ServerWorld world, BlockPos o, int top, int ledge) {
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) for (int y = -3; y <= top + 6; y++) {
            boolean column = x == 0 && z == 0 && y >= 0 && y <= top + 1;
            boolean open = x <= 0 && x >= -6 && Math.abs(z) <= 3 && y >= ledge && y <= top + 1 && !(x == 0 && z == 0);
            world.setBlockState(o.add(x, y, z), (column || open ? Blocks.AIR : Blocks.STONE).getDefaultState());
        }
        world.setBlockState(o.add(1, top + 1, 0), Blocks.WATER.getDefaultState());
    }

    /** A well of still water one block wide with air over it, and from its foot a flooded bend up to a dry pocket. */
    private static void well(ServerWorld world, BlockPos o, Block wall) {
        for (int x = -3; x <= FAR; x++) for (int z = -3; z <= 3; z++) for (int y = -3; y <= 14; y++) {
            boolean water = z == 0 && (x == 0 || x == 14) && y >= 0 && y <= 6 || z == 0 && x > 0 && x < 14 && (y == 0 || y == 1);
            boolean air = z == 0 && (x == 0 && y > 6 && y <= 10 || x >= 14 && x <= 16 && (y == 7 || y == 8));
            world.setBlockState(o.add(x, y, z), (water ? Blocks.WATER : air ? Blocks.AIR : wall).getDefaultState());
        }
    }

    /** The scene built and the player afloat in it, unhurt and with a full breath, its goal begun. */
    private static net.minecraft.test.TimedTaskRunner begin(TestContext context, NativePaidSkillsGameTests.Fixture f, BlockPos o, int top,
            boolean pickaxe, boolean blocks, Scene scene) {
        return context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Floater"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, o.add(-R, -3, -R), o.add(FAR, 26, R));
                    FixtureGround.simulated(context, o.add(-R, -3, -R), o.add(FAR, -3, R));
                    scene.build(context.getWorld(), o);
                    context.getWorld().setTimeOfDay(6000);
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    context.assertTrue(!world.getFluidState(o).isEmpty(), "The fall not down yet");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY() + top, o.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    if (blocks) inventory.setStack(0, new ItemStack(Items.COBBLESTONE, 8));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 8));
                    if (pickaxe) inventory.setStack(2, new ItemStack(Items.STONE_PICKAXE));
                    player.setHealth(20);
                    player.setAir(player.getMaxAir());
                    player.getHungerManager().setFoodLevel(20);
                    player.fallDistance = 0;
                })
                .createAndAdd(() -> context.assertTrue(PlayerRuntime.inDeepWater(f.player()) && (top == 0 || !f.player().isOnGround()), "Afloat"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted"));
    }

    private void run(TestContext context, String name, int top, int limit, boolean pickaxe, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 700);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        int[] watched = new int[1];
        float[] least = {20, 300};
        StringBuilder seen = new StringBuilder();
        begin(context, f, o, top, pickaxe, true, scene)
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    context.assertTrue(player != null && !player.isDead(), "The player died or is gone; " + seen);
                    if (watched[0] == 0 && name.equals("FootShort")) player.setAir(60);
                    least[0] = Math.min(least[0], player.getHealth());
                    least[1] = Math.min(least[1], player.getAir());
                    var bots = f.runtime.panelBots(Actor.console());
                    if (watched[0]++ % 40 == 0) seen.append(watched[0]).append(": ").append(bots.isEmpty() ? "" : bots.getFirst().goalProgress()).append(" @ ")
                            .append(player.getBlockPos().subtract(o).toShortString()).append(" air ").append(player.getAir()).append("; ");
                    context.assertTrue(least[0] >= 20, "Hurt on its way out, " + least[0] + " health: " + seen);
                    context.assertTrue(watched[0] <= limit, "Still in the water after " + limit + " ticks: " + seen);
                    context.assertTrue(player.isOnGround() && !player.isTouchingWater() && player.getWorld().getFluidState(player.getBlockPos()).isEmpty(), "In the water");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("F-25c4eo {}: out after {} ticks at {}, least air {}", name, watched[0],
                            f.player().getBlockPos().subtract(o).toShortString(), least[1]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
