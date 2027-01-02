package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Difficulty;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * In plain terms: a player that nobody gave anything to do, hurt and one point of food short of healing, goes and gets something to eat, and heals.
 *
 * STAGED (F-25c4iu): level grass, walled, on Easy. No goal, nothing held, {@value #HEALTH} health, hunger {@value #HUNGER} and no saturation, {@value #DRY} ticks after it joined.
 * <ul>
 *   <li><b>COW</b>: three cows {@value #NEAR} off, in sight. Good: {@value #HEALED} health or more within {@value #COW_IN} ticks, alive.</li>
 *   <li><b>HILL</b>: three cows {@value #FAR} off behind a rise. Good: the same within {@value #HILL_IN}, and no step toward an animal before one was in its sight.</li>
 *   <li><b>NONE</b>, a guard: no animal. Good: {@value PlayerRuntime#UNFED_LOOKS} walks out to look at most, none under way in the last {@value #REST} of {@value #HILL_IN} ticks, alive.</li>
 *   <li><b>WELL</b>, <b>HEALS</b>, guards: COW at full health; COW at hunger 20 and full of it. Good: no step for food in {@value #WATCHED} ticks, the cows alive.</li>
 *   <li><b>BREAD</b>, a guard: COW with two loaves. Good: it eats, no step for food in {@value #WATCHED}, the cows alive.</li>
 *   <li><b>NIGHT</b>, a guard: COW by night, held. Good: dug in and no step for food in {@value #WATCHED}; then day, and as COW.</li>
 *   <li><b>OWNPEN</b>, <b>OTHERPEN</b>, guards: a cow in a recorded pen {@value #PEN} off, its own or another player's, and COW's three the other way. Good: as COW, and the penned cow unhurt.</li>
 *   <li><b>FARPEN</b>, a guard: only the penned cow, {@value #FAR_PEN} off in sight, another player's. Good: no step toward it in {@value #WATCHED}, the cow unhurt.</li>
 *   <li><b>WORK</b>, a guard: COW, and it builds a base of its own. Good: none of this rule's words, in {@value #WATCHED}: the older food rule is its.</li>
 *   <li><b>GOAL</b>, a guard: COW with the portal goal. Good: none of this rule's words, in {@value #WATCHED}.</li>
 * </ul>
 */
public final class NativeHurtUnfedGameTests implements FabricGameTest {
    static final int HEALTH = 10, HUNGER = 17, DRY = 80, NEAR = 20, FAR = 40, HEALED = 15, COW_IN = 3000, HILL_IN = 6000, WATCHED = 1200, REST = 600, PEN = 9, FAR_PEN = 32;
    private static final int HALF = 46, MID = 60;
    /** For a count: which start, ten directions by distances, and "off" for the rule turned off in the same build. */
    private static final int START = System.getenv("KINDRED_TEST_UNFED_START") == null ? 0 : Integer.parseInt(System.getenv("KINDRED_TEST_UNFED_START").trim());
    private static final boolean OFF = "off".equals(System.getenv("KINDRED_TEST_UNFED"));

    private enum Kind { COW, HILL, NONE, WELL, HEALS, BREAD, NIGHT, OWNPEN, OTHERPEN, FARPEN, WORK, GOAL }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "unfedCow", tickLimit = COW_IN + 900)
    public void hurtAndUnfedItGetsFoodAndHeals(TestContext context) { play(context, Kind.COW); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "unfedHill", tickLimit = HILL_IN + 900)
    public void withNoAnimalInSightItLooksAndFindsOne(TestContext context) { play(context, Kind.HILL); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "unfedNone", tickLimit = HILL_IN + 900)
    public void withNoAnimalAnywhereItLooksAWhileAndRests(TestContext context) { play(context, Kind.NONE); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "unfedWell", tickLimit = WATCHED + 900)
    public void notHurtItLeavesTheCowsBe(TestContext context) { play(context, Kind.WELL); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "unfedHeals", tickLimit = WATCHED + 900)
    public void hurtButFedItRests(TestContext context) { play(context, Kind.HEALS); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "unfedBread", tickLimit = WATCHED + 900)
    public void withBreadOnItItEatsThat(TestContext context) { play(context, Kind.BREAD); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "unfedNight", tickLimit = WATCHED + COW_IN + 900)
    public void byNightItShutsItselfInAndGoesInTheMorning(TestContext context) { play(context, Kind.NIGHT); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "unfedOwnPen", tickLimit = COW_IN + 900)
    public void itsOwnPensCowIsLeftAndAFreeOneTaken(TestContext context) { play(context, Kind.OWNPEN); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "unfedOtherPen", tickLimit = COW_IN + 900)
    public void anothersPensCowIsLeftAndAFreeOneTaken(TestContext context) { play(context, Kind.OTHERPEN); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "unfedFarPen", tickLimit = WATCHED + 900)
    public void noWalkToAPennedCowItSeesFarOff(TestContext context) { play(context, Kind.FARPEN); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "unfedWork", tickLimit = WATCHED + 900)
    public void withWorkOfItsOwnTheRuleSaysNothing(TestContext context) { play(context, Kind.WORK); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "unfedGoal", tickLimit = WATCHED + 900)
    public void withAGoalItsOwnFoodRuleStands(TestContext context) { play(context, Kind.GOAL); }

    private static final String KEEPER = "Keeper";

    /** A ring of fences 7 by 7 about {@code middle}, as the ranch builds one. */
    private static void fence(net.minecraft.server.world.ServerWorld world, BlockPos middle) {
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            boolean side = Math.abs(x) == 3, end = Math.abs(z) == 3;
            if (side || end) world.setBlockState(middle.add(x, 0, z), Blocks.OAK_FENCE.getDefaultState()
                    .with(net.minecraft.block.FenceBlock.NORTH, side && z > -3).with(net.minecraft.block.FenceBlock.SOUTH, side && z < 3)
                    .with(net.minecraft.block.FenceBlock.WEST, end && x > -3).with(net.minecraft.block.FenceBlock.EAST, end && x < 3));
        }
    }

    private static void play(TestContext context, Kind kind) {
        PlayerRuntime.hurtLooksForFood = !OFF;
        FixtureGround.whenDone(context, () -> PlayerRuntime.hurtLooksForFood = true);
        String name = "Unfed" + kind.name().toLowerCase(Locale.ROOT);
        int whole = switch (kind) { case COW, OWNPEN, OTHERPEN -> COW_IN; case HILL, NONE -> HILL_IN; case NIGHT -> WATCHED + COW_IN; default -> WATCHED; };
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, whole + 700);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_", "F-25c4iu");
        var world = context.getWorld();
        var difficulty = world.getDifficulty();
        // Ten directions, and up to three blocks nearer or farther.
        double angle = Math.toRadians(36 * (START % 10) + 9 * (START / 40));
        int off = (kind == Kind.HILL ? FAR : NEAR) + START / 10 % 4 - 1;
        List<CowEntity> cows = new ArrayList<>();
        CowEntity[] penned = {null};
        boolean pen = kind == Kind.OWNPEN || kind == Kind.OTHERPEN || kind == Kind.FARPEN;
        int[] ticks = {0}, waited = {0}, seenAt = {-1}, towardAt = {-1}, lastLook = {-1}, looks = {0}, read = {0};
        String[] before = {""}, step = {""}, verdict = {null};
        boolean[] dug = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    if (kind == Kind.OTHERPEN || kind == Kind.FARPEN) f.runtime.createNative(f.source, KEEPER);
                })
                .createAndAdd(() -> {
                    if (!pen) return;
                    var keeper = kind == Kind.OWNPEN ? f.id : f.runtime.playerIdForTest(KEEPER);
                    context.assertTrue(keeper != null && f.runtime.basesLoadedForTest(keeper), "Its record of pens read");
                })
                .createAndAdd(() -> {
                    BlockPos o = context.getAbsolutePos(new BlockPos(MID, 12, MID));
                    NativeFoodStockGameTests.ground(context, world, o.add(-HALF, 0, -HALF), o.add(HALF, 0, HALF));
                    if (kind == Kind.NIGHT) world.setTimeOfDay(14_000); // Night some ticks before it is let go: the sky darkens a tick after the clock is set.
                    f.player().getInventory().clear();
                    NativeFoodStockGameTests.set(f.player(), o);
                    world.getServer().setDifficulty(Difficulty.EASY, true);
                    FixtureGround.whenDone(context, () -> world.getServer().setDifficulty(difficulty, true));
                })
                .createAndAdd(() -> context.assertTrue(++waited[0] > DRY && f.player().isOnGround(), "Past its first ticks"))
                .createAndAdd(() -> {
                    BlockPos o = context.getAbsolutePos(new BlockPos(MID, 12, MID));
                    var player = f.player();
                    BlockPos herd = o.add((int) Math.round(Math.cos(angle) * off), 0, (int) Math.round(Math.sin(angle) * off));
                    if (kind == Kind.HILL) for (int x = -HALF; x <= HALF; x++) for (int z = -HALF; z <= HALF; z++) {
                        // A round rise about where it stands, a block a step up to three and down again: from inside it nothing beyond is seen.
                        int high = 3 - Math.abs((int) Math.round(Math.hypot(x, z)) - (off - 9));
                        for (int y = 0; y < high; y++) world.setBlockState(o.add(x, y, z), y == high - 1 ? Blocks.GRASS_BLOCK.getDefaultState() : Blocks.DIRT.getDefaultState());
                    }
                    if (pen) {
                        // The pen the other way from the free cows: its middle that far off, the cow in it on the side toward the player.
                        int far = kind == Kind.FARPEN ? FAR_PEN : PEN;
                        BlockPos middle = o.add((int) Math.round(-Math.cos(angle) * far), 0, (int) Math.round(-Math.sin(angle) * far));
                        fence(world, middle);
                        penned[0] = NativeFoodStockGameTests.cow(context, world, middle.add((int) Math.round(Math.cos(angle) * 2), 0, (int) Math.round(Math.sin(angle) * 2)));
                        f.runtime.penForTest(kind == Kind.OWNPEN ? f.id : f.runtime.playerIdForTest(KEEPER), middle.add(-3, 0, -3), "COW");
                    }
                    if (kind != Kind.NONE && kind != Kind.FARPEN) for (int i = 0; i < 3; i++) cows.add(NativeFoodStockGameTests.cow(context, world, herd.add(i - 1, 0, i % 2)));
                    player.setHealth(kind == Kind.WELL ? player.getMaxHealth() : HEALTH);
                    player.getHungerManager().setFoodLevel(kind == Kind.HEALS ? 20 : HUNGER);
                    player.getHungerManager().setSaturationLevel(kind == Kind.HEALS ? 20 : 0);
                    if (kind == Kind.BREAD) player.getInventory().setStack(0, new ItemStack(Items.BREAD, 2));
                    world.setTimeOfDay(kind == Kind.NIGHT ? 14_000 : 1000);
                    if (kind == Kind.GOAL) context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    if (kind == Kind.WORK) {
                        context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                        context.assertTrue(f.runtime.setBases(f.source, true) == 1, "Bases on");
                        FixtureGround.whenDone(context, () -> f.runtime.setBases(f.source, false));
                    }
                    if (kind != Kind.GOAL && f.runtime.nativeLifecycle(f.source, "resume", f.id) != 1) throw new GameTestException("Not resumed");
                    lines.clear();
                })
                .createAndAdd(() -> {
                    int t = ++ticks[0];
                    world.setTimeOfDay(kind == Kind.NIGHT && t <= WATCHED ? 14_000 : 1000);
                    var player = f.player();
                    boolean alive = player != null && player.isAlive();
                    String work = f.runtime.runningLabelForTest(f.id);
                    if (alive && seenAt[0] < 0 && cows.stream().anyMatch(c -> c.isAlive() && player.canSee(c) && c.squaredDistanceTo(player) <= 48 * 48)) {
                        seenAt[0] = t;
                        before[0] = step[0];
                    }
                    if (!work.isEmpty()) step[0] = work;
                    boolean toward = work.startsWith("Hunt ") || work.startsWith("Approach ") || work.startsWith(PortalRunCampaign.TO_GAME_SEEN);
                    if (toward && towardAt[0] < 0) towardAt[0] = t;
                    if (work.startsWith("Explore")) lastLook[0] = t;
                    for (; read[0] < lines.size(); read[0]++) {
                        if (lines.get(read[0]).contains(" native_goto COMPLETED") && lines.get(read[0]).contains("[Explore")) looks[0]++;
                        if (lines.get(read[0]).contains("Dig in for the night")) dug[0] = true;
                    }
                    boolean forFood = towardAt[0] >= 0 || lastLook[0] >= 0, healed = alive && player.getHealth() >= HEALED, over = t >= whole;
                    int living = (int) cows.stream().filter(CowEntity::isAlive).count(), hunger = alive ? player.getHungerManager().getFoodLevel() : 0;
                    boolean pennedHurt = penned[0] != null && (!penned[0].isAlive() || penned[0].getHealth() < penned[0].getMaxHealth());
                    String end = !alive ? "it died" : switch (kind) {
                        case COW -> healed ? "" : over ? "not healed" : null;
                        case OWNPEN, OTHERPEN -> pennedHurt ? "it struck the penned cow" : healed ? "" : over ? "not healed" : null;
                        case FARPEN -> pennedHurt ? "it struck the penned cow" : towardAt[0] >= 0 ? "it went to the penned cow" : over ? "" : null;
                        case HILL -> towardAt[0] >= 0 && (seenAt[0] < 0 || towardAt[0] < seenAt[0]) ? "it went for an animal it had not seen" : healed ? "" : over ? "not healed" : null;
                        case NONE -> !over ? null : looks[0] > PlayerRuntime.UNFED_LOOKS ? "looked more often than it may" : t - lastLook[0] < REST && lastLook[0] >= 0 ? "still looking" : "";
                        case WELL, HEALS -> forFood || living < 3 ? "it went for food" : over ? "" : null;
                        case BREAD -> forFood || living < 3 ? "it went for a cow with bread on it" : over ? player.getInventory().count(Items.BREAD) < 2 ? "" : "it ate nothing" : null;
                        case NIGHT -> t <= WATCHED && forFood ? "it went for food by night" : t == WATCHED && !dug[0] ? "never dug in" : t > WATCHED && healed ? "" : over ? "not healed by day" : null;
                        case WORK, GOAL -> lines.stream().anyMatch(l -> l.startsWith("F-25c4iu")) ? "the rule spoke where it has no say" : over ? "" : null;
                    };
                    if (verdict[0] == null && end == null) throw new GameTestException("Watching: " + t);
                    if (verdict[0] == null) {
                        String told = String.format(Locale.ROOT, "%d ticks, health %.1f, hunger %d, %d cows left; a cow first in sight at %d, just before it \"%s\"; first step toward one at %d; %d walks out to look, the last at %d; dug in %s; now \"%s\"",
                                t, alive ? player.getHealth() : 0, hunger, living, seenAt[0], before[0], towardAt[0], looks[0], lastLook[0], dug[0], work);
                        KindredMod.LOGGER.info("UNFED {} (start {}, rule {}) {}: {}", kind, START, OFF ? "off" : "on", end.isEmpty() ? "held" : "FAILED: " + end, told);
                        verdict[0] = end.isEmpty() ? "" : GameTestMessages.cap(end + ": " + told);
                    }
                    if (!verdict[0].isEmpty()) FixtureGround.failNow(context, verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
