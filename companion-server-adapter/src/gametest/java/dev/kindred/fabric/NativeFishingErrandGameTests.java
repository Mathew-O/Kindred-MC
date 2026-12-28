package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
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
 * In plain terms: a player that is hurt and has nothing to eat, with string and sticks for a rod and no animal about, goes to
 * water it has seen and fishes, as a person would (F-25c4ey3). On e40c14 22 of 91 such errands began with the string for a rod, 15
 * of them with water seen before within 64 blocks; it looked for water within 12 alone.
 *
 * Technical: F-25c4ey3, STAGED. A field of grass over stone, {@value #HALF} each way, open to the sky, day held, no animal on it. A
 * pond five by five, two deep, {@value #OFF} from the player's far corner. STAGED: the player is put beside the pond with a stone sword
 * and 5 bread for {@value #MET} ticks of its goal, its own sight of it all it gets; its goal is stopped, it is put in the far corner
 * with the sword, 2 string, 3 sticks and 4 planks, 6 health and food 10, where nothing heals, and its goal is set going again.
 *
 * Criteria (committed before any run; this commit is named in F-25c4ey3's evidence).
 * <ul>
 *   <li>(a) Angler: pass if it is alive and its food reaches {@value #FED} within {@value #LONG} ticks. Main is expected to fail at
 *   least 7 of 10; the branch passes 40 of 40. The limit is arithmetic: the walk, 40 blocks at 4.3 a second, 190; the table and the
 *   rod, 200; four fish at 2 food each from 10 to 18, a cast some 450 ticks with a cod or a salmon 72 times in 100 by vanilla's
 *   odds, so 625 a fish, and 48 to pick it up and eat it, 2,693. Some 3,083; twice that is 6,166. Half again would be late by the
 *   luck of the casts alone in 2 to 7 runs of 100, twice in under 1.</li>
 *   <li>(b) Stringless, a guard: as (a) with no string. Pass: its first look for animals comes within {@value #FIRST} ticks, as
 *   before, no walk to water comes, and it lives. Main at least 9 of 10, the branch 40 of 40.</li>
 *   <li>(c) Barred, a guard: as (a), the pond shut in bedrock four high, and its foot. Pass: it is not still at the water by
 *   {@value #ON_BY} ticks: it never set out for it, or it left it, looked for animals by then and did not set out for it again (the walk 190,
 *   the {@code HerdWalk}'s 600 with no ground gained, 200 to plan, and a fifth over); it lives. Main at least 9 of 10, the branch 40 of
 *   40; how often it set out is told. The lead's ruling, before any count: as first written its pass needed it to set out,
 *   which main never does.</li>
 *   <li>(d) Drowned, a guard: as (a), a drowned stood still in the pond, in sight over its edge. Pass: no line cast in
 *   {@value #SHORT} ticks, and it lives. Main at least 9 of 10, the branch 40 of 40; how often it set out is told.</li>
 *   <li>(e) Passerby: as (a), a zombie stood still {@value #BY} or so from where it sets out, away from the pond, which is clear. Pass: its line
 *   is out within {@value #THERE} ticks, and it lives: the walk 190 and the crafts 200, twice. Main is expected to fail at least 7 of 10;
 *   the branch passes 40 of 40. Added at the lead's word before any count or run of it: the first cut gave up a pond for a mob near
 *   the player, however far that pond was.</li>
 *   <li>(f) Halfhurt: as (a), at 11 health, where the errand begins only with somewhere to go. Pass: its line is out within {@value #THERE}
 *   ticks, and it lives. The rule before F-25c4ey, main's, is expected to fail at least 7 of 10; the branch passes 40 of 40. Added before any run of it.</li>
 * </ul>
 * Staging amended before any count, the criteria unchanged: the field was at the test world's own ground, Y -52, and is now at Y {@value #GROUND}. In the one
 * uncounted trial it never set out: water under Y 55 is taken for a cave's.
 * The lead's extra case, health 5, food 0 and the water 60 off, has no bar and is {@link NativeFishingFamishedGameTests}.
 */
public final class NativeFishingErrandGameTests implements FabricGameTest {
    static final int HALF = 44, OFF = 40, MET = 120, FED = 18, LONG = 6166, SHORT = 1600, FIRST = 200, ON_BY = 1200, GROUND = 64, BY = 13, THERE = 780;
    private static final int MID = 60;

    enum Kind { WATER, NO_STRING, BARRED, DROWNED, PASSERBY, HALFHURT, FAMISHED, NO_TABLE, TREE, ROD, TABLE, NIGHT;
        /** F-25c4ey4's, {@link NativeRodFirstGameTests}: three ponds, and no wood in the bag. */
        boolean rodFirst() { return ordinal() >= NO_TABLE.ordinal(); }
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "fishingErrandAngler", tickLimit = LONG + 900)
    public void hurtAndHungryWithTheMakingsOfARodItFishesAtWaterItHasSeen(TestContext context) { run(context, "Angler", Kind.WATER); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "fishingErrandStringless", tickLimit = SHORT + 900)
    public void withNoStringItLooksForAnimalsAsBefore(TestContext context) { run(context, "Stringless", Kind.NO_STRING); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "fishingErrandBarred", tickLimit = SHORT + 900)
    public void waterItCannotGetToIsLeftAndItLooksElsewhere(TestContext context) { run(context, "Barred", Kind.BARRED); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "fishingErrandDrowned", tickLimit = SHORT + 900)
    public void withADrownedInTheWaterItDoesNotFishThere(TestContext context) { run(context, "Wader", Kind.DROWNED); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "fishingErrandPasserby", tickLimit = SHORT + 900)
    public void aZombieByItsStartDoesNotKeepItFromClearWater(TestContext context) { run(context, "Passerby", Kind.PASSERBY); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "fishingErrandHalfhurt", tickLimit = SHORT + 900)
    public void atElevenHealthItFishesAtWaterItHasSeen(TestContext context) { run(context, "Halfhurt", Kind.HALFHURT); }

    static void run(TestContext context, String name, Kind kind) {
        int watch = kind == Kind.WATER || kind == Kind.FAMISHED || kind == Kind.TREE ? LONG : SHORT;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, watch + 800);
        List<String> lines = new CopyOnWriteArrayList<>();
        int[] ticks = {0}, set = {0}, again = {0}, left = {-1}, firstLook = {-1}, look = {-1}, cast = {-1}, food = {0}, none = {0};
        boolean[] dead = {false};
        BlockPos[] at = new BlockPos[2]; // The far corner, the pond.
        StringBuilder trail = new StringBuilder(), foods = new StringBuilder();
        String[] last = {""}, told = {""};
        var appender = new AbstractAppender("fishingErrand" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (!(line.startsWith(name) && line.contains("(F-25c4ey3)") || line.startsWith("F-25c4ey4: " + name))) return;
                if (line.contains("sets out for water")) { set[0]++; if (left[0] >= 0) again[0]++; }
                if (line.contains("leaves the water") && left[0] < 0) left[0] = ticks[0];
                if (line.contains("no water to fish there")) none[0]++;
                if (lines.size() < 12) lines.add("@" + ticks[0] + " " + line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = context.getAbsolutePos(new BlockPos(MID, 8, MID)).withY(GROUND);
                    NativeFoodStockGameTests.ground(context, world, o.add(-HALF, 0, -HALF), o.add(HALF, 0, HALF));
                    at[0] = o.add(-24, 0, -24);
                    at[1] = kind == Kind.FAMISHED ? o.add(18, 0, 18) : o.add(4, 0, 4);
                    pond(world, at[1]);
                    if (kind.rodFirst()) for (BlockPos more : List.of(at[1].add(0, 0, -20), at[1].add(-20, 0, 0))) pond(world, more);
                    if (kind == Kind.TREE) for (int up = 0; up < 5; up++) world.setBlockState(at[0].add(0, up, 20), Blocks.OAK_LOG.getDefaultState());
                    // STAGED: beside the pond, food enough.
                    NativeFoodStockGameTests.set(f.player(), at[1].add(-6, 0, 0));
                    f.player().getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    f.player().getInventory().setStack(1, new ItemStack(Items.BREAD, 5));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.runtime.atlasForFixtures(f.id) != null, "Set in place, its atlas read"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    context.assertTrue(++ticks[0] >= MET, "Beside the pond: " + ticks[0]);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeLifecycle(f.source, "stop", f.id) == 1, "Stopped"))
                .createAndAdd(() -> {
                    // STAGED: in the far corner, hurt, with the makings of a rod and no food.
                    var player = f.player();
                    NativeFoodStockGameTests.set(player, at[0]);
                    var bag = player.getInventory();
                    bag.setStack(0, new ItemStack(Items.STONE_SWORD));
                    if (kind != Kind.NO_STRING) bag.setStack(1, new ItemStack(Items.STRING, 2));
                    bag.setStack(2, new ItemStack(Items.STICK, 3));
                    if (!kind.rodFirst()) bag.setStack(3, new ItemStack(Items.OAK_PLANKS, 4));
                    if (kind == Kind.TABLE) bag.setStack(3, new ItemStack(Items.CRAFTING_TABLE));
                    if (kind == Kind.ROD) bag.setStack(3, new ItemStack(Items.FISHING_ROD));
                    player.getHungerManager().setFoodLevel(kind == Kind.FAMISHED ? 0 : 10);
                    player.getHungerManager().setSaturationLevel(0);
                    player.setHealth(kind == Kind.FAMISHED ? 5 : kind == Kind.HALFHURT ? 11 : 6);
                    if (kind == Kind.NIGHT) context.getWorld().setTimeOfDay(14_000);
                    if (kind == Kind.BARRED) barred(context.getWorld(), at[1]);
                    if (kind == Kind.DROWNED) {
                        var drowned = EntityType.DROWNED.create(context.getWorld());
                        drowned.refreshPositionAndAngles(at[1].getX() + 0.5, at[1].getY() - 1, at[1].getZ() + 0.5, 0, 0);
                        drowned.setAiDisabled(true);
                        drowned.setPersistent();
                        context.getWorld().spawnEntity(drowned);
                        FixtureGround.whenDone(context, drowned::discard);
                    }
                    if (kind == Kind.PASSERBY) {
                        var zombie = EntityType.ZOMBIE.create(context.getWorld());
                        zombie.refreshPositionAndAngles(at[0].getX() - 9.5, at[0].getY(), at[0].getZ() - 8.5, 0, 0);
                        zombie.setAiDisabled(true);
                        zombie.setPersistent();
                        // No sun on it, and nothing that wears out.
                        zombie.equipStack(net.minecraft.entity.EquipmentSlot.HEAD, new ItemStack(Items.CARVED_PUMPKIN));
                        context.getWorld().spawnEntity(zombie);
                        FixtureGround.whenDone(context, zombie::discard);
                    }
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(at[0]), "In the far corner"))
                .createAndAdd(() -> {
                    ticks[0] = 0;
                    lines.clear();
                    set[0] = again[0] = 0;
                    left[0] = -1;
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal again");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(kind == Kind.NIGHT ? 14_000 : 1000);
                    ticks[0]++;
                    var player = f.player();
                    dead[0] = player == null || !player.isAlive();
                    if (!dead[0]) {
                        food[0] = player.getHungerManager().getFoodLevel();
                        if (player.fishHook != null && cast[0] < 0) cast[0] = ticks[0];
                        if (ticks[0] % 400 == 0) foods.append(' ').append(ticks[0]).append(':').append(food[0]).append('/').append(Math.round(player.getHealth()));
                    }
                    var bots = f.runtime.panelBots(Actor.console());
                    String progress = bots.isEmpty() ? last[0] : bots.getFirst().goalProgress();
                    if (progress.contains(" for animals")) {
                        if (firstLook[0] < 0) firstLook[0] = ticks[0];
                        if (left[0] >= 0 && look[0] < 0) look[0] = ticks[0];
                    }
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        if (trail.length() < 700) trail.append(" @").append(ticks[0]).append(' ').append(progress).append(';');
                    }
                    context.assertTrue(dead[0] || ticks[0] >= watch || (kind == Kind.WATER || kind == Kind.TREE) && food[0] >= FED, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    told[0] = (dead[0] ? "died" : "alive") + " at " + ticks[0] + ", food " + food[0] + "; set out " + set[0] + " times, no water there " + none[0] + " times, " + again[0] + " after leaving it at "
                            + left[0] + "; first cast at " + cast[0] + "; its first look at " + firstLook[0] + ", the first after leaving at " + look[0]
                            + "; food/health" + foods + "; lines " + lines + "; steps" + trail;
                    KindredMod.LOGGER.info("Fishing errand fixture {}: {}", name, GameTestMessages.cap(told[0]));
                    f.runtime.stop();
                })
                .createAndAdd(() -> {
                    if (kind == Kind.FAMISHED) return; // Told, no bar.
                    String t = GameTestMessages.cap(told[0]);
                    context.assertTrue(!dead[0], "Alive: " + t);
                    switch (kind) {
                        case NO_TABLE -> context.assertTrue(none[0] == 0 && set[0] == 0 && firstLook[0] >= 0 && firstLook[0] <= FIRST, "No walk to water for a rod it can't make, a look instead: " + t);
                        case NIGHT -> context.assertTrue(none[0] == 0 && set[0] == 0, "No walk to water by night: " + t);
                        case ROD, TABLE -> context.assertTrue(none[0] == 0 && cast[0] >= 0 && cast[0] <= THERE, "Its line out: " + t);
                        case WATER, TREE -> context.assertTrue(food[0] >= FED, "Fed: " + t);
                        case NO_STRING -> context.assertTrue(firstLook[0] >= 0 && firstLook[0] <= FIRST && set[0] == 0, "A look as before: " + t);
                        case BARRED -> {
                            context.assertTrue(set[0] == 0 || left[0] >= 0, "The water left: " + t);
                            int on = set[0] == 0 ? firstLook[0] : look[0];
                            context.assertTrue(on >= 0 && on <= ON_BY, "On to a look: " + t);
                            context.assertTrue(again[0] == 0, "Not set out for again: " + t);
                        }
                        case DROWNED -> context.assertTrue(cast[0] < 0, "No line cast: " + t);
                        case PASSERBY, HALFHURT -> context.assertTrue(cast[0] >= 0 && cast[0] <= THERE, "Its line out: " + t);
                        default -> { }
                    }
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Still water five by five, two deep, one at its middle, let into the ground round {@code at}. */
    private static void pond(ServerWorld world, BlockPos at) {
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            world.setBlockState(at.add(x, -2, z), x == 0 && z == 0 ? Blocks.STONE.getDefaultState() : Blocks.WATER.getDefaultState());
            world.setBlockState(at.add(x, -1, z), Blocks.WATER.getDefaultState());
        }
    }

    /** A shut wall of bedrock round the pond, four high and four down. */
    private static void barred(ServerWorld world, BlockPos at) {
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
            if (Math.abs(x) != 5 && Math.abs(z) != 5) continue;
            for (int y = -4; y < 4; y++) world.setBlockState(at.add(x, y, z), Blocks.BEDROCK.getDefaultState());
        }
    }
}
