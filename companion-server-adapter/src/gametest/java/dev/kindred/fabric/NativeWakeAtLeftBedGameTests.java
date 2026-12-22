package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Woken below ground with nothing at a bed it left behind, it takes the bed up (F-25c6k8, part b, first half). F-25c4di1
 * takes up the bed a player wakes at, but only one it still counts as carried, and a bed more than 24 behind it is
 * forgotten: over the 20 consoles of e40c10, e40c11 and e40c12 it took up none in 87 respawns. e40c12 202 Echo woke at its
 * own bed 84 deep five times, and e40c12r 303 Sol at its own, 31 deep, five times. Forgotten, that bed was then taken for its
 * home bed, being where it wakes ("Dusk soon: home to its bed in time").
 *
 * <p>Criteria, set before any run. STAGED:
 * <ul>
 *   <li>Left: rock round it with no sky, solid to below the plot's floor; its bed and a stone pickaxe in its pack; the portal
 *   goal; night held until it lies in the bed it set down itself. On the tick it wakes the fixture moves it to a second cell in
 *   the rock, 40 off, and holds it there by day until its bed is forgotten; then kills it. It wakes at the bed with nothing.
 *   Passes if, within {@value #WAKE} ticks of waking, the bed is up and in its pack, and, killed again, it wakes more than 8
 *   from there. Main has to fail at least 7 of 10.</li>
 *   <li>Home (the guard): its home bed on open ground under the sky, its respawn point; the fixture kills it by day and it
 *   wakes there. Passes if the bed still stands {@value #WAKE} ticks after. Expected to pass on main.</li>
 *   <li>House (a guard, added before the branch was counted): as Home, but the bed is a person's, in a small house of planks:
 *   walls three high and a flat roof over a loft, so no sky over it and the roof well above. A player sleeps at night in any
 *   free bed within 4.5, and wakes there after. Passes as Home does. Main at least 9 of 10, the change at least 19 of 20.</li>
 *   <li>Dugout (a guard): as Home, but the bed stands in a room of rock with no sky, one it did not set down: a base below
 *   ground the game knows nothing of. The same bars.</li>
 *   <li>Restart: as Left, and between its bed forgotten and its death its runtime is stopped and a new one started on the same
 *   folder, so what it knows of the bed is what was written. Passes as Left does. The change at least 19 of 20.</li>
 *   <li>Based (a guard): as Left, and once its bed is forgotten a cabin of its own is put on its record of its bases, standing
 *   round that bed (the record only: the rock is left as it is). Passes if the bed still stands {@value #WAKE} ticks after it
 *   wakes, and it has said that its own base is there: left for any other reason, the guard would show nothing. Added after the
 *   first count of the rule, at the lead's word. The change at least 19 of 20.</li>
 * </ul>
 *
 * <p>The rule changed before the branch was counted (the lead's word): only a bed it knows it set down itself for a night. The
 * first rule, any bed at its respawn point below ground that was none of its own base's, took the bed in House. No case writes
 * the note: in Left and Restart the game makes it as the player sets its bed down.
 */
public final class NativeWakeAtLeftBedGameTests implements FabricGameTest {
    private static final int NIGHT = 2400, WAKE = 400;

    private static BlockPos bed(TestContext context, BlockPos low, BlockPos high) {
        for (BlockPos cell : BlockPos.iterate(low, high)) {
            var state = context.getWorld().getBlockState(cell);
            if (state.isIn(BlockTags.BEDS) && state.get(BedBlock.PART) == BedPart.HEAD) return cell.toImmutable();
        }
        return null;
    }

    private static void bare(ServerPlayerEntity player) {
        player.getInventory().clear();
        for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
    }

    private static void playing(TestContext context, NativePaidSkillsGameTests.Fixture f) {
        context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
        context.assertTrue(f.runtime.nativeLifecycle(f.source, "resume", f.id) == 1, "Its own play resumed");
        context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
    }

    private static void put(ServerPlayerEntity player, BlockPos at) {
        player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 10);
        player.setVelocity(Vec3d.ZERO);
    }

    /**
     * In plain terms: an AI player that wakes up deep underground, with nothing, at a bed it had left there, takes the bed
     * with it, so that dying again doesn't bring it back down.
     *
     * Technical: F-25c6k8 (b), Left above.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "wakeAtLeftBed", tickLimit = NIGHT + 2400)
    public void wokenBelowGroundAtABedItLeftItTakesTheBedUp(TestContext context) {
        takesUp(context, "Leaver", Then.DIES);
    }

    /**
     * In plain terms: the same, with the server restarted in between: it still knows the bed is its own.
     *
     * Technical: F-25c6k8 (b), Restart above.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "wakeAtLeftBedRestart", tickLimit = NIGHT + 2400)
    public void afterARestartItStillTakesUpTheBedItLeft(TestContext context) {
        takesUp(context, "Restarter", Then.RESTARTS);
    }

    /**
     * In plain terms: the same, but it has since made that place its base: the bed is its home's now, and stays.
     *
     * Technical: F-25c6k8 (b), Based above: a guard.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "wakeAtLeftBedBased", tickLimit = NIGHT + 2400)
    public void withItsOwnBaseBuiltRoundTheBedItLeftItLeavesItStanding(TestContext context) {
        takesUp(context, "Settler", Then.SETTLES);
    }

    private enum Then { DIES, RESTARTS, SETTLES }

    private static void takesUp(TestContext context, String name, Then then) {
        boolean restart = then == Then.RESTARTS;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, NIGHT + 2200);
        BlockPos o = context.getAbsolutePos(new BlockPos(18, 8, 40)), far = o.add(40, 0, 0);
        BlockPos low = o.add(-6, -8, -6), high = o.add(46, 8, 6);
        BlockPos[] bed = new BlockPos[1];
        int[] ticks = new int[3];
        ServerPlayerEntity[] dead = new ServerPlayerEntity[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, low, high);
                    for (BlockPos cell : BlockPos.iterate(low, high)) world.setBlockState(cell, Blocks.STONE.getDefaultState());
                    for (BlockPos cell : new BlockPos[] {o, o.up(), far, far.up()}) world.setBlockState(cell, Blocks.AIR.getDefaultState());
                    var player = f.player();
                    bare(player);
                    player.getInventory().setStack(0, new ItemStack(Items.WHITE_BED));
                    player.getInventory().setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    world.setWeather(12_000, 0, false, false);
                    world.setTimeOfDay(14_000);
                    put(player, o);
                    playing(context, f);
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(14_000);
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), "The player died in the night");
                    context.assertTrue(++ticks[0] <= NIGHT, "No bed set down and slept in: " + f.runtime.bedChoreForTest(f.id));
                    BlockPos head = bed(context, low, high), spawn = player.getSpawnPointPosition();
                    context.assertTrue(head != null && spawn != null && spawn.getSquaredDistance(head) <= 1, "Waiting for it to lie in its bed");
                    bed[0] = head;
                })
                .createAndAdd(() -> {
                    // STAGED: carried off on the tick it wakes, as if it had climbed away without its bed.
                    context.getWorld().setTimeOfDay(1_000);
                    context.assertTrue(!f.player().isSleeping(), "Waiting for it to wake");
                    context.assertTrue(bed(context, low, high) != null, "Its bed still down");
                    put(f.player(), far);
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1_000);
                    put(f.player(), far);
                    context.assertTrue(f.runtime.bedChoreForTest(f.id).contains("bed=null"), "Waiting for its bed forgotten: " + f.runtime.bedChoreForTest(f.id));
                    context.assertTrue(bed(context, low, high) != null, "Its bed gone before the death");
                    if (then == Then.SETTLES) {
                        BlockPos at = bed[0].add(-2, 0, -2);
                        String bases = "{\"player\":\"" + name + "\",\"built\":[{\"stage\":\"cabin\",\"dimension\":\"minecraft:overworld\",\"x\":" + at.getX()
                                + ",\"y\":" + at.getY() + ",\"z\":" + at.getZ() + ",\"complete\":true,\"variant\":0,\"turns\":0}]}";
                        try {
                            java.nio.file.Files.createDirectories(f.directory.resolve("memory"));
                            java.nio.file.Files.writeString(f.directory.resolve("memory").resolve(f.id + ".bases.json"), bases);
                        } catch (java.io.IOException error) {
                            throw new RuntimeException("The fixture's base record could not be written", error);
                        }
                    }
                    if (restart) f.runtime.stop();
                })
                .createAndAdd(() -> {
                    if (!restart || ticks[2] > 0) return;
                    context.assertTrue(f.runtime.shutdownComplete(), "The runtime shut down");
                    f.runtime = new PlayerRuntime(context.getWorld().getServer(), f.directory);
                    f.runtime.start();
                    ticks[2] = 1;
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready again"))
                .createAndAdd(() -> {
                    if (restart && f.player() == null) f.runtime.nativeLifecycle(f.source, "connect", f.id);
                    context.assertTrue(f.player() != null && f.player().isAlive(), "Its body again");
                })
                .createAndAdd(() -> {
                    if (restart) playing(context, f);
                })
                .createAndAdd(() -> {
                    // Some seconds at its play again, held where it was, before the death.
                    context.getWorld().setTimeOfDay(1_000);
                    put(f.player(), far);
                    context.assertTrue(!restart || ++ticks[2] > 60, "Playing on after the restart");
                    dead[0] = f.player();
                    dead[0].kill();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1_000);
                    var fresh = f.player();
                    context.assertTrue(fresh != null && fresh != dead[0] && fresh.isAlive(), "Respawned");
                    context.assertTrue(fresh.getBlockPos().getSquaredDistance(bed[0]) <= 3 * 3, "Woken at its bed: " + fresh.getBlockPos().subtract(o).toShortString());
                })
                .createAndAdd(() -> {
                    if (then != Then.SETTLES) return;
                    context.getWorld().setTimeOfDay(1_000);
                    if (bed(context, low, high) == null) ticks[1] = Integer.MIN_VALUE / 2;
                    context.assertTrue(++ticks[1] > WAKE, ticks[1] < 0 ? "Its base's bed taken up" : "Watching its base's bed");
                    context.assertTrue("its own base is there".equals(f.runtime.leftBedSaidForTest(f.id)), "Left for another reason: " + f.runtime.leftBedSaidForTest(f.id));
                })
                .createAndAdd(() -> {
                    if (then == Then.SETTLES) return;
                    context.getWorld().setTimeOfDay(1_000);
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), "The player died");
                    context.assertTrue(++ticks[1] <= WAKE, "Its bed not taken up within " + WAKE + " ticks of waking by it; home bed "
                            + f.runtime.homeBed(f.id) + "; " + f.runtime.bedChoreForTest(f.id));
                    context.assertTrue(bed(context, low, high) == null && player.getInventory().count(Items.WHITE_BED) == 1, "Waiting for its bed in its pack");
                })
                .createAndAdd(() -> {
                    if (then == Then.SETTLES) return;
                    KindredMod.LOGGER.info("Wake at left bed: taken up {} ticks after waking", ticks[1]);
                    dead[0] = f.player();
                    dead[0].kill();
                })
                .createAndAdd(() -> {
                    var fresh = f.player();
                    if (then != Then.SETTLES) {
                        context.assertTrue(fresh != null && fresh != dead[0] && fresh.isAlive(), "Respawned again");
                        context.assertTrue(fresh.getBlockPos().getSquaredDistance(bed[0]) > 8 * 8, "Woken down there again: " + fresh.getBlockPos().toShortString());
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * In plain terms: an AI player that dies and wakes at its home bed, up on the ground, leaves that bed where it is.
     *
     * Technical: F-25c6k8 (b), Home above: a guard.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "wakeAtHomeBed", tickLimit = 1600)
    public void wokenAtItsHomeBedItLeavesTheBedStanding(TestContext context) {
        leavesStanding(context, "Homer", Place.HOME);
    }

    /**
     * In plain terms: an AI player that wakes in a person's house, at the bed it was let sleep in, leaves that bed where it is.
     *
     * Technical: F-25c6k8 (b), House above: a guard.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "wakeInHouse", tickLimit = 1600)
    public void wokenInAPersonsHouseItLeavesTheBedStanding(TestContext context) {
        leavesStanding(context, "Guest", Place.HOUSE);
    }

    /**
     * In plain terms: an AI player that wakes at a bed in a room dug below ground, not one it put there, leaves it where it is.
     *
     * Technical: F-25c6k8 (b), Dugout above: a guard.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "wakeInDugout", tickLimit = 1600)
    public void wokenInADugOutBaseItLeavesTheBedStanding(TestContext context) {
        leavesStanding(context, "Digger", Place.DUGOUT);
    }

    private enum Place { HOME, HOUSE, DUGOUT }

    private static void leavesStanding(TestContext context, String name, Place place) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1400);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 4, 40));
        BlockPos low = o.add(-10, -4, -10), high = o.add(10, 6, 10);
        int[] ticks = new int[1];
        ServerPlayerEntity[] dead = new ServerPlayerEntity[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, low, high);
                    for (BlockPos cell : BlockPos.iterate(low, high)) world.setBlockState(cell, (cell.getY() < o.getY() ? Blocks.STONE : Blocks.AIR).getDefaultState());
                    if (place == Place.DUGOUT) {
                        for (BlockPos cell : BlockPos.iterate(low, high)) world.setBlockState(cell, Blocks.STONE.getDefaultState());
                        for (BlockPos cell : BlockPos.iterate(o.add(-2, 0, -2), o.add(3, 2, 3))) world.setBlockState(cell, Blocks.AIR.getDefaultState());
                    }
                    if (place == Place.HOUSE) {
                        for (BlockPos cell : BlockPos.iterate(o.add(-3, 0, -3), o.add(4, 5, 4))) {
                            boolean wall = cell.getX() == o.getX() - 3 || cell.getX() == o.getX() + 4 || cell.getZ() == o.getZ() - 3 || cell.getZ() == o.getZ() + 4;
                            if (wall || cell.getY() == o.getY() + 5) world.setBlockState(cell, Blocks.OAK_PLANKS.getDefaultState());
                        }
                    }
                    var foot = Blocks.WHITE_BED.getDefaultState().with(BedBlock.FACING, Direction.SOUTH);
                    world.setBlockState(o, foot.with(BedBlock.PART, BedPart.FOOT), net.minecraft.block.Block.NOTIFY_LISTENERS);
                    world.setBlockState(o.south(), foot.with(BedBlock.PART, BedPart.HEAD), net.minecraft.block.Block.NOTIFY_LISTENERS);
                    var player = f.player();
                    bare(player);
                    player.setSpawnPoint(world.getRegistryKey(), o.south(), 0, true, false);
                    world.setTimeOfDay(1_000);
                    put(player, o.east(2));
                    playing(context, f);
                })
                .createAndAdd(() -> {
                    dead[0] = f.player();
                    dead[0].kill();
                })
                .createAndAdd(() -> {
                    var fresh = f.player();
                    context.assertTrue(fresh != null && fresh != dead[0] && fresh.isAlive(), "Respawned");
                    context.assertTrue(fresh.getBlockPos().getSquaredDistance(o) <= 4 * 4, "Woken at its home bed: " + fresh.getBlockPos().subtract(o).toShortString());
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1_000);
                    if (bed(context, low, high) == null) ticks[0] = Integer.MIN_VALUE / 2; // Taken up once is failed for good.
                    context.assertTrue(++ticks[0] > WAKE, ticks[0] < 0 ? "Its home bed taken up" : "Watching its home bed");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
