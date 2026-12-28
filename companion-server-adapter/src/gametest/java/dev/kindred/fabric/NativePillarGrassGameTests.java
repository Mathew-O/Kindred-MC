package dev.kindred.fabric;

import dev.kindred.core.ActionAdmission;
import dev.kindred.core.ActionRecord;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;

/**
 * In plain terms: a player that sets dirt under itself in a jump, and finds it grown over with grass as it lands, has done its
 * step: it carries on, rather than leaving the game for good.
 *
 * Technical: F-22c268. e40c20 (run 52268017819), seed 303, Kindred at tick 226,409, in a slope of grass by day: "Pillar effect
 * cannot be verified; reconcile", and it was out of the game for its last 59 minutes. STAGED: a player with 16 dirt on grass.
 * <ul>
 * <li>GROWN: the cell among grass, by day, {@code randomTickSpeed} at {@value #SPEED} so that the game's own spreading comes in a
 * few ticks; nothing is turned by hand. Pillar steps, each back at its start, until one's dirt has turned before its step ended, at
 * most {@value #STEPS}. Told apart: a play in which none turned.</li>
 * <li>TURNED: its dirt made grass by the stage, in the tick after it is seen in the cell.</li>
 * <li>LOST, a guard: as TURNED, and a stack of its stone gone in the same tick: held for a reconcile, as before.</li>
 * <li>STONE, a guard: stone put where its dirt was: held for a reconcile, as before.</li>
 * </ul>
 * The first two pass if the step is recorded VERIFIED, the player is not held, one dirt is gone and a next task is accepted.
 */
public final class NativePillarGrassGameTests implements FabricGameTest {
    static final int SPEED = 1500, STEPS = 10;

    enum Case { GROWN, TURNED, LOST, STONE }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "pillarGrassGrown", tickLimit = 1500, skyAccess = true)
    public void dirtThatGrowsOverWhileItJumpsIsItsOwnStill(TestContext context) { run(context, "Grownover", Case.GROWN); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "pillarGrassTurned", tickLimit = 900)
    public void dirtTurnedToGrassBeforeItLandsIsItsOwnStill(TestContext context) { run(context, "Turnedover", Case.TURNED); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "pillarGrassLost", tickLimit = 900)
    public void grassInTheCellAndAStackLostStillHoldsTheStepForAReconcile(TestContext context) { run(context, "Grasslost", Case.LOST); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "pillarGrassStone", tickLimit = 900)
    public void stoneWhereItsDirtWasStillHoldsTheStepForAReconcile(TestContext context) { run(context, "Stonedover", Case.STONE); }

    private static void run(TestContext context, String name, Case which) {
        AtomicReference<ActionRecord> last = new AtomicReference<>();
        java.util.function.UnaryOperator<ActionAdmission.Writer> watch = writer -> new ActionAdmission.Writer() {
            @Override public CompletableFuture<ActionRecord> prepare(ActionRecord intent) {
                if ("native_pillar".equals(intent.kind())) last.set(intent);
                return writer.prepare(intent);
            }

            @Override
            public CompletableFuture<ActionRecord> transition(ActionRecord next, long expectedRevision) {
                if ("native_pillar".equals(next.kind())) last.set(next);
                return writer.transition(next, expectedRevision);
            }
        };
        var f = new NativePaidSkillsGameTests.Fixture(context, watch, true);
        var world = context.getWorld();
        var rules = world.getGameRules().get(GameRules.RANDOM_TICK_SPEED);
        int speed = rules.get();
        long day = world.getTimeOfDay();
        // Put back however the play ends, a failed one too.
        FixtureGround.whenDone(context, () -> {
            rules.set(speed, world.getServer());
            world.setTimeOfDay(day);
        });
        BlockPos[] cell = {null};
        net.minecraft.server.network.ServerPlayerEntity[] body = {null};
        long[] at = {-1}, end = {-1};
        int[] steps = {0};
        boolean[] seen = {false}, turned = {false};
        List<String> each = new CopyOnWriteArrayList<>();
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = body[0] = f.player();
                    context.assertTrue(player.isOnGround(), "Standing");
                    cell[0] = player.getBlockPos().toImmutable();
                    FixtureGround.keep(context, cell[0].add(-3, -2, -3), cell[0].add(3, 4, 3));
                    // Grass under it and about it, a step up on every side: its cell in a hollow of the slope, the sky over it.
                    for (BlockPos p : BlockPos.iterate(cell[0].add(-3, -2, -3), cell[0].add(3, 4, 3))) {
                        boolean middle = p.getX() == cell[0].getX() && p.getZ() == cell[0].getZ();
                        int top = middle ? -1 : 0, y = p.getY() - cell[0].getY();
                        world.setBlockState(p, (y > top ? Blocks.AIR : y == top ? Blocks.GRASS_BLOCK : Blocks.DIRT).getDefaultState());
                    }
                    world.setTimeOfDay(6000);
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.DIRT, 16));
                    player.getInventory().setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                })
                .createAndAdd(() -> context.assertTrue(world.getLightLevel(cell[0].up()) >= 9, "Light over its cell: " + world.getLightLevel(cell[0].up())))
                .createAndAdd(() -> {
                    if (verdict[0] != null) return;
                    var player = body[0];
                    if (at[0] < 0) {
                        world.setBlockState(cell[0], Blocks.AIR.getDefaultState());
                        player.refreshPositionAndAngles(cell[0].getX() + 0.5, cell[0].getY(), cell[0].getZ() + 0.5, 0, 0);
                        player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                        player.getInventory().setStack(0, new ItemStack(Items.DIRT, 16));
                        seen[0] = turned[0] = false;
                        last.set(null);
                        end[0] = -1;
                        at[0] = 0;
                        context.assertTrue(false, "Back at its start");
                    }
                    if (at[0] == 0) {
                        context.assertTrue(player.isOnGround() && player.getBlockPos().equals(cell[0]), "Standing in its cell");
                        context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_pillar", Map.of("x", String.valueOf(cell[0].getX()),
                                "y", String.valueOf(cell[0].getY()), "z", String.valueOf(cell[0].getZ()), "slot", "0")) == 1, "Pillar step accepted");
                        steps[0]++;
                        at[0] = world.getTime();
                        if (which == Case.GROWN) rules.set(SPEED, world.getServer());
                    }
                    var record = last.get();
                    boolean ended = record != null && (record.state() == ActionRecord.State.VERIFIED || record.state() == ActionRecord.State.FAILED
                            || record.state() == ActionRecord.State.UNCERTAIN);
                    Block in = world.getBlockState(cell[0]).getBlock();
                    if (!ended) {
                        if (seen[0] && !turned[0] && which != Case.GROWN) {
                            world.setBlockState(cell[0], (which == Case.STONE ? Blocks.STONE : Blocks.GRASS_BLOCK).getDefaultState());
                            if (which == Case.LOST) player.getInventory().setStack(1, ItemStack.EMPTY);
                            turned[0] = true;
                        } else if (seen[0] && in == Blocks.GRASS_BLOCK) turned[0] = true;
                        seen[0] |= in == Blocks.DIRT;
                        context.assertTrue(world.getTime() - at[0] > 100, "The step goes on");
                    }
                    rules.set(speed, world.getServer());
                    // A hold comes a moment after the record: judged once it has settled.
                    if (end[0] < 0) end[0] = world.getTime();
                    context.assertTrue(world.getTime() - end[0] >= 40, "Settling");
                    boolean held = f.runtime.reconciliationBlockedForFixtures(f.id);
                    each.add((record == null ? "no record" : record.state().toString()) + (turned[0] ? ", turned" : "") + (held ? ", held" : ""));
                    if (!turned[0] && which == Case.GROWN && ended && !held && steps[0] < STEPS) {
                        at[0] = -1;
                        context.assertTrue(false, "Its dirt did not turn in step " + steps[0]);
                    }
                    int dirt = player.getInventory().count(Items.DIRT);
                    boolean wants = which == Case.LOST || which == Case.STONE;
                    if (!turned[0]) verdict[0] = "NOT TURNED in " + steps[0] + " step(s)";
                    else if (wants) verdict[0] = record.state() == ActionRecord.State.UNCERTAIN && held ? "" : "Not held";
                    else verdict[0] = record.state() != ActionRecord.State.VERIFIED ? "Recorded " + record.state() : held ? "Held for a reconcile" : dirt != 15 ? (16 - dirt) + " dirt gone" : "";
                    if (verdict[0].isEmpty() && !wants && f.runtime.nativeSkill(f.source, f.id, "native_wait", 1) != 1) verdict[0] = "A next task refused";
                    KindredMod.LOGGER.info("Pillar grass ({}): {}; {} step(s): {}; the cell {}; {}", which, verdict[0].isEmpty() ? "PASS" : "FAIL: " + verdict[0], steps[0], each, in,
                            record == null ? "" : record.detail());
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> context.assertTrue(verdict[0].isEmpty(), GameTestMessages.cap(verdict[0])))
                .completeIfSuccessful();
    }
}
