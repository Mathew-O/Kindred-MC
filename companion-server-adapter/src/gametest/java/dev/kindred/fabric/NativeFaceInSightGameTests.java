package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In plain terms: a player sealing itself in for the night sets its block against a face it can see, where there is one, and seals the hole all the same where there is none.
 *
 * Technical: F-22c242, STAGED, every case: night, a pocket one cell wide and two high in stone, one way in one block high, the player in it with dirt and bread. The face is read from
 * the click itself.
 *
 * <p>CORNER: the way in at its feet, stone over it and under it. The first face by the order is the underside of the stone over it, which its eyes, higher up, can't see; it is to take the top
 * of the ground. NONE: the same with nothing under it or beside it, so that underside is all there is; it is to be taken, and the hole closed. FIRST: the way in at its head, the underside in
 * sight; it is to be taken. Each passes when the way in is still closed {@value #HELD} ticks after, and fails with the wrong face, or open {@value #WITHIN} ticks after its goal.
 */
public final class NativeFaceInSightGameTests implements FabricGameTest {
    static final int HELD = 100, WITHIN = 500;
    /** Ticks it waits once the rock is set, for the light in it to settle: without it, it dug itself in deeper first in 4 of 24 plays, on both sides. */
    static final int SETTLE = 60;

    enum Scene { CORNER, NONE, FIRST }

    /** The side each watched player last clicked a block on, by its id. */
    private static final Map<UUID, Direction> CLICKED = new ConcurrentHashMap<>();
    static {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            CLICKED.computeIfPresent(player.getUuid(), (id, before) -> hit.getSide());
            return ActionResult.PASS;
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "faceSightCorner", tickLimit = WITHIN + 400)
    public void itSealsAgainstTheFaceItSees(TestContext context) { run(context, "Cornered", Scene.CORNER, Direction.UP); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "faceSightNone", tickLimit = WITHIN + 400)
    public void withNoFaceInSightItSealsAllTheSame(TestContext context) { run(context, "Blindly", Scene.NONE, Direction.DOWN); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "faceSightFirst", tickLimit = WITHIN + 400)
    public void withTheFirstFaceInSightItKeepsIt(TestContext context) { run(context, "Firstly", Scene.FIRST, Direction.DOWN); }

    private static void run(TestContext context, String name, Scene scene, Direction meant) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] way = new BlockPos[1];
        long[] built = {-1}, began = {-1}, closed = {-1};
        Direction[] by = {null};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var player = f.player();
                    BlockPos in = player.getBlockPos().add(0, 2, 2).toImmutable();
                    BlockPos low = in.add(-3, -3, -6), high = in.add(3, 5, 3);
                    FixtureGround.keep(context, low, high);
                    for (BlockPos p : BlockPos.iterate(low, high)) world.setBlockState(p, Blocks.STONE.getDefaultState());
                    for (BlockPos p : new BlockPos[] {in, in.up()}) world.setBlockState(p, Blocks.AIR.getDefaultState());
                    way[0] = scene == Scene.FIRST ? in.north().up() : in.north();
                    world.setBlockState(way[0], Blocks.AIR.getDefaultState());
                    if (scene == Scene.NONE) {
                        // A cave beyond and below: the stone over the way in is the one block beside it.
                        for (BlockPos p : BlockPos.iterate(in.add(-2, -2, -5), in.add(2, 0, -2))) world.setBlockState(p, Blocks.AIR.getDefaultState());
                        for (BlockPos p : new BlockPos[] {way[0].west(), way[0].east(), way[0].down()}) world.setBlockState(p, Blocks.AIR.getDefaultState());
                    } else for (int n = 1; n <= 3; n++) world.setBlockState(way[0].north(n), Blocks.AIR.getDefaultState());
                    world.setTimeOfDay(14000);
                    player.refreshPositionAndAngles(in.getX() + 0.5, in.getY(), in.getZ() + 0.5, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.DIRT, 16));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 8));
                    built[0] = context.getTick();
                })
                .createAndAdd(() -> context.assertTrue(context.getTick() - built[0] >= SETTLE, "The light settling"))
                .createAndAdd(() -> {
                    CLICKED.put(f.player().getUuid(), Direction.NORTH);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.assertTrue(verdict[0] == null, verdict[0]); // Once it has failed, it has failed.
                    var world = context.getWorld();
                    world.setTimeOfDay(14000);
                    if (began[0] < 0) began[0] = context.getTick();
                    long ticks = context.getTick() - began[0];
                    boolean shut = !world.getBlockState(way[0]).isAir();
                    if (shut && closed[0] < 0) {
                        closed[0] = ticks;
                        by[0] = CLICKED.get(f.player().getUuid());
                    }
                    String failure = f.player() == null || !f.player().isAlive() ? "The player died"
                            : closed[0] >= 0 && by[0] != meant ? "Set against a face it can't see"
                            : closed[0] >= 0 && !shut ? "Open again"
                            : closed[0] >= 0 ? ticks - closed[0] >= HELD ? "" : null
                            : ticks >= WITHIN ? "Left open" : null;
                    if (failure == null) throw new GameTestException("Watching: " + ticks);
                    String told = scene + ": closed at " + closed[0] + " by the " + by[0] + " face, meant " + meant + "; " + ticks + " ticks after its goal";
                    KindredMod.LOGGER.info("Face-in-sight fixture: {}: {}", failure.isEmpty() ? "AS MEANT" : failure, told);
                    if (!failure.isEmpty()) verdict[0] = GameTestMessages.cap(failure + ": " + told);
                    context.assertTrue(failure.isEmpty(), verdict[0]);
                })
                .createAndAdd(() -> {
                    CLICKED.remove(f.player().getUuid());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
