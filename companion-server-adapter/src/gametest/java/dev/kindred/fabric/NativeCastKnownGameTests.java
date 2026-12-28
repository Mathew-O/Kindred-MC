package dev.kindred.fabric;

import dev.kindred.core.ActionAdmission;
import dev.kindred.core.ActionRecord;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: an AI player casting an obsidian block from a bucket of water and one of lava, stopped or refused halfway, carries on
 * wherever its buckets and the two cells it pours into show what was done; where something it held is really gone, it is still held.
 *
 * Technical: F-22c235, STAGED. {@code NativeCastAction.settle} knew a finished cast, one whose water was not taken back (F-25c4cx) and one with
 * its inventory exactly as before; anything else was uncertain, which takes the player out of the game until a person comes. One cast is asked
 * for by hand, before a wall of stone; the moment is watched for by the two cells and the buckets, and it is interrupted there through
 * {@link PlayerRuntime#interruptForFixtures}, as a goal's stop for a mob interrupts it.
 */
public final class NativeCastKnownGameTests implements FabricGameTest {
    private enum Stage { BETWEEN, UNHARDENED, PICKED_UP, WATER_BACK, BREAD_GONE, WATER_GONE }

    /** BETWEEN: stopped with its water poured and its lava still in the bucket. The water stands in its cell. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "castKnown1", tickLimit = 600)
    public void stoppedBetweenItsWaterAndItsLavaACastIsKnownByItsBuckets(TestContext context) { cast(context, "Castbetween", Stage.BETWEEN); }

    /** UNHARDENED: its lava poured, and no obsidian: stone is put where its water stood and lava where its obsidian was, in the tick after the pour. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "castKnown2", tickLimit = 600)
    public void lavaThatDidNotHardenIsKnownByItsCell(TestContext context) { cast(context, "Castunhard", Stage.UNHARDENED); }

    /** PICKED UP: a stone comes into the target once the water is poured, so the lava can't be; its water is taken back, and a cobblestone came in meanwhile. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "castKnown3", tickLimit = 600)
    public void somethingPickedUpAsNothingIsCastIsNoReasonToHold(TestContext context) { cast(context, "Castpicked", Stage.PICKED_UP); }

    /** WATER BACK: stopped with its obsidian made and its water in the bucket again, before it had looked. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "castKnown4", tickLimit = 600)
    public void stoppedWithItsObsidianMadeAndItsWaterBackACastIsWhole(TestContext context) { cast(context, "Castback", Stage.WATER_BACK); }

    /** BREAD GONE, the check not loosened: as BETWEEN, with one of its bread gone. Still held. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "castKnown5", tickLimit = 600)
    public void stoppedBetweenWithABreadGoneItIsStillHeld(TestContext context) { cast(context, "Castbread", Stage.BREAD_GONE); }

    /** WATER GONE, the check not loosened: as BETWEEN, with nothing in the water's cell to show where the bucket's water went. Still held. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "castKnown6", tickLimit = 600)
    public void stoppedBetweenWithItsWaterNowhereItIsStillHeld(TestContext context) { cast(context, "Castgone", Stage.WATER_GONE); }

    private static void cast(TestContext context, String name, Stage stage) {
        AtomicReference<ActionRecord> last = new AtomicReference<>();
        java.util.function.UnaryOperator<ActionAdmission.Writer> watch = writer -> new ActionAdmission.Writer() {
            @Override public CompletableFuture<ActionRecord> prepare(ActionRecord intent) { return writer.prepare(intent); }

            @Override
            public CompletableFuture<ActionRecord> transition(ActionRecord next, long expectedRevision) {
                if ("native_cast".equals(next.kind())) last.set(next);
                return writer.transition(next, expectedRevision);
            }
        };
        var f = new NativePaidSkillsGameTests.Fixture(context, watch, true);
        BlockPos[] target = {null};
        ServerPlayerEntity[] body = {null};
        long[] at = {-1};
        boolean[] logged = {false};
        boolean lost = stage == Stage.BREAD_GONE || stage == Stage.WATER_GONE;
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = body[0] = f.player();
                    context.assertTrue(player.isOnGround(), "Standing");
                    ServerWorld world = context.getWorld();
                    BlockPos p = player.getBlockPos().toImmutable();
                    // A wall two high three before it, the cell to cast at its foot, in a trough so the water goes nowhere.
                    target[0] = p.north(2);
                    for (int x = -1; x <= 1; x++) for (int y = 0; y <= 1; y++) world.setBlockState(p.add(x, y, -3), Blocks.STONE.getDefaultState());
                    for (int y = 0; y <= 1; y++) for (int x : new int[] {-1, 1}) world.setBlockState(p.add(x, y, -2), Blocks.STONE.getDefaultState());
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.WATER_BUCKET));
                    inventory.setStack(1, new ItemStack(Items.LAVA_BUCKET));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 4));
                    context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_cast", Map.of("x", String.valueOf(target[0].getX()),
                            "y", String.valueOf(target[0].getY()), "z", String.valueOf(target[0].getZ()))) == 1, "Cast accepted");
                })
                .createAndAdd(() -> {
                    ServerWorld world = context.getWorld();
                    var inventory = body[0].getInventory();
                    boolean water = standing(world, target[0].up());
                    boolean obsidian = world.getBlockState(target[0]).isOf(Blocks.OBSIDIAN);
                    switch (stage) {
                        case BETWEEN, BREAD_GONE, WATER_GONE, PICKED_UP -> context.assertTrue(water && !obsidian && inventory.count(Items.LAVA_BUCKET) == 1, "Its water not yet poured");
                        case UNHARDENED -> context.assertTrue(water && obsidian, "Its lava not yet poured");
                        case WATER_BACK -> context.assertTrue(obsidian && inventory.count(Items.WATER_BUCKET) == 1, "Its water not yet back");
                    }
                    // Staged, each in the one tick the moment lasts.
                    switch (stage) {
                        case UNHARDENED -> {
                            world.setBlockState(target[0].up(), Blocks.STONE.getDefaultState());
                            world.setBlockState(target[0], Blocks.LAVA.getDefaultState());
                        }
                        case PICKED_UP -> {
                            world.setBlockState(target[0], Blocks.STONE.getDefaultState());
                            inventory.insertStack(new ItemStack(Items.COBBLESTONE));
                        }
                        case BREAD_GONE -> inventory.getStack(2).decrement(1);
                        case WATER_GONE -> world.setBlockState(target[0].up(), Blocks.AIR.getDefaultState());
                        default -> { }
                    }
                    if (stage != Stage.UNHARDENED && stage != Stage.PICKED_UP) {
                        context.assertTrue(f.runtime.interruptForFixtures(f.id, "Staged: something more urgent"), "The cast had already ended: nothing to interrupt");
                    }
                    at[0] = world.getTime();
                })
                .createAndAdd(() -> context.assertTrue(context.getWorld().getTime() - at[0] >= 60, "Settling"))
                .createAndAdd(() -> {
                    var record = last.get();
                    boolean held = f.runtime.reconciliationBlockedForFixtures(f.id);
                    String seen = "record " + record.state() + " (" + record.detail() + "), held " + held + ", water buckets " + carried(body[0], Items.WATER_BUCKET)
                            + ", lava " + carried(body[0], Items.LAVA_BUCKET) + ", empty " + carried(body[0], Items.BUCKET) + "; " + f.runtime.nativeLastResult(f.id);
                    if (!logged[0]) {
                        logged[0] = true;
                        KindredMod.LOGGER.info("{}: {}", name, seen);
                    }
                    if (lost) {
                        context.assertTrue(record.state() == ActionRecord.State.UNCERTAIN && held, "Not held, something really gone: " + seen);
                    } else {
                        context.assertTrue(!held && record.state() != ActionRecord.State.UNCERTAIN, "Held for a reconcile: " + seen);
                        context.assertTrue(record.state() == (stage == Stage.PICKED_UP ? ActionRecord.State.FAILED : ActionRecord.State.VERIFIED), "Another outcome: " + seen);
                        context.assertTrue(f.player() == body[0], "The body was taken out of play");
                        context.assertTrue(f.runtime.nativeSkill(f.source, f.id, "native_wait", 1) == 1, "A next task refused: " + seen);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static boolean standing(ServerWorld world, BlockPos pos) {
        return world.getFluidState(pos).isIn(FluidTags.WATER) && world.getFluidState(pos).isStill();
    }

    private static int carried(ServerPlayerEntity player, Item item) { return player.getInventory().count(item); }

    /**
     * FRAME: the room, the lava and the kit of {@code NativeCastWaterLostGameTests}, a goal of a portal. Its first cast is stopped between its
     * water and its lava, once. Passes when it is never held and two cells of its frame are obsidian after.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "castKnown7", tickLimit = 6000)
    public void aFramesCastStoppedBetweenItsPoursIsTakenUpAgain(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] feet = {null}, stopped = {null};
        StringBuilder steps = new StringBuilder();
        String[] step = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Castframe"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    feet[0] = NativeCastWaterLostGameTests.room(context, f.player());
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    for (BlockPos pos : BlockPos.iterate(feet[0].add(-6, -1, -7), feet[0].add(6, 4, 6))) {
                        // Poured over an open cell by the cast itself: no other water stands in this room.
                        if (!standing(world, pos.up()) || !world.getBlockState(pos).isAir() && !world.getFluidState(pos).isIn(FluidTags.WATER)) continue;
                        stopped[0] = pos.toImmutable();
                        break;
                    }
                    context.assertTrue(stopped[0] != null, "Its first cast begun: " + f.runtime.nativeLastResult(f.id));
                    context.assertTrue(f.runtime.interruptForFixtures(f.id, "Staged: something more urgent"), "The cast had already ended");
                    KindredMod.LOGGER.info("Castframe: stopped between its pours over {}", stopped[0].toShortString());
                })
                .createAndAdd(() -> {
                    var bots = f.runtime.panelBots(dev.kindred.core.Actor.console());
                    String now = bots.isEmpty() || bots.getFirst().goalProgress() == null ? "" : bots.getFirst().goalProgress().replaceAll("^.* - ", "");
                    if (!now.equals(step[0])) {
                        step[0] = now;
                        if (steps.length() < 1500) steps.append(now).append("; ");
                    }
                    context.assertFalse(f.runtime.reconciliationBlockedForFixtures(f.id), "Held for a reconcile, stopped over " + stopped[0].toShortString());
                    long cast = 0;
                    for (BlockPos pos : BlockPos.iterate(feet[0].add(-6, -1, -7), feet[0].add(6, 4, 6))) {
                        if (context.getWorld().getBlockState(pos).isOf(Blocks.OBSIDIAN)) cast++;
                    }
                    context.assertTrue(cast >= 2, cast + " cells cast, not yet two: " + steps);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
