package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A hoglin stuck below a player out of its reach is struck from above where the player's arm reaches it, as a person's
 * would, not only where its feet are within three blocks of the hoglin's (F-25c6p14).
 */
public final class NativeTreedEyeReachGameTests implements FabricGameTest {

    /**
     * In plain terms: an AI player up on its pillar with a hoglin below, close enough to hit, hits it until it is dead and
     * comes down to go on with its work, rather than waiting above it for half an hour.
     *
     * Technical: F-25c6p14, from main-t76's 202 Echo (45 minutes at -111, 47, 158 above a hoglin 2.5 across and 2.0 below:
     * 3.2 feet to feet, out of the treed rule's strike reach, about 2.86 from its eyes to the hoglin's box, inside a
     * player's 3.0). STAGED as NativeHoglinHoldGameTests: the player on its own pillar of two cobblestone with a stone
     * sword, 32 cobblestone and bread, the Nether-portal goal under way; a hoglin on the ground after it, 2.5 across and 2.0
     * below, its AI held so it stays there (said so). Passes if the hoglin is dead within
     * 1,500 ticks of the goal's start, the hoglin never hurt the player, and within 600 ticks of the kill the player has
     * left the spot (3 blocks or more). On main it waits the spell out, 0 strikes.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "treedEyeReach", tickLimit = 2600)
    public void aHoglinStuckBelowWithinTheArmsReachIsStruckFromAboveAndThePlayerGoesOn(TestContext context) {
        run(context, false);
    }

    /**
     * In plain terms: a hoglin below the player but out of the arm's reach is waited out and given up on, as before.
     *
     * Technical: F-25c6p14's guard. STAGED as above, the hoglin 3.5 across (about 3.6 from the eyes to its box). Passes if the spell is given up at its 1,800 ticks with 0 strikes and the hoglin
     * alive, and no F-25c6p14 line.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "treedEyeReachGuard", tickLimit = 2600)
    public void aHoglinBelowOutOfTheArmsReachIsWaitedOutAndGivenUpOnAsBefore(TestContext context) {
        run(context, true);
    }

    /** The real spot's replay (main-t76, run 52014239859, seed 202, `202/replays/world/Echo-197420`), kept with its ground. */
    static final String REAL = "data/kindred_gametest/gametest/f25c6p14/echo-197420.json";
    /**
     * Players hurt by a hoglin, by name; players that killed one, by name, with how far above it they stood (feet to feet);
     * and players whose F-25c6p14 line came. Watched once for the whole suite.
     */
    private static final java.util.Set<String> HURT_BY_HOGLIN = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final java.util.Map<String, Double> KILLED_A_HOGLIN_FROM = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Set<String> LINE_CAME = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final java.util.concurrent.atomic.AtomicBoolean WATCHING = new java.util.concurrent.atomic.AtomicBoolean();

    private static void watch() {
        if (!WATCHING.compareAndSet(false, true)) return;
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (entity instanceof net.minecraft.server.network.ServerPlayerEntity player && source.getAttacker() instanceof HoglinEntity) {
                HURT_BY_HOGLIN.add(player.getName().getString());
            }
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof HoglinEntity && source.getAttacker() instanceof net.minecraft.server.network.ServerPlayerEntity player) {
                KILLED_A_HOGLIN_FROM.put(player.getName().getString(), player.getY() - entity.getY());
            }
        });
        var appender = new AbstractAppender("treedEyeReachLines", null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                int at = line.indexOf(" F-25c6p14: strikes the hoglin from above");
                if (at > 0) LINE_CAME.add(line.substring(0, at));
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        appender.start();
        logContext.getConfiguration().getRootLogger().addAppender(appender, null, null);
        logContext.updateLoggers();
    }

    /**
     * In plain terms: 202 Echo's own spot, played again: on the edge of its own two blocks with a hoglin stuck in a hole
     * below, it kills the hoglin from up there, unhurt.
     *
     * Technical: F-25c6p14, the lead's case REAL. STAGED from the spell replay main-t76 kept at tick 197,420 (the hoglin at
     * -112.87, 45.0, 159.00 with 36 health; Echo at -110.38, 47.0, 158.91 with 20 health, 20 food, an iron sword nearly worn
     * through, a stone sword, a shield, a water bucket, an iron chestplate, meat) by the replay harness: its ground in the
     * Nether, its vitals and kit on its recorded spot, its goal (the dragon) and its goal's memory. STAGED here: the hoglin
     * held where it stood, after the player, its AI held (said so: in the game it stood still there for 86,000 ticks; a
     * fresh scene's hoglin has no target yet and the player would set off before it took one). Passes if the hoglin is
     * killed by the player from above (its feet at least 1.5 over the hoglin's), the player is never hurt by a hoglin, and
     * the F-25c6p14 line comes; it fails if the replay's 3,600 ticks run out first. "At work elsewhere" is not asked here:
     * the recorded ground is 33 blocks across and its ways end at its edge, while NEAR asks it, and the game's console shows
     * Echo out by "stairs up 2" some 210 ticks after the hoglin died. On main it waits the spell out, 0 strikes.
     */
    /** The hoglin's recorded place from Echo's, in Echo-197420: (14.13, 6.0, 17.00) less (16.62, 8.0, 16.91). */
    private static final double[] HOGLIN_FROM_ECHO = {14.131525893741696 - 16.622258788027608, -2.0, 16.996902963134517 - 16.909935071712738};

    @GameTest(templateName = "kindred_gametest:f25c6p14/echo-197420", batchId = "treedEyeReachReal", tickLimit = 4300)
    public void theRealSpotItKillsTheHoglinFromAboveUnhurt(TestContext context) {
        watch();
        JsonObject replay;
        try {
            var file = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest").flatMap(mod -> mod.findPath(REAL)).orElseThrow();
            replay = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException("The real spot's replay could not be read", unreadable);
        }
        int ticks = replay.get("ticks").getAsInt();
        String[] verdict = {null};
        ReplayGameTests.play(context, replay, "f25c6p14-echo-197420", 1, ticks, body -> {
            var hoglins = body.getServerWorld().getEntitiesByClass(HoglinEntity.class, body.getBoundingBox().expand(6), HoglinEntity::isAlive);
            if (hoglins.isEmpty()) throw new net.minecraft.test.GameTestException("No hoglin in the real spot's scene");
            var hoglin = hoglins.getFirst();
            hoglin.setImmuneToZombification(true);
            hoglin.setAiDisabled(true);
            // Where it stood in the game, from the player's recorded spot (the body stands on it now): a scene's mob can be
            // caught mid-fall as its ground settles, and a held one stays where it is caught (it hung 1.5 below once).
            hoglin.refreshPositionAndAngles(body.getX() + HOGLIN_FROM_ECHO[0], body.getY() + HOGLIN_FROM_ECHO[1], body.getZ() + HOGLIN_FROM_ECHO[2],
                    hoglin.getYaw(), hoglin.getPitch());
            hoglin.getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, body);
            KindredMod.LOGGER.info("F-25c6p14 fixture real: {} at {}, the hoglin at {} ({} across, {} below, {} feet to feet), arm's reach {}, in sight {}",
                    body.getName().getString(), body.getPos(), hoglin.getPos(),
                    String.format(java.util.Locale.ROOT, "%.2f", Math.hypot(body.getX() - hoglin.getX(), body.getZ() - hoglin.getZ())),
                    String.format(java.util.Locale.ROOT, "%.2f", body.getY() - hoglin.getY()), String.format(java.util.Locale.ROOT, "%.2f", body.distanceTo(hoglin)),
                    body.canInteractWithEntity(hoglin, 0), body.canSee(hoglin));
        }, body -> {
            if (verdict[0] != null) return verdict[0];
            String name = body.getName().getString();
            if (HURT_BY_HOGLIN.contains(name)) return verdict[0] = "hurt by the hoglin";
            Double above = KILLED_A_HOGLIN_FROM.get(name);
            if (above == null) return null;
            KindredMod.LOGGER.info("F-25c6p14 fixture real: {} killed the hoglin from {} above, line {}, health {}", name,
                    String.format(java.util.Locale.ROOT, "%.2f", above), LINE_CAME.contains(name), body.getHealth());
            if (above < 1.5) return verdict[0] = "the hoglin killed from " + String.format(java.util.Locale.ROOT, "%.2f", above) + " above, not from above";
            return verdict[0] = LINE_CAME.contains(name) ? "" : "no F-25c6p14 line";
        });
    }

    private static void run(TestContext context, boolean far) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        String name = far ? "TreedFar" : "TreedNear";
        List<String> givenUp = new CopyOnWriteArrayList<>();
        List<String> spells = new CopyOnWriteArrayList<>();
        List<String> eye = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("treedEyeReach" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " treed spell given up at ")) givenUp.add(line);
                if (line.startsWith(name + " treed spell at ") && !line.contains(" still on after ")) spells.add(line);
                if (line.startsWith(name + " F-25c6p14")) eye.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        HoglinEntity[] hoglin = {null};
        long[] start = {-1}, dead = {-1};
        double[] stood = new double[3];
        boolean[] hurtByHoglin = {false};
        String[][] verdict = {null, null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(-6, 1, -6)), context.getAbsolutePos(new BlockPos(12, 10, 16)));
                    for (int x = -6; x <= 12; x++) for (int z = -6; z <= 16; z++) {
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, 1, z)), Blocks.STONE.getDefaultState());
                        for (int y = 2; y <= 10; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                    }
                    // STAGED: its pillar, two of cobblestone, as its own pillar-up would leave it (as NativeHoglinHoldGameTests).
                    world.setBlockState(context.getAbsolutePos(new BlockPos(3, 2, 3)), Blocks.COBBLESTONE.getDefaultState());
                    world.setBlockState(context.getAbsolutePos(new BlockPos(3, 3, 3)), Blocks.COBBLESTONE.getDefaultState());
                    var player = f.player();
                    BlockPos origin = context.getAbsolutePos(BlockPos.ORIGIN);
                    player.refreshPositionAndAngles(origin.getX() + 3.5, origin.getY() + 4, origin.getZ() + 3.5, 0, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    // The hoglin on the ground 2.5 across and 2.0 below, as 202 Echo's (3.2 feet to feet, about 2.86 from the
                    // eyes to its box), or 3.5 across for the guard (about 3.6 from the eyes). STAGED: its AI held, so it
                    // stays there after the player (said so: a hoglin's own wandering would make the distance a matter of chance).
                    hoglin[0] = EntityType.HOGLIN.create(world);
                    hoglin[0].refreshPositionAndAngles(origin.getX() + 3.5, origin.getY() + 2, origin.getZ() + 3.5 + (far ? 3.5 : 2.5), 180, 0);
                    hoglin[0].setImmuneToZombification(true); // Out of the Nether it would turn into a zoglin.
                    hoglin[0].setPersistent();
                    hoglin[0].setAiDisabled(true);
                    world.spawnEntity(hoglin[0]);
                    hoglin[0].getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    start[0] = world.getTime();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player.isOnGround() && PortalRunCampaign.outOfReach(player, hoglin[0]), "Up out of its reach on the pillar");
                    context.assertTrue(hoglin[0].getTarget() == player && player.canSee(hoglin[0]),
                            "The hoglin after it and in sight: target " + hoglin[0].getTarget() + ", in sight " + player.canSee(hoglin[0]));
                    KindredMod.LOGGER.info("F-25c6p14 fixture {}: {} feet to feet, arm's reach {}", far ? "guard" : "near",
                            String.format(java.util.Locale.ROOT, "%.2f", player.distanceTo(hoglin[0])), player.canInteractWithEntity(hoglin[0], 0));
                })
                .createAndAdd(() -> {
                    long now = context.getWorld().getTime();
                    var player = f.player();
                    if (player.getRecentDamageSource() != null && player.getRecentDamageSource().getAttacker() == hoglin[0]) hurtByHoglin[0] = true;
                    if (dead[0] < 0 && !hoglin[0].isAlive()) {
                        dead[0] = now;
                        stood[0] = player.getX();
                        stood[1] = player.getY();
                        stood[2] = player.getZ();
                    }
                    if (far) context.assertTrue(!givenUp.isEmpty() || now - start[0] >= 2400, "Not yet given up");
                    else context.assertTrue(dead[0] >= 0 || now - start[0] >= 1500, "The hoglin not yet dead");
                })
                .createAndAdd(() -> kept(context, verdict, 0, () -> {
                    long now = context.getWorld().getTime();
                    KindredMod.LOGGER.info("F-25c6p14 fixture {}: at {} ticks, hoglin alive {} (dead at {}), hurt by it {}, spells {}, given up {}, eye-reach lines {}",
                            far ? "guard" : "near", now - start[0], hoglin[0].isAlive(), dead[0] < 0 ? -1 : dead[0] - start[0], hurtByHoglin[0], spells, givenUp, eye);
                    if (far) {
                        if (givenUp.isEmpty()) return "Not given up within 2,400 ticks";
                        if (!hoglin[0].isAlive()) return "The hoglin died out of the arm's reach";
                        return eye.isEmpty() ? null : "An F-25c6p14 line for a hoglin out of the arm's reach: " + eye;
                    }
                    if (dead[0] < 0) return "The hoglin alive after 1,500 ticks; given up " + givenUp.size() + " time(s)";
                    if (hurtByHoglin[0]) return "Hurt by the hoglin";
                    return eye.isEmpty() ? "No F-25c6p14 line" : null;
                }))
                .createAndAdd(() -> {
                    if (far) return;
                    var player = f.player();
                    double moved = Math.hypot(player.getX() - stood[0], player.getZ() - stood[2]);
                    context.assertTrue(moved >= 3 || context.getWorld().getTime() - dead[0] >= 600, "Not yet gone on");
                })
                .createAndAdd(() -> kept(context, verdict, 1, () -> {
                    if (far) return null;
                    var player = f.player();
                    double moved = Math.hypot(player.getX() - stood[0], player.getZ() - stood[2]);
                    KindredMod.LOGGER.info("F-25c6p14 fixture near: {} ticks after the kill, moved {} from where it struck, now at {}, health {}",
                            context.getWorld().getTime() - dead[0], String.format("%.1f", moved), player.getBlockPos().toShortString(), player.getHealth());
                    if (moved < 3) return "Still at the spot 600 ticks after the kill (moved " + String.format("%.1f", moved) + ")";
                    return hurtByHoglin[0] ? "Hurt by the hoglin" : null;
                }))
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** A check judged once, at the first try of its step, and that verdict repeated at every try after (F-22c181). */
    private static void kept(TestContext context, String[][] verdict, int which, java.util.function.Supplier<String> check) {
        if (verdict[which] == null) verdict[which] = new String[] {check.get()};
        context.assertTrue(verdict[which][0] == null, String.valueOf(verdict[which][0]));
    }
}
