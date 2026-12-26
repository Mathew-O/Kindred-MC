package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** A dig down to its portal by a place where mobs beat it goes aside from there, and on down (F-25c6k20). */
public final class NativeDangerBelowGameTests implements FabricGameTest {
    private static final int UNDER = 90, WIDE = 42, WATCH = 8000;

    /**
     * In plain terms: a player that died a while ago deep under where it digs still digs down to its portal, round that place.
     *
     * Technical: F-25c6k20 (a), after e40c12r's 606 Echo, which stood 31 minutes over its portal by the mark of a death 63 below.
     * STAGED: solid ground, its portal {@value #UNDER} down, the mark set 63 below and 10 across for a death's 24,000 ticks, the
     * refusal its own. At the portal's level within {@value #WATCH} ticks.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "dangerBelowDeep", tickLimit = WATCH + 200)
    public void byADeathFarBelowItStillGetsDown(TestContext context) {
        run(context, "Deepmark", 1, List.of(new BlockPos(10, -62, 0)), 24_000, false);
    }

    /**
     * In plain terms: a mob it is no match for turns up beside its stairs: once shut off from it, the player digs on, away from there.
     *
     * Technical: F-25c6k20 (b), after #915's red and {@link NativeWayInGameTests}. STAGED: the same ground, the mark set as it is
     * five levels down, at its own level and 3 across, for the 6,000 ticks of a mob met.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "dangerBelowBeside", tickLimit = WATCH + 200)
    public void byAMobMetBesideItItStillGetsDown(TestContext context) {
        run(context, "Sidemark", 5, List.of(new BlockPos(3, 0, 0)), 6_000, false);
    }

    /** Two marks, one on either side: aside from the one is not in to the other. STAGED as {@link #byAMobMetBesideItItStillGetsDown}. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "dangerBelowTwo", tickLimit = WATCH + 200)
    public void betweenTwoItGoesClearOfBoth(TestContext context) {
        run(context, "Twomarks", 5, List.of(new BlockPos(12, -4, 0), new BlockPos(-14, -8, 0)), 6_000, false);
    }

    /**
     * The guard (c): a cave with four zombies in it under the dig, the mark in it. It never opens the cave, and lives.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "dangerBelowCave", tickLimit = WATCH + 200)
    public void aCaveOfMobsUnderItIsNotOpened(TestContext context) {
        run(context, "Caveshy", 1, List.of(new BlockPos(2, -39, 0)), 24_000, true);
    }

    /** The guard (d): no danger marked: straight down, as before. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "dangerBelowNone", tickLimit = WATCH + 200)
    public void withNoDangerItDigsStraightDown(TestContext context) {
        run(context, "Nomark", 0, List.of(), 0, false);
    }

    /** How far down it is, on its way back toward its portal, as the second mark is set; and how near the portal the first cases are to come down. */
    private static final int BACK_AT = 16, NEAR = 10;

    /**
     * In plain terms: gone aside from one danger and on its way back toward its portal, a player meets another, and goes aside again.
     *
     * Technical: F-25c6k20a's guard. STAGED: {@link #byAMobMetBesideItItStillGetsDown}, and a second mark beside it once it is {@value #BACK_AT}
     * down, past the first. Aside a second time, the most a dig allows, and at the portal's level alive.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "dangerBelowAgain", tickLimit = WATCH + 200)
    public void aSecondDangerOnItsWayBackSendsItAsideAgain(TestContext context) {
        run(context, "Backmark", 5, List.of(new BlockPos(3, 0, 0)), 6_000, false, true);
    }

    private static void run(TestContext context, String name, int after, List<BlockPos> marks, long ticksMarked, boolean cave) {
        run(context, name, after, marks, ticksMarked, cave, false);
    }

    private static void run(TestContext context, String name, int after, List<BlockPos> marks, long ticksMarked, boolean cave, boolean again) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 100);
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = new int[1], deaths = new int[1], asides = new int[1];
        boolean[] twice = new boolean[1];
        boolean[] dead = new boolean[1];
        boolean[] marked = new boolean[1], opened = new boolean[1], said = new boolean[1];
        MobEntity[] mobs = new MobEntity[cave ? 4 : 0];
        StringBuilder trace = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = context.getAbsolutePos(new BlockPos(40, 6, 40)).add(4000, 120, 0).toImmutable();
                    int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS;
                    BlockPos low = o.add(-WIDE, -UNDER - 3, -WIDE), top = o.add(WIDE, 4, WIDE);
                    for (int x = low.getX() >> 4; x <= top.getX() >> 4; x++) for (int z = low.getZ() >> 4; z <= top.getZ() >> 4; z++) world.setChunkForced(x, z, true);
                    FixtureGround.whenDone(context, () -> {
                        for (MobEntity mob : mobs) if (mob != null) mob.discard();
                        for (BlockPos p : BlockPos.iterate(low, top)) if (!world.getBlockState(p).isAir()) world.setBlockState(p, Blocks.AIR.getDefaultState(), quiet);
                        for (int x = low.getX() >> 4; x <= top.getX() >> 4; x++) for (int z = low.getZ() >> 4; z <= top.getZ() >> 4; z++) world.setChunkForced(x, z, false);
                    });
                    for (BlockPos p : BlockPos.iterate(low, o.add(WIDE, -1, WIDE))) {
                        int x = p.getX() - o.getX(), y = p.getY() - o.getY(), z = p.getZ() - o.getZ();
                        boolean chamber = x >= 0 && x <= 2 && z >= -2 && z <= 1 && y >= -UNDER - 1 && y <= -UNDER + 3;
                        boolean hollow = cave && Math.abs(x) <= 9 && Math.abs(z) <= 9 && y <= -36 && y >= -40;
                        if (!chamber && !hollow) world.setBlockState(p, Blocks.STONE.getDefaultState(), quiet);
                    }
                    BlockPos frame = o.add(1, -UNDER - 1, -2);
                    NativeSealedPortalGameTests.litFrame(world, frame);
                    NativeSealedPortalGameTests.stage(context, f, o, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    for (int slot : new int[] {1, 2, 20}) f.player().getInventory().setStack(slot, new ItemStack(Items.IRON_PICKAXE));
                    for (int i = 0; i < mobs.length; i++) {
                        mobs[i] = EntityType.ZOMBIE.create(world);
                        mobs[i].refreshPositionAndAngles(o.getX() + 0.5 + (i - 1.5) * 3, o.getY() - 40, o.getZ() + 0.5, 0, 0);
                        mobs[i].setPersistent();
                        world.spawnEntity(mobs[i]);
                    }
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On the ground"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Not at the portal's level by the watch's end; deaths " + deaths[0] + "; " + trace);
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    BlockPos at = player.getBlockPos().subtract(origin[0]);
                    if (!marked[0] && at.getY() <= -after) {
                        marked[0] = true;
                        // From where it stands by then, its goal begun: marked before, the mark was on a clock not yet running.
                        BlockPos from = player.getBlockPos().withY(origin[0].getY() + at.getY());
                        for (BlockPos mark : marks) f.runtime.campaignForTest(f.id).markDangerForTest(from.add(mark), ticksMarked);
                    }
                    asides[0] = Math.max(asides[0], f.runtime.campaignForTest(f.id).stronghold().dangerAsidesForTest());
                    if (again && marked[0] && !twice[0] && !through && at.getY() <= -BACK_AT) {
                        twice[0] = true;
                        for (BlockPos mark : marks) f.runtime.campaignForTest(f.id).markDangerForTest(player.getBlockPos().add(mark), ticksMarked);
                    }
                    if (player.isDead() && !dead[0]) deaths[0]++;
                    dead[0] = player.isDead();
                    if (cave && !opened[0] && !through) for (BlockPos p : BlockPos.iterate(-10, -41, -10, 10, -35, 10)) {
                        boolean wall = Math.abs(p.getX()) == 10 || Math.abs(p.getZ()) == 10 || p.getY() == -35 || p.getY() == -41;
                        if (wall && context.getWorld().getBlockState(origin[0].add(p)).isAir()) opened[0] = true;
                    }
                    if (ticks[0]++ % 500 == 0 && !through) trace.append(ticks[0] - 1).append(": ").append(at.toShortString()).append(' ')
                            .append(f.runtime.panelBots(Actor.console()).getFirst().goalProgress()).append("; ");
                    context.assertTrue(ticks[0] <= WATCH && (through || at.getY() <= -UNDER + 1), "At the portal's level in " + WATCH + " ticks: at " + at.toShortString() + "; " + trace);
                })
                .createAndAdd(() -> {
                    if (!said[0]) KindredMod.LOGGER.info("DANGER {} at the portal's level in {} ticks, at {}, deaths {}, cave opened {}, asides {}", name, ticks[0],
                            f.player().getBlockPos().subtract(origin[0]).toShortString(), deaths[0], opened[0], asides[0]);
                    said[0] = true;
                    context.assertTrue(deaths[0] == 0, "Lived: deaths " + deaths[0]);
                    context.assertTrue(!opened[0], "The cave of mobs not opened");
                    context.assertTrue(!again || asides[0] == 2, "Aside from the second danger too: " + asides[0] + " asides");
                    BlockPos end = f.player().getBlockPos().subtract(origin[0]);
                    // Aside once, it is back by the portal's column on its way down and not at the bottom (F-25c6k20a).
                    context.assertTrue(marks.isEmpty() || again || f.player().getServerWorld().getRegistryKey() == World.NETHER || Math.hypot(end.getX() - 1, end.getZ()) <= NEAR,
                            "Down within " + NEAR + " of its portal: at " + end.toShortString());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
