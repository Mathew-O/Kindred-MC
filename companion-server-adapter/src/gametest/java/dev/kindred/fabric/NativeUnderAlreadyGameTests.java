package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Its head under already and its breath too short for the way out (F-25c4fw), as 505 Sol was in the corpus. Every scene here is STAGED: solid
 * stone, a flooded shaft and passage, the pool and dry bank at its end, the air it is given, the bag.
 */
public final class NativeUnderAlreadyGameTests implements FabricGameTest {
    /** NO AIR LEFT: under rock, its air gone, its health whole, the way out down, along and up out of sight. Out and alive. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underNoAir", tickLimit = 900)
    public void withItsAirGoneItTakesTheWayThereIs(TestContext context) {
        run(context, "Gasper", new Scene(5, false, false, false), List.of(new BlockPos(0, 0, 0)), 0, 400, true);
    }

    /** AIR BEHIND: it has just been in a pocket's air, three blocks back, and the way on is twenty. Back to that air. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underAirBehind", tickLimit = 900)
    public void withAirItHasBeenInBehindItGoesBackToThat(TestContext context) {
        run(context, "Backer", new Scene(20, true, false, false), List.of(new BlockPos(0, 1, 0), new BlockPos(0, 0, 0), new BlockPos(0, -1, 0), new BlockPos(0, -2, 0)), 60, 300, false);
    }

    /** HEAD OUT: in the pocket, its head in air, the same way on. It stays, as ever. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underHeadOut", tickLimit = 900)
    public void withItsHeadInAirAWayFurtherThanItsBreathIsRefusedAsEver(TestContext context) {
        run(context, "Stayer", new Scene(20, true, false, false), List.of(new BlockPos(0, 1, 0)), 300, 500, false);
    }

    /** AIR UNSEEN: as the first, with a pocket of air nearer than its way out, behind rock and off its way. It keeps to its own way. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underUnseen", tickLimit = 900)
    public void nearerAirBehindRockThatItHasNotSeenItDoesNotGoFor(TestContext context) {
        run(context, "Honester", new Scene(5, false, true, false), List.of(new BlockPos(0, 0, 0)), 0, 400, true);
    }

    /** AIR TOO FAR BACK: the air it has been in 35 blocks behind, its breath gone, the way out on by the same passage ten more. On, and out alive. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underTooFarBack", tickLimit = 900)
    public void withTheAirItHasBeenInTooFarBackToLiveToItGoesOn(TestContext context) {
        run(context, "Farther", new Scene(40, true, false, false), in(30), 0, 400, true);
    }

    /** AIR JUST IN REACH: that air 20 blocks behind, its breath gone, the way on forty more and no air seen on it. Back in its last air, alive. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underJustInReach", tickLimit = 900)
    public void withTheAirItHasBeenInJustNearEnoughToLiveToItGoesBack(TestContext context) {
        run(context, "Nearer", new Scene(55, true, false, false), in(15), 0, 400, false);
    }

    /**
     * BREATH RUNS DOWN: walking on under water with breath enough for its way, twelve blocks from its last air its breath is cut to 100 ticks
     * and the air at the far end, out of its sight, is shut. Its breath alone does not bring it back; its health does. Back in its last air, alive.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underRunsDown", tickLimit = 900)
    public void walkingOnWithItsBreathRunDownItTurnsBackToAirItLivesTo(TestContext context) {
        run(context, "Waner", new Scene(11, true, false, false), in(2), 300, 400, false, 7, 100, false);
    }

    /**
     * SEEN ONCE, TOO FAR: the air at the far end is one it remembers having seen (put in its memory here). Walking on to that by itself in the level
     * passage, eight blocks from its last air and fourteen from that, its breath is cut to 60 ticks. Back in its last air, little the worse.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underSeenTooFar", tickLimit = 900)
    public void toAirItRemembersFartherThanItsBreathAndThanItsLastItDoesNotGoOn(TestContext context) {
        run(context, "Weigher", new Scene(11, true, false, false), in(2), 300, 200, false, 3, 60, true);
    }

    /** NEARER AHEAD: the same, twelve blocks from its last air and seven from the one it remembers, its breath cut to 60. On, and out. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underNearerAhead", tickLimit = 900)
    public void toAirItRemembersNearerThanItsLastItGoesOn(TestContext context) {
        run(context, "Nigher", new Scene(8, true, false, false), in(2), 300, 200, true, 7, 60, true);
    }

    /**
     * SEEN ONCE: STAGED on 505 Sol's own ground, in the pocket of air it came back to each time: the way out goes nine down and round a bend. It
     * turns back for want of air in sight, sees that air as it rises, and goes by that way the next time: its head out beyond the bend within 1,500
     * ticks, alive. Before, it turned back at the same place again and again.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "underSeenOnce", tickLimit = 2200)
    public void airItSawAsItTurnedBackItGoesToTheNextTime(TestContext context) {
        var ground = new NativePoolGameTests.Ground("f29e-505-sol-pool", 0, 46, -65, 33, 17, 33);
        BlockPos pocket = new BlockPos(21, 56, -52);
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2100);
        BlockPos[] shift = new BlockPos[1];
        int[] n = {0, 300};
        String[] fault = {null};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Riser"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos p = f.player().getBlockPos();
                    shift[0] = new BlockPos((p.getX() >> 4 << 4) + 4000 - ground.x0(), 0, (p.getZ() >> 4 << 4) - ground.z0());
                    NativePoolGameTests.lay(context, ground, shift[0]);
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    var bag = player.getInventory();
                    bag.clear();
                    bag.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    bag.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    bag.setStack(2, new ItemStack(Items.STONE_SWORD));
                    bag.setStack(3, new ItemStack(Items.OAK_LOG, 6));
                    bag.setStack(4, new ItemStack(Items.STICK, 51));
                    bag.setStack(5, new ItemStack(Items.COBBLESTONE, 64));
                    bag.setStack(6, new ItemStack(Items.PORKCHOP, 2));
                    bag.setStack(7, new ItemStack(Items.CRAFTING_TABLE));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    BlockPos to = pocket.add(shift[0]);
                    player.refreshPositionAndAngles(to.getX() + 0.5, to.getY() + 0.2, to.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    if (fault[0] == null && (player == null || player.isDead())) fault[0] = "Drowned after " + n[0] + " ticks; ";
                    context.assertTrue(fault[0] == null, fault[0] + seen);
                    BlockPos at = player.getBlockPos().subtract(shift[0]);
                    if (n[0]++ % 40 == 0) seen.append(n[0]).append(": ").append(at.toShortString()).append(" air ").append(player.getAir()).append("; ");
                    n[1] = Math.min(n[1], player.getAir());
                    if (n[0] > 1500) fault[0] = "Not beyond the bend in 1,500 ticks; ";
                    context.assertTrue(fault[0] == null, fault[0] + seen);
                    context.assertTrue(!player.isSubmergedInWater() && at.getZ() >= -47, "Its head out beyond the bend");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("UNDER Riser: out beyond the bend after {} ticks, least air {}, health {}", n[0], n[1], f.player().getHealth());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** From the pocket over the shaft down and {@code along} blocks into the passage. */
    private static List<BlockPos> in(int along) {
        var way = new java.util.ArrayList<BlockPos>();
        for (int y = 1; y >= -4; y--) way.add(new BlockPos(0, y, 0));
        for (int x = 1; x <= along; x++) way.add(new BlockPos(x, -4, 0));
        return way;
    }

    /** AIR ON THE WAY: none known as it begins, the way out ten along; a pocket beside the passage comes in sight on it. Up into that. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underOnTheWay", tickLimit = 900)
    public void airItComesToSeeOnItsWayItTakes(TestContext context) {
        run(context, "Spotter", new Scene(10, false, false, true), List.of(new BlockPos(0, 0, 0)), 0, 400, false);
    }

    /**
     * SEEN, THEN NOT: as AIR ON THE WAY; once it swims for the pocket it has come to see, a block is set into its line of sight, not into its way. It
     * keeps to that air, and does not take up again the walk it stopped for it.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underSeenThenNot", tickLimit = 900)
    public void airOutOfSightAgainItStillSwimsFor(TestContext context) {
        glimpse(context, "Blinker", false);
    }

    /** SEEN, THEN SHUT: the same, and the pocket is shut with stone, sight and way. It gives that air up and is out at the far end by its own way, alive. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underSeenThenShut", tickLimit = 1100)
    public void airItNoLongerGetsNearerToItGivesUp(TestContext context) {
        glimpse(context, "Yielder", true);
    }

    private static void glimpse(TestContext context, String name, boolean shut) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, shut ? 1000 : 800);
        Scene scene = new Scene(10, false, false, true);
        BlockPos o = context.getAbsolutePos(new BlockPos(11, 14, 24)).toImmutable();
        int[] n = {0, -1, 0}; // Ticks, when it first swam for the pocket, times the stopped walk was planned again after that.
        String[] fault = {null}, last = {""};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, o.add(-10, -8, -6), o.add(scene.length + 12, 8, 6));
                    build(context.getWorld(), o, scene);
                    var player = f.player();
                    var bag = player.getInventory();
                    bag.clear();
                    bag.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    bag.setStack(1, new ItemStack(Items.PORKCHOP, 4));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    put(player, o);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    player.setAir(0);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (fault[0] == null && (player == null || player.isDead())) fault[0] = "Drowned after " + n[0] + " ticks; ";
                    context.assertTrue(fault[0] == null, fault[0] + seen);
                    BlockPos at = player.getBlockPos().subtract(o);
                    var bots = f.runtime.panelBots(dev.kindred.core.Actor.console());
                    String plan = bots.isEmpty() ? "" : bots.getFirst().goalProgress();
                    if (n[0]++ % 20 == 0 || !plan.equals(last[0])) seen.append(n[0]).append(": ").append(at.toShortString()).append(" air ").append(player.getAir()).append(" health ")
                            .append(Math.round(player.getHealth())).append(" ").append(plan).append("; ");
                    boolean under = player.isSubmergedInWater();
                    if (n[1] < 0 && under && at.getX() >= 1 && plan.contains("up for air")) {
                        n[1] = n[0];
                        var stone = Blocks.STONE.getDefaultState();
                        if (shut) for (BlockPos p : BlockPos.iterate(o.add(5, -4, 1), o.add(8, 0, 1))) context.getWorld().setBlockState(p, stone);
                        else for (BlockPos p : BlockPos.iterate(o.add(5, -4, 1), o.add(5, 0, 1))) context.getWorld().setBlockState(p, stone);
                    } else if (n[1] >= 0 && under && plan.contains("to dry ground") && !last[0].contains("to dry ground")) n[2]++;
                    last[0] = plan;
                    if (!shut && n[2] > 0) fault[0] = "The walk it had stopped begun again; ";
                    if (n[0] > (shut ? 600 : 300)) fault[0] = "Its head not out in time; ";
                    context.assertTrue(fault[0] == null, fault[0] + seen);
                    context.assertTrue(n[1] >= 0 && !under && at.getX() > (shut ? scene.length : 3), "Its head out: " + seen);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("UNDER {}: swam for air it saw at {}, head out after {} ticks at {}, health {}, the stopped walk planned again {} times", name, n[1], n[0],
                            f.player().getBlockPos().subtract(o).toShortString(), f.player().getHealth(), n[2]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * How long the passage is; whether a pocket of air is over the shaft; whether one is behind the rock on the other side; whether
     * one is over the passage beside its sixth block, seen from in it as it passes.
     */
    private record Scene(int length, boolean pocket, boolean behindRock, boolean onTheWay) { }

    /** Put along {@code way}, a cell a tick, then {@code air} left. {@code through}: out by the pool within {@code within} ticks; else in or back at the pocket. */
    private static void run(TestContext context, String name, Scene scene, List<BlockPos> way, int air, int within, boolean through) {
        run(context, name, scene, way, air, within, through, 0, 0, false);
    }

    /** As that; with {@code cutAt} over 0, once it has walked so far along the passage by itself {@code left} ticks of air are left it, and the far end's air is
     * shut; where it {@code remembers} that air it is left open. */
    private static void run(TestContext context, String name, Scene scene, List<BlockPos> way, int air, int within, boolean through, int cutAt, int left, boolean remembers) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 800);
        BlockPos o = context.getAbsolutePos(new BlockPos(11, 14, 24)).toImmutable();
        int[] n = {0, 0, 0}; // Ticks, the way put along, ticks with its head out at the end.
        String[] fault = {null};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, o.add(-10, -8, -6), o.add(scene.length + 12, 8, 6));
                    build(context.getWorld(), o, scene);
                    var player = f.player();
                    var bag = player.getInventory();
                    bag.clear();
                    bag.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    bag.setStack(1, new ItemStack(Items.PORKCHOP, 4));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    put(player, o.add(way.getFirst()));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (n[1] < way.size()) {
                        put(player, o.add(way.get(n[1]++)));
                        player.setAir(300);
                    }
                    context.assertTrue(n[1] >= way.size(), "Put along its way");
                    // What it began as it was put along is over: a swim back begun near its air is not the one asked about.
                    f.runtime.interruptForFixtures(f.id, "Put along its way");
                    player.setAir(air);
                })
                .createAndAdd(() -> {
                    if (cutAt == 0) return;
                    var player = f.player();
                    BlockPos at = player.getBlockPos().subtract(o);
                    context.assertTrue(player.isSubmergedInWater() && at.getX() >= cutAt, "Walking on by itself: at " + at.toShortString() + ", air " + player.getAir());
                    if (remembers) {
                        var body = f.runtime.nativeBodyForTest(f.id);
                        body.turnedBack(o.add(scene.length + 1, 1, 0), player.getBlockPos());
                        body.seesItsEnd();
                        body.swumUnder(0); // It was not turning.
                    } else for (BlockPos over : BlockPos.iterate(o.add(scene.length + 1, 2, -1), o.add(scene.length + 9, 8, 1))) context.getWorld().setBlockState(over, Blocks.STONE.getDefaultState());
                    player.setAir(left);
                    KindredMod.LOGGER.info("UNDER {}: its breath cut to {} at {}", name, left, at.toShortString());
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (fault[0] == null && (player == null || player.isDead())) fault[0] = "Drowned after " + n[0] + " ticks; ";
                    context.assertTrue(player != null && !player.isDead(), fault[0] + seen);
                    BlockPos at = player.getBlockPos().subtract(o);
                    if (n[0]++ % 20 == 0) seen.append(n[0]).append(": ").append(at.toShortString()).append(" air ").append(player.getAir()).append(" health ")
                            .append(Math.round(player.getHealth())).append("; ");
                    boolean out = !player.isSubmergedInWater();
                    // Dead and made again elsewhere, or in the water where it should not be; dug out over the scene is neither.
                    if (fault[0] == null && player.getServerWorld() == context.getWorld() && at.getSquaredDistance(BlockPos.ORIGIN) > 60 * 60) fault[0] = "Drowned after " + n[0] + " ticks; ";
                    if (fault[0] == null && player.isTouchingWater() && at.getX() < -1) fault[0] = "Behind the rock, to air it had not seen; ";
                    if (fault[0] == null && !through && player.isTouchingWater() && at.getX() > (scene.onTheWay ? 9 : Math.max(cutAt, way.getLast().getX()) + 3)) fault[0] = "On by the long way; ";
                    context.assertTrue(fault[0] == null, fault[0] + seen);
                    if (through) context.assertTrue(out && at.getX() > scene.length, "Its head out at the far end: " + seen);
                    else {
                        // In the pocket meant, not a hole it dug itself.
                        boolean there = scene.onTheWay ? at.getX() >= 4 && at.getX() <= 9 : at.getX() == 0;
                        if (out && there) n[2]++;
                        // On the way: that air taken before the far end's is all; its breath back, it swims on, as it should.
                        context.assertTrue(n[0] >= within || scene.onTheWay && n[2] >= 20, "Watching");
                        context.assertTrue(n[2] >= 20 && player.getHealth() >= (remembers ? 14 : air == 0 || cutAt > 0 ? 1 : 10), "Its head out in the pocket, " + n[2] + " ticks of it: " + seen);
                    }
                    context.assertTrue(n[0] <= within + 5, "Out, but only after " + n[0] + " ticks: " + seen);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("UNDER {}: after {} ticks, health {}, at {}", name, n[0], f.player().getHealth(), f.player().getBlockPos().subtract(o).toShortString());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static void put(net.minecraft.server.network.ServerPlayerEntity player, BlockPos at) {
        player.refreshPositionAndAngles(at.getX() + 0.5, at.getY() + 0.2, at.getZ() + 0.5, -90, 0);
        player.setVelocity(Vec3d.ZERO);
    }

    /** The shaft down from the origin, its top cell one over it under rock; the passage two high at its foot along x; the pool past that, dry ground beyond. */
    private static void build(ServerWorld world, BlockPos o, Scene scene) {
        int end = scene.length;
        for (BlockPos at : BlockPos.iterate(o.add(-10, -8, -6), o.add(end + 12, 8, 6))) world.setBlockState(at, Blocks.STONE.getDefaultState());
        for (BlockPos at : BlockPos.iterate(o.add(0, -4, 0), o.add(0, 1, 0))) world.setBlockState(at, Blocks.WATER.getDefaultState());
        for (BlockPos at : BlockPos.iterate(o.add(0, -4, 0), o.add(end, -3, 0))) world.setBlockState(at, Blocks.WATER.getDefaultState());
        for (BlockPos at : BlockPos.iterate(o.add(end + 1, -4, -1), o.add(end + 3, 1, 1))) world.setBlockState(at, Blocks.WATER.getDefaultState());
        for (BlockPos at : BlockPos.iterate(o.add(end + 1, 2, -1), o.add(end + 9, 8, 1))) world.setBlockState(at, Blocks.AIR.getDefaultState());
        // A pocket over the shaft, no ground to stand on in it.
        if (scene.pocket) for (BlockPos at : BlockPos.iterate(o.add(0, 2, 0), o.add(0, 3, 0))) world.setBlockState(at, Blocks.AIR.getDefaultState());
        // Beside the passage, open to it along four blocks: water no deeper than the passage, air over that, no ground to stand on.
        if (scene.onTheWay) {
            for (BlockPos at : BlockPos.iterate(o.add(5, -4, 1), o.add(8, -3, 3))) world.setBlockState(at, Blocks.WATER.getDefaultState());
            for (BlockPos at : BlockPos.iterate(o.add(5, -2, 1), o.add(8, 0, 3))) world.setBlockState(at, Blocks.AIR.getDefaultState());
        }
        // Off its way: from the shaft's side three down, round a corner and up to a pocket.
        if (scene.behindRock) {
            for (BlockPos at : BlockPos.iterate(o.add(-3, -1, 0), o.add(-1, 0, 0))) world.setBlockState(at, Blocks.WATER.getDefaultState());
            for (BlockPos at : BlockPos.iterate(o.add(-3, -1, 1), o.add(-3, 1, 1))) world.setBlockState(at, Blocks.WATER.getDefaultState());
            for (BlockPos at : BlockPos.iterate(o.add(-3, 2, 1), o.add(-3, 3, 1))) world.setBlockState(at, Blocks.AIR.getDefaultState());
        }
    }
}
