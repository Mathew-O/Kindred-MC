package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/**
 * In plain terms: an AI player that walks into its own lit portal at night, ready to go through, goes through. It does not
 * make its night's shelter in the portal.
 *
 * Technical: F-25c6j7a, STAGED on recorded ground (e40c12r, main 6927f5d8, seed 202 Kindred, tick 84,540): it walked into its
 * portal at night with a bed in its pack, sealed a shelter round the portal's cell, asked for room for its bed inside the
 * frame, refused, for more than 1,200 ticks, then went elsewhere. A body crosses only while its plan is to cross, so standing
 * in the portal took it nowhere; and its blocks then kept it out for 158 minutes ({@link NativePortalDoorstepGameTests}).
 * The scene is that class's, with those three blocks taken away again; the player stands in front of the portal.
 *
 * Not as recorded: no mobs, full health and food, and the End goal's crossing kit with two stone pickaxes and 9 flint.
 *
 * Criteria, fixed before any counted run: through to the Nether within {@value #WATCH} ticks of its plan first going for it
 * ("End: Nether"), the night held. Nightbed carries a bed; Nightbare none. Kept where main fails at least 7 of 10, and the
 * change needs 19 of 20 on it; one that main passes at least 9 of 10 is a guard, with the same 19 of 20.
 *
 * Nightopen, by the same criteria: STAGED ground, not recorded. Its portal on open ground under the sky, no bed: the night's
 * dig in is asked before the crossing as the bed is. Night comes as its plan first is to go through, as it had in the
 * recording. (First staged at night from the start, it dug in before its plan was to cross at all, which is not this fault.)
 *
 * Two guards, on that ground in a hollow with stone all round (so neither goes off after food or logs), a bed in the pack, the change to change nothing: within {@value #WATCH} ticks it lies down in its
 * bed, and it is never in the Nether. Main at least 9 of 10, the change at least 19 of 20.
 * Nightstay: its plan is not to cross yet (no sword, no stone: the trip's makings first). Nighthungry: to cross, but at food 6
 * with nothing to eat, where the crossing is held for food (F-25c6j1).
 *
 * Nightmild: Nighthungry at food 12, where the crossing is held as well (F-25c4ea1). It must also never have passed over its bed for a crossing it is
 * held from ("goes through its portal ... before its bed for the night"): without that it dug a shelter first and slept in the end all the same. The change 40 of 40.
 */
public final class NativePortalNightfallGameTests implements FabricGameTest {
    static final int WATCH = 1200;
    private static final long NIGHT = 14000;
    /** The portal's lowest cell of the scene in the test (a structure is placed one above the test's origin). */
    private static final BlockPos PORTAL = new BlockPos(10, 9, 10);

    @GameTest(templateName = "kindred_gametest:doorstep-202", batchId = "portalNightfallBed", tickLimit = WATCH + 1800)
    public void atNightWithABedItGoesThroughItsPortalAndMakesNoShelterInIt(TestContext context) {
        run(context, "Nightbed", PORTAL.add(0, -1, 2), PORTAL.add(2, -1, 0), Direction.WEST, Direction.NORTH, true, false);
    }

    @GameTest(templateName = "kindred_gametest:doorstep-202", batchId = "portalNightfallBare", tickLimit = WATCH + 1800)
    public void atNightWithNoBedItGoesThroughItsPortal(TestContext context) {
        run(context, "Nightbare", PORTAL.add(0, -1, 2), PORTAL.add(2, -1, 0), Direction.WEST, Direction.NORTH, false, false);
    }

    /** The floor its portal stands on in the open, ten deep, so there is ground to dig in to and to set a bed in. */
    private static final int OPEN = 34, TOP = 10, HALF = 24, HOLLOW = 5;

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "portalNightfallOpen", tickLimit = WATCH + 1800)
    public void atNightInTheOpenItGoesThroughItsPortalAndDigsNoShelterBesideIt(TestContext context) {
        BlockPos corner = new BlockPos(OPEN - 1, TOP, OPEN);
        run(context, "Nightopen", corner.add(1, 1, -2), corner, Direction.EAST, Direction.SOUTH, false, true);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "portalNightfallStay", tickLimit = WATCH + 1800)
    public void notToCrossYetItSleepsInItsBedWithItsPortalBesideIt(TestContext context) {
        guard(context, "Nightstay", 20);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "portalNightfallHungry", tickLimit = WATCH + 1800)
    public void tooHungryToCrossItSleepsInItsBedWithItsPortalBesideIt(TestContext context) {
        guard(context, "Nighthungry", 6);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "portalNightfallMild", tickLimit = WATCH + 1800)
    public void heldAtHomeAtFoodTwelveItSleepsInItsBedWithItsPortalBesideIt(TestContext context) {
        guard(context, "Nightmild", 12);
    }

    private static void guard(TestContext context, String name, int food) {
        boolean hungry = food < 20;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos corner = context.getAbsolutePos(new BlockPos(OPEN - 1, TOP, OPEN)), feet = corner.add(1, 1, -2);
        var site = new PortalRunCampaign.PortalSite(corner, Direction.EAST, Direction.SOUTH, feet);
        long[] started = {-1};
        Boolean[] verdict = {null};
        String[] last = {""};
        List<String> passed = name.equals("Nightmild") ? NativeBlazeHurtGameTests.watch(context, name, " goes through its portal at ") : List.of();
        StringBuilder steps = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    openGround(context, HOLLOW);
                    var player = f.player();
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    inventory.setStack(5, new net.minecraft.item.ItemStack(net.minecraft.item.Items.FLINT, 9));
                    inventory.setStack(6, new net.minecraft.item.ItemStack(net.minecraft.item.Items.WHITE_BED));
                    for (int slot = 0; slot < 36; slot++) {
                        var stack = inventory.getStack(slot);
                        boolean edible = stack.contains(net.minecraft.component.DataComponentTypes.FOOD);
                        boolean sword = stack.isIn(net.minecraft.registry.tag.ItemTags.SWORDS);
                        if (hungry ? edible : sword) inventory.setStack(slot, net.minecraft.item.ItemStack.EMPTY);
                    }
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(food);
                    player.getHungerManager().setSaturationLevel(0);
                    f.runtime.campaignForTest(f.id).portalSiteForTest(site);
                    f.runtime.campaignForTest(f.id).followUps().spareGivenUpForTest();
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(feet), "Set in place"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).stronghold().ownPortalForTest(site.at(1, 1));
                    // As F-25c6j1's own cases: the trip's gathering given up, so with no food the next thing is going through.
                    if (hungry) f.runtime.campaignForTest(f.id).followUps().end(dev.kindred.core.guide.Objective.NETHER_TRIP, f.player(), "STAGED: the trip's gathering given up");
                })
                .createAndAdd(() -> {
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    context.assertTrue(progress.contains(hungry ? "End: Nether" : "End: Prepare"), "Its plan as staged: " + progress);
                    context.getWorld().setTimeOfDay(NIGHT);
                    started[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(NIGHT);
                    var player = f.player();
                    boolean crossed = player.getServerWorld().getRegistryKey() == World.NETHER, asleep = player.isSleeping();
                    long since = context.getTick() - started[0];
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (verdict[0] == null && !progress.equals(last[0])) {
                        last[0] = progress;
                        steps.append(since).append(" @").append(player.getBlockPos().subtract(corner).toShortString()).append(": ").append(progress).append("; ");
                    }
                    if (verdict[0] == null && !crossed && !asleep && since < WATCH) throw new net.minecraft.test.GameTestException("Neither asleep nor through, " + since + " ticks");
                    if (verdict[0] == null) {
                        long overBed = passed.stream().filter(l -> l.startsWith(name + " goes through its portal at ")).count();
                        verdict[0] = asleep && !crossed && overBed == 0;
                        KindredMod.LOGGER.info("Portal nightfall ({}): asleep {}, crossed {} at {} ticks, its bed passed over {} time(s)", name, asleep, crossed, since, overBed);
                        KindredMod.LOGGER.info("Portal nightfall ({}) steps, from the frame's corner: {}", name, steps);
                    }
                    context.assertTrue(verdict[0], GameTestMessages.cap(name + " did not sleep the night by its portal, or passed over its bed first: " + steps));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Open ground under the sky, {@value #HALF} each way, its lit portal across the middle, standing on it; past {@code hollow} from the middle, stone up to the top. */
    private static void openGround(TestContext context, int hollow) {
        var world = context.getWorld();
        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(OPEN - HALF, 1, OPEN - HALF)), context.getAbsolutePos(new BlockPos(OPEN + HALF, TOP + 8, OPEN + HALF)));
        for (int x = OPEN - HALF; x <= OPEN + HALF; x++) for (int z = OPEN - HALF; z <= OPEN + HALF; z++) for (int y = 1; y <= TOP + 8; y++) {
            world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), y <= TOP || Math.max(Math.abs(x - OPEN), Math.abs(z - OPEN)) > hollow ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
        }
        BlockPos corner = context.getAbsolutePos(new BlockPos(OPEN - 1, TOP, OPEN));
        for (int a = 0; a <= 3; a++) for (int up = 0; up <= 4; up++) {
            boolean inside = a >= 1 && a <= 2 && up >= 1 && up <= 3;
            world.setBlockState(corner.add(a, up, 0), inside ? Blocks.AIR.getDefaultState() : Blocks.OBSIDIAN.getDefaultState());
        }
        var lit = Blocks.NETHER_PORTAL.getDefaultState().with(net.minecraft.block.NetherPortalBlock.AXIS, Direction.Axis.X);
        for (int a = 1; a <= 2; a++) for (int up = 1; up <= 3; up++) {
            world.setBlockState(corner.add(a, up, 0), lit, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
    }

    private static void run(TestContext context, String name, BlockPos stand, BlockPos corner, Direction along, Direction toward, boolean bed, boolean open) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos feet = context.getAbsolutePos(stand), frame = context.getAbsolutePos(corner);
        var site = new PortalRunCampaign.PortalSite(frame, along, toward, feet);
        // The clock starts as its plan first says to go through.
        long[] started = {-1};
        Boolean[] verdict = {null};
        boolean[] logged = {false};
        int[] refused = {0}, shelters = {0};
        String[] last = {""};
        StringBuilder steps = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(open ? 1000 : NIGHT);
                    if (open) openGround(context, HALF);
                    // The scene's portal is in its plot, which nothing clears: put out as the case ends, or it stands lit for the next (F-22c185).
                    else FixtureGround.whenDone(context, () -> {
                        for (BlockPos cell : BlockPos.iterate(frame.add(-4, 0, -4), frame.add(4, 6, 4))) {
                            if (context.getWorld().getBlockState(cell).isOf(Blocks.NETHER_PORTAL)) {
                                context.getWorld().setBlockState(cell, Blocks.AIR.getDefaultState(),
                                        net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
                            }
                        }
                    });
                    context.assertTrue(context.getWorld().getBlockState(site.at(1, 1)).isOf(Blocks.NETHER_PORTAL), "Its portal stands lit in the scene");
                    var player = f.player();
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    player.getInventory().clear();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    // Flint for the End fight, as each held: without it gravel in the scene took it off its way in.
                    player.getInventory().setStack(5, new net.minecraft.item.ItemStack(net.minecraft.item.Items.FLINT, 9));
                    if (bed) player.getInventory().setStack(6, new net.minecraft.item.ItemStack(net.minecraft.item.Items.WHITE_BED));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    f.runtime.campaignForTest(f.id).portalSiteForTest(site);
                    f.runtime.campaignForTest(f.id).followUps().spareGivenUpForTest();
                    // Its own shelter's blocks, put there after the moment staged, taken away again.
                    if (!open) for (BlockPos own : List.of(PORTAL.add(1, 0, 1), PORTAL.add(0, 0, 1), PORTAL.add(0, 1, 1))) {
                        context.getWorld().setBlockState(context.getAbsolutePos(own), Blocks.AIR.getDefaultState());
                    }
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(feet), "Set in place: at " + f.player().getBlockPos().subtract(feet)))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).stronghold().ownPortalForTest(site.at(1, 1));
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(open ? 1000 : NIGHT);
                    context.assertTrue(f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains("End: Nether"), "Ready to go through: "
                            + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    started[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(NIGHT);
                    var player = f.player();
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    long since = context.getTick() - started[0];
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!logged[0] && !progress.equals(last[0])) {
                        last[0] = progress;
                        if (progress.contains("Walk into the portal")) refused[0]++;
                        if (progress.contains("Seal the shelter") || progress.contains("Room for its bed") || progress.contains("Dig in for the night")) shelters[0]++;
                        steps.append(since).append(" @").append(player.getBlockPos().subtract(frame).toShortString()).append(": ").append(progress).append("; ");
                    }
                    if (verdict[0] == null && !through && since < WATCH) throw new net.minecraft.test.GameTestException("Not through yet, " + since + " ticks");
                    // The verdict once: the timed runner asks a failed step again every tick, and a late way in is no pass.
                    if (verdict[0] == null) {
                        verdict[0] = through;
                        logged[0] = true;
                        KindredMod.LOGGER.info("Portal nightfall ({}): through {} at {} ticks; the walk in asked {} time(s), the shelter {}", name, through, since, refused[0], shelters[0]);
                        KindredMod.LOGGER.info("Portal nightfall ({}) steps, from the frame's corner: {}", name, steps);
                    }
                    context.assertTrue(verdict[0], GameTestMessages.cap(name + " not through its own portal in " + WATCH + " ticks: " + steps));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
