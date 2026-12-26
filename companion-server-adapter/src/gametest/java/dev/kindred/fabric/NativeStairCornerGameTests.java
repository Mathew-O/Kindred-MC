package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalConnectingBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * In plain terms: a player building stairs up to a fortress, and turning a corner on them, does not knock its head on the brick it
 * has just passed and walk on over the edge.
 *
 * Technical: F-25c6l2, STAGED from the kept worlds of stage run 51194412216. After a turn a player stands off the middle of its step
 * by the way it came, its body partly in the column beside, whose head room its flight never asked for: a brick two above its feet
 * there stopped its jump at 0.20, and it went on forward and fell. In run 51914201795 Echo died so in 8 of 9 games on 31102026
 * (the brick at 67, 64, -135) and Kindred in 2 of 9 on 848677377 (at 121, 67, -93, over a fence it leans on). The fortress's bricks
 * round each flight are set as they were, {@value #UP} up in the air with nothing below, and the player is given that flight as a task.
 *
 * Criteria, committed before any count: it ends on the flight's last step, and was never below where it began. Without F-25c6n17's
 * change at least 7 of 10 fail; with it 40 of 40.
 */
public final class NativeStairCornerGameTests implements FabricGameTest {
    static final int UP = 20, AFTER = 40;

    /** 31102026, its start 67, 61, -135: x -2..3, y 0..6 (a row each), z -3..2 (its parts). */
    private static final List<String> ECHO = List.of(
            "....../....../....../....../....../......",
            "#.##../...#../....../....../....../......",
            "####../.#..../....../....../....../......",
            "####../###.../.##.../..#.../....../......",
            "#.##../#.##../#.##../#..#../#...../#.....",
            "####../.##.../.##.../..#.../..#.../..#...",
            "...#../...#../...#../...#../...#../...#..");

    /** 848677377, its start 117, 62, -93: x -1..6, y 0..9, z -2..5; {@code a} a fence joined north, east and south. */
    private static final List<String> KINDRED = List.of(
            "......../......../......../.....###/.....###/.....###/.....###/.....###",
            "......../......../......../.....###/.....###/.....a##/.....###/.....###",
            "......../.....###/.....###/.....###/.....###/.....a##/.....###/.....###",
            ".....###/.....###/.....a##/.....###/.....###/.....a##/.....###/.....###",
            ".....###/.....###/.....a##/.....###/.....###/.....a##/.....###/.....###",
            ".....#../.....#../.....#../.....#../.....#../.....#../.....#../.....#..",
            "......../......../......../......../......../......../......../........",
            "......../......../......../......../......../......../......../........",
            "......../......../......../......../......../......../......../........",
            "......../......../......../......../......../......../......../........");

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stairCornerEcho", tickLimit = 700)
    public void roundTheCornerUnderTheFortressItsHeadIsClear(TestContext context) {
        climb(context, "Cornered", ECHO, new BlockPos(-2, 0, -3), List.of("east", "north"));
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stairCornerKindred", tickLimit = 700)
    public void roundTheCornerAlongTheFencesItsHeadIsClear(TestContext context) {
        climb(context, "Fenced", KINDRED, new BlockPos(-1, 0, -2), List.of("east", "east", "east", "south", "south", "south"));
    }

    private static void climb(TestContext context, String name, List<String> ground, BlockPos corner, List<String> ways) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] at = {null}, last = {null};
        int[] ticks = {0}, top = {-1}, ended = {-1};
        double[] low = {0};
        String[] told = {null}, task = {""}, words = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos o = at[0] = f.player().getBlockPos().up(UP).toImmutable();
                    lay(context, o, ground, corner);
                    last[0] = o;
                    for (String way : ways) last[0] = last[0].offset(Direction.byName(way)).up();
                    var player = f.player();
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.NETHERRACK, 32));
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(at[0]), "On its block"))
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_stair", Map.of("x", String.valueOf(at[0].getX()),
                        "y", String.valueOf(at[0].getY()), "z", String.valueOf(at[0].getZ()), "dirs", String.join(",", ways), "slot", "0")) == 1, "Stair accepted"))
                .createAndAdd(() -> {
                    ticks[0]++;
                    var player = f.player();
                    low[0] = Math.min(low[0], player.getY() - at[0].getY());
                    if (top[0] < 0 && player.isOnGround() && player.getBlockPos().equals(last[0])) top[0] = ticks[0];
                    // Closed, the runner lets its task go: the stair's own, or none, with the runner at an end.
                    String[] now = f.runtime.nativeTaskForTest(f.id);
                    if (task[0].isEmpty()) task[0] = now[0];
                    if (ended[0] < 0 && !task[0].isEmpty() && (now[0].isEmpty() || now[0].equals(task[0])) && Set.of("COMPLETED", "BLOCKED", "CANCELLED").contains(now[1])) {
                        ended[0] = ticks[0];
                        words[0] = now[1] + " " + f.runtime.nativeLastResult(f.id);
                    }
                    context.assertTrue(ended[0] >= 0 && ticks[0] >= ended[0] + AFTER || ticks[0] >= 400, "Climbing: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    if (told[0] != null) return;
                    told[0] = "on the top step at " + top[0] + ", ended at " + ended[0] + " (" + words[0] + "), lowest " + String.format(java.util.Locale.ROOT, "%.2f", low[0]) + " from where it began";
                    KindredMod.LOGGER.info("Stair corner fixture {}: {}", name, told[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> {
                    context.assertTrue(low[0] > -0.5, "Never below where it began: " + told[0]);
                    context.assertTrue(top[0] >= 0, "On its last step: " + told[0]);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The bricks as kept, round {@code o}; under the player, and behind it, the last of its own bridge. */
    private static void lay(TestContext context, BlockPos o, List<String> ground, BlockPos corner) {
        var world = context.getWorld();
        int wide = ground.getFirst().indexOf('/'), deep = ground.getFirst().split("/").length;
        BlockPos low = o.add(corner), high = low.add(wide - 1, ground.size() - 1, deep - 1);
        FixtureGround.keep(context, low.down(UP), high.up(2));
        int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS;
        for (BlockPos cell : BlockPos.iterate(low.down(UP - 1), high.up(2))) world.setBlockState(cell, Blocks.AIR.getDefaultState(), quiet);
        BlockState fence = Blocks.NETHER_BRICK_FENCE.getDefaultState().with(HorizontalConnectingBlock.NORTH, true).with(HorizontalConnectingBlock.EAST, true)
                .with(HorizontalConnectingBlock.SOUTH, true);
        for (int y = 0; y < ground.size(); y++) {
            String[] rows = ground.get(y).split("/");
            for (int z = 0; z < deep; z++) for (int x = 0; x < wide; x++) {
                char c = rows[z].charAt(x);
                if (c != '.') world.setBlockState(low.add(x, y, z), c == 'a' ? fence : Blocks.NETHER_BRICKS.getDefaultState(), quiet);
            }
        }
        for (int back = 0; back <= 1; back++) world.setBlockState(o.add(-back, -1, 0), Blocks.NETHERRACK.getDefaultState(), quiet);
    }
}
