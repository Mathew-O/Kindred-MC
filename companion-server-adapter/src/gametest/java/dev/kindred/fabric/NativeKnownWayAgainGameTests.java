package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * In plain terms: a player that knows a way down to its portal gets onto it from where a walk leads, and doesn't give it up for good because it stood in a hole when it asked.
 *
 * Technical: F-25c6k53, STAGED; the read, the criteria and the bars are in {@code docs/evidence/F-25c6k53.md}. A lit portal {@value #DEPTH} down and a way of its own to it: from its far
 * end, {@value #OFF} off over land, {@value #TUNNEL} down, along a tunnel in the rock under or toward where the player begins, and on down. No pickaxe. It learns the way as in {@link NativeKnownWayGameTests}.
 */
public final class NativeKnownWayAgainGameTests implements FabricGameTest {
    static final int DEPTH = 60, TUNNEL = 40, OFF = 90;
    static final int WATCH = 6_000, LAND_WATCH = 2_500;
    private static final int WEST = -24, EAST = 94, SIDE = 54, THIN = 12, DEEP_SIDE = 6, FOOT = -DEPTH - 1;
    /** Where it begins, by the column over its portal, where its walk to the portal ends; the way's far end; and the tunnel's near end: past under where it begins, or 30 short of it. */
    private static final int BEGINS = 1, TOP = BEGINS + OFF, UNDER = -20, SHORT = BEGINS + 30;
    /** The lava at the way's first steps is gone after so many ticks, and the player set by them. */
    private static final int LAVA_FOR = 1_500;

    private enum Case { BURIED, HOLLOW, PIT, LAVA }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "knownWayBuried", tickLimit = WATCH + 500)
    public void overItsWayItGoesRoundToTheFarEnd(TestContext context) { run(context, "Wayburied", Case.BURIED); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "knownWayHollow", tickLimit = WATCH + 500)
    public void aHollowTowardItIsNotGoneInto(TestContext context) { run(context, "Wayhollow", Case.HOLLOW); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "knownWayPit", tickLimit = WATCH + 500)
    public void refusedInAPitItIsAskedAgainOutOfIt(TestContext context) { run(context, "Waypit", Case.PIT); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "knownWayLava", tickLimit = WATCH + 500)
    public void withLavaOnItItWaitsTillItIsGone(TestContext context) { run(context, "Waylava", Case.LAVA); }

    /**
     * The feet cells of its way, from the far end down: a flight west, a tunnel on west, a second flight and the rest to the portal. The tunnel runs on under where it begins, so
     * that no walk is nearer the way than there; with the hollow it ends short of there, and the hollow lies over its end.
     */
    private static List<BlockPos> way(Case kind) {
        var way = new ArrayList<BlockPos>();
        for (int i = 0; i <= TUNNEL; i++) way.add(new BlockPos(TOP - i, -i, 0));
        int end = kind == Case.HOLLOW ? SHORT : UNDER, last = -FOOT - TUNNEL;
        for (int x = TOP - TUNNEL - 1; x >= end; x--) way.add(new BlockPos(x, -TUNNEL, 0));
        if (kind == Case.HOLLOW) {
            for (int i = 1; i <= last; i++) way.add(new BlockPos(end - i, -TUNNEL - i, 0));
            for (int x = end - last - 1; x >= 2; x--) way.add(new BlockPos(x, FOOT, 0));
            return way;
        }
        for (int z = 1; z <= 3; z++) way.add(new BlockPos(end, -TUNNEL, z));
        for (int i = 1; i <= last; i++) way.add(new BlockPos(end + i, -TUNNEL - i, 3));
        for (int z = 3; z >= 0; z--) way.add(new BlockPos(2, FOOT, z));
        return way;
    }

    /** Where it stands as it has its goal again. */
    private static BlockPos begins(Case kind) {
        return switch (kind) {
            case PIT -> new BlockPos(BEGINS, -PIT_DEEP, -6);
            default -> new BlockPos(BEGINS, 0, -6);
        };
    }

    private static final int PIT_DEEP = 4, HOLLOW = BEGINS + 21;

    private static void set(ServerWorld world, BlockPos at, BlockState state) { world.setBlockState(at, state, Block.FORCE_STATE | Block.NOTIFY_LISTENERS); }

    private static void ground(TestContext context, BlockPos o, Case kind) {
        var world = context.getWorld();
        FixtureGround.keep(context, o.add(WEST, FOOT - 2, -DEEP_SIDE), o.add(EAST, -THIN, DEEP_SIDE));
        FixtureGround.keep(context, o.add(WEST, -THIN, -SIDE), o.add(EAST, 6, SIDE));
        for (int x = WEST; x <= EAST; x++) for (int z = -SIDE; z <= SIDE; z++) for (int y = -THIN; y <= 6; y++) {
            set(world, o.add(x, y, z), (y >= 0 ? Blocks.AIR : y == -1 ? Blocks.GRASS_BLOCK : Blocks.STONE).getDefaultState());
        }
        for (int x = WEST; x <= EAST; x++) for (int z = -DEEP_SIDE; z <= DEEP_SIDE; z++) for (int y = FOOT - 2; y < -THIN; y++) set(world, o.add(x, y, z), Blocks.STONE.getDefaultState());
        for (int x = 0; x <= 2; x++) for (int z = -2; z <= 1; z++) for (int y = FOOT; y <= FOOT + 4; y++) set(world, o.add(x, y, z), Blocks.AIR.getDefaultState());
        for (BlockPos cell : way(kind)) for (int up = 0; up <= 2; up++) set(world, o.add(cell).up(up), Blocks.AIR.getDefaultState());
        NativeSealedPortalGameTests.litFrame(world, frame(o));
        // On the straight line to the far end and over the way's nearest cell, three ledges down, each three below the last: no way back up them. So far off that
        // the walk to the portal itself is not led into it.
        if (kind == Case.HOLLOW) for (int x = HOLLOW; x <= HOLLOW + 16; x++) for (int z = -5; z <= 5; z++) for (int y = x < HOLLOW + 7 ? -3 : x < HOLLOW + 12 ? -6 : -9; y < 0; y++) set(world, o.add(x, y, z), Blocks.AIR.getDefaultState());
        if (kind == Case.PIT) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = 0; y < PIT_DEEP; y++) set(world, o.add(begins(kind)).add(x, y, z), Blocks.AIR.getDefaultState());
    }

    private static BlockPos frame(BlockPos o) { return o.add(1, FOOT, -2); }

    /** Lava on its first step, held by the next two shut, which open to the sky and would let it in past the lava; or neither. */
    private static void lava(TestContext context, BlockPos o, boolean there) {
        set(context.getWorld(), o.add(TOP - 1, -1, 0), (there ? Blocks.LAVA : Blocks.AIR).getDefaultState());
        for (int i = 2; i <= 3; i++) for (int up = 0; up <= 2; up++) set(context.getWorld(), o.add(TOP - i, -i + up, 0), (there ? Blocks.STONE : Blocks.AIR).getDefaultState());
    }

    private static void run(TestContext context, String name, Case kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 400);
        BlockPos o = context.getAbsolutePos(new BlockPos(27, 6, 60)).up(100).toImmutable(), start = o.add(begins(kind)).toImmutable();
        var way = way(kind).stream().map(cell -> o.add(cell).toImmutable()).toList();
        int watch = kind == Case.BURIED || kind == Case.HOLLOW ? LAND_WATCH : WATCH;
        int[] ticks = {0}, atFoot = {0}, inHollow = {0}, onSteps = {0}, tookAt = {-1};
        String[] verdict = {null}, last = {""};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    ground(context, o, kind);
                    BlockPos frame = frame(o);
                    f.runtime.campaignForTest(f.id).portalSiteForTest(new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    NativeKnownWayGameTests.kit(f.player(), way.getLast(), NativeKnownWayGameTests.Case.NEVER);
                    f.player().setSpawnPoint(context.getWorld().getRegistryKey(), o.add(BEGINS, 0, -6), 0, true, false);
                })
                .createAndAdd(() -> FixtureGround.lightSettled(context, o.add(2, FOOT, 0)))
                .createAndAdd(() -> {
                    context.assertTrue(f.player().isOnGround(), "Set in place");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).wayInForTest(context.getWorld(), way.getLast(), way);
                })
                .createAndAdd(() -> context.assertTrue(++atFoot[0] > 12, "By its portal"))
                .createAndAdd(() -> {
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() != World.NETHER, "STAGING: not through yet");
                    if (kind == Case.LAVA) lava(context, o, true);
                    NativeKnownWayGameTests.kit(f.player(), start, NativeKnownWayGameTests.Case.KNOWN);
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player().isOnGround() && f.player().getBlockY() >= start.getY(), "Where it begins");
                    NativeKnownWayGameTests.bound(f.runtime, f.id, f.player());
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    int t = ticks[0]++;
                    boolean through = player != null && player.getServerWorld().getRegistryKey() == World.NETHER;
                    int taken = NativeKnownWayGameTests.told(f.runtime, f.id, "knownWaysTakenForTest");
                    if (kind == Case.LAVA && t == LAVA_FOR) {
                        lava(context, o, false);
                        // It goes by the lava it remembers till it sees it gone: set by the way's mouth, where it does.
                        player.refreshPositionAndAngles(o.getX() + TOP + 0.5, o.getY(), o.getZ() + 0.5, 90, 45);
                    }
                    if (taken > 0 && tookAt[0] < 0) tookAt[0] = t;
                    if (!through && player != null) {
                        BlockPos at = player.getBlockPos().subtract(o);
                        if (kind == Case.HOLLOW && Math.abs(at.getZ()) <= 5 && at.getX() >= HOLLOW && at.getX() <= HOLLOW + 16 && at.getY() < -1 && at.getY() > -THIN) inHollow[0]++;
                        if (kind == Case.LAVA && t < LAVA_FOR && (player.isInLava() || at.equals(new BlockPos(TOP - 1, -1, 0)))) onSteps[0]++; // The steps past the lava it may cross on any other errand.
                    }
                    if (player == null || !player.isAlive()) verdict[0] = through ? "" : "Died";
                    else if (through) verdict[0] = "";
                    else if (t >= watch) verdict[0] = "Not through";
                    if (inHollow[0] > 0 && "".equals(verdict[0])) verdict[0] = "In the hollow";
                    if (onSteps[0] > 0) verdict[0] = "On its way with lava there";
                    if (!through && player != null) {
                        String progress = f.runtime.panelBots(Actor.console()).stream().filter(b -> b.id().equals(f.id)).findFirst().map(PlayerRuntime.PanelBot::goalProgress).orElse("");
                        String step = progress.replaceAll("-?\\d+, ?-?\\d+, ?-?\\d+", "@");
                        if (!step.equals(last[0]) && seen.length() < 1_600) seen.append(' ').append(t).append(" @").append(player.getBlockPos().subtract(o).toShortString().replace(" ", "")).append(' ').append(progress).append(';');
                        last[0] = step;
                    }
                    context.assertTrue(verdict[0] != null, "On its way, " + t + ";" + seen);
                    KindredMod.LOGGER.info("Known way again ({}, {}): {} after {} ticks, ways taken {}, first at {}, ticks in the hollow {};{}", name, kind,
                            verdict[0].isEmpty() ? "PASS" : verdict[0], t, taken, tookAt[0], inHollow[0], seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> context.assertTrue(verdict[0].isEmpty(), GameTestMessages.cap(name + ": " + verdict[0] + ";" + seen)))
                .completeIfSuccessful();
    }
}
