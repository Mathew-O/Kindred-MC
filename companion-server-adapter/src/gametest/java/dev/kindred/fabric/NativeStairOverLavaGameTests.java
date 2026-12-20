package dev.kindred.fabric;

import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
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
 * In plain terms: a GameTest: a player at the mouth of a tunnel it cut through a netherrack cliff, with a lava sea
 * fifteen blocks below and a ledge four up across the gap, is sent on to the ledge. It must not drop into the lava on
 * the way: a staircase that cannot be built from the mouth is not to be jumped off the edge.
 *
 * Technical: F-25c6l2, the stair fall from 505 Echo on E-40 (build 2933f74): "Make a way north for a fortress: stairs
 * up 4" from a tunnel mouth at -15,49,-35 ended "The jump did not land on the step" with Echo already at -15,48,-36,
 * and it fell to the lava at Y31. STAGED: the overworld test field, the cliff, gap, ledge and lava set by the test,
 * and the route given by {@code nativeRouteTo} rather than the fortress search, its next leg given as soon as one ends.
 * The mouth under the tunnel's own ceiling (LOW), open to the sky (OPEN), come to with a jog (JOG), with a jag of the cliff
 * beside the first step so it takes no filler (SIDE, SIDEJOG), come to up a block (STEPUP). All pass on main: 0 falls in
 * 120 runs, so F-25c6l2 is not reproduced and these guard its fix. CUT checks the unlanded-step line its cause will be
 * read from.
 */
public final class NativeStairOverLavaGameTests implements FabricGameTest {
    enum Mouth { LOW, OPEN, JOG, SIDE, SIDEJOG, STEPUP, CUT }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "stairLavaLow", tickLimit = 1400)
    public void aStairFromATunnelMouthOverLavaDoesNotDropIt(TestContext context) {
        run(context, "Lowmouth", Mouth.LOW);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "stairLavaOpen", tickLimit = 1400)
    public void aStairFromAnOpenMouthOverLavaDoesNotDropIt(TestContext context) {
        run(context, "Openmouth", Mouth.OPEN);
    }

    /** As 505 Echo came: along a tunnel one to the west, a jog east one cell short of the face, and on to the mouth. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "stairLavaJog", tickLimit = 1400)
    public void aStairAfterAJogToTheMouthOverLavaDoesNotDropIt(TestContext context) {
        run(context, "Jogmouth", Mouth.JOG);
    }

    /**
     * With no filler: the cliff's jagged side, a block beside the first step's cell and nothing under it, gives the step a
     * face of its own, so it is set in the air with nothing beneath. 505 Echo's flight was refused with no block placed at
     * all, so its first step had such a face: no filler went in from the ground.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "stairLavaSide", tickLimit = 1400)
    public void aStairSetAgainstTheCliffsSideOverLavaDoesNotDropIt(TestContext context) {
        run(context, "Sidemouth", Mouth.SIDE);
    }

    /**
     * Come to the mouth up a block: the tunnel's floor one lower behind it, so the walk's last move is a jump, and the
     * staircase begins as soon as it lands (vanilla lets a held jump go again only after ten ticks).
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "stairLavaStepUp", tickLimit = 1400)
    public void aStairBegunOnLandingFromAStepUpDoesNotDropIt(TestContext context) {
        run(context, "Stepmouth", Mouth.STEPUP);
    }

    /**
     * The open mouth, the player stopped on its first step's jump: the step ended in the air is logged with its flight,
     * tick by tick from the jump, the record a fall from a staircase is read from (F-25c6l2).
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "stairLavaCut", tickLimit = 1400)
    public void aStepCutShortInTheAirIsLoggedWithItsFlight(TestContext context) {
        run(context, "Cutmouth", Mouth.CUT);
    }

    /** As the last, come to the mouth as 505 Echo came, with the jog. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "stairLavaSideJog", tickLimit = 1400)
    public void aStairSetAgainstTheCliffsSideAfterAJogDoesNotDropIt(TestContext context) {
        run(context, "Sidejog", Mouth.SIDEJOG);
    }


    private static void run(TestContext context, String name, Mouth mouth) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = watch(context, "stairLava" + name, name);
        BlockPos[] o = new BlockPos[1];
        String[] fell = {null};
        int[] ticks = {0};
        boolean[] routed = {false}, reached = {false};
        int[] given = {0}, lastGiven = {0};
        boolean[] paused = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    o[0] = f.player().getBlockPos().add(0, 20, 0).toImmutable();
                    cliff(context, o[0], mouth);
                    var player = f.player();
                    // JOG starts three back in the west tunnel, facing north.
                    boolean jog = mouth == Mouth.JOG || mouth == Mouth.SIDEJOG;
                    double sx = jog ? -0.5 : 0.5, sz = jog || mouth == Mouth.STEPUP ? 3.5 : 0.5;
                    player.refreshPositionAndAngles(o[0].getX() + sx, o[0].getY() - (mouth == Mouth.STEPUP ? 1 : 0), o[0].getZ() + sz, 180, 0);
                    player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.NETHERRACK, 32));
                    context.runAtEveryTick(() -> {
                        if (!routed[0]) return;
                        ticks[0]++;
                        var pl = f.player();
                        if (pl == null) return;
                        boolean here = pl.isAlive() && pl.squaredDistanceTo(o[0].getX() + 0.5, o[0].getY(), o[0].getZ() + 0.5) < 24 * 24;
                        if (here && pl.getBlockPos().equals(goal(o[0])) && pl.isOnGround()) reached[0] = true;
                        // CUT: stopped on the rise of its first jump, over the gap.
                        if (mouth == Mouth.CUT && !paused[0] && !pl.isOnGround() && pl.getY() > o[0].getY() + 0.3) {
                            paused[0] = true;
                            f.runtime.nativeLifecycle(f.source, "stop", f.id);
                        }
                        // A route is carried out a leg at a time: the next leg is given as soon as one ends, as the campaign does (six at most).
                        if (here && !reached[0] && fell[0] == null && !paused[0] && given[0] < 6 && ticks[0] - lastGiven[0] >= 3
                                && !f.runtime.nativeActivityStatus(Actor.console(), f.id).phase().equals("ACTIVE")) {
                            given[0]++;
                            lastGiven[0] = ticks[0];
                            f.runtime.nativeRouteTo(f.source, f.id, goal(o[0]));
                        }
                        if (fell[0] == null && (!pl.isAlive() || here && pl.getY() < o[0].getY() - 1.5)) {
                            var bot = f.runtime.panelBots(Actor.console()).getFirst();
                            fell[0] = String.format("fell at tick %d, feet %.2f %.2f %.2f, velocity %.2f %.2f %.2f; step %s; lines %s",
                                    ticks[0], pl.getX() - o[0].getX(), pl.getY() - o[0].getY(), pl.getZ() - o[0].getZ(),
                                    pl.getVelocity().x, pl.getVelocity().y, pl.getVelocity().z, bot.task(), lines);
                            KindredMod.LOGGER.info("Stair over lava ({}): {}", name, fell[0]);
                        }
                    });
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "In the mouth"))
                .createAndAdd(() -> {
                    given[0]++;
                    f.runtime.nativeRouteTo(f.source, f.id, goal(o[0]));
                    routed[0] = true;
                })
                .createAndAdd(() -> {
                    context.assertTrue(fell[0] == null, "It did not drop off the edge: " + fell[0]);
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    context.assertTrue(reached[0] || ticks[0] >= 400 && !activity.phase().equals("ACTIVE"),
                            "Reached the ledge or stopped safe in the mouth: " + f.player().getBlockPos().subtract(o[0]).toShortString() + " " + activity);
                })
                .createAndAdd(() -> {
                    if (mouth != Mouth.CUT) return;
                    var traced = lines.stream().filter(line -> line.startsWith(name + " staircase step ended unlanded (")).toList();
                    context.assertTrue(paused[0] && traced.size() == 1 && traced.getFirst().contains("[jump:"),
                            "The step cut short in the air logged once with its flight from the jump: " + lines);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Stair over lava ({}): {} after {} ticks, at {}; lines {}", name,
                            reached[0] ? "reached the ledge" : "stopped short", ticks[0], f.player().getBlockPos().subtract(o[0]).toShortString(), lines);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** The ledge's standing cell: four up and seven north (-z) of the mouth. */
    private static BlockPos goal(BlockPos o) {
        return o.add(0, 4, -7);
    }

    /**
     * Round {@code o}, the player's feet in the mouth (STAGED): a netherrack cliff x -3..3, y -5..3, z 0..5 with a tunnel
     * x 0, y 0..1 cut through it to the mouth at z 0; with {@link Mouth#OPEN} the mouth cell is open above. North of it
     * open air over a lava sea (with {@link Mouth#JOG} the tunnel runs at x -1 to z 1 and jogs east into the mouth; with {@link Mouth#SIDE} a jag of the cliff, x 1, y 0..3, stands out beside the first step's cell at z -1) at y -15 (x -6..6, z -12..-1, floor at -16) and a ledge, floor y 3, x -1..1, z -5..-8.
     */
    private static void cliff(TestContext context, BlockPos o, Mouth mouth) {
        var world = context.getWorld();
        FixtureGround.keep(context, o.add(-7, -16, -13), o.add(7, 6, 6));
        for (BlockPos at : BlockPos.iterate(o.add(-7, -16, -13), o.add(7, 6, 6))) {
            int dx = at.getX() - o.getX(), dy = at.getY() - o.getY(), dz = at.getZ() - o.getZ();
            boolean rock = Math.abs(dx) <= 3 && dy >= -5 && dy <= 3 && dz >= 0 && dz <= 5;
            boolean jog = mouth == Mouth.JOG || mouth == Mouth.SIDEJOG;
            boolean tunnel = mouth == Mouth.STEPUP ? dx == 0 && dz >= 0 && dy <= 1 && (dz == 0 ? dy >= 0 : dy >= -1) : dy >= 0 && dy <= 1 && (jog ? dx == -1 && dz >= 1 || dx == 0 && dz <= 1 : dx == 0) && dz >= 0;
            boolean sky = mouth != Mouth.LOW && dx == 0 && dz == 0 && dy >= 2;
            boolean jag = (mouth == Mouth.SIDE || mouth == Mouth.SIDEJOG) && dx == 1 && dy >= 0 && dy <= 3 && dz == -1;
            boolean ledge = dy == 3 && Math.abs(dx) <= 1 && dz >= -8 && dz <= -5;
            var state = Blocks.AIR.getDefaultState();
            if (rock && !tunnel && !sky || jag || ledge || dy == -16) state = Blocks.NETHERRACK.getDefaultState();
            else if (dy == -15 && Math.abs(dx) <= 6 && dz >= -12 && dz <= -1) state = Blocks.LAVA.getDefaultState();
            world.setBlockState(at, state);
        }
    }

    /** The player's goal steps, step outcomes and hazard lines, as logged. */
    private static List<String> watch(TestContext context, String label, String name) {
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender(label, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " native_") || line.startsWith(name + " staircase step ended") || line.startsWith(name + " goal at ") || line.startsWith(name + " hazard spell")
                        || line.startsWith(name + " died at ")) lines.add(line.length() > 600 ? line.substring(0, 600) : line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return lines;
    }
}
