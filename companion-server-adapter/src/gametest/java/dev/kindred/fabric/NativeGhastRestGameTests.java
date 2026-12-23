package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.GhastEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms: a player hurt in the Nether with a ghast or a blaze shooting at it gets out of its sight, behind a block of
 * its own or round a corner, before it rests; it does not stand resting in front of it.
 *
 * Technical: F-25c6i13. e40c13's 303 Echo, at 9.5 health with a ghast after it, was given "Rest to heal" where it stood, took
 * two more fireballs and burned to death; its other player's rest "behind cover from blaze" had no cover there. STAGED: across
 * on its own goal through its own lit portal; a closed hall of nether bricks laid round where it came out, {@value #HALL} each
 * way, the player in its middle at food 20, full enough to heal and not to eat; a ghast {@value #GHAST_OFF} off or a blaze
 * {@value #BLAZE_OFF} off to the east, its AI on, set on the player. CORNER: no blocks, and a wall five high and five long to
 * the player's south-east, two steps from it, whose near side it can see and the mob cannot. BLOCKS: a stack of cobblestone and no wall. OPEN, the guard: no blocks and no wall, so
 * nowhere to go. Nine health before a ghast, as Echo's; five before a blaze, a hurt spell. Every block is put back as the case ends.
 */
public final class NativeGhastRestGameTests implements FabricGameTest {
    /** The hall's reach each way, its roof over the floor, and how far off the mob is set. */
    static final int HALL = 20, ROOF = 14, GHAST_OFF = 15, BLAZE_OFF = 10;
    /**
     * The ticks in which it is out of the mob's sight, and those after in which it must still be alive: long enough to heal
     * and go on; and round a corner from a ghast with no blocks, fewer, as it flies round the corner in time.
     */
    static final int HIDDEN_BY = 60, ALIVE_ON = 600, ALIVE_ON_CORNER = 100;
    /** In the guard, the ticks watched and the most walks to get out of its sight. */
    static final int WATCH = 300, WALKS = 3;

    private enum Ground { CORNER, BLOCKS, OPEN }

    public void hurtWithAGhastAfterItItGetsOutOfItsSightBeforeItRests(TestContext context) { run(context, "Seared", true, Ground.BLOCKS); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ghastRest", tickLimit = 4500)
    public void hurtwithaghastboxedinnetherrack(TestContext context) { run(context, "Racked", true, Ground.BLOCKS); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ghastRestCorner", tickLimit = 4500)
    public void hurtWithAGhastAfterItAndNoBlocksItGoesRoundTheCorner(TestContext context) { run(context, "Singed", true, Ground.CORNER); }

    public void hurtWithABlazeAfterItAndNoBlocksItGoesRoundTheCorner(TestContext context) { run(context, "Charred", false, Ground.CORNER); }

    public void hurtWithAGhastAfterItAndNowhereToGoItDoesNotGoBackAndForth(TestContext context) { run(context, "Exposed", true, Ground.OPEN); }

    public void hurtWithABlazeAfterItAndNowhereToGoItDoesNotGoBackAndForth(TestContext context) { run(context, "Baredhead", false, Ground.OPEN); }

    private static void run(TestContext context, String name, boolean ghast, Ground ground) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 4400);
        List<String> lines = listen(context, name);
        MobEntity[] mob = {null};
        BlockPos[] out = {null};
        long[] set = {-1}, hidden = {-1};
        int[] seen = {0}, resting = {0};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    // Where it will come out, at one height whatever the seed: a portal of its own there in the hall (F-25c6n4a).
                    var over = context.getWorld().getServer().getWorld(World.NETHER);
                    out[0] = NativeFortressWalkGameTests.standFor(lit);
                    NetherHall.build(context, over, out[0], HALL, ROOF, 2, Blocks.NETHER_BRICKS.getDefaultState(), null, false);
                    NativeFortressWalkGameTests.portal(context, over, out[0]);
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
                    context.assertTrue(player.getBlockPos().isWithinDistance(out[0], 4), "Came out in the hall: at " + player.getBlockPos() + ", the hall at " + out[0]);
                    player.refreshPositionAndAngles(out[0].getX() + 0.5, out[0].getY(), out[0].getZ() + 0.5, -90, 0);
                    BlockPos feet = NetherHall.build(context, player, HALL, ROOF, 2, Blocks.NETHER_BRICKS.getDefaultState(),
                            (x, y, z) -> ground == Ground.CORNER && x == 4 && z >= 2 && z <= 6 && y >= 0 && y < 5 ? Blocks.NETHERRACK.getDefaultState() : null, false);
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.getInventory().setStack(4, ground == Ground.BLOCKS ? new ItemStack(Items.NETHERRACK, 64) : ItemStack.EMPTY);
                    player.setYaw(-90);
                    player.setHealth(ghast ? 9 : 5);
                    player.getHungerManager().setFoodLevel(20);
                    player.getHungerManager().setSaturationLevel(0);
                    mob[0] = ghast ? new GhastEntity(EntityType.GHAST, nether) : new BlazeEntity(EntityType.BLAZE, nether);
                    mob[0].refreshPositionAndAngles(feet.getX() + 0.5 + (ghast ? GHAST_OFF : BLAZE_OFF), feet.getY() + 3, feet.getZ() + 0.5, 90, 0);
                    mob[0].setPersistent();
                    context.assertTrue(nether.spawnEntity(mob[0]), "Set");
                    mob[0].setTarget(player); // STAGED: set on the player, and kept on it.
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var player = f.player();
                        long t = context.getTick() - set[0];
                        boolean dead = !player.isAlive() || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
                        String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                        if (!dead) {
                            if (mob[0].isAlive() && mob[0].getTarget() == null) mob[0].setTarget(player);
                            boolean inSight = mob[0].isAlive() && NativeBlazeWithdrawGameTests.seen(mob[0], player);
                            if (t % 20 == 0 && ghast) {
                                int left = 0;
                                for (int z = 2; z <= 6; z++) for (int y = 0; y < 5; y++) if (player.getServerWorld().getBlockState(out[0].add(4, y, z)).isOf(Blocks.NETHERRACK)) left++;
                                KindredMod.LOGGER.info("RACK " + name + " {} sight {} hp {} off {} corner left {} of 25, at {} | {}", t, inSight, String.format(Locale.ROOT, "%.1f", player.getHealth()), Math.round(mob[0].distanceTo(player)), left, player.getBlockPos().subtract(out[0]).toShortString(), progress);
                            }
                            if (inSight) seen[0]++;
                            else if (hidden[0] < 0 && t > 0) hidden[0] = t;
                            if (inSight && (progress.contains("heal before going on") || progress.contains("Rest behind cover"))) resting[0]++;
                        }
                        long walks = lines.stream().filter(l -> l.startsWith(name + " goal at ") && l.contains("Withdraw out of")).count();
                        boolean guard = ground == Ground.OPEN;
                        String failure = guard ? (walks > WALKS ? "Back and forth, " + walks + " walks" : dead || t >= WATCH ? "" : null)
                                : dead ? "Died" : hidden[0] < 0 && t > HIDDEN_BY ? "Not out of its sight in " + HIDDEN_BY + " ticks"
                                : hidden[0] >= 0 && t >= hidden[0] + 1200 ? "" : null;
                        if (failure == null) throw new net.minecraft.test.GameTestException("Watching: " + t);
                        String counts = String.format(Locale.ROOT, "%s, %s, %s: %d ticks in, first out of its sight at %d, in its sight %d ticks, resting there %d, %d walk(s) out of it, %s, health %.1f; %s",
                                name, ghast ? "ghast" : "blaze", ground, t, hidden[0], seen[0], resting[0], walks, dead ? "dead" : "alive", player.getHealth(),
                                GameTestMessages.cap(String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList())));
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + counts);
                        KindredMod.LOGGER.info("Ghast rest: {}: {}", failure.isEmpty() ? "PASS" : failure, counts);
                    }
                    if (mob[0].isAlive()) mob[0].discard();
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
