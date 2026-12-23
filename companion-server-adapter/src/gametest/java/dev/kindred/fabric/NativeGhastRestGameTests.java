package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.GhastEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms: a player hurt in the Nether with a ghast shooting at it gets out of the ghast's sight before it rests, and
 * does not stand resting in front of it.
 *
 * Technical: F-25c6i13. e40c13's 303 Echo, at 9.5 health with a ghast after it, was given "Rest to heal" where it stood, took
 * two more fireballs and burned to death about 110 ticks later; cover was given once, under six health, and refused. STAGED:
 * across on its own goal through its own lit portal; a closed hall of netherrack laid round where it came out, {@value #HALL}
 * each way; the player in its middle at nine health and food 20, full enough to heal and not to eat, with cobblestone and no
 * bow; a ghast {@value #OFF} off, its AI on, set on the player. Every block is put back as the case ends.
 */
public final class NativeGhastRestGameTests implements FabricGameTest {
    /** The hall's reach each way, its roof over the floor, and how far off the ghast is set. */
    static final int HALL = 20, ROOF = 14, OFF = 15;
    /** The ticks watched from the ghast's being set. */
    static final int WATCH = 600;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ghastRest", tickLimit = 3500)
    public void hurtWithAGhastAfterItItGetsOutOfItsSightBeforeItRests(TestContext context) {
        String name = "Seared";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 3000);
        List<String> lines = listen(context, name);
        GhastEntity[] ghast = {null};
        long[] set = {-1};
        int[] resting = {0}, seen = {0}, hits = {0}, last = {0};
        float[] health = {20};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    var nether = player.getServerWorld();
                    BlockPos feet = NetherHall.build(context, player, HALL, ROOF, 2, Blocks.NETHERRACK.getDefaultState(), null, false);
                    player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.setHealth(9);
                    player.getHungerManager().setFoodLevel(20);
                    player.getHungerManager().setSaturationLevel(0);
                    health[0] = 9;
                    var mob = new GhastEntity(EntityType.GHAST, nether);
                    mob.refreshPositionAndAngles(feet.getX() + 0.5 + OFF, feet.getY() + 3, feet.getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Ghast set");
                    mob.setTarget(player); // STAGED: set on the player.
                    ghast[0] = mob;
                    lines.clear();
                    set[0] = context.getTick();
                    context.runAtEveryTick(() -> {
                        var pl = f.player();
                        if (verdict[0] != null || pl == null || !pl.isAlive() || !mob.isAlive()) return;
                        if (mob.getTarget() == null) mob.setTarget(pl);
                        boolean inSight = mob.canSee(pl);
                        if (inSight) seen[0]++;
                        if (inSight && f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains("heal before going on")) resting[0]++;
                        if (pl.getHealth() < health[0] - 1.5f) hits[0]++;
                        health[0] = pl.getHealth();
                    });
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var player = f.player();
                        long t = context.getTick() - set[0];
                        boolean dead = !player.isAlive() || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
                        if (!dead && t < WATCH) throw new net.minecraft.test.GameTestException("Watching: " + t);
                        String counts = String.format(Locale.ROOT, "%d ticks, in its sight %d, resting in its sight %d, %d hit(s), health %.1f; %s", t, seen[0], resting[0], hits[0],
                                player.getHealth(), GameTestMessages.cap(String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at "))
                                        .map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList())));
                        verdict[0] = dead ? "Died: " + counts : "";
                        KindredMod.LOGGER.info("Ghast rest: {}{}", dead ? "" : "ALIVE: ", dead ? verdict[0] : counts);
                    }
                    if (ghast[0].isAlive()) ghast[0].discard();
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The lines that begin with {@code name}, as logged, until the case ends. */
    private static List<String> listen(TestContext context, String name) {
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("ghastRest-" + name, null, null, true,
                org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " ")) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return lines;
    }
}
