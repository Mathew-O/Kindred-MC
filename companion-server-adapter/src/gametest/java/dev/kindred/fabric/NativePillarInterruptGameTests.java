package dev.kindred.fabric;

import dev.kindred.core.ActionAdmission;
import dev.kindred.core.ActionRecord;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * A pillar step interrupted just after its block went down is not held for reconciliation it never gets: what it did
 * is there to be seen (F-25c6c).
 */
public final class NativePillarInterruptGameTests implements FabricGameTest {

    /**
     * In plain terms: an AI player building a pillar step, stopped mid-jump by something more urgent once its block is
     * down, carries on afterwards, rather than standing still for good waiting for someone to sort out what it did.
     *
     * Technical: F-25c6c, E-40c3's seed 8675309 Echo in the Nether: "Out of the hoglin's reach: pillar up" was cancelled
     * "The hoglin is on it; fight back" in the same second it began, the step was recorded UNCERTAIN ("Pillar step
     * cancelled with uncertain outcome"), the player was held for reconciliation, and with no operator to recover it
     * did nothing for the run's last ~194,000 ticks. STAGED: a native player on stone with 16 cobblestone in slot 0; a
     * pillar step from where it stands; once its cobblestone is in the cell it jumped from, the step is interrupted
     * through {@link PlayerRuntime#interruptForFixtures} as a goal's stop interrupts it. Passes if the step's record ends
     * VERIFIED (its own block in its cell, one cobblestone gone, nothing else lost), the player is not held for
     * reconciliation, and a next task is accepted.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "pillarInterrupt", tickLimit = 600)
    public void aPillarStepInterruptedOnceItsBlockIsDownIsSeenForWhatItDidAndThePlayerCarriesOn(TestContext context) {
        AtomicReference<ActionRecord.State> last = new AtomicReference<>();
        java.util.function.UnaryOperator<ActionAdmission.Writer> watch = writer -> new ActionAdmission.Writer() {
            @Override public CompletableFuture<ActionRecord> prepare(ActionRecord intent) { return writer.prepare(intent); }

            @Override
            public CompletableFuture<ActionRecord> transition(ActionRecord next, long expectedRevision) {
                if ("native_pillar".equals(next.kind())) last.set(next.state());
                return writer.transition(next, expectedRevision);
            }
        };
        var f = new NativePaidSkillsGameTests.Fixture(context, watch, true);
        BlockPos[] cell = {null};
        net.minecraft.server.network.ServerPlayerEntity[] body = {null};
        boolean[] interrupted = {false}, logged = {false};
        long[] at = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Pillar"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = body[0] = f.player();
                    context.assertTrue(player.isOnGround(), "Standing");
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.COBBLESTONE, 16));
                    cell[0] = player.getBlockPos().toImmutable();
                    context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_pillar", Map.of("x", String.valueOf(cell[0].getX()),
                            "y", String.valueOf(cell[0].getY()), "z", String.valueOf(cell[0].getZ()), "slot", "0")) == 1, "Pillar step accepted");
                })
                .createAndAdd(() -> {
                    // The moment its block is in the cell it jumped from, before it lands on it: interrupted.
                    context.assertTrue(context.getWorld().getBlockState(cell[0]).isOf(Blocks.COBBLESTONE), "Block not yet down");
                    interrupted[0] = f.runtime.interruptForFixtures(f.id, "Staged: something more urgent, its block just down");
                    context.assertTrue(interrupted[0], "The step had already ended: nothing to interrupt");
                    at[0] = context.getWorld().getTime();
                    // A hold for reconciliation takes the body out of play at once: the player taken at the start is read.
                    KindredMod.LOGGER.info("Pillar interrupt: interrupted with its block down at {}, the player at y {}", cell[0].toShortString(),
                            body[0].getY());
                })
                .createAndAdd(() -> context.assertTrue(context.getWorld().getTime() - at[0] >= 40, "Settling"))
                .createAndAdd(() -> {
                    var state = last.get();
                    boolean held = f.runtime.reconciliationBlockedForFixtures(f.id);
                    int cobble = body[0].getInventory().count(Items.COBBLESTONE);
                    if (!logged[0]) {
                        logged[0] = true;
                        KindredMod.LOGGER.info("Pillar interrupt: record {}, held for reconciliation {}, cobblestone {}, the cell {}", state, held, cobble,
                                context.getWorld().getBlockState(cell[0]).getBlock());
                    }
                    context.assertTrue(state == ActionRecord.State.VERIFIED, "The step's record ended " + state + ", not VERIFIED");
                    context.assertTrue(!held, "Held for reconciliation: " + f.runtime.nativeLastResult(f.id));
                    context.assertTrue(f.player() == body[0], "The body was taken out of play");
                    context.assertTrue(cobble == 15, "One cobblestone used, not " + (16 - cobble));
                    context.assertTrue(f.runtime.nativeSkill(f.source, f.id, "native_wait", 1) == 1, "A next task refused: " + f.runtime.nativeLastResult(f.id));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** How far over the cell's floor the falling gravel is as the step's durable record is acknowledged, so it lands before the block is down. */
    private static final double LET_GO_AT = 1.6;

    /**
     * In plain terms: an AI player jumping to put a block under itself, whose cell is filled by falling gravel before it
     * can, has lost nothing and done nothing: it carries on, rather than leaving the game for good.
     *
     * Technical: F-22c228. Main at train 76, seed 20261030, Sol at tick 198,939: it had broken the stone at 124, 65, 90,
     * over which fresh terrain of that seed has gravel at 66 and 67, stepped in under it and began a pillar step at
     * 124, 63, 90; "Pillar effect cannot be verified; reconcile", and it left the player list for the rest of the run.
     * STAGED: a player a little off the middle of its cell, as one that just walked in; stone two cells over it with two
     * gravel on top. The stone goes, as its break took it; a pillar step is asked for, and its record is acknowledged as the
     * gravel comes down (the only thing timed). Passes if the step is recorded FAILED with no effect, the player is not
     * held, nothing it held is gone and a next task is accepted.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "pillarFallen1", tickLimit = 600)
    public void gravelThatFillsTheCellBeforeItsBlockIsDownLeavesNothingToReconcile(TestContext context) {
        fallen(context, "Fallen", false, false);
    }

    /** As above, the step cut short in the tick the gravel lands, before it has seen it: its close reads the same evidence. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "pillarFallen2", tickLimit = 600)
    public void aStepCutShortAsGravelFillsItsCellLeavesNothingToReconcile(TestContext context) {
        fallen(context, "Fallencut", false, true);
    }

    /** The check is not loosened: the same gravel, and one of its cobblestone gone with no block of its own to show for it, still holds it. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "pillarFallen3", tickLimit = 600)
    public void gravelInTheCellAndACobblestoneGoneStillHoldsTheStepForAReconcile(TestContext context) {
        fallen(context, "Fallenlost", true, false);
    }

    private static void fallen(TestContext context, String name, boolean lose, boolean cut) {
        AtomicReference<ActionRecord> last = new AtomicReference<>();
        CompletableFuture<Void> go = new CompletableFuture<>();
        java.util.function.UnaryOperator<ActionAdmission.Writer> watch = writer -> new ActionAdmission.Writer() {
            @Override public CompletableFuture<ActionRecord> prepare(ActionRecord intent) {
                var saved = writer.prepare(intent);
                if (!"native_pillar".equals(intent.kind())) return saved;
                last.set(intent);
                return saved.thenCombine(go, (record, ignored) -> record);
            }

            @Override
            public CompletableFuture<ActionRecord> transition(ActionRecord next, long expectedRevision) {
                if ("native_pillar".equals(next.kind())) last.set(next);
                return writer.transition(next, expectedRevision);
            }
        };
        var f = new NativePaidSkillsGameTests.Fixture(context, watch, true);
        BlockPos[] cell = {null};
        net.minecraft.server.network.ServerPlayerEntity[] body = {null};
        long[] at = {-1};
        boolean[] logged = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = body[0] = f.player();
                    context.assertTrue(player.isOnGround(), "Standing");
                    var world = context.getWorld();
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.COBBLESTONE, 16));
                    cell[0] = player.getBlockPos().toImmutable();
                    world.setBlockState(cell[0].up(2), Blocks.STONE.getDefaultState());
                    world.setBlockState(cell[0].up(3), Blocks.GRAVEL.getDefaultState());
                    world.setBlockState(cell[0].up(4), Blocks.GRAVEL.getDefaultState());
                    player.refreshPositionAndAngles(cell[0].getX() + 0.5, cell[0].getY(), cell[0].getZ() + 0.2, 0, 0);
                })
                .createAndAdd(() -> {
                    context.assertTrue(body[0].isOnGround(), "Standing off the middle");
                    context.getWorld().breakBlock(cell[0].up(2), false);
                    context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_pillar", Map.of("x", String.valueOf(cell[0].getX()),
                            "y", String.valueOf(cell[0].getY()), "z", String.valueOf(cell[0].getZ()), "slot", "0")) == 1, "Pillar step accepted");
                })
                .createAndAdd(() -> {
                    double low = context.getWorld().getEntitiesByClass(net.minecraft.entity.FallingBlockEntity.class,
                                    new net.minecraft.util.math.Box(cell[0]).expand(0, 6, 0), e -> true).stream()
                            .mapToDouble(e -> e.getY() - cell[0].getY()).min().orElse(99);
                    context.assertTrue(last.get() != null && low <= LET_GO_AT, "The gravel on its way: " + low);
                    // Staged: one of its own gone from the pack, with nothing of its own in the world for it.
                    if (lose) body[0].getInventory().getStack(0).decrement(1);
                    go.complete(null);
                })
                .createAndAdd(() -> {
                    context.assertTrue(context.getWorld().getBlockState(cell[0]).isOf(Blocks.GRAVEL), "The gravel not yet in its cell");
                    if (cut) context.assertTrue(f.runtime.interruptForFixtures(f.id, "Staged: something more urgent, as the gravel lands"),
                            "The step had already ended: nothing to interrupt");
                    at[0] = context.getWorld().getTime();
                })
                .createAndAdd(() -> context.assertTrue(context.getWorld().getTime() - at[0] >= 40, "Settling"))
                .createAndAdd(() -> {
                    var record = last.get();
                    boolean held = f.runtime.reconciliationBlockedForFixtures(f.id);
                    int cobble = body[0].getInventory().count(Items.COBBLESTONE);
                    if (!logged[0]) {
                        logged[0] = true;
                        KindredMod.LOGGER.info("{}: record {} ({}), held for reconciliation {}, cobblestone {}, the cell {}; {}", name, record.state(),
                                record.detail(), held, cobble, context.getWorld().getBlockState(cell[0]).getBlock(), f.runtime.nativeLastResult(f.id));
                    }
                    if (lose) {
                        context.assertTrue(record.state() == ActionRecord.State.UNCERTAIN && held, "Still held, its cobblestone gone: " + record + ", held " + held);
                    } else {
                        context.assertTrue(record.state() == ActionRecord.State.FAILED, "No effect, not " + record);
                        context.assertTrue(!held, "Held for reconciliation: " + f.runtime.nativeLastResult(f.id));
                        context.assertTrue(f.player() == body[0], "The body was taken out of play");
                        context.assertTrue(cobble == 16, "None of its cobblestone used, not " + (16 - cobble));
                        context.assertTrue(f.runtime.nativeSkill(f.source, f.id, "native_wait", 1) == 1, "A next task refused: " + f.runtime.nativeLastResult(f.id));
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
