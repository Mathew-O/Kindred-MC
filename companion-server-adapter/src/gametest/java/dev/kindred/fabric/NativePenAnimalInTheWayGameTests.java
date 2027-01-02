package dev.kindred.fabric;

import dev.kindred.core.construction.Blueprint;
import dev.kindred.core.construction.Generators;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: a pen is not given up because an animal stood where one of its blocks goes. The player does something
 * else meanwhile and sets the block when the animal has moved; if it never moves, the player says so and gets on.
 *
 * Technical: F-22c250, from two CI reds (a pig on a pen's last fence post; a sheep in a gateway). The 7x7 pen of the
 * ranch, built as any build is, with a cow held in one of its cells: let go 30 s after the other 23 blocks stand, or
 * never. The player has a goal behind the pen, and a chestplate put in its pack once only that block is left: putting it
 * on is a step of the goal, so it shows other work was done while the build waited.
 */
public final class NativePenAnimalInTheWayGameTests implements FabricGameTest {
    @GameTest(templateName = FixtureGround.FIELD, batchId = "penAnimalPost", tickLimit = 8000)
    public void aCowOnAPostLetGoAfterHalfAMinuteStillGetsAWholePen(TestContext context) {
        play(context, 0, 0, 600);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "penAnimalGate", tickLimit = 8000)
    public void aCowInTheGatewayLetGoAfterHalfAMinuteStillGetsAWholePen(TestContext context) {
        play(context, 3, 6, 600);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "penAnimalStays", tickLimit = 8000)
    public void aCowThatNeverLeavesIsNamedAndThePlayerGetsOn(TestContext context) {
        play(context, 3, 6, 0);
    }

    private static int standing(net.minecraft.server.world.ServerWorld world, Blueprint pen, BlockPos origin) {
        int standing = 0;
        for (var b : pen.placed(BuildRunner.pos(origin), 0)) {
            var state = world.getBlockState(BuildRunner.blockPos(b.at()));
            if (state.isIn(net.minecraft.registry.tag.BlockTags.FENCES) || state.isIn(net.minecraft.registry.tag.BlockTags.FENCE_GATES)) standing++;
        }
        return standing;
    }

    /** A cow held in the pen's cell ({@code dx}, {@code dz}), let go {@code after} ticks from when the other 23 blocks stand, or never (0). */
    private static void play(TestContext context, int dx, int dz, int after) {
        long[] refusedAt = {-1};
        String[] cell = {null};
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> new dev.kindred.core.ActionAdmission.Writer() {
            @Override public java.util.concurrent.CompletableFuture<dev.kindred.core.ActionRecord> prepare(dev.kindred.core.ActionRecord intent) {
                return writer.prepare(intent);
            }
            @Override public java.util.concurrent.CompletableFuture<dev.kindred.core.ActionRecord> transition(dev.kindred.core.ActionRecord next, long expectedRevision) {
                if (refusedAt[0] < 0 && "native_place".equals(next.kind()) && cell[0] != null && next.preconditions().contains("pos=" + cell[0] + ";")
                        && next.state() == dev.kindred.core.ActionRecord.State.FAILED) refusedAt[0] = context.getWorld().getTime();
                return writer.transition(next, expectedRevision);
            }
        }, true, 7500);
        Blueprint pen = Generators.pen(7, 7, "oak");
        BlockPos[] origin = new BlockPos[1], ground = new BlockPos[1];
        CowEntity[] cow = new CowEntity[1];
        long[] allAt = {-1}, endedAt = {-1};
        boolean[] meanwhile = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Penner"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos o = context.getAbsolutePos(new BlockPos(8, 0, 8));
                    ground[0] = o;
                    FixtureGround.keep(context, o.add(-8, 0, -8), o.add(24, 12, 24));
                    for (int x = -8; x <= 24; x++) for (int z = -8; z <= 24; z++) {
                        world.setBlockState(o.add(x, 0, z), Blocks.STONE.getDefaultState());
                        world.setBlockState(o.add(x, 1, z), Blocks.STONE.getDefaultState());
                        for (int y = 2; y <= 12; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
                    }
                    origin[0] = o.add(2, 2, 2);
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.OAK_FENCE, 23));
                    inventory.setStack(1, new ItemStack(Items.OAK_FENCE_GATE, 1));
                    inventory.setStack(3, new ItemStack(Items.BREAD, 8));
                    inventory.setStack(4, new ItemStack(Items.DIRT, 16));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY() + 2, o.getZ() + 0.5, 0, 0);
                    BlockPos held = origin[0].add(dx, 0, dz);
                    cell[0] = held.toShortString();
                    cow[0] = new CowEntity(EntityType.COW, world);
                    cow[0].refreshPositionAndAngles(held.getX() + 0.5, held.getY(), held.getZ() + 0.5, 0, 0);
                    cow[0].setAiDisabled(true);
                    cow[0].setPersistent();
                    world.spawnEntity(cow[0]);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    context.assertTrue(f.runtime.startBuild(f.source, f.id, pen, origin[0], 0) == 1, "Build started");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    long now = world.getTime();
                    if (allAt[0] < 0 && refusedAt[0] >= 0 && standing(world, pen, origin[0]) == 23) {
                        allAt[0] = now;
                        f.player().getInventory().setStack(9, new ItemStack(Items.IRON_CHESTPLATE));
                    }
                    if (after > 0 && allAt[0] >= 0 && now - allAt[0] >= after && cow[0].isAlive()) cow[0].discard();
                    boolean building = f.runtime.buildStatus(f.id).isPresent();
                    if (building && allAt[0] >= 0 && !f.player().getInventory().getArmorStack(2).isEmpty()) meanwhile[0] = true;
                    if (!building) endedAt[0] = now;
                    context.assertTrue(!building, "Ended: " + f.runtime.buildStatus(f.id).orElse("") + " / refused at " + refusedAt[0]);
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    long took = endedAt[0] - allAt[0];
                    int standing = standing(world, pen, origin[0]);
                    KindredMod.LOGGER.info("F-22c250 play {} {} after {}: {} of 24 standing, ended {} ticks after the other 23, other work {}, said {}",
                            dx, dz, after, standing, took, meanwhile[0], f.runtime.said(f.id));
                    String first = null;
                    if (allAt[0] < 0) first = "Never down to the one block the cow holds";
                    else if (after > 0 && standing != 24) first = "Not a whole pen: " + standing + " of 24";
                    else if (after == 0 && (took < 0 || took > 2600)) first = "Not ended within two minutes: " + took;
                    else if (after == 0 && f.runtime.said(f.id).stream().noneMatch(line -> line.contains("cow"))) first = "It does not say what stood there";
                    else if (!meanwhile[0]) first = "No other work while it waited";
                    context.assertTrue(first == null, String.valueOf(first));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
