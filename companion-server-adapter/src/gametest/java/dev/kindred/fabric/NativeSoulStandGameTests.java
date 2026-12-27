package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * In plain terms: standing on soul sand, an AI player goes on its way where that way has to be dug, stepped up or bridged; it
 * does not step to and fro on the spot.
 *
 * Technical: F-25c6n11a. A body on soul sand has its feet in the sand's own cell, and {@code PortalRunCampaign.buildRoute} planned from
 * there: it could change nothing from inside the block, went one on to where it could, and began there inside the soul sand again. In
 * 5 of 5 runs of 707's kept world with F-25c6n11 in, Sol stepped between 8 and 9, 33, 5 beside its portal for some 650 ticks.
 *
 * STAGED, all three in the Nether, come to by the player's own End goal through a lit portal, stocked as
 * {@link NativeStrongholdGameTests#stockedForTheNether}; then set where the case begins, the ground kept and put back:
 * <ul>
 * <li>PORTAL: 707's own ground round its portal, at its own height, 33 by 28 by 33 ({@code fixtures/soul-portal-707.txt}), walled in bedrock;
 * begun on the portal's sill at 8.5, 33, 7.5 with Sol's two soul sand cells before it. Passes once more than {@value #AWAY} across from
 * there, within {@value #WATCH} ticks, not burned.</li>
 * <li>CLIMB: a floor of soul sand 21 across, {@value #LOW} high, under the level its search keeps to above the lava sea, open over it.
 * Passes once {@value #UP} up, within {@value #LONG} ticks.</li>
 * <li>BRIDGE: an island of soul sand five across, high up, five of open air round it and {@value #DEEP} deep, netherrack beyond. Passes once
 * across, within {@value #LONG} ticks, never having fallen.</li>
 * </ul>
 */
public final class NativeSoulStandGameTests implements FabricGameTest {
    static final int WATCH = 400, LONG = 1200, AWAY = 5, UP = 5, DEEP = 12;
    static final int LOW = 34, HIGH = 84;

    private enum Case { PORTAL, CLIMB, BRIDGE }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "soulStandPortal", tickLimit = 3000)
    public void fromItsPortalOnto707sSoulSandItGoesOnItsWay(TestContext context) { run(context, "Soulportal", Case.PORTAL); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "soulStandClimb", tickLimit = 3800)
    public void onOpenSoulSandItMakesItsWayUp(TestContext context) { run(context, "Soulclimb", Case.CLIMB); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "soulStandBridge", tickLimit = 3800)
    public void fromAnIslandOfSoulSandItBridgesAcross(TestContext context) { run(context, "Soulbridge", Case.BRIDGE); }

    private static void run(TestContext context, String name, Case kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] p = new BlockPos[1], corner = new BlockPos[1];
        long[] set = {-1};
        double[] from = {0, 0, 0};
        boolean[] burned = {false}, fell = {false};
        int[] turns = {0};
        BlockPos[] stood = {null, null};
        String[] verdict = {null};
        int watch = kind == Case.PORTAL ? WATCH : LONG;
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    int low = kind == Case.PORTAL ? 26 : kind == Case.CLIMB ? LOW - 4 : HIGH - DEEP - 2;
                    corner[0] = new BlockPos(p[0].getX() - 17, low, p[0].getZ() - 17);
                    FixtureGround.keep(context, nether, new BlockPos(corner[0].getX(), low, corner[0].getZ()), new BlockPos(corner[0].getX() + 34, 100, corner[0].getZ() + 34));
                    chunks(nether, corner[0], true);
                    FixtureGround.whenDone(context, () -> chunks(nether, corner[0], false));
                    room(nether, p[0]);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out where it was to: at " + player.getBlockPos() + ", not " + p[0]);
                    switch (kind) {
                        case PORTAL -> ground707(nether, corner[0]);
                        case CLIMB -> climb(nether, corner[0]);
                        case BRIDGE -> bridge(nether, corner[0]);
                    }
                    nether.getEntitiesByClass(net.minecraft.entity.Entity.class, new net.minecraft.util.math.Box(corner[0].toCenterPos(),
                            corner[0].add(34, 80, 34).toCenterPos()), e -> !(e instanceof net.minecraft.entity.player.PlayerEntity)).forEach(net.minecraft.entity.Entity::discard);
                    // 707's x 8.5, z 7.5 in its box from 0, -12 a block inside the wall; the others the middle.
                    double x = corner[0].getX() + (kind == Case.PORTAL ? 1 + 8.5 : 17.5), z = corner[0].getZ() + (kind == Case.PORTAL ? 1 + 12 + 7.5 : 17.5);
                    player.refreshPositionAndAngles(x, kind == Case.PORTAL ? 33 : (kind == Case.CLIMB ? LOW : HIGH) - 0.125, z, 180, 0);
                    player.setOnGround(true); // Set down standing, on the soul sand's own top: no decision is made of it falling there.
                    player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                    player.fallDistance = 0;
                    player.resetPortalCooldown(); // Just come through: 707's portal does not take it back.
                    player.setHealth(20);
                    from[0] = x;
                    from[1] = player.getY();
                    from[2] = z;
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] != null) {
                        context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                        return;
                    }
                    var player = f.player();
                    long t = context.getTick() - set[0];
                    double off = Math.hypot(player.getX() - from[0], player.getZ() - from[2]), up = player.getY() - from[1];
                    burned[0] |= player.isInLava() || player.isOnFire() || !player.isAlive();
                    fell[0] |= kind == Case.BRIDGE && up < -3;
                    BlockPos at = player.getBlockPos();
                    if (player.isOnGround() && !at.equals(stood[0])) {
                        if (at.equals(stood[1])) turns[0]++;
                        stood[1] = stood[0];
                        stood[0] = at;
                    }
                    boolean there = kind == Case.PORTAL ? off > AWAY : kind == Case.CLIMB ? up >= UP && player.isOnGround() : off > 8 && player.isOnGround() && up > -3;
                    context.assertTrue(there || burned[0] || fell[0] || t >= watch, "Going: " + t);
                    boolean good = there && !burned[0] && !fell[0];
                    String said = String.format(java.util.Locale.ROOT, "%s: %s at tick %d; %.1f across, %.1f up; back where it had just stood %d times; burned %s, fell %s; %s", name, there ? "there" : "not there", t,
                            off, up, turns[0], burned[0], fell[0], f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    KindredMod.LOGGER.info("Soul-stand fixture: {}", said);
                    verdict[0] = good ? "" : GameTestMessages.cap(said);
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void chunks(ServerWorld world, BlockPos corner, boolean forced) {
        for (int cx = corner.getX() >> 4; cx <= (corner.getX() + 34) >> 4; cx++)
            for (int cz = corner.getZ() >> 4; cz <= (corner.getZ() + 34) >> 4; cz++) world.setChunkForced(cx, cz, forced);
    }

    private static void set(ServerWorld world, int x, int y, int z, BlockState state) {
        world.setBlockState(new BlockPos(x, y, z), state, Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
    }

    /** Where it comes out, a few blocks of floor and air, before the case's own ground is laid. */
    private static void room(ServerWorld world, BlockPos p) {
        for (BlockPos at : BlockPos.iterate(p.add(-5, -2, -5), p.add(5, 6, 5)))
            set(world, at.getX(), at.getY(), at.getZ(), (at.getY() < p.getY() || at.getY() == p.getY() + 6 ? Blocks.BEDROCK : Blocks.AIR).getDefaultState());
    }

    /** Air from the corner's level to y 100 inside a wall of bedrock one thick, its foot and roof bedrock. */
    private static void box(ServerWorld world, BlockPos corner, int roof) {
        for (BlockPos at : BlockPos.iterate(corner, new BlockPos(corner.getX() + 34, 100, corner.getZ() + 34))) {
            int dx = at.getX() - corner.getX(), dz = at.getZ() - corner.getZ();
            boolean wall = dx == 0 || dx == 34 || dz == 0 || dz == 34 || at.getY() == corner.getY() || at.getY() >= roof;
            set(world, at.getX(), at.getY(), at.getZ(), (wall ? Blocks.BEDROCK : Blocks.AIR).getDefaultState());
        }
    }

    private static void ground707(ServerWorld world, BlockPos corner) {
        box(world, corner, 55);
        Map<Character, BlockState> kinds = Map.of('L', Blocks.LAVA.getDefaultState(), 's', Blocks.SOUL_SAND.getDefaultState(), 'M', Blocks.MAGMA_BLOCK.getDefaultState(),
                '#', Blocks.NETHERRACK.getDefaultState(), 'O', Blocks.OBSIDIAN.getDefaultState(), 'g', Blocks.GRAVEL.getDefaultState(), 'q', Blocks.NETHER_QUARTZ_ORE.getDefaultState(),
                'n', Blocks.NETHER_GOLD_ORE.getDefaultState(), 'b', Blocks.BLACKSTONE.getDefaultState(),
                'P', Blocks.NETHER_PORTAL.getDefaultState().with(net.minecraft.block.NetherPortalBlock.AXIS, Direction.Axis.X));
        List<String> lines;
        try (var in = NativeSoulStandGameTests.class.getResourceAsStream("/fixtures/soul-portal-707.txt")) {
            lines = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().filter(l -> !l.startsWith("# ")).toList();
        } catch (java.io.IOException failure) {
            throw new RuntimeException(failure);
        }
        int y = 0, row = 0;
        for (String line : lines) {
            if (line.startsWith("y ")) {
                y = Integer.parseInt(line.substring(2));
                row = 0;
                continue;
            }
            for (int x = 0; x < line.length(); x++) {
                var state = kinds.get(line.charAt(x));
                if (state != null) set(world, corner.getX() + 1 + x, y, corner.getZ() + 1 + row, state);
            }
            row++;
        }
    }

    private static void climb(ServerWorld world, BlockPos corner) {
        box(world, corner, 60);
        for (int dx = 1; dx < 34; dx++) for (int dz = 1; dz < 34; dz++) {
            boolean sand = Math.abs(dx - 17) <= 10 && Math.abs(dz - 17) <= 10;
            for (int y = LOW - 3; y < (sand ? LOW : 58); y++)
                set(world, corner.getX() + dx, y, corner.getZ() + dz, (sand && y == LOW - 1 ? Blocks.SOUL_SAND : Blocks.NETHERRACK).getDefaultState());
        }
    }

    private static void bridge(ServerWorld world, BlockPos corner) {
        box(world, corner, HIGH + 12);
        for (int dx = 1; dx < 34; dx++) for (int dz = 1; dz < 34; dz++) {
            int off = Math.max(Math.abs(dx - 17), Math.abs(dz - 17));
            if (off > 2 && off <= 7) continue;
            for (int y = HIGH - DEEP; y < HIGH; y++)
                set(world, corner.getX() + dx, y, corner.getZ() + dz, (off <= 2 && y == HIGH - 1 ? Blocks.SOUL_SAND : Blocks.NETHERRACK).getDefaultState());
        }
    }
}
