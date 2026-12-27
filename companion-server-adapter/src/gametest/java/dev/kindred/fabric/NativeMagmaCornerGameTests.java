package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * In plain terms: an AI player walking past a magma block goes round by the good block beside it, and does not cut the corner over the hot one and burn.
 *
 * Technical: F-25c6n27. The route search took a slantwise step between two good blocks whatever the floor of the two it passes between
 * ({@code Navigator.moves}), so the body's middle went over a magma block's corner. main-t74's 101 Sol died so (tick 196353), burned once at each crossing.
 *
 * STAGED: Sol's ground from its death recording, cut to 17 by 12 by 15 (72 49 -55 there is 4 8 5 here), on the test's own plot in the Overworld, by day, no mobs; food
 * {@value #FOOD} (it does not heal); the walk asked of it whenever it has nothing to do, as its plan would.
 *
 * Criteria, fixed before any counted run, within {@value #WATCH} ticks:
 * <ul>
 * <li>Corner: Sol's last corner, {@value #LOW} health. Passes when it is there unhurt. The code without the change fails at least 7 of 10; the change 40 of 40.</li>
 * <li>Twocorners: from the foot of the first corner Sol went over to past the second, and back. The same bars.</li>
 * <li>Onlyway: two good blocks that touch at a corner alone, magma on one side and a drop on the other, twenty health. Passes when it is there, alive. The change 40 of 40; the count without reported.</li>
 * <li>Plaincorner: Corner's ground with basalt for the magma. Passes when it is there unhurt; its ticks are to be as without the change, 20 of 20 a side.</li>
 * </ul>
 * Each says for how many ticks the player's box was over magma, burned or not. No goal of its own runs, so once on magma it isn't walked off as in a game, where Sol
 * was off again in four ticks: a first burn fails a case, and how it ends after that is the stage's.
 */
public final class NativeMagmaCornerGameTests implements FabricGameTest {
    static final int WATCH = 600, FOOD = 14, LOW = 3;
    private static final String GROUND = "kindred_gametest:magmacorner-101";

    @GameTest(templateName = GROUND, batchId = "magmaCorner", tickLimit = 1200)
    public void pastAMagmaBlockItGoesRoundTheCorner(TestContext context) {
        run(context, "Corner", LOW, false, List.of(new BlockPos(6, 8, 5), new BlockPos(4, 8, 8)));
    }

    @GameTest(templateName = GROUND, batchId = "magmaTwoCorners", tickLimit = 1200)
    public void overTwoCornersAndBackItIsNotBurned(TestContext context) {
        run(context, "Twocorners", LOW, false, List.of(new BlockPos(10, 5, 7), new BlockPos(4, 8, 8), new BlockPos(10, 5, 7)));
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "magmaOnlyWay", tickLimit = 1200)
    public void withNoOtherWayItStillGoesOverTheCorner(TestContext context) {
        run(context, "Onlyway", 20, false, List.of(new BlockPos(1, 7, 3), new BlockPos(6, 7, 4)));
    }

    @GameTest(templateName = GROUND, batchId = "magmaPlainCorner", tickLimit = 1200)
    public void pastAPlainBlockItCutsTheCornerAsBefore(TestContext context) {
        run(context, "Plaincorner", LOW, true, List.of(new BlockPos(6, 8, 5), new BlockPos(4, 8, 8)));
    }

    /** {@code way}: where it stands at first, then each place it is sent to, feet's cells of the plot. */
    private static void run(TestContext context, String name, int health, boolean plain, List<BlockPos> way) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        int[] tick = {0}, to = {1}, over = {0}, on = {0};
        String[] end = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    if (name.equals("Onlyway")) {
                        // Its floor five over the plot's: no way down it could take, nor up again.
                        for (int x = 1; x <= 3; x++) context.setBlockState(x, 6, 3, Blocks.BASALT);
                        for (int x = 4; x <= 6; x++) context.setBlockState(x, 6, 4, Blocks.BASALT);
                        context.setBlockState(4, 6, 3, Blocks.MAGMA_BLOCK);
                    } else {
                        // The corner the fixture made its body in, back to the recorded ground.
                        BlockPos box = context.getAbsolutePos(BlockPos.ORIGIN.up()).toImmutable();
                        var ground = world.getStructureTemplateManager().getTemplate(net.minecraft.util.Identifier.of(GROUND)).orElseThrow();
                        ground.place(world, box, box, new net.minecraft.structure.StructurePlacementData(), world.getRandom(), net.minecraft.block.Block.NOTIFY_LISTENERS);
                        var size = ground.getSize();
                        if (plain) for (BlockPos at : BlockPos.iterate(box, box.add(size.getX() - 1, size.getY() - 1, size.getZ() - 1))) {
                            if (world.getBlockState(at).isOf(Blocks.MAGMA_BLOCK)) world.setBlockState(at, Blocks.BASALT.getDefaultState());
                        }
                    }
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(cell(name, way.getFirst()));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.setHealth(health);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (end[0] == null) {
                        tick[0]++;
                        boolean alive = player.isAlive();
                        if (alive && player.isOnGround()) {
                            if (overMagma(player)) over[0]++;
                            if (player.getWorld().getBlockState(PlayerRuntime.supportOf(player)).isOf(Blocks.MAGMA_BLOCK)) on[0]++;
                        }
                        BlockPos goal = context.getAbsolutePos(cell(name, way.get(to[0])));
                        boolean there = alive && player.isOnGround() && Math.abs(player.getY() - goal.getY()) < 0.6
                                && Math.hypot(player.getX() - goal.getX() - 0.5, player.getZ() - goal.getZ() - 0.5) < 0.7;
                        if (there && to[0] < way.size() - 1) {
                            to[0]++;
                            there = false;
                        }
                        String state = f.runtime.nativeTaskForTest(f.id)[1];
                        if (alive && !there && (state == null || Set.of("IDLE", "COMPLETED", "BLOCKED", "CANCELLED", "").contains(state)) && tick[0] % 10 == 0) {
                            BlockPos next = context.getAbsolutePos(cell(name, way.get(to[0])));
                            f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", Map.of("x", String.valueOf(next.getX()), "y", String.valueOf(next.getY()), "z", String.valueOf(next.getZ()),
                                    "range", "0.5", "partial", "true"));
                        }
                        String said = !alive ? "failed: died" : there ? player.getHealth() < health && !name.equals("Onlyway") ? "failed: there, but hurt" : "passed: there"
                                : tick[0] >= WATCH ? "failed: not there" : null;
                        if (said != null) {
                            end[0] = String.format(Locale.ROOT, "%s, %d ticks, health %.1f of %d, leg %d of %d, its box over magma for %d ticks, stood on it for %d, at %s", said, tick[0], player.getHealth(), health,
                                    to[0], way.size() - 1, over[0], on[0], player.getBlockPos().subtract(context.getAbsolutePos(BlockPos.ORIGIN)).toShortString());
                            KindredMod.LOGGER.info("Magma corner ({}): {}", name, end[0]);
                        }
                    }
                    context.assertTrue(end[0] != null, "Watching: " + tick[0]);
                })
                .createAndAdd(() -> {
                    context.assertTrue(end[0].startsWith("passed"), GameTestMessages.cap(name + ": " + end[0]));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** A cell of the recorded ground, one up on the plot, where its structure lies; the hand-built way's as it is. */
    private static BlockPos cell(String name, BlockPos at) { return name.equals("Onlyway") ? at : at.up(); }

    private static boolean overMagma(net.minecraft.server.network.ServerPlayerEntity player) {
        var box = player.getBoundingBox();
        int y = (int) Math.floor(player.getY() - 0.2);
        for (int x = (int) Math.floor(box.minX); x <= (int) Math.floor(box.maxX - 1e-7); x++) for (int z = (int) Math.floor(box.minZ); z <= (int) Math.floor(box.maxZ - 1e-7); z++) {
            if (player.getWorld().getBlockState(new BlockPos(x, y, z)).isOf(Blocks.MAGMA_BLOCK)) return true;
        }
        return false;
    }
}
