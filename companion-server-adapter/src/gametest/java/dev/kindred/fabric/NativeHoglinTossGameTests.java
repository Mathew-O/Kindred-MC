package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: a badly hurt AI player fighting a hoglin keeps fighting when the hoglin's blow throws it a few blocks,
 * rather than break the fight off, be given it again as the hoglin closes, and break it off again.
 *
 * Technical: F-25c6i1, STAGED after CI on main 8d5c60d2 and F-25c6k 3b8b38c7 ({@code hoglinFlipClose2}). Struck from 5 to
 * 2.8 health two off, the player was thrown to 4.1 off, just past {@code HOGLIN_CLOSE}: no longer cornered, the fight was
 * broken off "Badly hurt", the way up cancelled as the hoglin closed, the fight given again, and broken off again at 0.6.
 * Measured on main 23882534 (NativeHoglinFlipGameTests ×10): every break-off fell mid-toss or just after it, 4.00 to 4.39
 * off. Staged: the hoglin flip's ground and kit (health 5, food 4, blocks to climb with, normal difficulty), the hoglin two
 * off, in diamond armour with a wooden sword so two blows and two tosses play out before either falls; and the toss
 * itself, the one thing the hoglin does not do the same way twice: on the tick each blow lands, the player is set level
 * at {@link #TOSSED} off the hoglin, away from it, at rest. Every blow that lands inside the watch is staged so, not only
 * the first {@link #TOSSES}: in train 2's re-run (#581) and 1 of 5 local runs on 1d71e65a, an unstaged third blow landed in
 * the 60 ticks after the second toss (4 of 5 runs), its real toss peaking 3.11 to 6.13 off, and the one past
 * {@code HOGLIN_TOSS_HOLD} (5.5) broke the fight off at 1.1 health, as that bound documents. That tail, a real toss past 5.5
 * breaking a hold-worthy fight off at low health, is F-25c6i2's, for a decision on live data; this fixture checks the hold
 * against tosses it controls.
 * <ul>
 *   <li>Main breaks the fight off at each staged toss.</li>
 *   <li>Held through the toss, the fight goes on: no break-off, and the hold told.</li>
 *   <li>The boundary: struck {@link #STRUCK_OFF} off with no fight under way (as if walking or climbing), it goes up, main
 *       and branch alike, and no hold is told for that blow. Only a fight already begun within {@code HOGLIN_CLOSE} is held.</li>
 * </ul>
 */
public final class NativeHoglinTossGameTests implements FabricGameTest {
    /** Where a staged toss sets the player: within the break-offs measured on main, 4.00 to 4.39 off. */
    static final double TOSSED = 4.3;
    /** The boundary's blow: within the hold's reach, with no fight under way. */
    static final double STRUCK_OFF = 5.0;
    /** Tosses staged before the watch's tail begins; the watch ends 60 ticks after the last of them, any blow in that tail staged too. */
    private static final int TOSSES = 2;
    /** The first step of getting out of a hoglin's reach. */
    private static final String OUT_OF_REACH_STEP = "Out of the hoglin's reach: pillar up";
    /** Watched from the start of the goal at most. */
    private static final int WATCH = 600;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinToss", tickLimit = 1400)
    public void badlyHurtAndTossedByTheHoglinItFightsItIsKeptUp(TestContext context) {
        run(context, "Hogtoss", false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinTossStruck", tickLimit = 1400)
    public void badlyHurtStruckFiveOffWithNoFightItGoesUpUnheld(TestContext context) {
        run(context, "Hogfive", true);
    }

    private static void run(TestContext context, String name, boolean struck) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        List<String> breakOffs = new CopyOnWriteArrayList<>(), held = new CopyOnWriteArrayList<>(), starts = new CopyOnWriteArrayList<>(),
                deaths = new CopyOnWriteArrayList<>(), steps = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("hoglinToss" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " native_fight CANCELLED: Badly hurt")) breakOffs.add(line);
                if (line.startsWith("F-25c6i1: " + name + " held to fight through the hoglin's toss")) held.add(line);
                if (line.startsWith(name + " fight starts with hoglin")) starts.add(line);
                if (line.startsWith(name + " died at ")) deaths.add(line);
                if (line.startsWith(name + " goal at ") && steps.size() < 40) steps.add(line.substring(line.indexOf(": ") + 2));
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        HoglinEntity[] hoglin = new HoglinEntity[1];
        long[] start = {-1}, lastToss = {-1};
        int[] tosses = {0};
        int[] blowSeen = {Integer.MIN_VALUE};
        /* The boundary: holds told before the first blow after the staged one, and that blow's tick. */
        int[] heldForStaged = {0};
        long[] nextBlow = {-1};
        String[] end = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> context.assertTrue(f.player().age > 80, "Past the join's sixty ticks of grace: " + f.player().age))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(6000);
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(-8, 1, -8)), context.getAbsolutePos(new BlockPos(14, 10, 14)));
                    for (int x = -8; x <= 14; x++) for (int z = -8; z <= 14; z++) {
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, 1, z)), Blocks.NETHERRACK.getDefaultState());
                        for (int y = 2; y <= 10; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                    }
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 3));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.WOODEN_SWORD));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.selectedSlot = 0;
                    player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                    player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
                    player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
                    player.setHealth(5);
                    player.getHungerManager().setFoodLevel(4);
                    player.getHungerManager().setSaturationLevel(0);
                    hoglin[0] = EntityType.HOGLIN.create(world);
                    // Due south of the player, two off as the hoglin flip's close2; the boundary's STRUCK_OFF.
                    hoglin[0].refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5 + (struck ? STRUCK_OFF : 2.0), 180, 0);
                    hoglin[0].setImmuneToZombification(true); // Out of the Nether it would turn into a zoglin.
                    hoglin[0].setPersistent();
                    world.spawnEntity(hoglin[0]);
                    hoglin[0].getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, player);
                    if (struck) {
                        // STAGED: its blow just landed with no fight under way (a half heart, so the player stands at five),
                        // and the player left where it was, at rest.
                        player.setHealth(5.5f);
                        player.damage(player.getDamageSources().mobAttack(hoglin[0]), 0.5f);
                        context.assertTrue(player.hurtTime > 0 && player.getAttacker() == hoglin[0], "The blow landed");
                        player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                        player.setVelocity(Vec3d.ZERO);
                        player.velocityModified = true;
                        blowSeen[0] = player.getLastAttackedTime();
                    }
                    start[0] = world.getTime();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    long now = world.getTime() - start[0];
                    var player = f.player();
                    // STAGED: the toss. On the tick a hoglin blow lands, the player is set TOSSED off it, level, at rest.
                    if (struck && nextBlow[0] < 0 && player != null && player.getLastAttackedTime() != blowSeen[0]) nextBlow[0] = now;
                    if (struck && nextBlow[0] < 0) heldForStaged[0] = held.size();
                    if (!struck && end[0] == null && player != null && player.isAlive() && hoglin[0].isAlive()
                            && player.getAttacker() == hoglin[0] && player.getLastAttackedTime() != blowSeen[0] && player.hurtTime > 0) {
                        blowSeen[0] = player.getLastAttackedTime();
                        Vec3d away = new Vec3d(player.getX() - hoglin[0].getX(), 0, player.getZ() - hoglin[0].getZ());
                        away = away.lengthSquared() < 1.0E-4 ? new Vec3d(0, 0, -1) : away.normalize();
                        player.refreshPositionAndAngles(hoglin[0].getX() + away.x * TOSSED, hoglin[0].getY(), hoglin[0].getZ() + away.z * TOSSED,
                                player.getYaw(), player.getPitch());
                        player.setVelocity(Vec3d.ZERO);
                        player.velocityModified = true;
                        tosses[0]++;
                        // The tail runs from the TOSSES-th toss: a blow inside it is staged too, but does not lengthen the watch.
                        if (tosses[0] == TOSSES) lastToss[0] = now;
                        KindredMod.LOGGER.info("Hoglin toss ({}): toss {} staged at tick {}, {} off at {} health", name, tosses[0], now,
                                String.format(java.util.Locale.ROOT, "%.1f", player.distanceTo(hoglin[0])), String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()));
                    }
                    if (end[0] == null && (!deaths.isEmpty() || !hoglin[0].isAlive() || now >= WATCH || tosses[0] >= TOSSES && now - lastToss[0] >= 60
                            || struck && (nextBlow[0] >= 0 || now >= 120))) {
                        end[0] = (deaths.isEmpty() ? "lived, health " + f.player().getHealth() : "died") + " at tick " + now
                                + "; hoglin " + (hoglin[0].isAlive() ? String.format(java.util.Locale.ROOT, "%.0f of %.0f", hoglin[0].getHealth(), hoglin[0].getMaxHealth()) : "dead")
                                + "; " + tosses[0] + " toss(es) staged, " + starts.size() + " hoglin fight(s) started, " + breakOffs.size()
                                + " broken off badly hurt, " + held.size() + " held through the toss"
                                + (struck ? " (" + heldForStaged[0] + " for the staged blow; next blow at tick " + nextBlow[0] + ")" : "") + "; steps " + steps;
                        KindredMod.LOGGER.info("Hoglin toss ({}): {}", name, end[0]);
                    }
                    context.assertTrue(end[0] != null, "Watching: " + now);
                })
                .createAndAdd(() -> {
                    if (struck) {
                        context.assertTrue(!steps.isEmpty() && steps.getFirst().contains(OUT_OF_REACH_STEP), "Struck with no fight under way, it went up first: " + end[0]);
                        context.assertTrue(heldForStaged[0] == 0, "No hold told for a blow with no fight under way: " + end[0]);
                    } else {
                        context.assertTrue(tosses[0] >= 1, "A blow landed and its toss was staged: " + end[0]);
                        context.assertTrue(breakOffs.isEmpty(), "Tossed by the hoglin, the fight was not broken off: " + end[0]);
                        context.assertTrue(!held.isEmpty(), "The hold was told: " + end[0]);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
