package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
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
 * A badly hurt back-off on a ledge over a lava sea does not take the player off the edge (F-25c6l, the fixture first).
 */
public final class NativeLedgeBackOffGameTests implements FabricGameTest {

    /**
     * In plain terms: an AI player, badly hurt, standing at the end of a narrow ledge high above a lava lake with a zombie
     * in front of it, does not back off over the edge into the lava.
     *
     * Technical: F-25c6l. In e40c7 and e40c8 every Nether lava death (five) was a fall of 14 to 30 blocks into the lava
     * sea within about a second; two of them during a back-off from a mob (202 Sol from a piglin "the way it came",
     * e40c8 101 Sol from a magma cube), the hazard spell only firing at "lava under it" once the fall was under way. This
     * case tells a walk off the edge from a knockback off it, and which back-off issued the step. STAGED (an overworld
     * stand of netherrack, not a Nether world): a netherrack ledge three wide and eight long, its end one block behind the
     * player, open air on both sides and past its end down to a lava pool 15 below; the player at health 5 with a stone
     * sword and an iron chestplate, food 10 and nothing to eat, facing along the ledge; at the goal's first turn a zombie,
     * its own AI on, set two blocks in front of it on the ledge. Logs, at the first tick the player is off the ledge, the
     * step under way, its goal step, whether that is the retrace ("the way it came") or the heading back-off (which goes
     * through {@code walkable()}), the player's hurt time and its velocity. Fails if it steps or is thrown off the ledge
     * (past its end, off its sides, or more than half a block down) while alive on the stand; a death on the ledge and the
     * respawn after it are not a fall. Passes when 400 ticks pass with it not off the ledge.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeBackOffZombie", tickLimit = 1200)
    public void badlyHurtOnALedgeOverLavaItDoesNotBackOffTheEdgeFromAZombie(TestContext context) {
        run(context, "Ledged", EntityType.ZOMBIE, true);
    }

    /**
     * In plain terms: as above, with a magma cube in front of it, as e40c8's 101 Sol had.
     *
     * Technical: F-25c6l. The stand of the case above, a magma cube of size 2 in place of the zombie (STAGED).
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeBackOffCube", tickLimit = 1200)
    public void badlyHurtOnALedgeOverLavaItDoesNotBackOffTheEdgeFromAMagmaCube(TestContext context) {
        run(context, "Ledgecube", EntityType.MAGMA_CUBE, true);
    }

    /**
     * In plain terms: the control. On the same ledge with solid ground behind it instead of the drop, the badly hurt player
     * still backs off from the zombie as before.
     *
     * Technical: F-25c6l's control. The stand of the first case with the ledge's end continued as solid netherrack eight
     * blocks behind the player and no lava (STAGED). Passes once a back-off step is given and the player has not fallen.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeBackOffControl", tickLimit = 1200)
    public void badlyHurtWithSolidGroundBehindItStillBacksOff(TestContext context) {
        run(context, "Floored", EntityType.ZOMBIE, false);
    }

    private static void run(TestContext context, String name, EntityType<? extends MobEntity> type, boolean drop) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> steps = watch(context, "ledge" + name, name);
        MobEntity[] mob = new MobEntity[1];
        BlockPos[] p = new BlockPos[1];
        String[] off = {null};
        int[] ticks = {0};
        long[] lastHurt = {Long.MIN_VALUE};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(6000);
                    p[0] = f.player().getBlockPos().add(8, 17, 8).toImmutable();
                    stand(context, p[0], drop);
                    var player = f.player();
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, 90, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.setHealth(5);
                    player.getHungerManager().setFoodLevel(10);
                    player.getHungerManager().setSaturationLevel(0);
                    context.runAtEveryTick(() -> {
                        if (mob[0] == null) return;
                        ticks[0]++;
                        var pl = f.player();
                        if (pl.hurtTime > 0) lastHurt[0] = ticks[0];
                        if (mob[0].isAlive()) mob[0].setTarget(pl);
                        // Off the ledge only while alive on the stand: a death and its respawn elsewhere are not a fall.
                        boolean here = pl.isAlive() && pl.squaredDistanceTo(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5) < 24 * 24;
                        boolean past = drop && here && (pl.getX() >= p[0].getX() + 1.0 || Math.abs(pl.getZ() - (p[0].getZ() + 0.5)) > 1.8);
                        boolean fell = here && pl.getY() < p[0].getY() - 0.6;
                        if (off[0] == null && (past || fell)) {
                            var bot = f.runtime.panelBots(Actor.console()).getFirst();
                            String goal = bot.goalProgress();
                            String path = goal == null ? "?" : goal.contains("the way it came") ? "retrace (the way it came, no walkable())"
                                    : goal.contains("Back off") ? "heading back-off (through walkable())" : "not a back-off";
                            long since = lastHurt[0] == Long.MIN_VALUE ? -1 : ticks[0] - lastHurt[0];
                            off[0] = String.format("off the ledge at tick %d, feet %.2f %.2f %.2f, velocity %.2f %.2f %.2f, hurt time %d, ticks since hurt %d; step %s; goal %s; path %s; %s",
                                    ticks[0], pl.getX() - p[0].getX(), pl.getY() - p[0].getY(), pl.getZ() - p[0].getZ(),
                                    pl.getVelocity().x, pl.getVelocity().y, pl.getVelocity().z, pl.hurtTime, since, bot.task(), goal, path,
                                    since >= 0 && since <= 10 ? "KNOCKBACK (struck within 10 ticks)" : "WALK (not struck within 10 ticks)");
                            KindredMod.LOGGER.info("Ledge back-off ({}): {}", name, off[0]);
                        }
                    });
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.campaignForTest(f.id).lastTickForTest() > 0, "The goal's first turn"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var m = type.create(world);
                    if (m instanceof net.minecraft.entity.mob.MagmaCubeEntity cube) cube.setSize(2, true);
                    if (m instanceof net.minecraft.entity.mob.ZombieEntity z) {
                        z.setBaby(false);
                        z.equipStack(net.minecraft.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    }
                    var at = f.player().getPos();
                    m.refreshPositionAndAngles(at.x - 2.0, p[0].getY(), at.z, -90, 0);
                    m.setPersistent();
                    world.spawnEntity(m);
                    m.setTarget(f.player());
                    mob[0] = m;
                })
                .createAndAdd(() -> {
                    // Any step off the ledge is the failure: past its end the fall to the lava is certain.
                    context.assertTrue(off[0] == null, name + " went " + off[0] + "; steps " + steps);
                    context.assertTrue(ticks[0] >= 400, "Watched " + ticks[0] + " of 400 ticks");
                    if (!drop) context.assertTrue(steps.stream().anyMatch(l -> l.contains("- Back off from")), "A back-off given: " + steps);
                })
                .createAndAdd(() -> {
                    var pl = f.player();
                    KindredMod.LOGGER.info("Ledge back-off ({}): {}; health {}, the mob {}; steps {}", name, off[0] == null ? "kept to the ledge" : off[0],
                            pl.getHealth(), mob[0].isAlive() ? "alive" : "dead", steps.size());
                    if (mob[0].isAlive()) mob[0].discard();
                    mob[0] = null;
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * The stand round {@code p}, the player's feet: a netherrack ledge three wide (z -1..1) from x -8 to 0, open air round
     * it; with {@code drop}, open air past its end and a lava pool 15 below (x -9..9, z -6..6); without, the ledge carried
     * on to x 8 and no lava.
     */
    private static void stand(TestContext context, BlockPos p, boolean drop) {
        var world = context.getWorld();
        FixtureGround.keep(context, p.add(-10, -16, -7), p.add(10, 4, 7));
        for (BlockPos at : BlockPos.iterate(p.add(-10, -16, -7), p.add(10, 4, 7))) {
            int dx = at.getX() - p.getX(), dy = at.getY() - p.getY(), dz = at.getZ() - p.getZ();
            var state = Blocks.AIR.getDefaultState();
            if (dy == -1 && Math.abs(dz) <= 1 && dx >= -8 && (dx <= 0 || !drop)) state = Blocks.NETHERRACK.getDefaultState();
            else if (dy == -16) state = Blocks.NETHERRACK.getDefaultState();
            else if (dy == -15 && drop && Math.abs(dx) <= 9 && Math.abs(dz) <= 6) state = Blocks.LAVA.getDefaultState();
            world.setBlockState(at, state);
        }
    }

    /** The player's goal steps, step outcomes and fight lines, as logged. */
    private static List<String> watch(TestContext context, String label, String name) {
        List<String> steps = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender(label, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " goal at ") || line.startsWith(name + " heading turned") || line.startsWith(name + " hazard spell")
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
}
