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
 * nowhere to go. DEAD_END, a guard: no blocks, at the end of a one-wide tunnel four long, the ghast level with its
 * mouth; DEAD_END_WATCHED, the ghast's AI off. Nine health before a ghast, as Echo's; five before a blaze, a hurt spell. Every block is put back as the case ends.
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

    private enum Ground { CORNER, BLOCKS, OPEN, DEAD_END, DEAD_END_WATCHED;

        boolean deadEnd() { return this == DEAD_END || this == DEAD_END_WATCHED; }
    }

    /** DEAD_END: the ticks for which it may rest in the ghast's sight at ten health or more, as main does not. */
    static final int RESTS_ON = 20;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ghastRest", tickLimit = 3500)
    public void hurtWithAGhastAfterItItGetsOutOfItsSightBeforeItRests(TestContext context) { run(context, "Seared", true, Ground.BLOCKS); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ghastRestCorner", tickLimit = 3500)
    public void hurtWithAGhastAfterItAndNoBlocksItGoesRoundTheCorner(TestContext context) { run(context, "Singed", true, Ground.CORNER); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeRestCorner", tickLimit = 3500)
    public void hurtWithABlazeAfterItAndNoBlocksItGoesRoundTheCorner(TestContext context) { run(context, "Charred", false, Ground.CORNER); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ghastRestOpen", tickLimit = 3500)
    public void hurtWithAGhastAfterItAndNowhereToGoItDoesNotGoBackAndForth(TestContext context) { run(context, "Exposed", true, Ground.OPEN); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeRestOpen", tickLimit = 3500)
    public void hurtWithABlazeAfterItAndNowhereToGoItDoesNotGoBackAndForth(TestContext context) { run(context, "Baredhead", false, Ground.OPEN); }

    /** Guard: at the end of a one-wide tunnel, no blocks, the ghast at its mouth, it does not rest on past ten in its sight. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ghastRestDeadEnd", tickLimit = 3500)
    public void hurtAtATunnelsEndWithNoBlocksItDoesNotRestOnInTheGhastsSight(TestContext context) { run(context, "Cornered", true, Ground.DEAD_END); }

    /** The same, the ghast still, so that it looks down the tunnel all the while: a live one drifts off the tunnel's line within a second. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ghastRestDeadEndWatched", tickLimit = 3500)
    public void hurtAtATunnelsEndWatchedByAGhastWithNoBlocksItDoesNotRestOn(TestContext context) { run(context, "Watched", true, Ground.DEAD_END_WATCHED); }

    private static void run(TestContext context, String name, boolean ghast, Ground ground) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 3000);
        List<String> lines = listen(context, name);
        MobEntity[] mob = {null};
        BlockPos[] out = {null};
        long[] set = {-1}, hidden = {-1};
        int[] seen = {0}, resting = {0}, restsOn = {0}, boxed = {0}, boxedSeen = {0};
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
                            (x, y, z) -> ground == Ground.CORNER && x == 4 && z >= 2 && z <= 6 && y >= 0 && y < 5
                                    || ground.deadEnd() && x >= -2 && x <= 3 && z >= -2 && z <= 2 && y >= 0 && y < 4 && !(x >= 0 && z == 0 && y < 2)
                                    ? Blocks.NETHER_BRICKS.getDefaultState() : null, false);
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    if (ground != Ground.BLOCKS) player.getInventory().setStack(4, ItemStack.EMPTY); // Its cobblestone.
                    player.setYaw(-90);
                    player.setHealth(ground.deadEnd() ? 9.5F : ghast ? 9 : 5);
                    player.getHungerManager().setFoodLevel(20);
                    player.getHungerManager().setSaturationLevel(0);
                    mob[0] = ghast ? new GhastEntity(EntityType.GHAST, nether) : new BlazeEntity(EntityType.BLAZE, nether);
                    mob[0].refreshPositionAndAngles(feet.getX() + 0.5 + (ghast ? GHAST_OFF : BLAZE_OFF), feet.getY() + (ground.deadEnd() ? 0 : 3), feet.getZ() + 0.5, 90, 0);
                    mob[0].setPersistent();
                    mob[0].setAiDisabled(ground == Ground.DEAD_END_WATCHED);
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
                            if (inSight) seen[0]++;
                            else if (hidden[0] < 0 && t > 0) hidden[0] = t;
                            if (shutIn(player)) {
                                boxed[0]++;
                                if (inSight) boxedSeen[0]++;
                            }
                            if (inSight && (progress.contains("heal before going on") || progress.contains("Rest behind cover"))) resting[0]++;
                            if (inSight && player.getHealth() >= 10 && progress.contains("heal before going on")) restsOn[0]++;
                        }
                        long walks = lines.stream().filter(l -> l.startsWith(name + " goal at ") && l.contains("Withdraw out of")).count();
                        boolean guard = ground == Ground.OPEN;
                        String failure = ground.deadEnd() ? (restsOn[0] > RESTS_ON ? "Rests on in its sight at ten health or more" : dead || t >= ALIVE_ON ? "" : null)
                                : guard ? (walks > WALKS ? "Back and forth, " + walks + " walks" : dead || t >= WATCH ? "" : null)
                                : dead ? "Died" : hidden[0] < 0 && t > HIDDEN_BY ? "Not out of its sight in " + HIDDEN_BY + " ticks"
                                : hidden[0] >= 0 && t >= hidden[0] + (ghast && ground == Ground.CORNER ? ALIVE_ON_CORNER : ALIVE_ON) ? "" : null;
                        if (failure == null) throw new net.minecraft.test.GameTestException("Watching: " + t);
                        String counts = String.format(Locale.ROOT, "%s, %s, %s: %d ticks in, first out of its sight at %d, in its sight %d ticks, resting there %d (%d at ten health or more), in its box %d and in its sight there %d, %d walk(s) out of it, %s, health %.1f; %s",
                                name, ghast ? "ghast" : "blaze", ground, t, hidden[0], seen[0], resting[0], restsOn[0], boxed[0], boxedSeen[0], walks, dead ? "dead" : "alive", player.getHealth(),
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

    /** Told only (F-25c6i22): the eight cells beside its feet and head all shut, whatever is over it. */
    private static boolean shutIn(net.minecraft.server.network.ServerPlayerEntity player) {
        var world = player.getServerWorld();
        for (var side : net.minecraft.util.math.Direction.Type.HORIZONTAL) for (int up = 0; up < 2; up++) {
            BlockPos cell = player.getBlockPos().up(up).offset(side);
            if (world.getBlockState(cell).getCollisionShape(world, cell).isEmpty()) return false;
        }
        return true;
    }

    /** Ticks in which it is through its portal, and those watched at home after for a block put up for the ghast. */
    static final int THROUGH_BY = 300, HOME_WATCH = 300;

    /** Guard: feet in its own lit portal on its way home, at eight health with a ghast in sight, it goes through. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ghastRestPortal", tickLimit = 3500)
    public void hurtInItsPortalOnItsWayHomeWithAGhastInSightItGoesThrough(TestContext context) { portal(context, "Departed", false); }

    /** Guard: a ghast saw it hurt, it took cover, then it crosses: at home it puts up no block for the ghast it left. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ghastRestCrossed", tickLimit = 3500)
    public void hurtByAGhastAndThenHomeItPutsUpNoBlockForIt(TestContext context) { portal(context, "Homeward", true); }

    /**
     * STAGED as the others, its own portal lit again in the hall where it came out, and six rods and twelve pearls in its bag,
     * so its plan is the way home; eight health, food 20, cobblestone; the ghast {@value #GHAST_OFF} off. With {@code first},
     * it is set {@value #FROM_PORTAL} from the portal, and in it once its first block for the ghast is up, the ghast gone;
     * else in it at once, the ghast's AI off, so it is seen and does not shoot. A live one's first fireball, some 35 ticks in,
     * puts the portal out, and a crossing takes 80: nobody gets through, on main or with this.
     */
    static final int FROM_PORTAL = 6;

    private static void portal(TestContext context, String name, boolean first) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 3000);
        List<String> lines = listen(context, name);
        GhastEntity[] mob = {null};
        BlockPos[] out = {null};
        long[] set = {-1}, in = {-1}, home = {-1};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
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
                    NetherHall.build(context, nether, out[0], HALL, ROOF, 2, Blocks.NETHER_BRICKS.getDefaultState(), null, false);
                    NativeFortressWalkGameTests.portal(context, nether, out[0]);
                    BlockPos at = first ? out[0].add(FROM_PORTAL, 0, 0) : out[0];
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 0);
                    player.setPortalCooldown(0);
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.getInventory().insertStack(new ItemStack(Items.BLAZE_ROD, 6));
                    player.getInventory().insertStack(new ItemStack(Items.ENDER_PEARL, 12));
                    player.setHealth(8);
                    player.getHungerManager().setFoodLevel(20);
                    player.getHungerManager().setSaturationLevel(0);
                    mob[0] = new GhastEntity(EntityType.GHAST, nether);
                    mob[0].refreshPositionAndAngles(at.getX() + 0.5 + GHAST_OFF - (first ? FROM_PORTAL : 0), at.getY() + 3, at.getZ() + 0.5, 90, 0);
                    mob[0].setPersistent();
                    context.assertTrue(nether.spawnEntity(mob[0]), "Set");
                    mob[0].setTarget(player); // STAGED: set on the player.
                    mob[0].setAiDisabled(!first);
                    lines.clear();
                    set[0] = context.getTick();
                    if (!first) in[0] = set[0];
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var player = f.player();
                        long now = context.getTick();
                        boolean dead = !player.isAlive() || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
                        if (home[0] < 0 && !dead && player.getServerWorld().getRegistryKey() == World.OVERWORLD) {
                            home[0] = now;
                            lines.clear();
                        }
                        if (in[0] < 0 && lines.stream().anyMatch(l -> l.contains("COMPLETED [Take cover from ghast]"))) {
                            // STAGED: in its portal, as if it had walked there.
                            player.refreshPositionAndAngles(out[0].getX() + 0.5, out[0].getY(), out[0].getZ() + 0.5, -90, 0);
                            player.setPortalCooldown(0);
                            mob[0].discard();
                            in[0] = now;
                        }
                        boolean blocks = home[0] >= 0 && lines.stream().anyMatch(l -> l.startsWith(name + " ") && l.contains("from ghast"));
                        String failure = dead ? "Died"
                                : in[0] < 0 ? now - set[0] >= 200 ? "STAGING ERROR: no block put up for the ghast in 200 ticks" : null
                                : home[0] < 0 ? now - in[0] >= THROUGH_BY ? "Not through its portal in " + THROUGH_BY + " ticks" : null
                                : !first ? "" : blocks ? "A block for the ghast it left, at home" : now - home[0] >= HOME_WATCH ? "" : null;
                        if (failure == null) throw new net.minecraft.test.GameTestException("Watching: " + (now - set[0]));
                        String counts = String.format(Locale.ROOT, "%s: %d ticks in, in its portal at %d, home at %d, health %.1f; %s", name, now - set[0], in[0] - set[0],
                                home[0] < 0 ? -1 : home[0] - set[0], player.getHealth(), GameTestMessages.cap(String.join("; ", lines.stream()
                                        .filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList())));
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
