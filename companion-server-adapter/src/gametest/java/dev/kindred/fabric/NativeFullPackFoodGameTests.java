package dev.kindred.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/**
 * In plain terms: a starving player with every slot of its pack taken stands on meat. It throws away a stack of something it has plenty of,
 * picks the meat up and eats. With nothing it may throw it leaves the meat and gets on (F-25c4bi2).
 *
 * 606 Kindred at tick 177,260 of e40c17, as its spell's recording kept it: the ground 33 by 17 by 33, its bag, its hunger (food 0, 6.7 health) and
 * its goal's memory. In the game "Pick up food" was done there every three or four ticks for 3,600 and nothing was picked up; it held four stacks of
 * netherrack. STAGED in five points: its arrows are wanted from the first tick; of what stood or lay about only the two mutton at its feet are there; its lit portal, out of the
 * recording's sight, stands in a corner over the trees; the hour is held; and the bag is changed where a case says so.
 */
public final class NativeFullPackFoodGameTests implements FabricGameTest {
    /** How long it is watched, and the most walks to the meat where it can't have it. */
    static final int WATCH = 600, WALKS = 3;

    private enum Bag { AS_RECORDED, WITH_LITTER, NOTHING_TO_THROW, A_SLOT_FREE }

    @GameTest(templateName = "kindred_gametest:full-pack-606", skyAccess = true, batchId = "fullPack", tickLimit = WATCH + 600)
    public void withItsPackFullItThrowsAStackItHasPlentyOfAndEats(TestContext context) { run(context, "Fullpack", Bag.AS_RECORDED); }

    /** A feather, an ink sac and a piece of rabbit hide lie with the meat, none of them held: the slot it makes can go to one of these first. */
    @GameTest(templateName = "kindred_gametest:full-pack-606", skyAccess = true, batchId = "fullPackLitter", tickLimit = WATCH + 600)
    public void withOtherThingsLyingByTheMeatItEatsToo(TestContext context) { run(context, "Litterpack", Bag.WITH_LITTER); }

    /** Its netherrack and clay are one each of six other things: only its 64 cobblestone could go in part, and that frees no slot. */
    @GameTest(templateName = "kindred_gametest:full-pack-606", skyAccess = true, batchId = "fullPackKept", tickLimit = WATCH + 600)
    public void withNothingItMayThrowItLeavesTheMeatAndGoesOn(TestContext context) { run(context, "Keptpack", Bag.NOTHING_TO_THROW); }

    @GameTest(templateName = "kindred_gametest:full-pack-606", skyAccess = true, batchId = "fullPackRoom", tickLimit = WATCH + 600)
    public void withASlotFreeItEatsAndThrowsNothing(TestContext context) { run(context, "Roompack", Bag.A_SLOT_FREE); }

    private static void run(TestContext context, String name, Bag bag) {
        JsonObject state = read("full-pack-606");
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 500, ReplayGameTests.edits(state));
        BlockPos box = context.getAbsolutePos(BlockPos.ORIGIN.up()).toImmutable();
        BlockPos stand = box.add(16, 8, 16);
        long hour = state.get("timeOfDay").getAsLong();
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_", "F-25c4bi2");
        long[] start = {0};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    long before = world.getTimeOfDay();
                    FixtureGround.whenDone(context, () -> world.setTimeOfDay(before));
                    world.setTimeOfDay(hour);
                    var player = f.player();
                    player.refreshPositionAndAngles(stand.getX() + 0.16, stand.getY(), stand.getZ() + 0.14, -87, 9);
                    player.setVelocity(Vec3d.ZERO);
                    ReplayGameTests.restore(player, state);
                    pack(player.getInventory(), bag);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(stand), "Where it stood: at "
                        + f.player().getBlockPos().subtract(box).toShortString()))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.valueOf(state.get("goal").getAsString())) == 1, "Goal accepted");
                    var dropped = f.runtime.campaignForTest(f.id).restoreMemory(state.getAsJsonObject("memory"), box, DeathReplays.WIDTH, DeathReplays.HEIGHT,
                            world.getServer().getTicks(), state.get("dimension").getAsString());
                    KindredMod.LOGGER.info("FULLPACK {} begins, {} of its memory dropped", name, dropped.size());
                    f.runtime.campaignForTest(f.id).portalSiteForTest(portal(world, box));
                    // STAGED: its arrows wanted, as in the game, where its trip's things to gather had long been named: here they are named a step after the first look at its pack.
                    f.runtime.campaignForTest(f.id).wanted(java.util.Set.of(Items.ARROW));
                    lay(world, box, new ItemStack(Items.MUTTON, 2));
                    if (bag == Bag.WITH_LITTER) for (Item each : new Item[] {Items.FEATHER, Items.INK_SAC, Items.RABBIT_HIDE}) lay(world, box, new ItemStack(each));
                    lines.clear();
                    start[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(hour);
                    var player = f.player();
                    long t = context.getTick() - start[0];
                    if (player == null || !player.isAlive()) throw new GameTestException("Not alive any more: " + String.join("; ", lines));
                    boolean fed = player.getHungerManager().getFoodLevel() > state.get("food").getAsInt();
                    boolean eats = bag != Bag.NOTHING_TO_THROW;
                    context.assertTrue(eats && fed || t > WATCH, "Watching: " + t);
                    long walks = lines.stream().filter(l -> l.contains("native_goto COMPLETED [Pick up food]")).count();
                    long thrown = lines.stream().filter(l -> l.contains("native_discard COMPLETED")).count();
                    long other = lines.stream().filter(l -> l.startsWith(name + " native_") && l.contains(" COMPLETED ") && !l.contains("[Pick up food]")).count();
                    String told = String.format(java.util.Locale.ROOT, "%d ticks; food %d; walks to the meat %d; stacks thrown %d; other steps done %d; %d off", t, player.getHungerManager().getFoodLevel(), walks,
                            thrown, other, Math.round(Math.sqrt(player.getBlockPos().getSquaredDistance(stand))));
                    String end = switch (bag) {
                        case AS_RECORDED, WITH_LITTER -> !fed ? "Not fed" : thrown == 0 ? "Nothing thrown: not what is staged here" : "";
                        case A_SLOT_FREE -> !fed ? "Not fed" : thrown > 0 ? "Something thrown with a slot free" : "";
                        case NOTHING_TO_THROW -> thrown > 0 ? "Something thrown" : walks > WALKS ? "To the meat again and again" : other == 0 ? "Nothing else done" : "";
                    };
                    KindredMod.LOGGER.info("Full-pack fixture ({}): {}; {}", name, end.isEmpty() ? "PASS" : "FAIL " + end, told);
                    verdict[0] = end.isEmpty() ? "" : GameTestMessages.cap(end + ": " + told + "; " + String.join("; ", lines.stream().limit(20).toList()));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(verdict[0].isEmpty(), verdict[0]))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Its portal, lit, on the wood's leaves in a corner of the box: in the game it stood out of the recording's sight, and its plan was past building one. */
    private static PortalRunCampaign.PortalSite portal(net.minecraft.server.world.ServerWorld world, BlockPos box) {
        BlockPos frame = box.add(3, 18, 3);
        for (int a = 0; a <= 3; a++) for (int up = 0; up <= 4; up++) {
            if (a == 0 || a == 3 || up == 0 || up == 4) world.setBlockState(frame.south(a).up(up), Blocks.OBSIDIAN.getDefaultState());
        }
        var lit = Blocks.NETHER_PORTAL.getDefaultState().with(NetherPortalBlock.AXIS, Direction.Axis.Z);
        for (int a = 1; a <= 2; a++) for (int up = 1; up <= 3; up++) world.setBlockState(frame.south(a).up(up), lit, Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        return new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1));
    }

    /** Laid where the mutton lay, at its feet, at rest and ready to be picked up. */
    private static void lay(net.minecraft.server.world.ServerWorld world, BlockPos box, ItemStack stack) {
        var drop = new ItemEntity(world, box.getX() + 15.62, box.getY() + 8.0, box.getZ() + 16.48, stack, 0, 0, 0);
        drop.setPickupDelay(0);
        world.spawnEntity(drop);
    }

    private static void pack(net.minecraft.entity.player.PlayerInventory held, Bag bag) {
        Item[] one = {Items.SADDLE, Items.NAME_TAG, Items.JUKEBOX, Items.LANTERN, Items.PAINTING, Items.LECTERN};
        int next = 0;
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = held.getStack(slot);
            if (bag == Bag.NOTHING_TO_THROW && (stack.isOf(Items.NETHERRACK) || stack.isOf(Items.CLAY_BALL))) held.setStack(slot, new ItemStack(one[next++]));
            if (bag == Bag.A_SLOT_FREE && stack.isOf(Items.WARPED_ROOTS)) held.setStack(slot, ItemStack.EMPTY);
        }
        if (held.getEmptySlot() >= 0 != (bag == Bag.A_SLOT_FREE)) throw new GameTestException("Its pack is not as staged: a slot free " + (held.getEmptySlot() >= 0));
    }

    private static JsonObject read(String scene) {
        var file = FabricLoader.getInstance().getModContainer("kindred_gametest").flatMap(mod -> mod.findPath("data/kindred_gametest/gametest/recorded/" + scene + ".json"))
                .orElseThrow(() -> new GameTestException("No recording for " + scene));
        try {
            return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new GameTestException("The recording does not read: " + unreadable);
        }
    }
}
