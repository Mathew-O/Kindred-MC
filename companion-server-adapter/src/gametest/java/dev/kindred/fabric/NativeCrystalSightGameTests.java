package dev.kindred.fabric;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * In plain terms: an AI player in the End counts and goes for an End crystal only once it has seen it, not because the
 * crystal is somewhere round the island; and one it saw stays known until it sees the crystal's place empty.
 *
 * Technical, STAGED (F-22c135k1): in the End, forty off the middle, a flat obsidian floor (x 30 to 50, z -10 to 10, top at
 * Y 80), the air over it cleared, an obsidian pillar at (40, 80..84, 0) with one End crystal staged on it (no base
 * shown), and an obsidian box (inside 3 by 3 by 3) at z 16; all kept and put back. The player waits forty ticks in the End
 * first (as F-22c135k's fixture). The vanilla End's own crystals are left as they are: each case asks only about the
 * staged crystal, by its uuid, in the crystals the leg's decisions read ({@link EndFightLeg#crystalsForTest}, which runs
 * the snapshot first, as a pass does).
 * <ul>
 *   <li>(a) UNSEEN, scored against main: the player in the box. Pass: the staged crystal is not among the crystals its
 *   decisions read. On main every crystal within 90 of the middle is read: it is.</li>
 *   <li>(b) SEEN, a guard: the player on the floor at z 8, the crystal in sight. Pass: it is among them.</li>
 *   <li>(c) KEPT, new behaviour, scored on the branch only (main has no memory of a crystal, so it is not a base case):
 *   seen as in (b); then the player put in the box and the crystal removed; asked, it is still among them (known, its
 *   place out of sight); then the player back at z 8, its place in sight: asked, it is no longer among them.</li>
 * </ul>
 */
public final class NativeCrystalSightGameTests implements FabricGameTest {
    static final int UNSEEN = 0, SEEN = 1, KEPT = 2;
    static final BlockPos MIDDLE = new BlockPos(40, 80, 0);

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "crystalUnseen", tickLimit = 500)
    public void aCrystalOutOfSightIsNotCounted(TestContext context) {
        run(context, UNSEEN);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "crystalSeen", tickLimit = 500)
    public void aCrystalInSightIsCounted(TestContext context) {
        run(context, SEEN);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "crystalKept", tickLimit = 500)
    public void aCrystalSeenIsKeptUntilItsPlaceIsSeenEmpty(TestContext context) {
        run(context, KEPT);
    }

    private static void box(ServerWorld world, BlockPos a, BlockPos b, BlockState state) {
        for (BlockPos cell : BlockPos.iterate(a, b)) world.setBlockState(cell, state);
    }

    private static void run(TestContext context, int kind) {
        String name = kind == UNSEEN ? "UNSEEN" : kind == SEEN ? "SEEN" : "KEPT";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 300);
        List<String> answers = new ArrayList<>();
        Vec3d[] home = new Vec3d[1];
        EndCrystalEntity[] crystal = new EndCrystalEntity[1];
        int[] settled = {0};
        BlockPos inBox = MIDDLE.add(0, 0, 16), onFloor = MIDDLE.add(0, 0, 8);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Gazer"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var end = context.getWorld().getServer().getWorld(World.END);
                    context.assertTrue(end != null, "The End");
                    BlockPos low = MIDDLE.add(-10, -1, -10), high = MIDDLE.add(10, 12, 20);
                    FixtureGround.keep(context, end, low, high);
                    NativeEndGameTests.forceChunks(end, MIDDLE, true);
                    box(end, MIDDLE.add(-10, 0, -10), high, Blocks.AIR.getDefaultState());
                    box(end, MIDDLE.add(-10, -1, -10), MIDDLE.add(10, -1, 10), Blocks.OBSIDIAN.getDefaultState());
                    box(end, MIDDLE, MIDDLE.up(4), Blocks.OBSIDIAN.getDefaultState());
                    box(end, inBox.add(-2, -1, -2), inBox.add(2, 3, 2), Blocks.OBSIDIAN.getDefaultState());
                    box(end, inBox.add(-1, 0, -1), inBox.add(1, 2, 1), Blocks.AIR.getDefaultState());
                    var player = f.player();
                    home[0] = player.getPos();
                    BlockPos feet = kind == UNSEEN ? inBox : onFloor;
                    player.teleport(end, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 180, -20);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().getWorld().getRegistryKey() == World.END, "In the End"))
                .createAndAdd(() -> context.assertTrue(++settled[0] >= 40, "Forty ticks in the End before the crystal"))
                .createAndAdd(() -> {
                    var end = f.player().getServerWorld();
                    var made = new EndCrystalEntity(end, MIDDLE.getX() + 0.5, MIDDLE.getY() + 5, MIDDLE.getZ() + 0.5);
                    made.setShowBottom(false);
                    end.spawnEntity(made);
                    crystal[0] = made;
                    KindredMod.LOGGER.info("Crystal sight fixture {}: one staged on its pillar at {}", name, made.getBlockPos().toShortString());
                })
                .createAndAdd(() -> context.assertTrue(crystal[0].isAlive(), "The staged crystal"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var body = f.runtime.nativeBodyForTest(f.id);
                    var leg = f.runtime.campaignForTest(f.id).endFightForTest();
                    UUID id = crystal[0].getUuid();
                    answers.add(String.valueOf(leg.crystalsForTest(body).contains(id)));
                    if (kind == KEPT) {
                        var end = player.getServerWorld();
                        player.teleport(end, inBox.getX() + 0.5, inBox.getY(), inBox.getZ() + 0.5, 180, -20);
                        crystal[0].discard();
                        answers.add(String.valueOf(leg.crystalsForTest(body).contains(id)));
                        player.teleport(end, onFloor.getX() + 0.5, onFloor.getY(), onFloor.getZ() + 0.5, 180, -20);
                        answers.add(String.valueOf(leg.crystalsForTest(body).contains(id)));
                    }
                    if (crystal[0].isAlive()) crystal[0].discard();
                    KindredMod.LOGGER.info("Crystal sight fixture {}: the staged crystal read {}", name, answers);
                    player.teleport(context.getWorld(), home[0].x, home[0].y, home[0].z, 0, 0);
                    NativeEndGameTests.forceChunks(player.getServer().getWorld(World.END), MIDDLE, false);
                    f.runtime.stop();
                })
                .createAndAdd(() -> {
                    switch (kind) {
                        case UNSEEN -> context.assertTrue(answers.equals(List.of("false")), "UNSEEN: the crystal out of sight not read: " + answers);
                        case SEEN -> context.assertTrue(answers.equals(List.of("true")), "SEEN: the crystal in sight read: " + answers);
                        default -> context.assertTrue(answers.equals(List.of("true", "true", "false")),
                                "KEPT: seen, kept out of sight once gone, dropped once its place is seen empty: " + answers);
                    }
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
