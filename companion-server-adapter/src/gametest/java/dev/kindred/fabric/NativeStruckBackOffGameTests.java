package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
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
 * F-22c104a2, STAGED: struck from behind as it backs off. In the back-off scenes of F-22c104a the walk ran on with the
 * zombie striking at its back until the walk ended, the sword never drawn. Staged: armed, health twelve with three zombies
 * after it, so it backs off; two blocks into the back-off, one zombie is set a step behind it and the blow lands. Where
 * that zombie keeps pace, the back-off breaks off for the fight. Where the back-off outruns it (open ground, one blow), it
 * walks on as before. Whether it lives is logged for each run, not asserted.
 */
public class NativeStruckBackOffGameTests implements FabricGameTest {
    /** The middle of the arena, in the plot's own coordinates. */
    private static final int MID = 60;
    /** Past vanilla's sixty ticks of grace for a player that has just joined, in which a blow does not land. */
    private static final int JOINED = 80;
    /** How far behind the player, towards where it started, the striking zombie is set. */
    private static final double BEHIND = 1.1;

    /** Level stone ground sixty across under a roof four blocks up, as {@code NativeBackOffFlipGameTests}' arena. */
    private static void arena(TestContext context) {
        for (int x = MID - 30; x <= MID + 30; x++) for (int z = MID - 30; z <= MID + 30; z++) {
            context.setBlockState(x, 0, z, Blocks.STONE);
            context.setBlockState(x, 1, z, Blocks.STONE);
            for (int y = 2; y <= 5; y++) context.setBlockState(x, y, z, Blocks.AIR);
            context.setBlockState(x, 6, z, Blocks.STONE);
        }
    }

    /** Struck from behind by a zombie that keeps pace (held a step behind it for ten ticks): the back-off stops and it fights. */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "struckBackOffPace", tickLimit = 1600)
    public void struckFromBehindByOneThatKeepsPaceItTurnsAndFights(TestContext context) {
        run(context, "Struckpace", true);
    }

    /** The control: struck once on open ground, the zombie then left to follow as it will. The back-off outruns it and walks on. */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "struckBackOffOutrun", tickLimit = 1600)
    public void struckOnceOnOpenGroundAsItOutrunsTheZombieItWalksOn(TestContext context) {
        run(context, "Struckrun", false);
    }

    private static void run(TestContext context, String name, boolean keptPace) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        // Mobs that strike: normal difficulty while it runs, put back as it ends.
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        net.minecraft.entity.mob.ZombieEntity[] zombies = new net.minecraft.entity.mob.ZombieEntity[3];
        Vec3d[] from = new Vec3d[1];
        long[] struckAt = {-1};
        int[] endsAtBlow = {-1};
        boolean[] fought = {false}, walkedOn = {false};
        String[] endedAs = {null}, end = {null};
        // The body that was struck: a native player respawns within the tick it dies, as another entity.
        net.minecraft.server.network.ServerPlayerEntity[] body = new net.minecraft.server.network.ServerPlayerEntity[1];
        StringBuilder trace = new StringBuilder();
        String label = "[Back off from zombie]";
        List<String> ends = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("struckBackOff" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " native_goto ") && line.endsWith(label) && !line.startsWith(name + " native_goto DISPATCHED")) {
                    ends.add(line.substring((name + " native_goto ").length()) + " @" + context.getTick());
                }
            }
        };
        // On the root's config, so the Kindred logger's own console output is left as it is.
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    arena(context);
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var at = context.getAbsolutePos(new BlockPos(MID, 2, MID));
                    f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround()
                        && f.player().getBlockPos().equals(context.getAbsolutePos(new BlockPos(MID, 2, MID))), "Standing in the arena"))
                .createAndAdd(() -> context.assertTrue(f.player().age > JOINED, "Past the join's sixty ticks of grace: " + f.player().age))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.getInventory().setStack(0, new ItemStack(Items.COOKED_PORKCHOP, 3));
                    player.getInventory().setStack(1, new ItemStack(Items.IRON_SWORD));
                    player.getInventory().selectedSlot = 1;
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
                    player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.LEATHER_LEGGINGS));
                    player.setHealth(12);
                    player.getHungerManager().setFoodLevel(16);
                    player.getHungerManager().setSaturationLevel(0);
                    // Three after it, so at twelve it backs off; held still until it is under way.
                    for (int i = 0; i < 3; i++) {
                        zombies[i] = zombie(context, player, context.getRelative(new Vec3d(player.getX() + (i - 1) * 1.2, player.getY(), player.getZ() + 2.6)));
                        zombies[i].setAiDisabled(true);
                    }
                    from[0] = player.getPos();
                    context.getWorld().setTimeOfDay(14000);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(14000);
                    var bot = f.runtime.panelBots(Actor.console()).getFirst();
                    String progress = bot.goalProgress();
                    if (struckAt[0] < 0) {
                        boolean backingOff = "native_goto".equals(bot.task()) && progress.contains("Back off")
                                && player.getPos().squaredDistanceTo(from[0]) > 2.0 * 2.0;
                        context.assertTrue(backingOff, "Two blocks into a back-off: " + progress + " ("
                                + String.format("%.1f", Math.sqrt(player.getPos().squaredDistanceTo(from[0]))) + " from where it stood)");
                        behind(zombies[0], player, from[0]);
                        for (var zombie : zombies) { zombie.setAiDisabled(false); zombie.setTarget(player); }
                        // The blow, from the zombie behind it: retried until it lands.
                        if (player.hurtTime <= 0) player.damage(player.getDamageSources().mobAttack(zombies[0]), 2.0f);
                        context.assertTrue(player.hurtTime > 0, "The blow landed");
                        struckAt[0] = context.getTick();
                        endsAtBlow[0] = ends.size();
                        body[0] = player;
                    }
                    long since = context.getTick() - struckAt[0];
                    if (keptPace && since < 10 && body[0].isAlive()) behind(zombies[0], body[0], from[0]);
                    if (since <= 15) {
                        trace.append(since).append(':').append(String.format("%.1f", body[0].distanceTo(zombies[0]))).append(' ');
                        fought[0] |= "native_fight".equals(bot.task()) && body[0].getMainHandStack().isOf(Items.IRON_SWORD);
                        walkedOn[0] |= since == 15 && "native_goto".equals(bot.task()) && progress.contains("Back off");
                    }
                    if (endedAs[0] == null && ends.size() > endsAtBlow[0]) endedAs[0] = ends.get(endsAtBlow[0]);
                    boolean died = !body[0].isAlive();
                    boolean allDead = java.util.Arrays.stream(zombies).noneMatch(net.minecraft.entity.Entity::isAlive);
                    if (end[0] == null && (died || allDead || since >= 600)) {
                        end[0] = died ? "died" : "lived, health " + body[0].getHealth() + (allDead ? ", all three dead" : ", " + java.util.Arrays.stream(zombies)
                                .filter(net.minecraft.entity.Entity::isAlive).count() + " zombies left");
                    }
                    context.assertTrue(end[0] != null && since > 15, "Played out");
                })
                .createAndAdd(() -> {
                    String report = "Struck back-off (" + name + "): " + end[0] + "; its back-off ended " + endedAs[0]
                            + "; fought within 15 ticks " + fought[0] + ", walked on " + walkedOn[0] + "; the zombie off by tick after the blow: " + trace;
                    KindredMod.LOGGER.info(report);
                    if (keptPace) {
                        context.assertTrue(fought[0] && endedAs[0] != null && endedAs[0].startsWith("CANCELLED"),
                                "Struck from behind by a zombie that kept pace, it broke off its back-off and fought: " + report);
                    } else {
                        context.assertTrue(!fought[0], "Struck once as it outran the zombie, it walked on: " + report);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Sets the zombie {@link #BEHIND} blocks behind the player, towards where it started, still after it. */
    private static void behind(net.minecraft.entity.mob.ZombieEntity zombie, net.minecraft.server.network.ServerPlayerEntity player, Vec3d from) {
        var back = from.subtract(player.getPos()).multiply(1, 0, 1).normalize().multiply(BEHIND);
        zombie.refreshPositionAndAngles(player.getX() + back.x, player.getY(), player.getZ() + back.z, 0, 0);
        zombie.setVelocity(Vec3d.ZERO);
        zombie.setTarget(player);
    }

    /** A zombie after the player, in a helmet so the sun does not burn it, kept from despawning. */
    private static net.minecraft.entity.mob.ZombieEntity zombie(TestContext context, net.minecraft.server.network.ServerPlayerEntity player, Vec3d at) {
        // Spawned with its goals: TestContext.spawnMob clears them, and a mob so spawned neither pursues nor strikes (F-22c80).
        var zombie = context.spawnEntity(net.minecraft.entity.EntityType.ZOMBIE, at);
        zombie.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        zombie.setPersistent();
        zombie.setTarget(player);
        return zombie;
    }
}
