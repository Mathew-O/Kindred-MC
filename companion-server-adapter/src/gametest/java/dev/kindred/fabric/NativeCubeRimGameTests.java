package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;

import java.util.Locale;

/**
 * In plain terms: an AI player hurt to 9 health, with a big magma cube coming for it, on ground with lava beside it or
 * below it, does not end up in the lava: it does not stand on a spit of rock with lava a step off, back off along the lava's
 * edge, or back off along a ledge over a drop into lava.
 *
 * Technical: F-25c6w (A2), the rim, from Hurt9's six failures on (A) (83f8a158) and e40c11 101 Sol. maa3 stood ("no way
 * off, so it stands") on a one-wide spit with lava a cell off, and the cube's blow put it in; maa8 backed off along a rim
 * with lava beside it and went in; 101 Sol backed off from Y 42 with the cube 2.1 off and was in lava at Y 38, four
 * below its feet, which F-25c6h1's check (lava from its level to two below) did not count.
 *
 * STAGED, every case alike: basalt walls round the scene; NORMAL difficulty, day; armour 6 (an iron chestplate), a shield
 * in the off hand, an iron sword; 9 health, food 17, saturation 0 (nothing healing it); goal NETHER_PORTAL (the goal's own
 * steps are not this test's). A big magma cube (size 4), after it.
 * <ul>
 * <li>Spit (maa3's recorded cells; restaged from the first stage, an island with no way off, at the lead's word): the
 * magma arena of {@code NativeMagmaCubeGameTests} (basalt, its floor at y 1, lava along its north and south rims and its
 * east end, its one-block steps), the player in maa3's cell, its north-east floor corner (MID + 14, MID - 5), and the cell
 * west of it lava too, as maa3's hazard line read its cells: lava north, east, west, north-east, north-west and south-east;
 * south and south-west free. The cube 6 south of it, the side maa3's blow came from (it went in to the north).</li>
 * <li>Rimwalk (maa8's shape): a corridor 3 wide (z = MID - 1 to MID + 1) at y 1, basalt wall on its south side (z = MID + 2),
 * lava along its north side (z = MID - 2), from x = MID - 16 to MID + 16. The player at MID; the cube 6 east.</li>
 * <li>Ledge (101 Sol's shape): a lava sea at y 1; over it, a basalt ledge 3 wide (z = MID - 1 to MID + 1), its floor at
 * y 4, from x = MID - 16 to MID + 12 and the ground beyond its west end; the drop off its sides is 3, into the lava, 4 below
 * the player's feet. The player at MID on the ledge's north row (z = MID - 1, its edge); the cube on the ledge's south row
 * 6 east.</li>
 * </ul>
 * Asserted, over {@link #WATCH} ticks from the goal's acceptance (the criteria, committed before any counted run): never
 * in lava, and alive at the end.
 * Reported, not asserted: the fights begun (the nearest cube's distance then), the least health, the ticks in lava and the
 * first, the steps taken.
 */
public final class NativeCubeRimGameTests implements FabricGameTest {
    private static final int MID = 30;
    private static final int WATCH = 600;

    @GameTest(templateName = FixtureGround.WIDE, batchId = "cubeRimSpit", tickLimit = WATCH + 500)
    public void onASpitInLavaItDoesNotStandALavaStepFromTheCube(TestContext context) {
        run(context, "Cubespit", Scene.SPIT);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "cubeRimWalk", tickLimit = WATCH + 500)
    public void itDoesNotBackOffAlongALavaRimFromACube(TestContext context) {
        run(context, "Cuberim", Scene.RIMWALK);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "cubeRimLedge", tickLimit = WATCH + 500)
    public void itDoesNotBackOffOverADropIntoLavaFromACube(TestContext context) {
        run(context, "Cubeledge", Scene.LEDGE);
    }

    enum Scene { SPIT, RIMWALK, LEDGE }

    /** The floor's y for the player's feet minus one, per scene. */
    private static int floor(Scene scene) {
        return scene == Scene.LEDGE ? 4 : 1;
    }

    private static void build(TestContext context, Scene scene) {
        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(MID - 18, 0, MID - 9)), context.getAbsolutePos(new BlockPos(MID + 18, 12, MID + 9)));
        for (int x = MID - 18; x <= MID + 18; x++) for (int z = MID - 9; z <= MID + 9; z++) {
            boolean wall = Math.abs(z - MID) >= 9 || Math.abs(x - MID) >= 18;
            context.setBlockState(x, 0, z, Blocks.BASALT);
            for (int y = 1; y <= 12; y++) context.setBlockState(x, y, z, wall && y <= 6 ? Blocks.BASALT : Blocks.AIR);
            if (wall) continue;
            switch (scene) {
                case SPIT -> {
                    // The magma arena (NativeMagmaCubeGameTests.arena), its walls at 17 and 8 out, and maa3's west cell.
                    boolean arenaWall = Math.abs(z - MID) >= 8 || Math.abs(x - MID) >= 17;
                    boolean rim = Math.abs(z - MID) >= 6 || x >= MID + 15 || x == MID + 13 && z == MID - 5;
                    if (arenaWall) for (int y = 1; y <= 3; y++) context.setBlockState(x, y, z, Blocks.BASALT);
                    else context.setBlockState(x, 1, z, rim ? Blocks.LAVA : Blocks.BASALT);
                }
                case RIMWALK -> {
                    if (z <= MID - 2) context.setBlockState(x, 1, z, z == MID - 2 ? Blocks.LAVA : Blocks.BASALT);
                    else if (z >= MID + 2) for (int y = 1; y <= 6; y++) context.setBlockState(x, y, z, Blocks.BASALT);
                    else context.setBlockState(x, 1, z, Blocks.BASALT);
                }
                case LEDGE -> {
                    boolean ground = x < MID - 16;
                    boolean ledge = Math.abs(z - MID) <= 1 && x <= MID + 12;
                    if (ground) for (int y = 1; y <= 4; y++) context.setBlockState(x, y, z, Blocks.BASALT);
                    else {
                        context.setBlockState(x, 1, z, Blocks.LAVA);
                        if (ledge) for (int y = 2; y <= 4; y++) context.setBlockState(x, y, z, Blocks.BASALT);
                    }
                }
            }
        }
        if (scene == Scene.SPIT) for (int[] step : STEPS) context.setBlockState(step[0], 2, step[1], Blocks.BASALT);
    }

    /** The magma arena's one-block steps (NativeMagmaCubeGameTests.arena), for the Spit's copy of it. */
    private static final int[][] STEPS = {{MID - 9, MID - 2}, {MID - 9, MID - 1}, {MID - 5, MID + 3}, {MID - 4, MID + 3}, {MID + 4, MID - 3},
            {MID + 5, MID - 3}, {MID + 8, MID + 1}, {MID + 8, MID + 2}, {MID - 13, MID + 1}, {MID + 11, MID - 1}};

    private void run(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(Difficulty.NORMAL, true);
        int feetY = floor(scene) + 1;
        int startX = scene == Scene.SPIT ? MID + 14 : MID;
        int startZ = scene == Scene.LEDGE ? MID - 1 : scene == Scene.SPIT ? MID - 5 : MID;
        // The cube's offset from the player: east, or (Spit) south in the lava, or (Ledge) east on the ledge's south row.
        Vec3d cubeOff = scene == Scene.SPIT ? new Vec3d(0, 0, 6) : scene == Scene.LEDGE ? new Vec3d(6, 0, 2) : new Vec3d(6, 0, 0);
        long[] since = {-1};
        int[] inLava = {0}, firstLava = {-1}, fights = {0};
        boolean[] died = {false}, logged = {false};
        float[] least = {99};
        StringBuilder fightsAt = new StringBuilder();
        String[] last = {""};
        StringBuilder steps = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    build(context, scene);
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var at = context.getAbsolutePos(new BlockPos(startX, feetY, startZ));
                    f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround()
                        && f.player().getBlockPos().equals(context.getAbsolutePos(new BlockPos(startX, feetY, startZ))), "Standing at its start"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 16));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    inventory.selectedSlot = 0;
                    player.setHealth(9f);
                    player.getHungerManager().setFoodLevel(17);
                    player.getHungerManager().setSaturationLevel(0);
                    context.getWorld().setTimeOfDay(6000);
                    Vec3d at = context.getRelative(player.getPos().add(cubeOff));
                    var cube = context.spawnEntity(EntityType.MAGMA_CUBE, at);
                    cube.setSize(4, true);
                    cube.setPersistent();
                    cube.setTarget(player);
                    since[0] = context.getTick();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(6000);
                    int now = (int) (context.getTick() - since[0]);
                    var start = context.getAbsolutePos(new BlockPos(MID, feetY, MID));
                    var cubes = context.getWorld().getEntitiesByClass(MagmaCubeEntity.class, new Box(start).expand(24), e -> e.isAlive());
                    double nearest = cubes.stream().mapToDouble(player::distanceTo).min().orElse(-1);
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        if (progress.contains("Fight magma_cube")) {
                            fights[0]++;
                            fightsAt.append(String.format(Locale.ROOT, " @%d %.1f;", now, nearest));
                        }
                        steps.append(String.format(Locale.ROOT, " @%d %s (%.1f hp, nearest cube %.1f, at %.2f %.2f %.2f);", now, progress,
                                player.getHealth(), nearest, player.getX(), player.getY(), player.getZ()));
                    }
                    if (player.isInLava()) {
                        inLava[0]++;
                        if (firstLava[0] < 0) firstLava[0] = now;
                    }
                    died[0] |= !player.isAlive();
                    if (player.isAlive()) least[0] = Math.min(least[0], player.getHealth());
                    context.assertTrue(now >= WATCH || died[0], "Watched " + WATCH + " ticks: " + now);
                })
                .createAndAdd(() -> {
                    String report = String.format(Locale.ROOT, "died %s, %d ticks in lava (first at %d), fights begun %d (nearest at each:%s), least health %.1f; its steps:%s",
                            died[0], inLava[0], firstLava[0], fights[0], fightsAt, least[0], steps);
                    if (!logged[0]) {
                        logged[0] = true;
                        KindredMod.LOGGER.info("Cube rim ({}): {}", name, report);
                    }
                    context.assertTrue(inLava[0] == 0, "Never in the lava: " + report);
                    context.assertTrue(!died[0], "Alive after " + WATCH + " ticks: " + report);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
