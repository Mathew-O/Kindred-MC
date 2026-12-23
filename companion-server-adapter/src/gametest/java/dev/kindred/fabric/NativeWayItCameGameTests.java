package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * In plain terms (F-25c6p6): an AI player backing off the way it came goes back along that way all the way, not one hop
 * and then whatever way off is straight away from the mobs, which knows no ground.
 *
 * Technical: on e40c13's ten consoles, 423 spells of "Back off from X the way it came", 199 (47%) of them followed at the
 * very next step by the plain back-off or a fight with the same mob; 18 of the 77 deaths within about 180 ticks of one so
 * followed (the lead's count). The trail takes on the walk back's own cells, so four to twelve back from there is the
 * ground just left, toward the mobs. STAGED from 707 Kindred 200326's console (its world is not kept): a way dug as a
 * player digs it, 41 cells, east along the floor, north, up a staircase east, then south, to where it meets a cave; the
 * fixture sets that way as its trail (the campaign's fixture setter). Stone round it, no sky. Health 13.5, food 15, no
 * armour, a stone sword; three zombies come at it from the cave, 5 to 7 off, after it.
 * <ul>
 * <li>COUNTED: alive 600 ticks after the zombies come, and never the plain "Back off from zombie" while its trail has a
 * cell four or more back of the nearest. Main is to fail at least 7 of 10; the change is to pass at least 19 of 20.</li>
 * <li>RUNS OUT: the same, but its trail only the last 8 cells (the south stretch). Once it is fewer than four along it, it
 * does what main does: a plain back-off or a fight is given within 600 ticks. At least 19 of 20.</li>
 * <li>OPEN: level stone ground open to a roof four up, its trail 41 cells straight behind it, the same body and zombies.
 * Nothing changes: alive at 600 ticks at least 19 of 20, and main's rate reported beside it.</li>
 * </ul>
 */
public final class NativeWayItCameGameTests implements FabricGameTest {
    /** How long after the zombies come it is judged, in ticks. */
    private static final int JUDGED_AT = 600;

    @GameTest(templateName = FixtureGround.FIELD, batchId = "wayItCameCounted", tickLimit = 2400)
    public void backingOffTheWayItCameItGoesBackAllTheWay(TestContext context) {
        run(context, "Wayback", Ground.DUG, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "wayItCameRunsOut", tickLimit = 2400)
    public void whenItsTrailRunsOutItDoesWhatItDidBefore(TestContext context) {
        run(context, "Runsout", Ground.DUG, true);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "wayItCameOpen", tickLimit = 2400)
    public void onOpenGroundNothingChanges(TestContext context) {
        run(context, "Openway", Ground.OPEN, false);
    }

    enum Ground { DUG, OPEN }

    /** The dug way, oldest cell first, relative to the plot: 15 east, 10 north, 8 up a staircase east, 8 south. */
    static List<BlockPos> dugWay() {
        var way = new ArrayList<BlockPos>();
        for (int x = 10; x <= 24; x++) way.add(new BlockPos(x, 3, 10));
        for (int z = 11; z <= 20; z++) way.add(new BlockPos(24, 3, z));
        for (int i = 1; i <= 8; i++) way.add(new BlockPos(24 + i, 3 + i, 20));
        for (int z = 19; z >= 12; z--) way.add(new BlockPos(32, 11, z));
        return way;
    }

    /** The open ground's way: 41 cells straight, west to east, at y 3 on a floor at y 2. */
    static List<BlockPos> openWay() {
        var way = new ArrayList<BlockPos>();
        for (int x = 0; x <= 40; x++) way.add(new BlockPos(10 + x, 3, 40));
        return way;
    }

    private static void run(TestContext context, String name, Ground ground, boolean short_) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2000);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        List<BlockPos> staged = ground == Ground.DUG ? dugWay() : openWay();
        List<BlockPos> way = new ArrayList<>();
        for (BlockPos cell : staged) way.add(context.getAbsolutePos(cell));
        List<BlockPos> trail = short_ ? way.subList(way.size() - 8, way.size()) : way;
        BlockPos feet = way.getLast();
        ZombieEntity[] zombies = new ZombieEntity[3];
        int[] ticks = {0}, cameAt = {-1}, diedAt = {-1}, plainWithTrail = {0}, plainOrFightOut = {-1}, wayBackSteps = {0};
        float[] least = {20};
        boolean[] said = {false};
        String[] last = {""};
        StringBuilder steps = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    stage(context, ground, way);
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 180, 0);
                    player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(feet), "At its way's end"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND))
                        player.equipStack(slot, ItemStack.EMPTY);
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new ItemStack(Items.COBBLESTONE, 32));
                    player.setHealth(13.5f);
                    player.getHungerManager().setFoodLevel(15);
                    player.getHungerManager().setSaturationLevel(0);
                    context.getWorld().setTimeOfDay(6000);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).wayInForTest(feet, trail);
                })
                .createAndAdd(() -> {
                    // Its way set again once the goal has planned, so its first plan's own cell is the way's end.
                    f.runtime.campaignForTest(f.id).wayInForTest(feet, trail);
                    var player = f.player();
                    // The zombies come: from the cave ahead (dug), or along the ground ahead (open), 5 to 7 off, after it.
                    BlockPos[] at = ground == Ground.DUG
                            ? new BlockPos[] {feet.add(0, 0, -2), feet.add(1, 0, -3), feet.add(-1, 0, -4)}
                            : new BlockPos[] {feet.add(5, 0, -1), feet.add(6, 0, 1), feet.add(7, 0, 0)};
                    for (int i = 0; i < 3; i++) {
                        var zombie = net.minecraft.entity.EntityType.ZOMBIE.create(context.getWorld());
                        zombie.refreshPositionAndAngles(at[i].getX() + 0.5, at[i].getY(), at[i].getZ() + 0.5, 0, 0);
                        zombie.setBaby(false);
                        zombie.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                        zombie.setPersistent();
                        context.getWorld().spawnEntity(zombie);
                        zombie.setTarget(player);
                        zombies[i] = zombie;
                    }
                    cameAt[0] = ticks[0];
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ticks[0]++;
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (diedAt[0] < 0 && (!player.isAlive() || player.getHealth() <= 0)) diedAt[0] = ticks[0];
                    if (player.isAlive()) least[0] = Math.min(least[0], player.getHealth());
                    int along = nearest(trail, player.getBlockPos());
                    boolean plain = progress.endsWith("Back off from zombie");
                    if (progress.contains("Back off from zombie the way it came")) wayBackSteps[0]++;
                    if (plain && along >= 4) plainWithTrail[0]++;
                    if (plainOrFightOut[0] < 0 && along < 4 && (plain || progress.endsWith("Fight zombie"))) plainOrFightOut[0] = ticks[0];
                    if (!progress.equals(last[0]) && steps.length() < 1200) {
                        last[0] = progress;
                        steps.append(" @").append(ticks[0] - cameAt[0]).append(" [").append(along).append("] ").append(progress).append(';');
                    }
                    context.assertTrue(diedAt[0] >= 0 || ticks[0] - cameAt[0] >= JUDGED_AT, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    boolean alive = diedAt[0] < 0 && player.isAlive();
                    String done = "zombies came @" + cameAt[0] + ", died @" + diedAt[0] + ", least health " + least[0]
                            + ", plain back-off ticks with a trail cell 4+ back " + plainWithTrail[0] + ", way-it-came ticks " + wayBackSteps[0]
                            + ", plain or fight once off its trail @" + plainOrFightOut[0] + "; its steps [index along its trail]:" + steps;
                    boolean pass = short_ ? plainOrFightOut[0] >= 0 : ground == Ground.OPEN ? alive : alive && plainWithTrail[0] == 0;
                    if (!said[0]) KindredMod.LOGGER.info("{} F-25c6p6 {}: {}; {}", name, short_ ? "RUNS OUT" : ground == Ground.OPEN ? "OPEN" : "COUNTED",
                            pass ? "PASS" : "FAIL", done);
                    said[0] = true;
                    // Counted across runs from the line above (the lead's bar); asserted here only what every run must show.
                    context.assertTrue(cameAt[0] >= 0, "The zombies came: " + done);
                })
                .createAndAdd(() -> {
                    for (var z : zombies) if (z != null) z.discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** The index of the trail cell nearest {@code feet}, the latest of equals. */
    static int nearest(List<BlockPos> trail, BlockPos feet) {
        int index = -1;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < trail.size(); i++) {
            double d = trail.get(i).getSquaredDistance(feet);
            if (d <= best) { best = d; index = i; }
        }
        return index;
    }

    /**
     * STAGED. DUG: stone x 4 to 40, y 1 to 16, z 2 to 26 of the plot; the way carved two high (three on the staircase), and
     * a cave at its end, x 28 to 36, y 11 to 14, z 3 to 11, dark. OPEN: a stone floor x 4 to 60, z 30 to 50 at y 1 and 2,
     * air y 3 to 6, a stone roof at y 7.
     */
    private static void stage(TestContext context, Ground ground, List<BlockPos> way) {
        var world = context.getWorld();
        if (ground == Ground.DUG) {
            BlockPos lo = context.getAbsolutePos(new BlockPos(4, 1, 2)), hi = context.getAbsolutePos(new BlockPos(40, 16, 26));
            FixtureGround.keep(context, lo, hi);
            for (BlockPos cell : BlockPos.iterate(lo, hi)) world.setBlockState(cell, Blocks.STONE.getDefaultState());
            for (int i = 0; i < way.size(); i++) {
                BlockPos cell = way.get(i);
                boolean stair = i >= 24 && i <= 33;
                for (int y = 0; y <= (stair ? 2 : 1); y++) world.setBlockState(cell.up(y), Blocks.AIR.getDefaultState());
            }
            for (BlockPos cell : BlockPos.iterate(context.getAbsolutePos(new BlockPos(28, 11, 3)), context.getAbsolutePos(new BlockPos(36, 14, 11))))
                world.setBlockState(cell, Blocks.AIR.getDefaultState());
        } else {
            BlockPos lo = context.getAbsolutePos(new BlockPos(4, 1, 30)), hi = context.getAbsolutePos(new BlockPos(60, 7, 50));
            FixtureGround.keep(context, lo, hi);
            for (BlockPos cell : BlockPos.iterate(lo, hi)) {
                int y = cell.getY() - lo.getY() + 1;
                world.setBlockState(cell, y <= 2 || y == 7 ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
            }
        }
    }
}
