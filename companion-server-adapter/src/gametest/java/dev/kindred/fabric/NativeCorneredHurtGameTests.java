package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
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
 * Cornered and badly hurt with no way off, the fight is not given and broken off in a loop (F-25c4dh12).
 */
public final class NativeCorneredHurtGameTests implements FabricGameTest {

    /** How long the case is watched, in ticks after the zombie is set down. */
    static final int WATCH = 400;

    /**
     * In plain terms: an AI player shut in a small cell at night with a zombie, badly hurt, empty-handed and with no way
     * off, either fights the zombie or does something else about it; it does not start and stop the same fight over and
     * over while the zombie hits it.
     *
     * Technical: F-25c4dh12, e40c11 31102026 Kindred (97a9e8f): in End: Prepare, sealed in its night shelter, no sword or
     * armour, a zombie took it to 3.7; its back-off was refused ("No walkable route"), {@code defend()} fell through to
     * "Fight zombie", the running fight was cancelled "Badly hurt; break off the fight" and given again: 16 fight starts in
     * 6 s, dead. The break-off counts the player cornered only with a mob on foot under 3.0 ({@code onFootInReach}) or a
     * back-off still refused; its own crit jump and the knockback of its punch carry a zombie at the edge of reach past 3.0,
     * and the refusal lapses after 100 ticks. STAGED: a sealed obsidian cell five long, one wide and three high on a stone
     * floor, dark (no torch, no sky); the player at one end, health 4, food 17 and no saturation, nothing in its inventory
     * (nothing to wall the zombie off with; live it held sand and, pressed, did not); the goal started; at its first turn a
     * zombie set down 2.85 east, in reach, its own AI off and its target kept on the player; a blow of 0.05 from it every
     * 10 ticks (it presses the player, as the live zombie did, without killing it); knocked past 3.0, it is set back at
     * 2.85 30 ticks later (it walks back into reach). Fails on a second fight broken off for its health, or two in a row
     * (the loop); passes otherwise, once the zombie is dead, the player dead or {@link #WATCH} ticks are over. The player's
     * death is reported, not judged.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "corneredHurt", tickLimit = 900)
    public void sealedInWithAZombieBadlyHurtAndUnarmedItDoesNotLoopTheFight(TestContext context) {
        scene(context, "Sealed", "corneredHurt", 1, WATCH, false);
    }

    /**
     * In plain terms: the same with a zombie twice as hard to kill, so that the fight is longer than the time the player is first held
     * to it.
     *
     * Technical: F-25c4dh12's twin, STAGED: the zombie's health doubled, watched {@link #LONG_WATCH} ticks. In train #999 (shard 2,
     * job 160502120062) Sealed's zombie outlived the hold of 200 ticks after fourteen blows, and the loop was back.
     */
    @GameTest(templateName = FixtureGround.WIDE, batchId = "corneredHurtLong", tickLimit = 1100)
    public void sealedInWithAZombieThatOutlastsTheHoldItDoesNotLoopTheFight(TestContext context) {
        scene(context, "Sealedlong", "corneredHurtLong", 2, LONG_WATCH, false);
    }

    /**
     * In plain terms: held to that long fight, the player leaves it once a way off opens behind it.
     *
     * Technical: a guard for F-25c4dh12's hold that runs on, STAGED: the twin's cell and zombie; {@link #OPENS} ticks in, past the end of the first hold, the
     * wall at its back is opened on a passage {@link #PASSAGE} long. The way off is looked for as a hold runs out, so it is out of the cell
     * within one hold and the time to walk.
     */
    @GameTest(templateName = FixtureGround.WIDE, batchId = "corneredHurtOpens", tickLimit = 1100)
    public void heldToALongFightItLeavesOnceAWayOffOpens(TestContext context) {
        scene(context, "Sealedopen", "corneredHurtOpens", 4, LONG_WATCH, true);
    }

    /** When the wall is opened; how far the passage goes; and within how many ticks of it the player is to be out of the cell. */
    static final int OPENS = 250, PASSAGE = 12, LEAVES_WITHIN = 280;

    /** How long the twin is watched. */
    static final int LONG_WATCH = 700;

    private static void scene(TestContext context, String name, String label, int healths, int watch, boolean opens) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> steps = watch(context, label, name);
        ZombieEntity[] zombie = new ZombieEntity[1];
        BlockPos[] p = new BlockPos[1];
        int[] ticks = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(18000);
                    p[0] = f.player().getBlockPos().add(opens ? 20 : 0, 0, opens ? 10 : 0).toImmutable(); // The passage behind it stays on the plot.
                    cell(context, p[0]);
                    var player = f.player();
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    // Empty-handed: nothing to wall the zombie off with (STAGED; live it held sand and, pressed, did not).
                    player.setHealth(4);
                    player.getHungerManager().setFoodLevel(17);
                    player.getHungerManager().setSaturationLevel(0);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.campaignForTest(f.id).lastTickForTest() > 0, "The goal's first turn"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var z = EntityType.ZOMBIE.create(world);
                    z.refreshPositionAndAngles(p[0].getX() + 0.5 + 2.85, p[0].getY(), p[0].getZ() + 0.5, 90, 0);
                    z.setAiDisabled(true);
                    z.setBaby(false);
                    z.setPersistent();
                    if (healths > 1) {
                        z.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(z.getMaxHealth() * healths);
                        z.setHealth(z.getMaxHealth());
                    }
                    world.spawnEntity(z);
                    z.setTarget(f.player());
                    zombie[0] = z;
                    f.player().damage(world.getDamageSources().mobAttack(z), 0.05f);
                    int[] age = {0}, away = {0};
                    context.runAtEveryTick(() -> {
                        if (zombie[0] == null || !zombie[0].isAlive()) return;
                        zombie[0].setTarget(f.player());
                        // STAGED: knocked out of reach (past 3.0), it walks back to 2.85 a second and a half later, as a zombie does.
                        if (f.player().isAlive() && f.player().distanceTo(zombie[0]) > 3.0) {
                            if (++away[0] >= 30) {
                                away[0] = 0;
                                var at = f.player().getPos();
                                zombie[0].refreshPositionAndAngles(at.x + 2.85, p[0].getY(), p[0].getZ() + 0.5, 90, 0);
                            }
                        } else away[0] = 0;
                        // STAGED: a light blow from it every half second (its own AI off), so it presses the player as the live zombie did.
                        if (age[0]++ % 10 == 0 && f.player().isAlive()) f.player().damage(context.getWorld().getDamageSources().mobAttack(zombie[0]), 0.05f);
                    });
                })
                .createAndAdd(() -> {
                    ticks[0]++;
                    if (opens) {
                        var world = context.getWorld();
                        if (ticks[0] == 1) {
                            FixtureGround.keep(context, p[0].add(-PASSAGE - 2, -1, -2), p[0].add(-1, 4, 2));
                            for (BlockPos at : BlockPos.iterate(p[0].add(-PASSAGE - 1, -1, -1), p[0].add(-2, 3, 1))) {
                                boolean inside = at.getX() >= p[0].getX() - PASSAGE && at.getZ() == p[0].getZ() && at.getY() >= p[0].getY() && at.getY() <= p[0].getY() + 2;
                                world.setBlockState(at, at.getY() == p[0].getY() - 1 ? Blocks.STONE.getDefaultState() : inside ? Blocks.AIR.getDefaultState() : Blocks.OBSIDIAN.getDefaultState());
                            }
                        }
                        if (ticks[0] == OPENS) for (int y = 0; y <= 2; y++) world.setBlockState(p[0].add(-1, y, 0), Blocks.AIR.getDefaultState());
                        context.assertTrue(f.player().isAlive(), "Alive to leave, " + ticks[0] + " ticks in; its steps: " + tail(steps));
                        boolean out = f.player().getX() < p[0].getX() - 2;
                        context.assertTrue(out || ticks[0] < OPENS + LEAVES_WITHIN, "Out of its cell within " + LEAVES_WITHIN + " ticks of the way off; its steps: " + tail(steps));
                        context.assertTrue(out, "Watching: " + ticks[0]);
                        return;
                    }
                    String fault = flips(steps);
                    context.assertTrue(fault == null, fault == null ? "" : fault + "; its steps: " + tail(steps));
                    boolean over = zombie[0].isDead() || !f.player().isAlive() || ticks[0] >= watch;
                    context.assertTrue(over, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Cornered hurt fixture {}: {} fight start(s), {} broken off for its health, zombie {}, player {} at {} ticks",
                            name, starts(steps), breakOffs(steps), zombie[0].isDead() ? "dead" : "alive",
                            f.player().isAlive() ? "alive at " + f.player().getHealth() : "dead", ticks[0]);
                    if (zombie[0].isAlive()) zombie[0].discard();
                    zombie[0] = null;
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static final String BREAK_OFF = " native_fight CANCELLED: Badly hurt; break off the fight";

    private static List<String> watch(TestContext context, String label, String name) {
        List<String> steps = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender(label, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " native_") || line.startsWith(name + " goal at ") || line.startsWith(name + " fight starts with ")
                        || line.startsWith(name + " died at ")) steps.add(line);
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

    private static long starts(List<String> steps) {
        return steps.stream().filter(l -> l.contains(" fight starts with ")).count();
    }

    private static long breakOffs(List<String> steps) {
        return steps.stream().filter(l -> l.contains(BREAK_OFF)).count();
    }

    /** A second fight broken off for its health, or two in a row with only a fight's start between them; else null. */
    private static String flips(List<String> steps) {
        boolean last = false;
        for (String line : steps) {
            if (line.contains(" fight starts with ")) continue;
            boolean breakOff = line.contains(BREAK_OFF);
            if (breakOff && last) return "Two fights in a row broken off for its health: " + line;
            last = breakOff;
        }
        long n = breakOffs(steps);
        return n > 1 ? n + " fights broken off for its health" : null;
    }

    private static String tail(List<String> steps) {
        var last = steps.subList(Math.max(0, steps.size() - 8), steps.size());
        String text = String.join(" | ", last);
        return text.length() > 600 ? text.substring(text.length() - 600) : text;
    }

    /**
     * A sealed obsidian cell over {@code p}: five long east (x 0..4), one wide, three high, a stone floor; dark (no torch,
     * no sky), and no way out for a player with no pickaxe.
     */
    private static void cell(TestContext context, BlockPos p) {
        var world = context.getWorld();
        FixtureGround.keep(context, p.add(-2, -1, -2), p.add(6, 4, 2));
        for (BlockPos at : BlockPos.iterate(p.add(-1, -1, -1), p.add(5, 3, 1))) {
            boolean inside = at.getX() >= p.getX() && at.getX() <= p.getX() + 4 && at.getZ() == p.getZ()
                    && at.getY() >= p.getY() && at.getY() <= p.getY() + 2;
            world.setBlockState(at, at.getY() == p.getY() - 1 ? Blocks.STONE.getDefaultState()
                    : inside ? Blocks.AIR.getDefaultState() : Blocks.OBSIDIAN.getDefaultState());
        }
    }
}
