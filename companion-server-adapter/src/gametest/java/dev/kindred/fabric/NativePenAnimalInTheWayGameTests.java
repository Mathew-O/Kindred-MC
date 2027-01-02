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
 * Technical: F-22c250, from two CI reds (a pig on a pen's last fence post; a sheep in a gateway). The ranch as the
 * operator's command starts it (chickens, none about), with a cow held in one of its pen's cells: let go {@code after}
 * ticks after the other 23 blocks stand, or never. The player has a goal behind the ranch, and a chestplate put in its
 * pack once the ranch is set aside: putting it on is a step of the goal, so it shows other work was done meanwhile.
 */
public final class NativePenAnimalInTheWayGameTests implements FabricGameTest {
    @GameTest(templateName = FixtureGround.FIELD, batchId = "penAnimalPostSoon", tickLimit = 9000)
    public void aCowOnAPostLetGoWithinTheWaitStillGetsAWholePen(TestContext context) {
        play(context, 0, 0, 300, 0);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "penAnimalGateSoon", tickLimit = 9000)
    public void aCowInTheGatewayLetGoWithinTheWaitStillGetsAWholePen(TestContext context) {
        play(context, 3, 6, 300, 0);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "penAnimalPostLate", tickLimit = 14000)
    public void aCowOnAPostLetGoAfterTheWaitStillGetsAWholePen(TestContext context) {
        play(context, 0, 0, 1800, 0);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "penAnimalGateLate", tickLimit = 14000)
    public void aCowInTheGatewayLetGoAfterTheWaitStillGetsAWholePen(TestContext context) {
        play(context, 3, 6, 1800, 0);
    }

    /** Let go late, and while the ranch is set aside the player is put 150 blocks off, as other work may carry it (staged). */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "penAnimalCarriedOff", tickLimit = 14000)
    public void aPlayerCarriedFarOffWalksBackToItsPen(TestContext context) {
        play(context, 0, 0, 1800, 150);
    }

    /** Let go late, and while the ranch is set aside the player is put in a pit three deep, as mining may leave it (staged). */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "penAnimalUnder", tickLimit = 14000)
    public void aPlayerUndergroundClimbsUpToItsPen(TestContext context) {
        play(context, 0, 0, 1800, -20);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "penAnimalStays", tickLimit = 27000)
    public void aCowThatNeverLeavesIsGivenUpOnlyAfterThreeReturns(TestContext context) {
        play(context, 3, 6, 0, 0);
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
    private static void play(TestContext context, int dx, int dz, int after, int carried) {
        long[] refusedAt = {-1};
        // Waiting: the span of the refusals of each visit to the pen, a visit ending where none follows for a minute.
        long[] visit = {-1, -1}, waited = {0};
        String[] cell = {null};
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> new dev.kindred.core.ActionAdmission.Writer() {
            @Override public java.util.concurrent.CompletableFuture<dev.kindred.core.ActionRecord> prepare(dev.kindred.core.ActionRecord intent) {
                return writer.prepare(intent);
            }
            @Override public java.util.concurrent.CompletableFuture<dev.kindred.core.ActionRecord> transition(dev.kindred.core.ActionRecord next, long expectedRevision) {
                if ("native_place".equals(next.kind()) && cell[0] != null && next.preconditions().contains("pos=" + cell[0] + ";")
                        && next.state() == dev.kindred.core.ActionRecord.State.FAILED) {
                    long now = context.getWorld().getTime();
                    if (refusedAt[0] < 0) refusedAt[0] = now;
                    if (visit[0] < 0 || now - visit[1] > 1200) {
                        if (visit[0] >= 0) waited[0] += visit[1] - visit[0];
                        visit[0] = now;
                    }
                    visit[1] = now;
                }
                return writer.transition(next, expectedRevision);
            }
        }, true, 25500);
        Blueprint pen = Generators.pen(7, 7, "oak");
        BlockPos[] origin = new BlockPos[1], ground = new BlockPos[1];
        CowEntity[] cow = new CowEntity[1];
        long[] allAt = {-1}, endedAt = {-1};
        boolean[] meanwhile = {false}, moved = {false}, broken = {false};
        int[] lowest = {24};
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
                    FixtureGround.keep(context, o.add(-8, -1, -8), o.add(24, 12, 24));
                    for (int x = -8; x <= 24; x++) for (int z = -8; z <= 24; z++) {
                        // Level with the world's ground, so that a player gone off on its goal can walk back.
                        world.setBlockState(o.add(x, -1, z), Blocks.STONE.getDefaultState());
                        for (int y = 0; y <= 12; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
                    }
                    origin[0] = o.add(2, 0, 2);
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.OAK_FENCE, 23));
                    inventory.setStack(1, new ItemStack(Items.OAK_FENCE_GATE, 1));
                    inventory.setStack(3, new ItemStack(Items.BREAD, 8));
                    inventory.setStack(4, new ItemStack(Items.DIRT, 16));
                    inventory.setStack(5, new ItemStack(Items.OAK_PLANKS, 16));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0);
                    BlockPos held = origin[0].add(dx, 0, dz);
                    cell[0] = held.toShortString();
                    cow[0] = new CowEntity(EntityType.COW, world);
                    cow[0].refreshPositionAndAngles(held.getX() + 0.5, held.getY(), held.getZ() + 0.5, 0, 0);
                    cow[0].setAiDisabled(true);
                    cow[0].setPersistent();
                    world.spawnEntity(cow[0]);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    context.assertTrue(f.runtime.startRanch(f.source, f.id, origin[0], dev.kindred.core.survival.Ranch.Kind.CHICKEN) == 1, "Ranch started");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    long now = world.getTime();
                    int standing = standing(world, pen, origin[0]);
                    if (allAt[0] < 0 && refusedAt[0] >= 0 && standing == 23) allAt[0] = now;
                    if (allAt[0] >= 0 && standing < 23) broken[0] = true;
                    if (after > 0 && allAt[0] >= 0 && now - allAt[0] >= after && cow[0].isAlive()) cow[0].discard();
                    if (carried != 0 && !moved[0] && allAt[0] >= 0 && now - allAt[0] >= 4000) {
                        moved[0] = true;
                        var at = carried > 0 ? ground[0].add(-carried, 0, 0) : ground[0].add(-4, -3, 12);
                        if (carried < 0) for (int y = 0; y < 3; y++) world.setBlockState(at.up(y), Blocks.AIR.getDefaultState());
                        f.player().requestTeleport(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
                    }
                    String said = String.join(" ", f.runtime.said(f.id));
                    // Set aside once the chickens' ranch holds no step and the goal takes up: the chestplate then.
                    if (allAt[0] >= 0 && now - allAt[0] >= 900 && now - allAt[0] < 920) f.player().getInventory().setStack(9, new ItemStack(Items.IRON_CHESTPLATE));
                    if (allAt[0] >= 0 && standing == 23 && !f.player().getInventory().getArmorStack(2).isEmpty()) meanwhile[0] = true;
                    boolean over = standing == 24 || said.contains("could not be built");
                    if (over && endedAt[0] < 0) endedAt[0] = now;
                    context.assertTrue(over, "Still open: " + standing + " of 24, " + (allAt[0] < 0 ? -1 : now - allAt[0]) + " ticks since the other 23");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    long took = endedAt[0] - allAt[0];
                    int standing = standing(world, pen, origin[0]);
                    KindredMod.LOGGER.info("F-22c250 play {} {} after {}: {} of 24 standing, ended {} ticks after the other 23, other work {}, waited {}, said {}",
                            dx, dz, after, standing, took, meanwhile[0], waited[0] + Math.max(0, visit[1] - visit[0]), f.runtime.said(f.id));
                    String first = null;
                    if (allAt[0] < 0) first = "Never down to the one block the cow holds";
                    else if (broken[0]) first = "A fence of its own pen broken meanwhile";
                    else if (after > 0 && standing != 24) first = "Not a whole pen: " + standing + " of 24";
                    else if (after == 0 && took < 18000) first = "Given up before the third return: " + took;
                    else if (after == 0 && waited[0] + visit[1] - visit[0] > 2600) first = "More than two minutes of waiting in all: " + (waited[0] + visit[1] - visit[0]);
                    else if (after == 0 && f.runtime.said(f.id).stream().noneMatch(line -> line.contains("cow"))) first = "It does not say what stood there";
                    else if ((after == 0 || after > 900) && !meanwhile[0]) first = "No other work while the ranch waited";
                    context.assertTrue(first == null, String.valueOf(first));
                })
                // Watched on past its next decisions: a whole pen stays whole, and a pen given up is not taken up again.
                .createAndAdd(() -> {
                    // The tick a fence goes, what the player was at.
                    int now = standing(context.getWorld(), pen, origin[0]);
                    if (now < lowest[0]) {
                        lowest[0] = now;
                        KindredMod.LOGGER.info("F-22c250 lost {} {} {}: {} of 24; {}; {}", dx, dz, after, now,
                                f.runtime.nativeActivityStatus(dev.kindred.core.Actor.console(), f.id).work(), f.runtime.nativeActionStatus(dev.kindred.core.Actor.console(), f.id).record());
                    }
                    context.assertTrue(context.getWorld().getTime() - endedAt[0] >= 600, "Watching on");
                })
                .createAndAdd(() -> {
                    String work = f.runtime.nativeActivityStatus(dev.kindred.core.Actor.console(), f.id).work();
                    int standing = standing(context.getWorld(), pen, origin[0]);
                    for (var b : pen.placed(BuildRunner.pos(origin[0]), 0)) {
                        var state = context.getWorld().getBlockState(BuildRunner.blockPos(b.at()));
                        if (!state.isIn(net.minecraft.registry.tag.BlockTags.FENCES) && !state.isIn(net.minecraft.registry.tag.BlockTags.FENCE_GATES)) {
                            KindredMod.LOGGER.info("F-22c250 missing {} {} {} at {} in the pen: {}", dx, dz, after,
                                    BuildRunner.blockPos(b.at()).subtract(origin[0]).toShortString(), state.getBlock());
                        }
                    }
                    KindredMod.LOGGER.info("F-22c250 after {} {} {}: {} of 24, {}", dx, dz, after, standing, work);
                    context.assertTrue(after > 0 ? standing == 24 : standing == 23, "The pen as it ended: " + standing);
                    context.assertTrue(after > 0 || String.join(" ", f.runtime.said(f.id)).split("could not be built", -1).length == 2, "Said once: " + f.runtime.said(f.id));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
