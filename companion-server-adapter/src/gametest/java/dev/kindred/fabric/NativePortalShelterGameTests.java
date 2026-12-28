package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

/**
 * In plain terms (F-25c6p15): an AI player does not shut itself in inside a Nether portal. Badly hurt and unfed on its way
 * home, standing in its own lit portal out of the blaze's sight, it goes through, whatever comes after it; asked for a
 * night's shelter in a portal that will not take it, it steps out of it before the first block.
 *
 * Technical: #994's red (run 52034641008, shard 3), Coverseal in {@link NativeHoglinBlazeCoverGameTests}' SEAL: home for
 * food it stood in its portal, the blaze's "Withdraw" and "a moment" turned portal travel off, a hoglin 10.4 off came after
 * it and it sealed itself in there; its way out was refused 4,933 times ("the line to its middle meets nether_portal"). 505
 * and 606 Echo (main-t72c, main-t73) walled themselves in their arrival portals at night and were refused "Room for its bed"
 * some 3,600 times each.
 * <ul>
 * <li>HOME (asserted): the hall and blaze of {@link NativeBlazeWorldCoverGameTests} at {@value #HURT} health, food
 * {@value NativeBlazeWorldCoverGameTests#FOOD} and nothing to eat, as SEAL there; once a step of its cover is under way the
 * blaze is taken away (STAGED: so the walk home is not held by a portal the blaze sees), and no hoglin until the first tick
 * its feet are in its portal in the Nether; then a live adult hoglin {@value #HOME_OFF} off (to two more) in clear sight,
 * beyond the portal's shun box, after it. STAGED: never in its portal by {@value #TO_PORTAL} ticks is a failure of the
 * staging, said so. Met: in the Overworld within {@value #HOME_JUDGED} ticks of the hoglin, and no step "Hole up from the
 * hoglin" given in the Nether after it came.</li>
 * <li>NIGHT (asserted): Echo's. A lit portal in the Overworld deep in stone under a roof, one cell open before it and two
 * behind it ({@link #rock}), the player in it, its cooldown on as it is on arrival, at night, hungry with nothing to eat,
 * a bed, blocks and a pickaxe, the goal on. Met: by {@value #NIGHT_JUDGED} ticks, no block
 * set and no dig asked for from a cell in the portal, and it is out of the portal.</li>
 * <li>AWAY (guard): as HOME, but the hoglin {@value NativeHoglinBlazeCoverGameTests#FAR} off as its cover from the blaze is
 * first under way, as SEAL: it seals itself in as today (its F-25c6p9 line), and no F-25c6p15 line before it.</li>
 * </ul>
 * The base on merged main is to fail HOME and NIGHT at least 7 of 10 and pass AWAY; the change is to hold 40 of 40.
 */
public final class NativePortalShelterGameTests implements FabricGameTest {
    static final int HURT = 3, HOME_OFF = 10, HOME_JUDGED = 600, TO_PORTAL = 6000, NIGHT_JUDGED = 1200, AWAY_JUDGED = 600;
    static final String HOLE_UP = "Hole up from the hoglin";

    enum Case { HOME, AWAY }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalShelterHome", tickLimit = 8000)
    public void hurtInItsPortalHomeWithAHoglinAfterItItGoesThrough(TestContext context) { hurt(context, "Porthome", Case.HOME); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalShelterAway", tickLimit = 8000)
    public void hurtBehindCoverAwayFromItsPortalItSealsItselfInAsBefore(TestContext context) { hurt(context, "Portaway", Case.AWAY); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalShelterNight", tickLimit = 3000)
    public void atNightInItsArrivalPortalItStepsOutBeforeItsShelter(TestContext context) { night(context, "Portnight"); }

    private static void hurt(TestContext context, String name, Case kase) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 7600);
        List<String> lines = watch(context, name);
        BlockPos[] p = new BlockPos[1], c = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        HoglinEntity[] hoglin = new HoglinEntity[1];
        long[] arrived = {-1}, set = {-1}, came = {-1}, crossed = {-1}, blazeGone = {-1};
        boolean[] said = {false}, verdict = {false}, holeUpAfter = {false}, died = {false}, neverIn = {false};
        String[] last = {""}, told = {""};
        StringBuilder steps = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    c[0] = p[0].add(NativeBlazeWorldCoverGameTests.PORTAL_BACK, 0, 0);
                    FixtureGround.keep(context, nether, c[0].add(-11, -4, -10), c[0].add(17, 10, 10));
                    NativeBlazeWorldCoverGameTests.hall(nether, c[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = c[0];
                    FixtureGround.whenDone(context, () -> NativeBlazeWorldCoverGameTests.hall(nether, built, false));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                            "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    arrived[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (context.getTick() - arrived[0] < NativeBlazeWorldCoverGameTests.SETTLE) throw new GameTestException("Coming out");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    NativeBlazeWorldCoverGameTests.hall(nether, c[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    player.refreshPositionAndAngles(c[0].getX() + 0.5, c[0].getY(), c[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(HURT);
                    player.getHungerManager().setFoodLevel(NativeBlazeWorldCoverGameTests.FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) {
                        if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    }
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    mob.refreshPositionAndAngles(c[0].getX() + 0.5 + NativeBlazeWorldCoverGameTests.OFF, c[0].getY() + 3, c[0].getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    mob.setTarget(player); // STAGED: set on the player.
                    blaze[0] = mob;
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    // Tried again after its verdict (F-22c181): that verdict, kept.
                    if (said[0]) {
                        context.assertTrue(verdict[0], kase + ": " + told[0]);
                        return;
                    }
                    var player = f.player();
                    long t = context.getTick() - set[0];
                    // Its body gone from the list (the fixture's stop tick, or a death taken away): read as a death, never a throw.
                    if (player == null) {
                        context.assertTrue(false, kase + ": its body gone at " + t + (neverIn[0] ? "; STAGING: never in its portal by " + TO_PORTAL + " ticks" : "") + "; its steps:" + steps);
                        return;
                    }
                    if (player.isDead() || player.getHealth() <= 0) died[0] = true;
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0]) && steps.length() < 1500) {
                        last[0] = progress;
                        steps.append(" @").append(t).append(' ').append(progress).append(';');
                    }
                    boolean inNether = player.getServerWorld().getRegistryKey() == World.NETHER;
                    // HOME, STAGED: once a step of its cover is under way, the blaze is taken away, so its walk home is not held
                    // by a portal the blaze sees (main's run 4 of its first ten kept its cover to the end). It was seen this
                    // spell, which is what both rules read.
                    if (kase == Case.HOME && blazeGone[0] < 0 && blaze[0] != null && (progress.contains("Keep behind cover from blaze")
                            || progress.contains("Withdraw out of the blaze's sight") || progress.contains("Out of the blaze's sight"))) {
                        blaze[0].discard();
                        blazeGone[0] = t;
                        steps.append(" @").append(t).append(" (the blaze taken away);");
                    }
                    if (came[0] >= 0 && crossed[0] < 0 && !inNether) crossed[0] = t;
                    if (came[0] >= 0 && inNether && progress.contains(HOLE_UP)) holeUpAfter[0] = true;
                    if (came[0] < 0 && kase == Case.HOME && t >= TO_PORTAL) neverIn[0] = true; // Kept once found (F-22c181).
                    if (neverIn[0]) context.assertTrue(false, "STAGING: never in its portal by " + TO_PORTAL + " ticks; its steps:" + steps);
                    if (came[0] < 0 && !died[0]) {
                        boolean now = kase == Case.HOME ? inNether && player.getServerWorld().getBlockState(player.getBlockPos()).isOf(Blocks.NETHER_PORTAL)
                                : progress.contains("Keep behind cover from blaze") || t >= NativeHoglinBlazeCoverGameTests.LATE;
                        if (!now) {
                            throw new GameTestException("Waiting: " + t);
                        }
                        came[0] = t;
                        ServerWorld nether = player.getServerWorld();
                        int off = kase == Case.HOME ? HOME_OFF : NativeHoglinBlazeCoverGameTests.FAR;
                        BlockPos spot = NativeHoglinBlazeCoverGameTests.spotAway(nether, player, blaze[0], p[0], off, true);
                        context.assertTrue(spot != null, "No floor " + off + " off for the hoglin");
                        var hog = EntityType.HOGLIN.create(nether);
                        hog.refreshPositionAndAngles(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0, 0);
                        hog.setBaby(false);
                        hog.setPersistent();
                        nether.spawnEntity(hog);
                        hog.getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, player);
                        hoglin[0] = hog;
                        KindredMod.LOGGER.info("{} F-25c6p15 {}: a hoglin {} off at {}", name, kase,
                                String.format(java.util.Locale.ROOT, "%.1f", Math.hypot(hog.getX() - player.getX(), hog.getZ() - player.getZ())), t);
                    }
                    long judged = kase == Case.HOME ? HOME_JUDGED : AWAY_JUDGED;
                    if (!died[0] && t - came[0] < judged && !(kase == Case.HOME && crossed[0] >= 0)) throw new GameTestException("Watching: " + t);
                    boolean p15Before = lines.stream().takeWhile(l -> !(l.startsWith(name + " F-25c6p9: ") && l.contains("seals itself in")))
                            .anyMatch(l -> l.contains(" F-25c6p15: "));
                    boolean sealed = lines.stream().anyMatch(l -> l.startsWith(name + " F-25c6p9: ") && l.contains("seals itself in"));
                    boolean met = kase == Case.HOME ? crossed[0] >= 0 && !holeUpAfter[0] && !died[0] : sealed && !p15Before;
                    if (!said[0]) verdict[0] = met;
                    String done = String.format(java.util.Locale.ROOT, "hoglin came @%d, %s, crossed @%d, hole-up after it %s, sealed %s, a p15 line before the seal %s, health %.1f; its steps:%s",
                            came[0], died[0] ? "died" : "alive", crossed[0], holeUpAfter[0], sealed, p15Before, player.getHealth(), steps);
                    if (!said[0]) KindredMod.LOGGER.info("{} F-25c6p15 {}: {}; {}", name, kase, verdict[0] ? "PASS" : "FAIL", GameTestMessages.cap(done));
                    said[0] = true;
                    told[0] = GameTestMessages.cap(done);
                    if (blaze[0] != null && blaze[0].isAlive()) blaze[0].discard();
                    if (hoglin[0] != null && hoglin[0].isAlive()) hoglin[0].discard();
                    context.assertTrue(verdict[0], kase + ": " + told[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void night(TestContext context, String name) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2600);
        List<String> lines = watch(context, name);
        long[] set = {-1}, outAt = {-1};
        boolean[] said = {false}, verdict = {false};
        int[] inPortalWork = {0};
        String[] last = {""}, told = {""};
        StringBuilder steps = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context);
                    rock(context);
                    var player = f.player();
                    BlockPos in = context.getAbsolutePos(new BlockPos(3, 3, 3));
                    context.assertTrue(context.getWorld().getBlockState(in).isOf(Blocks.NETHER_PORTAL), "Portal at " + in.toShortString());
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) {
                        if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    }
                    inventory.setStack(5, new ItemStack(Items.RED_BED));
                    player.getHungerManager().setFoodLevel(6);
                    player.getHungerManager().setSaturationLevel(0);
                    player.refreshPositionAndAngles(in.getX() + 0.5, in.getY(), in.getZ() + 0.5, 0, 0);
                    player.setPortalCooldown(300); // STAGED: as on arrival through it.
                    context.getWorld().setTimeOfDay(13500);
                })
                .createAndAdd(() -> FixtureGround.lightSettled(context, f.player().getBlockPos()))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (said[0]) {
                        context.assertTrue(verdict[0], "NIGHT: " + told[0]);
                        return;
                    }
                    var player = f.player();
                    var world = player.getServerWorld();
                    long t = context.getTick() - set[0];
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0]) && steps.length() < 1500) {
                        last[0] = progress;
                        steps.append(" @").append(t).append(' ').append(progress).append(';');
                    }
                    boolean inPortal = world.getBlockState(player.getBlockPos()).isOf(Blocks.NETHER_PORTAL);
                    if (inPortal && (progress.contains("Seal the shelter") || progress.contains("Room for its bed") || progress.contains("Dig in"))
                            && !progress.contains("out of the portal first")) inPortalWork[0]++;
                    if (!inPortal && outAt[0] < 0) outAt[0] = t;
                    if (t < NIGHT_JUDGED) throw new GameTestException("Watching: " + t);
                    boolean refused = lines.stream().anyMatch(l -> l.startsWith(name + " native_") && l.contains("refused") && l.contains("nether_portal"));
                    boolean met = inPortalWork[0] == 0 && !refused && !inPortal && world.getRegistryKey() == World.OVERWORLD;
                    if (!said[0]) verdict[0] = met;
                    String done = String.format(java.util.Locale.ROOT, "%s, out of the portal @%d, shelter steps from in it %d, refused through the portal %s, in %s; its steps:%s",
                            player.isAlive() ? "alive" : "died", outAt[0], inPortalWork[0], refused, world.getRegistryKey().getValue().getPath(), steps);
                    if (!said[0]) KindredMod.LOGGER.info("{} F-25c6p15 NIGHT: {}; {}", name, verdict[0] ? "PASS" : "FAIL", GameTestMessages.cap(done));
                    said[0] = true;
                    told[0] = GameTestMessages.cap(done);
                    context.assertTrue(verdict[0], "NIGHT: " + told[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * Echo's ground (main-t72c, 505): its arrival portal deep in stone, under a roof, one cell open before its sheet at the
     * feet and head, and two behind it, room for a bed. STAGED, kept and put back.
     */
    private static void rock(TestContext context) {
        var world = context.getWorld();
        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(-1, 1, -1)), context.getAbsolutePos(new BlockPos(8, 9, 8)));
        for (int x = -1; x <= 8; x++) for (int z = -1; z <= 8; z++) for (int y = 2; y <= 9; y++) {
            BlockPos at = context.getAbsolutePos(new BlockPos(x, y, z));
            var state = world.getBlockState(at);
            if (state.isOf(Blocks.OBSIDIAN) || state.isOf(Blocks.NETHER_PORTAL)) continue;
            world.setBlockState(at, Blocks.STONE.getDefaultState());
        }
        for (BlockPos cell : List.of(new BlockPos(3, 3, 2), new BlockPos(3, 4, 2), new BlockPos(3, 3, 4), new BlockPos(3, 4, 4), new BlockPos(3, 3, 5), new BlockPos(3, 4, 5))) {
            world.setBlockState(context.getAbsolutePos(cell), Blocks.AIR.getDefaultState());
        }
    }

    /** Every console line of this player's. */
    private static List<String> watch(TestContext context, String name) {
        List<String> lines = new java.util.concurrent.CopyOnWriteArrayList<>();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("portalShelter-" + name, null, null, true,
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
