package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: an AI player that wants up walks back the way it came only when that way leads up somewhere, however it dips
 * first. It does not walk to and fro on one floor.
 *
 * Technical, STAGED (F-22c207). FLOOR, DIP and LONG: stone round it, its way in cut and set through the campaign's fixture setter, a
 * pickaxe held, and its way up asked once as the climb asks it. FLOOR: a pit {@value #PIT} deep under the open sky, its way in along
 * the pit's floor and no higher anywhere. Main walks it back; here the stair. DIP, a guard: its way back goes three down and then ten up to
 * the open sky. LONG, a guard: {@value #LEVEL} along the level, farther than one leg goes, and then {@value #RISE} up. Both walked, as on
 * main. HEMMED, a guard: a level tunnel, lava behind the walls at its end so that no stair can be begun there, and none {@value #HEMMED} back;
 * hurt with nothing to eat, so that it asks for a way up at once; the goal playing itself, it gets out under the sky. YARD: the ground of {@link NativeRodsHomeGameTests}' hungry case with no cow, the goal playing itself: walks back the way it
 * came, counted for {@value #WATCH} ticks.
 *
 * <p>Its second part: KEPT, a stair begun a cell before the walk back would come first; REFUSED, a guard, the same with that stair refused. Its third:
 * SIGHT, YARD's ground with a cow put in sight while the player climbs, the goal playing itself.
 */
public final class NativeWalkBackGainsGameTests implements FabricGameTest {
    static final int PIT = 6, LEVEL = 22, RISE = 16, WATCH = 300, HEMMED = 10, OUT_BY = 2400;
    /** Walks back in {@value #WATCH} ticks that are still no turning. */
    static final int FEW = 2;
    /** KEPT and REFUSED: how far down its way in comes, and how far along then. */
    static final int DROP = 5, FAR = 40;
    /** SIGHT: when the cow comes, how many climbing steps after that are one too many, and by when it is struck. */
    static final int COW_AT = 60, CLIMBS_ON = 2, STRUCK_BY = 200;
    private static final String BACK = ": back the way it came";

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "walkBackFloor", tickLimit = 400)
    public void onOneFloorUnderTheSkyItDigsAndWalksNoWayBack(TestContext context) {
        List<BlockPos> way = new ArrayList<>();
        for (int x = 0; x <= 5; x++) way.add(new BlockPos(x, 0, 0));
        ask(context, way, PIT, true, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "walkBackDip", tickLimit = 400)
    public void aWayBackThatDipsBeforeItRisesIsWalked(TestContext context) {
        List<BlockPos> way = new ArrayList<>();
        way.add(new BlockPos(0, 7, 0));
        for (int x = 1; x <= 10; x++) way.add(new BlockPos(x, 7 - x, 0));
        for (int x = 11; x <= 13; x++) way.add(new BlockPos(x, x - 13, 0));
        ask(context, way, 7, false, true);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "walkBackLong", tickLimit = 400)
    public void aWayBackLevelForLongerThanALegBeforeItRisesIsWalked(TestContext context) {
        List<BlockPos> way = new ArrayList<>();
        way.add(new BlockPos(0, RISE, 0));
        for (int x = 1; x <= RISE; x++) way.add(new BlockPos(x, RISE - x, 0));
        for (int x = RISE + 1; x <= RISE + LEVEL; x++) way.add(new BlockPos(x, 0, 0));
        ask(context, way, RISE, false, true);
    }

    /** {@code way}, oldest first, from its last cell's height; the ground's top {@code top} over that; {@code open}: no roof over any of it. */
    private static void ask(TestContext context, List<BlockPos> way, int top, boolean open, boolean back) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 300);
        BlockPos zero = context.getAbsolutePos(new BlockPos(8, 12, 40));
        List<BlockPos> cells = way.stream().map(zero::add).toList();
        long[] built = {-1};
        String[] verdict = {null}; // Of the one asking: a step that fails is played again each tick.
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Strider"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    int far = way.getLast().getX() + 5;
                    BlockPos low = zero.add(-5, -7, -4), high = zero.add(far, top - 1, 4);
                    FixtureGround.keep(context, low, high.up(4));
                    for (BlockPos cell : BlockPos.iterate(low, high.up(4))) world.setBlockState(cell, (cell.getY() <= high.getY() ? Blocks.STONE : Blocks.AIR).getDefaultState());
                    for (BlockPos cell : cells) {
                        // Three high on a stair, room for the step up.
                        int tall = open ? top + 1 : 3;
                        for (int y = 0; y < tall; y++) world.setBlockState(cell.up(y), Blocks.AIR.getDefaultState());
                    }
                    world.setTimeOfDay(1_000);
                    built[0] = context.getTick();
                })
                .createAndAdd(() -> context.assertTrue(context.getTick() - built[0] >= NativeWayUpDepthGameTests.SETTLE, "The light settling"))
                .createAndAdd(() -> {
                    BlockPos feet = cells.getLast();
                    var player = f.player();
                    player.getInventory().setStack(0, new ItemStack(Items.IRON_PICKAXE));
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, -90, 10);
                    player.setVelocity(Vec3d.ZERO);
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.policy(dev.kindred.core.EditPolicy.ServerPolicy.deferredD4().withEdits(true));
                    campaign.wayInForTest(feet, cells);
                    var up = campaign.wayUpByForTest(f.runtime.nativeBodyForTest(f.id));
                    String label = up.map(PortalRunCampaign.Task::label).orElse("none");
                    KindredMod.LOGGER.info("Walk back fixture ({} steps, its top {} over its feet): {}; its depth {}; the staircase's refusal, if any: {}",
                            way.size() - 1, way.getFirst().getY() - way.getLast().getY(), label, campaign.lastWayUpDepthForTest(), campaign.digRefusal());
                    f.runtime.stop();
                    verdict[0] = up.isPresent() && label.endsWith(BACK) == back ? "" : (back ? "The walk back" : "Its stair, not a walk along the same floor") + " wanted: " + label;
                })
                .createAndAdd(() -> context.assertTrue(verdict[0].isEmpty(), verdict[0]))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "walkBackHemmed", tickLimit = 3000)
    public void withNoStairToBeHadItWalksAlongTheLevelToWhereThereIsOne(TestContext context) {
        String name = "Hemmed";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2900);
        AtomicInteger walks = count(context, name);
        BlockPos zero = context.getAbsolutePos(new BlockPos(20, 12, 40));
        List<BlockPos> way = new ArrayList<>();
        for (int x = 0; x <= HEMMED + 4; x++) way.add(zero.east(x));
        BlockPos feet = way.getLast();
        long[] at = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos low = zero.add(-12, -7, -12), high = zero.add(HEMMED + 16, 7, 12);
                    FixtureGround.keep(context, low, high.up(6));
                    for (BlockPos cell : BlockPos.iterate(low, high.up(6))) world.setBlockState(cell, (cell.getY() <= high.getY() ? Blocks.STONE : Blocks.AIR).getDefaultState());
                    for (BlockPos cell : way) for (int y = 0; y < 3; y++) world.setBlockState(cell.up(y), Blocks.AIR.getDefaultState());
                    // STAGED: lava two off to either side, level with the step up and the head over it, along the last cells, and past the end.
                    for (int x = HEMMED - 3; x <= HEMMED + 6; x++) for (int side : new int[] {-2, 2}) for (int y = 1; y <= 2; y++)
                        world.setBlockState(zero.add(x, y, side), Blocks.LAVA.getDefaultState());
                    for (int y = 1; y <= 2; y++) world.setBlockState(feet.add(2, y, 0), Blocks.LAVA.getDefaultState());
                    world.setTimeOfDay(1_000);
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> context.assertTrue(context.getTick() - at[0] >= NativeWayUpDepthGameTests.SETTLE, "The light settling"))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.getInventory().setStack(0, new ItemStack(Items.IRON_PICKAXE));
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, -90, 10);
                    player.setVelocity(Vec3d.ZERO);
                    // STAGED: hurt with nothing to eat, so that the way up is the first thing it asks for.
                    player.setHealth(9);
                    player.getHungerManager().setFoodLevel(10);
                    player.getHungerManager().setSaturationLevel(0);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).wayInForTest(feet, way);
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1_000);
                    var player = f.player();
                    long t = context.getTick() - at[0];
                    context.assertTrue(player != null && player.isAlive(), "Alive");
                    context.assertTrue(player.isOnGround() && context.getWorld().isSkyVisible(player.getBlockPos().up()), "Out under the sky by " + OUT_BY + ": " + t + " ticks in, "
                            + player.getBlockPos().subtract(zero).toShortString() + ", " + walks.get() + " walks back; " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    context.assertTrue(t <= OUT_BY, "Out only after " + t + " ticks");
                    KindredMod.LOGGER.info("Walk back fixture (HEMMED): out after {} ticks at {}, {} walks back", t, player.getBlockPos().subtract(zero).toShortString(), walks.get());
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stairKept", tickLimit = 400)
    public void aStairBegunIsKeptWhereTheWalkBackWouldComeFirst(TestContext context) {
        begun(context, "Keeper", false);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stairRefused", tickLimit = 400)
    public void aStairBegunAndThenRefusedGivesWayToTheWalkBack(TestContext context) {
        begun(context, "Yielder", true);
    }

    /**
     * Its way in {@value #DROP} down and then {@value #FAR} along the level, under a roof but for its last cell, which has the sky over it. Asked a cell
     * before that, the way back is long against its depth, and its stair is given. Asked in the last cell, a block on and on one level, the depth is
     * one, under its own sky, and the walk back comes first. {@code refused}: lava set round the last cells before the second time it is asked.
     */
    private static void begun(TestContext context, String name, boolean refused) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 300);
        BlockPos zero = context.getAbsolutePos(new BlockPos(8, 12, 40));
        List<BlockPos> way = new ArrayList<>();
        way.add(zero.up(DROP));
        for (int x = 1; x <= DROP; x++) way.add(zero.add(x, DROP - x, 0));
        for (int x = DROP + 1; x <= DROP + FAR; x++) way.add(zero.add(x, 0, 0));
        BlockPos last = way.getLast(), before = way.get(way.size() - 2);
        long[] built = {-1};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos low = zero.add(-5, -7, -5), high = last.add(6, DROP - 1, 5);
                    FixtureGround.keep(context, low, high.up(4));
                    for (BlockPos cell : BlockPos.iterate(low, high.up(4))) world.setBlockState(cell, (cell.getY() <= high.getY() ? Blocks.STONE : Blocks.AIR).getDefaultState());
                    for (BlockPos cell : way) for (int y = 0; y < 3; y++) world.setBlockState(cell.up(y), Blocks.AIR.getDefaultState());
                    for (int y = 0; y <= DROP; y++) world.setBlockState(last.up(y), Blocks.AIR.getDefaultState());
                    world.setTimeOfDay(1_000);
                    built[0] = context.getTick();
                })
                .createAndAdd(() -> context.assertTrue(context.getTick() - built[0] >= NativeWayUpDepthGameTests.SETTLE, "The light settling"))
                .createAndAdd(() -> {
                    f.player().getInventory().setStack(0, new ItemStack(Items.IRON_PICKAXE));
                    f.runtime.campaignForTest(f.id).policy(dev.kindred.core.EditPolicy.ServerPolicy.deferredD4().withEdits(true));
                    String first = asked(f, before, way.subList(0, way.size() - 1));
                    if (refused) for (int x = -7; x <= 2; x++) for (int side : x <= 0 ? new int[] {-2, 2} : new int[] {-2, -1, 0, 1, 2}) for (int y = 1; y <= 2; y++)
                        if (x == 2 || Math.abs(side) == 2) context.getWorld().setBlockState(last.add(x, y, side), Blocks.LAVA.getDefaultState());
                    String then = asked(f, last, way);
                    KindredMod.LOGGER.info("Walk back fixture ({}): first {}; then {}; the staircase's refusal, if any: {}", refused ? "REFUSED" : "KEPT", first, then,
                            f.runtime.campaignForTest(f.id).digRefusal());
                    f.runtime.stop();
                    verdict[0] = first.equals("none") || first.endsWith(BACK) ? "The ground isn't as wanted, its stair first: " + first
                            : !then.equals("none") && then.endsWith(BACK) == refused ? "" : (refused ? "The walk back wanted, its stair refused" : "Its stair kept wanted") + ": " + then;
                })
                .createAndAdd(() -> context.assertTrue(verdict[0].isEmpty(), verdict[0]))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** Its way up, asked for where it is set at {@code feet}, its way in {@code way}. */
    private static String asked(NativePaidSkillsGameTests.Fixture f, BlockPos feet, List<BlockPos> way) {
        var player = f.player();
        player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, -90, 10);
        player.setVelocity(Vec3d.ZERO);
        player.setOnGround(true);
        var campaign = f.runtime.campaignForTest(f.id);
        campaign.wayInForTest(feet, way);
        return campaign.wayUpByForTest(f.runtime.nativeBodyForTest(f.id)).map(PortalRunCampaign.Task::label).orElse("none");
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "huntKept", tickLimit = 1200)
    public void withACowInSightItHuntsAndDoesNotClimbOn(TestContext context) {
        String name = "Sighted";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 900);
        AtomicInteger climbs = goals(context, name, "Climb "), strikes = goals(context, name, "Hunt cow");
        long[] set = {-1}, came = {-1};
        String[] verdict = {null};
        int[] before = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> set[0] = yard(context, f))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    long t = context.getTick() - set[0];
                    if (came[0] < 0) {
                        context.assertTrue(t >= COW_AT, "Climbing, no cow yet");
                        before[0] = climbs.get();
                        context.assertTrue(before[0] > 0, "The ground as wanted, a climb begun");
                        // STAGED: a cow that stands still, in the middle of the floor and in sight from all of it.
                        var cow = net.minecraft.entity.EntityType.COW.create(context.getWorld());
                        BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 5));
                        cow.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                        cow.setAiDisabled(true);
                        cow.setPersistent();
                        context.getWorld().spawnEntity(cow);
                        came[0] = context.getTick();
                    }
                    long since = context.getTick() - came[0];
                    int on = climbs.get() - before[0];
                    context.assertTrue(strikes.get() > 0 || on > CLIMBS_ON || since > STRUCK_BY, "Watching, " + since + " ticks since the cow came");
                    KindredMod.LOGGER.info("Walk back fixture (SIGHT): {} ticks after the cow came, {} climbing steps since, {} strikes; {}", since, on, strikes.get(),
                            f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    f.runtime.stop();
                    verdict[0] = strikes.get() > 0 && on <= CLIMBS_ON ? "" : "A cow in sight, and " + on + " climbing steps and " + strikes.get() + " strikes in " + since + " ticks";
                })
                .createAndAdd(() -> context.assertTrue(verdict[0].isEmpty(), verdict[0]))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "walkBackYard", tickLimit = 1200)
    public void inAYardWithNothingToClimbItDoesNotGoToAndFro(TestContext context) {
        String name = "Pacer";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 900);
        AtomicInteger walks = count(context, name);
        long[] set = {-1};
        int[] seen = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> set[0] = yard(context, f))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    if (seen[0] < 0) {
                        context.assertTrue(context.getTick() - set[0] >= WATCH, "Watching");
                        seen[0] = walks.get();
                        KindredMod.LOGGER.info("Walk back fixture (YARD): {} walks back in {} ticks; {}", seen[0], WATCH, f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    }
                    context.assertTrue(seen[0] <= FEW, seen[0] + " walks back the way it came in " + WATCH + " ticks, on one floor");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The hungry case's own ground, its player hurt with a rod and nothing to eat, its goal begun. When. */
    private static long yard(TestContext context, NativePaidSkillsGameTests.Fixture f) {
        NativeStrongholdGameTests.litPortal(context);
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
        return context.getTick();
    }

    /** The goal steps {@code name} is given that walk it back the way it came, from now till the test's end. */
    private static AtomicInteger count(TestContext context, String name) { return goals(context, name, BACK); }

    /** The goal steps {@code name} is given that hold {@code words}, from now till the test's end. */
    private static AtomicInteger goals(TestContext context, String name, String words) {
        AtomicInteger walks = new AtomicInteger();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("walkBack-" + name + words.strip(), null, null, true,
                org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " goal at ") && line.contains(words)) walks.incrementAndGet();
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return walks;
    }
}
