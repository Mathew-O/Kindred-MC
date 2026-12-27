package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Map;

/**
 * In plain terms: a player goes into its own portal by whichever side is open, never breaks the frame of a lit one, and does not walk
 * again and again to where a portal has gone out: it lights it again, or gives it up and makes another.
 *
 * Technical, STAGED (F-25c6k45): e40c16's 202 Echo. Its portal stood one step up from the floor on both sides, the west side open and the
 * east under rock; it stood on the west and was sent east for 34 minutes. Then its climb broke the frame's side, and it walked to where the
 * portal had been 36,735 times in 111 minutes, each counted as done. Built in a block of stone a hundred up, as
 * {@link NativePortalAboveGameTests} builds: a frame along Z in a wall of stone that parts the two sides, the player three west of it.
 */
public final class NativeOwnPortalGameTests implements FabricGameTest {
    /** Ticks it has to be through, or to be watched for, once its goal starts. */
    static final int WATCH = 1200;

    private enum Kind { OPEN_SIDE, PLAIN, OUT_WHOLE, OUT_BROKEN, BEEN_THROUGH }

    /** The west side open, rock over the east: in by the west. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownPortalOpenSide", tickLimit = WATCH + 600)
    public void byTheOpenSideOfItsPortalItWalksIn(TestContext context) { walk(context, "Opened", Kind.OPEN_SIDE); }

    /** A guard: open on both sides, as before. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownPortalPlain", tickLimit = WATCH + 600)
    public void aPortalOpenOnBothSidesIsWalkedIntoAsBefore(TestContext context) { walk(context, "Plainly", Kind.PLAIN); }

    /** Out, its frame whole, flint and steel on it: lit again and gone through. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownPortalOutWhole", tickLimit = WATCH + 600)
    public void aPortalGoneOutWithItsFrameWholeIsLitAgain(TestContext context) { walk(context, "Relit", Kind.OUT_WHOLE); }

    /** Put out as it comes up to it, a side of the frame gone: forgotten, not walked to over and over. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownPortalOutBroken", tickLimit = WATCH + 600)
    public void aPortalBrokenAsItComesIsForgotten(TestContext context) { walk(context, "Broken", Kind.OUT_BROKEN); }

    /** The same, by one that has been through before: it goes back to making a portal, not on with a trip it has no way to. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownPortalBeenThrough", tickLimit = WATCH + 600)
    public void oneThatHasBeenThroughMakesAnotherPortal(TestContext context) { walk(context, "Returned", Kind.BEEN_THROUGH); }

    /** The side of a lit portal's frame, given to it to break with a diamond pickaxe: left standing. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownPortalFrame", tickLimit = 700)
    public void aLitPortalsFrameIsNotBroken(TestContext context) { dig(context, "Frames", true); }

    /** A guard: obsidian before the portal holds nothing up, and is mined as before. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownPortalFront", tickLimit = 700)
    public void obsidianBeforeALitPortalIsMinedAsBefore(TestContext context) { dig(context, "Fronts", false); }

    private static void walk(TestContext context, String name, Kind kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        long[] started = {-1}, out = {-1};
        boolean[] logged = {false};
        BlockPos[] frame = new BlockPos[1];
        var limit = new KeptLimit();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = f.player().getBlockPos().up(NativePortalAboveGameTests.UP).toImmutable();
                    frame[0] = build(context, o, kind == Kind.OPEN_SIDE);
                    set(f, frame[0].add(-3, 0, 1));
                    NativeStrongholdGameTests.stockedForTheNether(f.player());
                    if (kind == Kind.OUT_WHOLE) {
                        f.player().getInventory().setStack(9, new ItemStack(Items.FLINT_AND_STEEL));
                        unlight(world, frame[0]);
                    }
                    world.setTimeOfDay(1000);
                    var leg = f.runtime.campaignForTest(f.id).stronghold();
                    if (kind == Kind.BEEN_THROUGH) leg.ownNetherPortalForTest(new BlockPos(0, 60, 0));
                    leg.ownPortalForTest(frame[0].add(0, 1, 1));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Set in place"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    started[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    var campaign = f.runtime.campaignForTest(f.id);
                    long since = context.getTick() - started[0], walks = campaign.completedForTest().stream().filter(PortalRunCampaign.INTO_PORTAL::equals).count();
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER, breaks = kind == Kind.OUT_BROKEN || kind == Kind.BEEN_THROUGH;
                    if (breaks) {
                        context.assertTrue(!through, "It went through before its frame was broken");
                        if (out[0] < 0 && player.getPos().distanceTo(Vec3d.ofBottomCenter(frame[0].add(0, 1, 1))) <= 2.2) {
                            out[0] = context.getTick();
                            context.getWorld().setBlockState(frame[0].up(1), Blocks.AIR.getDefaultState());
                            unlight(context.getWorld(), frame[0]);
                        }
                        if (out[0] < 0 && since < WATCH || out[0] >= 0 && context.getTick() - out[0] < 400) throw new GameTestException("Watching, " + since + " ticks");
                    } else if (!through && since < WATCH) throw new GameTestException("Not through yet, " + since + " ticks");
                    BlockPos knows = campaign.stronghold().ownPortalForTest();
                    boolean good = !breaks ? through : out[0] >= 0 && walks <= 2 && knows == null && (kind != Kind.BEEN_THROUGH || !progress.startsWith("End: Prepare") && !progress.startsWith("End: Nether"));
                    if (!logged[0]) KindredMod.LOGGER.info("OWNPORTAL {} good {}: through {} at {} ticks, walks in done {}, knows {}; {}", kind, good, through, since, walks,
                            knows == null ? "none" : "one", progress);
                    logged[0] = true;
                    limit.holds(context, good, kind + ": through " + through + " after " + since + " ticks, walks in done " + walks + ", its portal " + (knows == null ? "forgotten" : "remembered") + " - " + progress);
                    if (kind == Kind.BEEN_THROUGH) outlastsARestart(context, campaign);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** That it gave its portal up goes into its memory's file and out of it again; a file from before says nothing of it, and it is taken for no. */
    private static void outlastsARestart(TestContext context, PortalRunCampaign campaign) {
        var gson = new com.google.gson.Gson();
        String kept = gson.toJson(campaign.stronghold().remember(new PlayerMemoryStore.Memory()));
        var after = new StrongholdLeg(campaign);
        after.recall(gson.fromJson(kept, PlayerMemoryStore.Memory.class));
        context.assertTrue(after.portalLostForTest() && after.ownPortalForTest() == null && after.netherPortalForTest() != null, "Given up still, after a restart: " + kept);
        var older = com.google.gson.JsonParser.parseString(kept).getAsJsonObject();
        older.remove("portalLost");
        var before = new StrongholdLeg(campaign);
        before.recall(gson.fromJson(older, PlayerMemoryStore.Memory.class));
        context.assertTrue(!before.portalLostForTest(), "An older file: not given up");
        // Its place in the Nether, seen lit, is told so; an older file does not say, and that place is not one it can find gone out.
        context.assertTrue(after.netherPortalSeenForTest(), "Seen lit still, after a restart: " + kept);
        older.remove("netherPortalSeen");
        var unsaid = new StrongholdLeg(campaign);
        unsaid.recall(gson.fromJson(older, PlayerMemoryStore.Memory.class));
        context.assertTrue(!unsaid.netherPortalSeenForTest() && unsaid.netherPortalForTest() != null, "An older file: the place kept, not said to be seen");
    }

    /**
     * In the Nether on its way home with rods and pearls, its portal there out, the frame whole, nothing on it to light it with: no walk into
     * nothing counted as done, no way made to nothing, no digging. That it stands still then is told, not asked (F-25c6k46). In a hall of bedrock 25 wide in the Nether's own ground, its portal eight off:
     * of netherrack, it was dug out of once a player with no step moves on (F-25c4fp), which is not asked here.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownPortalNetherOut", tickLimit = WATCH + 900)
    public void inTheNetherWithItsPortalOutItWalksIntoNothingNoMore(TestContext context) { nether(context, "Outhome", Way.OUT); }

    /** There again, its way home only guessed at where it woke (F-31k), and nothing there: no way is made into a place it can see is empty. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownPortalNetherGuessed", tickLimit = WATCH + 900)
    public void noWayIsMadeIntoAnEmptyPlaceItGuessedAt(TestContext context) { nether(context, "Guesser", Way.GUESSED); }

    /**
     * There again, its way home from an older save that does not say it saw a portal there. It is lit and in sight as it wakes, then goes out: seen lit
     * by then, it is one gone out, and forgotten.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownPortalNetherOldSave", tickLimit = WATCH + 900)
    public void fromAnOlderSaveAPortalSeenLitThenOutIsForgotten(TestContext context) { nether(context, "Oldsave", Way.OLD_SAVE); }

    private enum Way { OUT, GUESSED, OLD_SAVE }

    private static void nether(TestContext context, String name, Way way) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 800);
        long[] started = {-1}, still = {0};
        boolean[] logged = {false}, out = {false};
        Vec3d[] at = new Vec3d[1];
        BlockPos[] first = new BlockPos[1];
        var did = new java.util.TreeMap<String, Integer>();
        var limit = new KeptLimit();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    BlockPos o = NativeFortressWalkGameTests.standFor(context.getAbsolutePos(new BlockPos(3, 2, 3))).withY(60).toImmutable();
                    FixtureGround.keep(context, nether, o.add(-13, -4, -13), o.add(13, 7, 13));
                    for (BlockPos p : BlockPos.iterate(o.add(-13, -4, -13), o.add(13, 7, 13))) {
                        boolean open = p.getY() >= o.getY() && p.getY() <= o.getY() + 5 && Math.abs(p.getX() - o.getX()) < 12 && Math.abs(p.getZ() - o.getZ()) < 12;
                        nether.setBlockState(p, (open ? Blocks.AIR : Blocks.BEDROCK).getDefaultState());
                    }
                    BlockPos frame = o.add(8, 0, -2);
                    for (int a = 0; a <= 3; a++) for (int up = 0; up <= 4; up++) {
                        if (a == 0 || a == 3 || up == 0 || up == 4) nether.setBlockState(frame.south(a).up(up), Blocks.OBSIDIAN.getDefaultState());
                    }
                    if (way == Way.OLD_SAVE) light(nether, frame);
                    var player = f.player();
                    player.getInventory().clear();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.getInventory().setStack(5, new ItemStack(Items.BLAZE_ROD, 8));
                    player.getInventory().setStack(6, new ItemStack(Items.ENDER_PEARL, 16));
                    player.teleport(nether, o.getX() + 0.5, o.getY(), o.getZ() + 0.5, java.util.Set.of(), -90, 0);
                    var leg = f.runtime.campaignForTest(f.id).stronghold();
                    if (way != Way.GUESSED) leg.ownNetherPortalForTest(frame.add(0, 1, 1));
                    if (way == Way.OLD_SAVE) leg.netherPortalUnsaidForTest();
                    first[0] = o;
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Set in place"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    started[0] = context.getTick();
                    at[0] = f.player().getPos();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long since = context.getTick() - started[0];
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (way == Way.OLD_SAVE && !out[0]) {
                        // Out as it comes within three of it, on its way in.
                        BlockPos frame = first[0].add(8, 0, -2);
                        context.assertTrue(player.getServerWorld().getRegistryKey() == World.NETHER, "It went through before its portal was put out");
                        if (player.getPos().distanceTo(Vec3d.ofBottomCenter(frame.add(0, 1, 1))) <= 3) {
                            unlight(player.getServerWorld(), frame);
                            out[0] = true;
                        }
                    }
                    if (since < WATCH) {
                        did.merge(progress.replaceAll("-?[0-9]+(, -?[0-9]+)*", "N"), 1, Integer::sum);
                        if (since % 100 == 0) {
                            if (player.getPos().distanceTo(at[0]) < 1) still[0] += 100;
                            at[0] = player.getPos();
                        }
                        throw new GameTestException("Watching, " + since + " ticks");
                    }
                    var campaign = f.runtime.campaignForTest(f.id);
                    long walks = campaign.completedForTest().stream().filter(PortalRunCampaign.INTO_PORTAL::equals).count();
                    int made = did.entrySet().stream().filter(e -> e.getKey().contains("way into the portal") || e.getKey().contains("way to the portal")
                            || e.getKey().contains("ig down") || e.getKey().contains("clear N")).mapToInt(java.util.Map.Entry::getValue).sum();
                    String top = did.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(8).map(e -> e.getValue() + " " + e.getKey()).collect(java.util.stream.Collectors.joining(" | "));
                    boolean good = walks == 0 && made == 0 && (way != Way.OLD_SAVE || out[0] && campaign.stronghold().netherPortalForTest() == null);
                    if (!logged[0]) KindredMod.LOGGER.info("OWNPORTAL NETHER {} good {}: still {} of {}, {} off, walks in done {}, ways made or dug {}, knows {}; {}", name, good, still[0], since,
                            Math.round(Math.sqrt(player.getBlockPos().getSquaredDistance(first[0]))), walks, made, campaign.stronghold().netherPortalForTest() == null ? "none" : "one", top);
                    logged[0] = true;
                    limit.holds(context, good, name + ": stood " + still[0] + " of " + since + " ticks, walks in done " + walks + ", ways made or dug " + made + " - " + top);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void dig(TestContext context, String name, boolean side) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 600);
        long[] began = {-1};
        boolean[] logged = {false};
        BlockPos[] frame = new BlockPos[1], at = new BlockPos[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    frame[0] = build(context, f.player().getBlockPos().up(NativePortalAboveGameTests.UP).toImmutable(), false);
                    // The side of the frame seen from the west, a step up; or a block set before the portal's middle.
                    at[0] = side ? frame[0].up(2) : frame[0].add(-1, 2, 1);
                    if (!side) world.setBlockState(at[0], Blocks.OBSIDIAN.getDefaultState());
                    set(f, frame[0].add(-3, 0, side ? 0 : 1));
                    f.player().getInventory().setStack(0, new ItemStack(Items.DIAMOND_PICKAXE));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Set in place"))
                .createAndAdd(() -> {
                    f.runtime.nativeTaskForFixtures(f.source, f.id, "native_break", Map.of("x", String.valueOf(at[0].getX()),
                            "y", String.valueOf(at[0].getY()), "z", String.valueOf(at[0].getZ())));
                    began[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    boolean stands = context.getWorld().getBlockState(at[0]).isOf(Blocks.OBSIDIAN), lit = context.getWorld().getBlockState(frame[0].add(0, 1, 1)).isOf(Blocks.NETHER_PORTAL);
                    if ((side || stands) && lit && context.getTick() - began[0] < 300) throw new GameTestException("Watching");
                    if (!logged[0]) KindredMod.LOGGER.info("OWNPORTAL {}: block stands {}, portal lit {} after {} ticks", side ? "FRAME" : "FRONT", stands, lit, context.getTick() - began[0]);
                    logged[0] = true;
                    context.assertTrue(lit && stands == side, "Block stands " + stands + ", portal lit " + lit);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void set(NativePaidSkillsGameTests.Fixture f, BlockPos feet) {
        var player = f.player();
        player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, -90, 0);
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance = 0;
        player.getInventory().clear();
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
    }

    private static void unlight(ServerWorld world, BlockPos frame) {
        for (int a = 1; a <= 2; a++) for (int up = 1; up <= 3; up++) world.setBlockState(frame.south(a).up(up), Blocks.AIR.getDefaultState());
    }

    /**
     * A block of stone from 13 below {@code o}, walled round and roofed eight up; a wall of stone from north to south through it with the lit
     * frame in it, stood on the floor, so its foot is a step up from either side. With {@code lowEast} rock two over the floor all along the east.
     */
    private static BlockPos build(TestContext context, BlockPos o, boolean lowEast) {
        var world = context.getWorld();
        FixtureGround.keep(context, o.add(-8, -14, -8), o.add(12, 9, 8));
        for (int x = -8; x <= 12; x++) for (int z = -8; z <= 8; z++) for (int y = -14; y <= 9; y++) {
            boolean rock = y < 0 || y == 9 || x == -8 || x == 12 || Math.abs(z) == 8 || x == 2 || lowEast && x > 2 && y >= 2;
            world.setBlockState(o.add(x, y, z), (y == -14 ? Blocks.BEDROCK : rock ? Blocks.STONE : Blocks.AIR).getDefaultState());
        }
        BlockPos frame = o.add(2, 0, -2);
        for (int a = 0; a <= 3; a++) for (int up = 0; up <= 4; up++) {
            if (a == 0 || a == 3 || up == 0 || up == 4) world.setBlockState(frame.south(a).up(up), Blocks.OBSIDIAN.getDefaultState());
        }
        light(world, frame);
        return frame;
    }

    private static void light(ServerWorld world, BlockPos frame) {
        var portal = Blocks.NETHER_PORTAL.getDefaultState().with(NetherPortalBlock.AXIS, Direction.Axis.Z);
        for (int a = 1; a <= 2; a++) for (int up = 1; up <= 3; up++) world.setBlockState(frame.south(a).up(up), portal, Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
    }
}
