package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms: a player in the Nether with a blaze rod in its bag goes home with it once it is badly hurt, even if it heals
 * on the way; a healthy one, or one with no rod, stays for more; a fight it is in is finished first; and at home, low and with
 * nothing to eat, it finds food before it goes back through.
 *
 * Technical: F-25c6i8's first part. e40c13's 303, the first rods won in twenty worlds: Echo, badly hurt, healed behind its
 * cover, walked straight back to the spawner and died there with its rod; Sol stayed at 7.5 health with nothing to eat and died
 * with three. STAGED as {@link NativeStrongholdGameTests}' way home with seven rods: across on its own goal through its own lit
 * portal; then a closed hall of nether bricks laid round where it came out, {@value #HALL} each way, the portal kept, and the
 * player set {@value #OFF} from it. Its rod, its health and its food are set there. "Badly hurt" is five health, put back to
 * full three seconds later as if it had rested. The criteria are F-25c6i8's evidence page's, fixed before any count.
 */
public final class NativeRodsHomeGameTests implements FabricGameTest {
    /**
     * A lit portal of the case's own to come out by, at its plot's place in the Nether, in cleared air on a brick floor (F-22c196). Left to
     * the game, one is made wherever the ground has room: 26 blocks north once, past the span the hall there is recorded with.
     */
    private static void ownWayOut(TestContext context, BlockPos lit) {
        var nether = context.getWorld().getServer().getWorld(World.NETHER);
        BlockPos p = NativeFortressWalkGameTests.standFor(lit);
        FixtureGround.keep(context, nether, p.add(-4, -2, -4), p.add(4, 5, 5));
        for (int cx = (p.getX() - 4) >> 4; cx <= (p.getX() + 4) >> 4; cx++) for (int cz = (p.getZ() - 4) >> 4; cz <= (p.getZ() + 5) >> 4; cz++) {
            int x = cx, z = cz;
            nether.setChunkForced(x, z, true);
            FixtureGround.whenDone(context, () -> nether.setChunkForced(x, z, false));
        }
        for (BlockPos at : BlockPos.iterate(p.add(-4, -2, -4), p.add(4, 5, 5))) {
            nether.setBlockState(at, (at.getY() < p.getY() ? Blocks.NETHER_BRICKS : Blocks.AIR).getDefaultState());
        }
        NativeFortressWalkGameTests.portal(context, nether, p);
    }

    /** The hall's reach each way, and how far from where it came out the player is set. */
    static final int HALL = 14, OFF = 10;
    /** Ticks in which it is home, and for which one that stays is watched. */
    static final int HOME_BY = 1200, STAYS = 800;

    private enum Case { HEALED, WELL, NO_ROD, FIGHTING }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "rodsHomeHealed", tickLimit = 4000)
    public void badlyHurtWithARodThenHealedItStillGoesHome(TestContext context) { run(context, "Carrier", Case.HEALED); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "rodsHomeWell", tickLimit = 4000)
    public void healthyWithARodItStaysForMore(TestContext context) { run(context, "Hale", Case.WELL); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "rodsHomeNone", tickLimit = 4000)
    public void badlyHurtWithNoRodThenHealedItStaysAsBefore(TestContext context) { run(context, "Rodless", Case.NO_ROD); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "rodsHomeFight", tickLimit = 4000)
    public void lowWithARodInAFightItFinishesItThenGoesHome(TestContext context) { run(context, "Finisher", Case.FIGHTING); }

    private static void run(TestContext context, String name, Case which) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 3500);
        List<String> lines = listen(context, name);
        BlazeEntity[] blaze = {null};
        long[] arrived = {-1}, set = {-1}, low = {-1};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    ownWayOut(context, NativeStrongholdGameTests.litPortal(context));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                            "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    if (arrived[0] < 0) arrived[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var nether = player.getServerWorld();
                    BlockPos feet = NetherHall.build(context, player, HALL, 8, 2, Blocks.NETHER_BRICKS.getDefaultState(), null, true).toImmutable();
                    // Off from the portal, on the side it does not stand in, its cooldown over.
                    BlockPos at = feet.add(OFF, 0, OFF / 2);
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 0);
                    player.resetPortalCooldown();
                    player.setPortalCooldown(0);
                    var inventory = player.getInventory();
                    inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
                    if (which != Case.NO_ROD) inventory.insertStack(new ItemStack(Items.BLAZE_ROD));
                    player.getHungerManager().setFoodLevel(20);
                    if (which == Case.HEALED || which == Case.NO_ROD) player.setHealth(5);
                    if (which == Case.FIGHTING) {
                        var mob = new BlazeEntity(EntityType.BLAZE, nether);
                        mob.refreshPositionAndAngles(at.getX() + 3.5, at.getY(), at.getZ() + 0.5, 90, 0);
                        mob.setAiDisabled(true);
                        mob.setPersistent();
                        context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                        blaze[0] = mob;
                    }
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var player = f.player();
                        long t = context.getTick() - set[0];
                        boolean home = player.getServerWorld().getRegistryKey() == World.OVERWORLD;
                        String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                        if ((which == Case.HEALED || which == Case.NO_ROD) && t == 60) player.setHealth(20);
                        if (which == Case.FIGHTING && low[0] < 0) {
                            if (lines.stream().anyMatch(l -> l.startsWith(name + " fight starts with blaze"))) {
                                // STAGED, in the fight: low, with nothing to eat.
                                low[0] = t;
                                player.setHealth(12);
                                player.getHungerManager().setFoodLevel(16);
                                var inventory = player.getInventory();
                                for (int i = 0; i < inventory.size(); i++) {
                                    if (inventory.getStack(i).contains(DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                                }
                            } else if (t > 200) verdict[0] = "STAGING ERROR: no fight with the blaze: " + progress;
                        }
                        String at = String.format(Locale.ROOT, " %d ticks in, %.1f health: %s", t, player.getHealth(), progress);
                        if (!player.isAlive()) verdict[0] = "Died" + at;
                        boolean stays = which == Case.WELL || which == Case.NO_ROD;
                        if (verdict[0] == null && home) {
                            int rods = player.getInventory().count(Items.BLAZE_ROD);
                            verdict[0] = stays ? "Went home" + at
                                    : rods < 1 ? "Home without its rod" + at
                                    : which == Case.FIGHTING && blaze[0].isAlive() ? "Left its fight" + at : "";
                        } else if (verdict[0] == null && t >= (stays ? STAYS : HOME_BY)) {
                            verdict[0] = stays ? "" : "Not home" + at;
                        }
                        if (verdict[0] == null) throw new net.minecraft.test.GameTestException("Watching:" + at);
                        KindredMod.LOGGER.info("Rods home ({}): {}{}; {}", which, verdict[0].isEmpty() ? "as wanted," : "", verdict[0].isEmpty() ? at : verdict[0],
                                lines.stream().filter(l -> l.startsWith("F-25c6i8")).toList());
                    }
                    if (blaze[0] != null && blaze[0].isAlive()) blaze[0].discard();
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * At home by its lit portal with a rod, at ten health and food 16 with nothing to eat, its trip's gathering given up
     * (STAGED, as {@link NativeHungryCrossingGameTests}'): for {@value #WAITS} ticks with no animal about it does not go
     * through; a cow then set by it, it eats, and goes through with something eaten. The cow is kept from crossing (STAGED): struck
     * and running by the lit portal, a cow goes through it now and then, and there is nothing left to eat. The space behind
     * the portal's frame is filled in (STAGED), so that it cannot stand there unseen.
     */
    static final int WAITS = 300;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "rodsHomeEats", tickLimit = 4000)
    public void lowAtHomeWithARodAndNothingToEatItEatsBeforeThePortal(TestContext context) {
        String name = "Supper";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 3500);
        List<String> lines = listen(context, name);
        long[] set = {-1};
        boolean[] cow = {false}, ate = {false}, inPortal = {false};
        net.minecraft.entity.passive.CowEntity[] herd = {null};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context);
                    // STAGED: the three rows behind the frame filled in, to its top: a cow run in there was out of the player's sight.
                    for (BlockPos cell : BlockPos.iterate(context.getAbsolutePos(new BlockPos(0, 2, 0)), context.getAbsolutePos(new BlockPos(7, 6, 2))))
                        context.getWorld().setBlockState(cell, Blocks.STONE.getDefaultState());
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.getInventory().setStack(3, new ItemStack(Items.BLAZE_ROD));
                    player.setHealth(10);
                    player.getHungerManager().setFoodLevel(16);
                    player.getHungerManager().setSaturationLevel(0);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).followUps().end(dev.kindred.core.guide.Objective.NETHER_TRIP, player,
                            "STAGED: the trip's gathering given up");
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        context.getWorld().setTimeOfDay(1000);
                        var player = f.player();
                        long t = context.getTick() - set[0];
                        if (herd[0] != null && herd[0].isAlive()) {
                            herd[0].resetPortalCooldown();
                            if (!inPortal[0] && context.getWorld().getStatesInBox(herd[0].getBoundingBox()).anyMatch(s -> s.isOf(Blocks.NETHER_PORTAL))) {
                                inPortal[0] = true;
                                KindredMod.LOGGER.info("Rods home (EATS): the cow is in the portal, {} ticks in, and kept from crossing", t);
                            }
                        }
                        boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                        ate[0] |= cow[0] && player.getHungerManager().getFoodLevel() > 16;
                        String at = String.format(Locale.ROOT, " %d ticks in, %.1f health, food %d: %s", t, player.getHealth(),
                                player.getHungerManager().getFoodLevel(), f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                        if (!player.isAlive()) verdict[0] = "Died" + at;
                        else if (through) verdict[0] = ate[0] ? "" : "Through low with nothing eaten" + at + (herd[0] == null ? "; no cow yet" : herd[0].isAlive() ? "; the cow alive" : "; the cow gone: " + herd[0].getRemovalReason());
                        else if (t >= 3000) verdict[0] = "Not through" + at;
                        if (!cow[0] && t >= WAITS && verdict[0] == null) {
                            cow[0] = true;
                            BlockPos by = player.getBlockPos().add(2, 0, 0);
                            var mob = EntityType.COW.create(context.getWorld());
                            mob.refreshPositionAndAngles(by.getX() + 0.5, player.getY(), by.getZ() + 0.5, 0, 0);
                            mob.setPersistent();
                            context.getWorld().spawnEntity(mob);
                            herd[0] = mob;
                        }
                        if (verdict[0] == null) throw new net.minecraft.test.GameTestException("Watching:" + at);
                        KindredMod.LOGGER.info("Rods home (EATS): {}{}; {}", verdict[0].isEmpty() ? "as wanted," : verdict[0], at,
                                lines.stream().filter(l -> l.startsWith("F-25c6i8")).limit(3).toList());
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * At home by its lit portal with a rod and bread, badly hurt, then kept at {@value #LOW} health (STAGED: it cannot heal; under ten it rests before its hold is asked), its trip's gathering given up
     * and {@value #LIGHT_LEFT} ticks of light left its hold to heal (F-25c4ea1). It is let through low by that hold's own line, once, and goes through
     * within {@value #LET_BY} ticks, no second hold begun. The change 40 of 40.
     */
    static final int LOW = 12, LIGHT_LEFT = 200, LET_BY = 1200;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "rodsHomeLetOnce", tickLimit = LET_BY + 1500)
    public void itsHoldToHealGivenUpItGoesThroughAndIsNotHeldAgain(TestContext context) {
        String name = "Mender";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, LET_BY + 1000);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " crossing held");
        long[] set = {-1}, over = {-1};
        boolean[] lit = {false};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    ownWayOut(context, NativeStrongholdGameTests.litPortal(context));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.getInventory().setStack(3, new ItemStack(Items.BREAD, 16));
                    player.getInventory().insertStack(new ItemStack(Items.BLAZE_ROD));
                    player.setHealth(5);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).followUps().end(dev.kindred.core.guide.Objective.NETHER_TRIP, player,
                            "STAGED: the trip's gathering given up");
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        context.getWorld().setTimeOfDay(1000);
                        var player = f.player();
                        long t = context.getTick() - set[0];
                        boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                        if (!through && player.isAlive() && t >= 20) player.setHealth(LOW);
                        var hold = f.runtime.campaignForTest(f.id).stronghold().crossingHoldForFixtures();
                        if (!lit[0] && hold.held()) {
                            hold.litForFixtures(CrossingHold.LIGHT - LIGHT_LEFT);
                            lit[0] = true;
                        }
                        long given = lines.stream().filter(l -> l.startsWith(name + " crossing held: given up, ")).count();
                        if (over[0] < 0 && given > 0) over[0] = t;
                        String at = String.format(Locale.ROOT, " %d ticks in, let through at %d, %.1f health: %s", t, over[0], player.getHealth(),
                                f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                        if (!player.isAlive()) verdict[0] = "Died" + at;
                        else if (over[0] >= 0 && !through && hold.held()) verdict[0] = "Held again once let through" + at;
                        else if (through) verdict[0] = given == 1 ? "" : "Through, its hold given up " + given + " times" + at;
                        else if (t >= LET_BY) verdict[0] = "Not through" + at;
                        if (verdict[0] == null) throw new net.minecraft.test.GameTestException("Watching:" + at);
                        KindredMod.LOGGER.info("Rods home (LET_ONCE): {}{}; {}", verdict[0].isEmpty() ? "as wanted," : verdict[0], at,
                                lines.stream().filter(l -> l.contains(" crossing held")).limit(6).toList());
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The lines about {@code name} logged until the case ends. */
    private static List<String> listen(TestContext context, String name) {
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("rodsHome-" + name, null, null, true,
                org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " fight ") || line.startsWith("F-25c6i8: " + name)) lines.add(line);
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
