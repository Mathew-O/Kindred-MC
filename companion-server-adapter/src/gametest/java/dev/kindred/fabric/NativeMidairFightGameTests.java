package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;

import java.util.Locale;
import java.util.Map;

/**
 * In plain terms: an AI player in the middle of a jump high over lava lands it before it turns to fight a mob that has come into its reach.
 *
 * Technical: F-25c6n13, from e40c13's 707 Sol (tick 54329): on the third step of a staircase over the lava sea a magma cube came 3.2 off, the goal's
 * stop ("A hostile mob is attacking; fight back first") let its inputs go in mid-jump, and it fell.
 *
 * STAGED, twenty up over a pool of lava, NORMAL, day, 20 health, food 20, a stone sword, no armour, a goal running and the step run as the goal's own:
 * <ul>
 * <li>Stairstep: three steps up east from a pad, by {@code native_stair}; the cube comes in the third step's jump.</li>
 * <li>Gapjump: a way one wide with a gap two long, by {@code native_goto}; the cube comes in the jump over it.</li>
 * <li>Flatjump, the guard: Gapjump's way, a floor two down in place of the lava.</li>
 * </ul>
 * The cube: medium, after the player, set {@value #IN_AIR} ticks into that jump on a stone of its own three to the north, and held still, so that no
 * blow of its own bears on what is tested.
 *
 * Criteria, fixed before any counted run. Watched from the cube's coming until the player next stands on the ground, {@value #WATCH} ticks at most:
 * <ul>
 * <li>Stairstep, Gapjump: it stands no lower than it jumped from, never in lava. Each kept if at least 7 of 10 fail without the change; the change at least
 * 19 of 20.</li>
 * <li>Flatjump: its fight begins; the change at least 19 of 20, and none later than the slowest without and {@link PortalRunCampaign#LAND_WAIT} ticks.</li>
 * </ul>
 */
public final class NativeMidairFightGameTests implements FabricGameTest {
    private static final int IN_AIR = 5, WATCH = 100;

    private enum Kind { STAIR, GAP, FLAT }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "midairStair", tickLimit = 1200)
    public void onAStairStepOverLavaItLandsBeforeItFights(TestContext context) { run(context, "Stairstep", Kind.STAIR); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "midairGap", tickLimit = 1200)
    public void overAGapHighAboveLavaItLandsBeforeItFights(TestContext context) { run(context, "Gapjump", Kind.GAP); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "midairFlat", tickLimit = 1200)
    public void overAShallowGapItsFightBeginsAsSoon(TestContext context) { run(context, "Flatjump", Kind.FLAT); }

    private static void run(TestContext context, String name, Kind kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(Difficulty.NORMAL, true);
        BlockPos[] origin = {null};
        int[] waited = {0}, air = {0}, since = {-1}, fought = {-1}, landed = {-1};
        double[] from = {0};
        boolean[] lava = {false}, logged = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = context.getAbsolutePos(new BlockPos(20, 22, 20)).toImmutable();
                    FixtureGround.keep(context, o.add(-4, -10, -8), o.add(14, 10, 8));
                    for (int x = -4; x <= 14; x++) for (int z = -8; z <= 8; z++) for (int y = -10; y <= 10; y++) {
                        boolean wall = x == -4 || x == 14 || z == -8 || z == 8;
                        world.setBlockState(o.add(x, y, z), (y == -10 || wall && y <= -7 ? Blocks.BEDROCK : y <= -8 ? Blocks.LAVA : Blocks.AIR).getDefaultState());
                    }
                    for (int x = -2; x <= (kind == Kind.STAIR ? 0 : 1); x++) world.setBlockState(o.add(x, -1, 0), Blocks.STONE.getDefaultState());
                    if (kind != Kind.STAIR) for (int x = 4; x <= 9; x++) world.setBlockState(o.add(x, -1, 0), Blocks.STONE.getDefaultState());
                    if (kind == Kind.FLAT) for (int x = -3; x <= 13; x++) for (int z = -7; z <= 7; z++) world.setBlockState(o.add(x, -3, z), Blocks.STONE.getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() - 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    if (kind == Kind.STAIR) player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    player.getInventory().setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    world.setTimeOfDay(6000);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "On its pad"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    BlockPos o = origin[0];
                    var player = f.player();
                    if (since[0] < 0) {
                        // Its step given, and again each second until it is under way: one given as the player is just resumed is dropped unrun.
                        if (waited[0]++ % 20 == 0 && player.isOnGround() && player.getY() < o.getY() + 0.5 && player.getX() < o.getX() + 0.9) give(f, o, kind);
                        // The jump meant: off the ground from the second step up, or out over the gap.
                        boolean meant = kind == Kind.STAIR ? player.getY() > o.getY() + 1.99 : player.getX() > o.getX() + 1.2;
                        if (player.isOnGround()) from[0] = player.getY();
                        air[0] = !player.isOnGround() && (meant || air[0] > 0) ? air[0] + 1 : 0;
                        if (air[0] == IN_AIR) {
                            BlockPos stone = BlockPos.ofFloored(player.getX(), from[0] - 1, player.getZ()).north(3);
                            context.getWorld().setBlockState(stone, Blocks.STONE.getDefaultState());
                            MagmaCubeEntity cube = EntityType.MAGMA_CUBE.create(context.getWorld());
                            cube.setSize(2, true);
                            cube.setPersistent();
                            cube.setAiDisabled(true);
                            cube.refreshPositionAndAngles(stone.getX() + 0.5, stone.getY() + 1, stone.getZ() + 0.5, 0, 0);
                            context.getWorld().spawnEntity(cube);
                            cube.setTarget(player);
                            since[0] = 0;
                        }
                    } else if (landed[0] < 0 || kind == Kind.FLAT && fought[0] < 0 && since[0] < WATCH) {
                        since[0]++;
                        lava[0] |= player.isInLava() || !player.isAlive();
                        if (fought[0] < 0 && f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains("Fight magma_cube")) fought[0] = since[0];
                        if (landed[0] < 0 && (player.isOnGround() || lava[0] || since[0] >= WATCH)) landed[0] = since[0];
                    }
                    context.assertTrue(landed[0] >= 0 && (kind != Kind.FLAT || fought[0] >= 0 || since[0] >= WATCH), "Watching: air " + air[0] + ", since " + since[0]);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    boolean passed = kind == Kind.FLAT ? fought[0] >= 0 && !lava[0] : !lava[0] && player.isOnGround() && player.getY() >= from[0] - 0.01;
                    String said = String.format(Locale.ROOT, "passed %s, lava %s, landed at %d ticks, its fight at %d, at %.2f, %.2f, %.2f from its pad, jumped from %.2f up", passed, lava[0],
                            landed[0], fought[0], player.getX() - origin[0].getX(), player.getY() - origin[0].getY(), player.getZ() - origin[0].getZ(), from[0] - origin[0].getY());
                    if (!logged[0]) KindredMod.LOGGER.info("Midair fight ({}): {}", name, said);
                    logged[0] = true;
                    context.assertTrue(passed, name + ": " + said);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The goal's own step cut off if one is under way, and this one given in its place, from the pad. */
    private static void give(NativePaidSkillsGameTests.Fixture f, BlockPos o, Kind kind) {
        String at = f.runtime.nativeTaskForTest(f.id)[1];
        if (at != null && at.equals("RUNNING") && f.player().getX() > o.getX() + 0.6) return;
        f.runtime.interruptForFixtures(f.id, "STAGED: its step given by the fixture");
        var player = f.player();
        player.refreshPositionAndAngles(o.getX() + (kind == Kind.STAIR ? 0.5 : -0.5), o.getY(), o.getZ() + 0.5, -90, 0);
        player.setVelocity(Vec3d.ZERO);
        String x = String.valueOf(o.getX() + (kind == Kind.STAIR ? 0 : 8)), y = String.valueOf(o.getY()), z = String.valueOf(o.getZ());
        if (kind == Kind.STAIR) f.runtime.goalTaskForFixtures(f.source, f.id, "native_stair", Map.of("x", x, "y", y, "z", z, "dirs", "east,east,east", "slot", "1"), "STAGED: stairs up 3");
        else f.runtime.goalTaskForFixtures(f.source, f.id, "native_goto", Map.of("x", x, "y", y, "z", z, "range", "0.6"), "STAGED: walk on");
    }
}
