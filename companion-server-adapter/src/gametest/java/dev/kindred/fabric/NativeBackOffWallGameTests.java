package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: a badly hurt AI player in a dead end with a mob at its mouth fights it, rather than walk into the wall
 * behind it until it is killed; where there is a way off, even a step up, it still backs off.
 *
 * Technical: F-25c4dh6. With no walkable heading that gains, {@code wayOff} gave straight away all the same, and
 * {@code backOff} walked into the wall: neither refused nor ended, the walk set neither {@code backOffFailedUntil} nor
 * A1's gainless mark, so {@code cornered()} never held and the fight was never kept up. STAGED (it reproduces the defect
 * only and counts for nothing on the ladder): a placed mob, health set to 5, an iron sword given; a dead end one cell deep
 * and two high under a roof, its mouth to the south, no blocks to hand. Main: killed mid-walk, never struck, 5 of 5.
 * Controls, each still a back-off: open ground; the same dead end with a step up at its back, the only way that gains; a
 * skeleton at the mouth, whose back-off keeps its straight walk. A creeper at the mouth is logged, not asserted. And
 * 303-kindred-196504's case, staged: two zombies at the mouth, cobblestone in hand and no sword, seventeen health; there
 * main's own straight walk stands (it lived 2 of 3 in the corpus where the fight died 3 of 3), so no fight is taken for
 * want of a way off.
 */
public final class NativeBackOffWallGameTests implements FabricGameTest {
    private enum Case { DEAD_END, STEP_UP, OPEN, SHOOTER, CREEPER, PACK }

    private static final int WATCH = 300;

    /** STAGED: a zombie at the mouth of a dead end one cell deep. It fights, and its back-off is never walked into the wall. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "backOffWallDeadEnd", tickLimit = 1000)
    public void badlyHurtInADeadEndWithAZombieAtItsMouthItFightsRatherThanWalkIntoTheWall(TestContext context) {
        run(context, "Wallend", Case.DEAD_END);
    }

    /** Control: the dead end's back is a step up, the one way that gains. It backs off up it, as before. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "backOffWallStepUp", tickLimit = 1000)
    public void badlyHurtInADeadEndWhoseOnlyWayOffIsAStepUpItStillBacksOff(TestContext context) {
        run(context, "Wallstep", Case.STEP_UP);
    }

    /** Control: open ground, a zombie two blocks off. It backs off, as before. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "backOffWallOpen", tickLimit = 1000)
    public void badlyHurtOnOpenGroundItStillBacksOff(TestContext context) {
        run(context, "Wallopen", Case.OPEN);
    }

    /** Control: a skeleton at the dead end's mouth. With a shooter after it the back-off keeps its straight walk. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "backOffWallShooter", tickLimit = 1000)
    public void badlyHurtInADeadEndWithASkeletonAtItsMouthItsBackOffKeepsItsStraightWalk(TestContext context) {
        run(context, "Wallshot", Case.SHOOTER);
    }

    /** Logged, not asserted: a creeper at the mouth (the creeper has its own rules; this is to see what they do here). */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "backOffWallCreeper", tickLimit = 1000)
    public void badlyHurtInADeadEndWithACreeperAtItsMouthWhatItDoesIsLogged(TestContext context) {
        run(context, "Wallboom", Case.CREEPER);
    }

    /** Control, 303-kindred-196504 staged: two zombies at the mouth, only cobblestone. Main's own walk stands: no fight for want of a way off. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "backOffWallPack", tickLimit = 1000)
    public void inADeadEndWithTwoZombiesAtItsMouthAndOnlyCobblestoneItKeepsMainsWalk(TestContext context) {
        run(context, "Wallpack", Case.PACK);
    }

    private static void run(TestContext context, String name, Case which) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        List<String> backOffs = new CopyOnWriteArrayList<>(), starts = new CopyOnWriteArrayList<>(), deaths = new CopyOnWriteArrayList<>(),
                noWay = new CopyOnWriteArrayList<>(), steps = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("backOffWall" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " native_goto ") && line.contains("[Back off from")) backOffs.add(line);
                if (line.startsWith(name + " fight starts with ")) starts.add(line);
                if (line.startsWith(name + " died at ")) deaths.add(line);
                if (line.startsWith(name + " no walkable way off")) noWay.add(line);
                if (line.startsWith(name + " goal at ") && steps.size() < 30) steps.add(line.substring(line.indexOf(": ") + 2));
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        MobEntity[] mob = new MobEntity[1];
        long[] start = {-1};
        float[] startHealth = {0};
        String[] end = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> context.assertTrue(f.player().age > 80, "Past the join's sixty ticks of grace: " + f.player().age))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(18000);
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(-8, 1, -8)), context.getAbsolutePos(new BlockPos(14, 10, 14)));
                    for (int x = -8; x <= 14; x++) for (int z = -8; z <= 14; z++) {
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, 1, z)), Blocks.STONE.getDefaultState());
                        for (int y = 2; y <= 10; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                    }
                    if (which != Case.OPEN) {
                        // A dead end one cell deep, two high under a roof, its mouth to the south at z 4.
                        for (int x = 2; x <= 4; x++) for (int z = 2; z <= 4; z++) for (int y = 2; y <= 4; y++) {
                            boolean inside = x == 3 && z >= 3 && y <= 3;
                            world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), inside ? Blocks.AIR.getDefaultState() : Blocks.STONE.getDefaultState());
                        }
                        if (which == Case.STEP_UP) {
                            // Its back a step up with head room over it, open ground beyond: the one way that gains. The roof over
                            // the player's own cell opened too: under it no jump clears a block, and the route finder rightly says so.
                            world.setBlockState(context.getAbsolutePos(new BlockPos(3, 4, 3)), Blocks.AIR.getDefaultState());
                            world.setBlockState(context.getAbsolutePos(new BlockPos(3, 3, 2)), Blocks.AIR.getDefaultState());
                            world.setBlockState(context.getAbsolutePos(new BlockPos(3, 4, 2)), Blocks.AIR.getDefaultState());
                        }
                    }
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 3));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    // STAGED: given (the pack: cobblestone only, as at 303-kindred-196504's Wood stage).
                    inventory.setStack(0, which == Case.PACK ? new ItemStack(Items.COBBLESTONE, 16) : new ItemStack(Items.IRON_SWORD));
                    inventory.selectedSlot = 0;
                    player.setHealth(which == Case.PACK ? 17 : 5); // STAGED: set.
                    player.getHungerManager().setFoodLevel(which == Case.PACK ? 20 : 4);
                    player.getHungerManager().setSaturationLevel(0);
                    // STAGED: placed at the mouth (on open ground, two blocks south), after the player.
                    EntityType<? extends MobEntity> type = switch (which) {
                        case SHOOTER -> EntityType.SKELETON;
                        case CREEPER -> EntityType.CREEPER;
                        default -> EntityType.ZOMBIE;
                    };
                    var relative = new net.minecraft.util.math.Vec3d(3.5, 2, which == Case.OPEN ? 5.5 : 4.5);
                    mob[0] = FixtureGround.hostile(context, type, relative);
                    mob[0].equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    if (which == Case.SHOOTER) mob[0].equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                    if (which == Case.PACK) {
                        var second = FixtureGround.hostile(context, EntityType.ZOMBIE, new net.minecraft.util.math.Vec3d(3.5, 2, 5.5));
                        second.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                        second.setTarget(player);
                    }
                    mob[0].setTarget(player);
                    start[0] = world.getTime();
                    startHealth[0] = mob[0].getHealth();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(18000);
                    long now = context.getWorld().getTime() - start[0];
                    boolean struck = mob[0].getHealth() < startHealth[0] || !mob[0].isAlive();
                    boolean settled = which == Case.DEAD_END ? struck : !backOffs.isEmpty();
                    if (end[0] == null && (!deaths.isEmpty() || settled || now >= WATCH)) {
                        end[0] = (deaths.isEmpty() ? "lived, health " + f.player().getHealth() : "died") + " at tick " + now
                                + "; the mob " + (mob[0].isAlive() ? String.format(java.util.Locale.ROOT, "%.0f of %.0f", mob[0].getHealth(), mob[0].getMaxHealth()) : "dead")
                                + "; " + starts.size() + " fight(s) started, " + backOffs.size() + " back-off line(s), " + noWay.size()
                                + " no-way-off line(s); steps " + steps;
                        KindredMod.LOGGER.info("Back-off wall ({}): {}", name, end[0]);
                    }
                    context.assertTrue(end[0] != null, "Watching: " + now);
                })
                .createAndAdd(() -> {
                    switch (which) {
                        case DEAD_END -> {
                            context.assertTrue(!starts.isEmpty() && (mob[0].getHealth() < startHealth[0] || !mob[0].isAlive()),
                                    "In a dead end with a zombie at its mouth, it fought it and struck it: " + end[0]);
                            context.assertTrue(!noWay.isEmpty(), "It said it had no walkable way off: " + end[0]);
                        }
                        case STEP_UP, OPEN, SHOOTER -> {
                            context.assertTrue(!backOffs.isEmpty(), "It still backed off: " + end[0]);
                            context.assertTrue(noWay.isEmpty(), "It never said it had no walkable way off: " + end[0]);
                        }
                        case PACK -> context.assertTrue(noWay.isEmpty(), "Outmatched by two zombies, no fight was taken for want of a way off: " + end[0]);
                        case CREEPER -> { }
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
