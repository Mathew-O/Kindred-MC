package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A back-off in the Nether whose way down is a step onto a one-wide walk over the lava sea does not run off that walk
 * (F-25c6l1).
 */
public final class NativeBackOffEdgeGameTests implements FabricGameTest {

    /**
     * In plain terms: an AI player in the Nether, badly hurt, backing off from an angry piglin across a fortress-like deck
     * whose only way on is a drop of two blocks onto a walk one block wide with the lava sea below, does not run off the
     * walk into the lava.
     *
     * Technical: F-25c6l1, the heading back-off. e40c8 505 Sol and 101 Sol fell 15 to 26 blocks into the lava sea during
     * "Back off from piglin" and "Back off from magma_cube", the walk reported BLOCKED only once the fall was under way. The
     * back-off's walk is a sprint (`native_goto` with sprint), which runs on past a waypoint where the route changes level.
     * STAGED: the player crosses into the Nether through a lit portal on its own End goal; there it is set (the setting
     * STAGED) on a netherrack deck three wide (x -8..0, z -1..1) built in cleared air over a lava sea 16 below, with a
     * landing two blocks down at x 1, z 0, that carries on as a walk one wide along +z to z 10; health 5, a stone sword, an iron chestplate and helmet,
     * food 10 with nothing to eat; at the goal's next turn an angry piglin with a golden sword four blocks toward -x.
     * Straight away (+x) cannot be walked, so the back-off's way on is the drop to the landing. Logs, at the first tick it is
     * below the walk while alive, where it was, its velocity, whether it was sprinting the tick before, its hurt time, its
     * step and goal. Fails if it falls below the walk; passes when a back-off was given and 400 ticks pass with it on the
     * stand.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "backOffEdgePiglin", tickLimit = 2400)
    public void inTheNetherBackingOffFromAPiglinDownAStepItDoesNotRunOffTheWalk(TestContext context) {
        run(context, "Edgepig", EntityType.PIGLIN, 2, false);
    }

    /**
     * In plain terms: as above, with a magma cube after it and a step of one block, as e40c8's 101 Sol had.
     *
     * Technical: F-25c6l1. The stand of the case above with the landing one block down, a magma cube of size 2 (STAGED).
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "backOffEdgeCube", tickLimit = 2400)
    public void inTheNetherBackingOffFromAMagmaCubeDownAStepItDoesNotRunOffTheWalk(TestContext context) {
        run(context, "Edgecube", EntityType.MAGMA_CUBE, 1, false);
    }

    /**
     * In plain terms: an AI player that came up a step from a walk one block wide over the Nether's lava sea, badly hurt
     * and backing off from a piglin the way it came, does not run off that walk at the turn.
     *
     * Technical: F-25c6l1, the retrace. e40c7 202 Sol fell 14 blocks on "Back off from piglin the way it came", the walk
     * BLOCKED once falling. The stand of the first case with the landing one block down; the player set at the walk's far
     * end (x 1, z 10) and moved one cell along it every ten ticks (a staged walk, so its trail holds the walk), up the step
     * onto the deck and in to x -3, z 0; then health 5 and the piglin at x -7, so the way it came leads down the step and
     * round the turn.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "backOffEdgeRetrace", tickLimit = 2800)
    public void inTheNetherBackingOffTheWayItCameDownAStepItDoesNotRunOffTheWalk(TestContext context) {
        run(context, "Edgeback", EntityType.PIGLIN, 1, true);
    }

    private static void run(TestContext context, String name, EntityType<? extends MobEntity> type, int drop, boolean retrace) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> steps = watch(context, "edge" + name, name);
        MobEntity[] mob = new MobEntity[1];
        BlockPos[] p = new BlockPos[1];
        String[] off = {null};
        int[] ticks = {0};
        long[] lastHurt = {Long.MIN_VALUE};
        boolean[] sprintedBefore = {false};
        int[] walked = {0};
        String[] died = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    context.assertTrue(progress != null && progress.startsWith("End: "), "On the End goal in the Nether: " + progress);
                    var player = f.player();
                    var nether = player.getServerWorld();
                    BlockPos here = player.getBlockPos();
                    p[0] = new BlockPos(here.getX() + 24, 90, here.getZ());
                    stand(nether, p[0], drop, true);
                    BlockPos built = p[0];
                    FixtureGround.whenDone(context, () -> stand(nether, built, drop, false));
                    int startX = retrace ? 1 : -2, startZ = retrace ? 10 : 0, startY = retrace ? p[0].getY() - drop : p[0].getY();
                    player.refreshPositionAndAngles(p[0].getX() + startX + 0.5, startY, p[0].getZ() + startZ + 0.5, retrace ? 180 : -90, 0);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    // Armour as the live falls had it (6 to 8), so a blow or two does not end the case before its back-off.
                    player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(net.minecraft.entity.EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    player.setHealth(retrace ? 20 : 5);
                    player.getHungerManager().setFoodLevel(10);
                    player.getHungerManager().setSaturationLevel(0);
                    context.runAtEveryTick(() -> {
                        if (p[0] == null) return;
                        var pl = f.player();
                        if (pl == null) return;
                        if (mob[0] != null && died[0] == null && off[0] == null && !pl.isAlive()) {
                            died[0] = String.format("died on the stand at tick %d, feet %.2f %.2f %.2f", ticks[0], pl.getX() - p[0].getX(), pl.getY() - p[0].getY(), pl.getZ() - p[0].getZ());
                        }
                        if (mob[0] == null) { sprintedBefore[0] = pl.isSprinting(); return; }
                        ticks[0]++;
                        if (pl.hurtTime > 0) lastHurt[0] = ticks[0];
                        if (mob[0].isAlive()) mob[0].setTarget(pl);
                        boolean here2 = pl.isAlive() && pl.getServerWorld().getRegistryKey() == World.NETHER
                                && pl.squaredDistanceTo(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5) < 32 * 32;
                        boolean fell = here2 && (pl.getY() < p[0].getY() - drop - 1.5 || pl.isInLava());
                        if (off[0] == null && fell) {
                            var bot = f.runtime.panelBots(Actor.console()).getFirst();
                            String goal = bot.goalProgress();
                            String path = goal == null ? "?" : goal.contains("the way it came") ? "retrace (the way it came)"
                                    : goal.contains("Back off") ? "heading back-off" : "not a back-off";
                            long since = lastHurt[0] == Long.MIN_VALUE ? -1 : ticks[0] - lastHurt[0];
                            off[0] = String.format("off the walk at tick %d, feet %.2f %.2f %.2f, velocity %.2f %.2f %.2f, sprinting the tick before %s, hurt time %d, ticks since hurt %d; step %s; goal %s; path %s; %s",
                                    ticks[0], pl.getX() - p[0].getX(), pl.getY() - p[0].getY(), pl.getZ() - p[0].getZ(),
                                    pl.getVelocity().x, pl.getVelocity().y, pl.getVelocity().z, sprintedBefore[0], pl.hurtTime, since,
                                    bot.task(), goal, path, since >= 0 && since <= 10 ? "KNOCKBACK (struck within 10 ticks)" : "WALK (not struck within 10 ticks)");
                            KindredMod.LOGGER.info("Back-off edge ({}): {}", name, off[0]);
                        }
                        sprintedBefore[0] = pl.isSprinting();
                    });
                })
                .createAndAdd(() -> {
                    if (!retrace) return;
                    // STAGED walk: one cell every ten ticks down the walk to the landing, up the step and in along the deck.
                    var pl = f.player();
                    int x = (int) Math.floor(pl.getX()) - p[0].getX(), z = (int) Math.floor(pl.getZ()) - p[0].getZ();
                    if (context.getTick() % 10 == 0 && walked[0] < 40) {
                        walked[0]++;
                        if (z > 0) pl.refreshPositionAndAngles(p[0].getX() + 1.5, p[0].getY() - drop, p[0].getZ() + z - 1 + 0.5, 180, 0);
                        else if (x > -3) pl.refreshPositionAndAngles(p[0].getX() + x - 1 + 0.5, p[0].getY(), p[0].getZ() + 0.5, 90, 0);
                        pl.fallDistance = 0;
                    }
                    context.assertTrue(x <= -3 && Math.abs(z) <= 1, "Walked in to x " + x + ", z " + z);
                })
                .createAndAdd(() -> {
                    var pl = f.player();
                    pl.setHealth(5);
                    var world = pl.getServerWorld();
                    var m = type.create(world);
                    if (m instanceof net.minecraft.entity.mob.MagmaCubeEntity cube) cube.setSize(2, true);
                    if (m instanceof net.minecraft.entity.mob.PiglinEntity piglin) {
                        // STAGED anger: the piglin made angry at the player (a player without gold is its target anyway).
                        piglin.setBaby(false);
                        piglin.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
                        piglin.getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ANGRY_AT, pl.getUuid(), 600);
                    }
                    double mx = retrace ? p[0].getX() - 7 + 0.5 : pl.getX() - 4.0;
                    m.refreshPositionAndAngles(mx, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                    m.setPersistent();
                    world.spawnEntity(m);
                    m.setTarget(pl);
                    mob[0] = m;
                    FixtureGround.whenDone(context, () -> { if (m.isAlive()) m.discard(); });
                })
                .createAndAdd(() -> {
                    // Any fall below the walk is the failure: past the walk's sides the fall to the lava is certain.
                    context.assertTrue(off[0] == null, name + " went " + off[0] + "; steps " + steps);
                    context.assertTrue(ticks[0] >= 400, "Watched " + ticks[0] + " of 400 ticks");
                    context.assertTrue(steps.stream().anyMatch(l -> l.contains("- Back off from")), "A back-off given: " + steps);
                })
                .createAndAdd(() -> {
                    var pl = f.player();
                    KindredMod.LOGGER.info("Back-off edge ({}): {}; health {}, the mob {}; steps {}", name, off[0] != null ? off[0] : died[0] != null ? died[0] + " (not a fall)" : "kept to the walk",
                            pl.getHealth(), mob[0].isAlive() ? "alive" : "dead", steps);
                    if (mob[0].isAlive()) mob[0].discard();
                    mob[0] = null;
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * The stand round {@code p}, the player's feet on the deck (STAGED, in the Nether): air cleared over x -10..12, z -8..14,
     * from 17 below to 5 above; a lava sea 16 below over netherrack; the deck three wide (z -1..1) from x -8 to 0; a landing
     * {@code drop} blocks down at x 1, z 0, carried on as a walk one wide along +z to z 10. With {@code build} false the
     * chunks are let go.
     */
    private static void stand(ServerWorld world, BlockPos p, int drop, boolean build) {
        for (int cx = (p.getX() - 10) >> 4; cx <= (p.getX() + 12) >> 4; cx++)
            for (int cz = (p.getZ() - 8) >> 4; cz <= (p.getZ() + 14) >> 4; cz++) world.setChunkForced(cx, cz, build);
        if (!build) return;
        for (BlockPos at : BlockPos.iterate(p.add(-10, -17, -8), p.add(12, 5, 14))) {
            int dx = at.getX() - p.getX(), dy = at.getY() - p.getY(), dz = at.getZ() - p.getZ();
            boolean deck = dy == -1 && Math.abs(dz) <= 1 && dx >= -8 && dx <= 0;
            boolean walk = dy == -1 - drop && dx == 1 && dz >= 0 && dz <= 10;
            var state = Blocks.AIR.getDefaultState();
            if (deck || walk || dy == -17) state = Blocks.NETHERRACK.getDefaultState();
            else if (dy == -16) state = Blocks.LAVA.getDefaultState();
            world.setBlockState(at, state);
        }
    }

    /** The player's goal steps and death lines, as logged. */
    private static List<String> watch(TestContext context, String label, String name) {
        List<String> steps = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender(label, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " goal at ") || line.startsWith(name + " heading turned") || line.startsWith(name + " hazard spell")
                        || line.startsWith(name + " native_goto ") || line.startsWith(name + " died at ")) steps.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return steps;
    }
}
