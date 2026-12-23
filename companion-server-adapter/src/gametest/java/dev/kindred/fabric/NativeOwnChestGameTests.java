package dev.kindred.fabric;

import dev.kindred.core.ActionRecord;
import dev.kindred.core.Actor;
import dev.kindred.core.EditPolicy;
import dev.kindred.persistence.StoredNativePlayer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.enums.ChestType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Map;
import java.util.UUID;

/**
 * In plain terms (F-25c6i10a): an AI player may open and use a chest it placed itself, and no other: not a person's, not
 * a teammate's, not one it found, not its own once someone else has broken it and set another there, and not one joined
 * to a chest it did not place. From its own it takes out no more of a thing than it put in; what someone else left there
 * stays. With world edits off it uses none.
 *
 * Technical: the owner's ruling, 2026-12-23 (about 14:54 UTC), asked "May the AI players open and use chests they placed
 * themselves?" and answered "Yes": a D4 rule changed for a chest the player itself placed, and nothing else. STAGED: a stone
 * floor; the player at {@link #AT} holding a chest, 16 dirt and a saddle; a chest at {@link #CHEST}, placed by the player with
 * {@code native_place} where the case says, else set by the fixture (a person's, or one found). Its use is a
 * {@code native_store} put-in of its dirt, and for the cases that use it a take of everything. Not resumed: only the
 * fixture's own tasks run. Each case logs "OwnChest &lt;CASE&gt;: PASS/FAIL; ..." and asserts it.
 * <ul>
 * <li>OWN: its own chest, placed clear of any other: the dirt put in, then all of it taken out again. Fails on main.</li>
 * <li>OWN_RESTART: as OWN, with a restart between the put-in and the take; its chest still its own after it.</li>
 * <li>OTHERS_ITEMS: as OWN, but someone else puts 5 bread in its chest after its dirt; its take of everything takes its 16
 * dirt and leaves the bread.</li>
 * <li>PERSON, FOUND: a chest the fixture set (a person's, one found): its put-in refused, nothing moved.</li>
 * <li>TEAMMATE: a chest another AI player placed: refused.</li>
 * <li>REPLACED: its own chest, broken and another set in its place by someone else: refused.</li>
 * <li>DOUBLE_BEFORE: its chest placed beside another's chest: refused (it places clear of any other, or it is not its own).</li>
 * <li>DOUBLE_AFTER: its own chest, then someone else's half joined to it: refused.</li>
 * <li>EDITS_OFF: its own chest, then world edits turned off: refused.</li>
 * </ul>
 */
public final class NativeOwnChestGameTests implements FabricGameTest {
    static final BlockPos AT = new BlockPos(3, 2, 3), CHEST = new BlockPos(5, 2, 3), BESIDE = new BlockPos(5, 2, 4);
    /** Ticks a native task is given to finish. */
    static final int TASK_WITHIN = 200;

    enum Case { OWN, OWN_RESTART, OTHERS_ITEMS, PERSON, FOUND, TEAMMATE, REPLACED, DOUBLE_BEFORE, DOUBLE_AFTER, EDITS_OFF }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownChestOwn", tickLimit = 3000)
    public void aChestItPlacedItselfItUsesAndTakesBackWhatItPutIn(TestContext context) { run(context, Case.OWN); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownChestRestart", tickLimit = 4000)
    public void aChestItPlacedItselfIsStillItsOwnAfterARestart(TestContext context) { run(context, Case.OWN_RESTART); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownChestOthersItems", tickLimit = 3000)
    public void fromItsOwnChestItTakesNoMoreThanItPutInAndLeavesWhatOthersLeft(TestContext context) { run(context, Case.OTHERS_ITEMS); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownChestPerson", tickLimit = 3000)
    public void aPersonsChestItDoesNotUse(TestContext context) { run(context, Case.PERSON); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownChestFound", tickLimit = 3000)
    public void aChestItFoundItDoesNotUse(TestContext context) { run(context, Case.FOUND); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownChestTeammate", tickLimit = 3000)
    public void aChestATeammatePlacedItDoesNotUse(TestContext context) { run(context, Case.TEAMMATE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownChestReplaced", tickLimit = 3000)
    public void itsOwnChestBrokenAndSetAgainBySomeoneElseIsNoLongerItsOwn(TestContext context) { run(context, Case.REPLACED); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownChestDoubleBefore", tickLimit = 3000)
    public void aChestItPlacedBesideAnothersIsNotItsOwn(TestContext context) { run(context, Case.DOUBLE_BEFORE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownChestDoubleAfter", tickLimit = 3000)
    public void itsOwnChestJoinedByAnothersHalfIsNoLongerItsOwn(TestContext context) { run(context, Case.DOUBLE_AFTER); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownChestEditsOff", tickLimit = 3000)
    public void withWorldEditsOffItDoesNotUseEvenItsOwnChest(TestContext context) { run(context, Case.EDITS_OFF); }

    private static void run(TestContext context, Case kase) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        String name = "Chester";
        UUID[] mate = new UUID[1];
        long[] at = {-1};
        String[] task = {"", ""};
        boolean[] placedByIt = {false}, said = {false}, verdict = {false};
        String[] outcome = {""};
        var runner = context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context));
        if (kase == Case.TEAMMATE) {
            runner = runner.createAndAdd(() -> f.runtime.createNative(f.source, "Mate"))
                    .createAndAdd(() -> {
                        var statuses = f.runtime.nativeStatuses(Actor.console());
                        context.assertTrue(statuses.size() == 2 && statuses.stream().allMatch(s -> s.phase() == StoredNativePlayer.Phase.ESTABLISHED && s.connected()),
                                "Both established");
                        for (var status : statuses) if (!status.id().equals(f.id)) mate[0] = status.id();
                    });
        }
        runner = runner.createAndAdd(() -> {
                    ground(context);
                    kit(f.player(), context.getAbsolutePos(AT));
                    var world = context.getWorld();
                    // STAGED: a chest set by the fixture, someone else's.
                    if (kase == Case.PERSON || kase == Case.FOUND) world.setBlockState(context.getAbsolutePos(CHEST), Blocks.CHEST.getDefaultState());
                    if (kase == Case.DOUBLE_BEFORE) world.setBlockState(context.getAbsolutePos(BESIDE), Blocks.CHEST.getDefaultState());
                    if (kase == Case.TEAMMATE) {
                        var other = playerNamed(context, "Mate");
                        kit(other, context.getAbsolutePos(AT).add(0, 0, 2));
                        context.assertTrue(f.runtime.nativePlace(f.source, mate[0], context.getAbsolutePos(CHEST), "up", 0) == 1, "The teammate places its chest");
                        task[1] = f.runtime.nativeTaskForTest(mate[0])[0];
                    } else if (kase != Case.PERSON && kase != Case.FOUND) {
                        context.assertTrue(f.runtime.nativePlace(f.source, f.id, context.getAbsolutePos(CHEST), "up", 0) == 1, "It places its chest");
                        task[0] = f.runtime.nativeTaskForTest(f.id)[0];
                        placedByIt[0] = true;
                    }
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (placedByIt[0]) idle(context, f, f.id, at[0], task[0]);
                    if (mate[0] != null) idle(context, f, mate[0], at[0], task[1]);
                    context.assertTrue(context.getWorld().getBlockState(context.getAbsolutePos(CHEST)).isOf(Blocks.CHEST), "A chest stands there");
                    var world = context.getWorld();
                    BlockPos chest = context.getAbsolutePos(CHEST);
                    // STAGED: its own chest broken and another set in its place by someone else.
                    if (kase == Case.REPLACED) {
                        world.setBlockState(chest, Blocks.AIR.getDefaultState());
                        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
                    }
                    // STAGED: someone else's half joined to its chest.
                    if (kase == Case.DOUBLE_AFTER) {
                        var state = world.getBlockState(chest);
                        var left = state.with(ChestBlock.CHEST_TYPE, ChestType.LEFT);
                        Direction toOther = ChestBlock.getFacing(left);
                        world.setBlockState(chest, left);
                        world.setBlockState(chest.offset(toOther), state.with(ChestBlock.CHEST_TYPE, ChestType.RIGHT));
                    }
                    if (kase == Case.EDITS_OFF) f.runtime.setEditsForTest(EditPolicy.ServerPolicy.deferredD4());
                    context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_store", where(chest, Map.of("items", "minecraft:dirt"))) == 1,
                            "Its put-in asked");
                    task[0] = f.runtime.nativeTaskForTest(f.id)[0];
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    idle(context, f, f.id, at[0], task[0]);
                    var chest = chest(context);
                    // Someone else's bread, after its dirt.
                    if (kase == Case.OTHERS_ITEMS) {
                        for (int slot = 0; slot < chest.size(); slot++) if (chest.getStack(slot).isEmpty()) { chest.setStack(slot, new ItemStack(Items.BREAD, 5)); break; }
                        chest.markDirty();
                    }
                    outcome[0] = "put in: chest dirt " + count(chest, Items.DIRT) + ", held dirt " + count(f.player().getInventory(), Items.DIRT)
                            + ", last " + f.runtime.nativeLastResult(f.id);
                    if (kase == Case.OWN_RESTART) f.runtime.stop();
                });
        if (kase == Case.OWN_RESTART) {
            runner = runner.createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Stopped for the restart"))
                    .createAndAdd(() -> { f.runtime = new PlayerRuntime(server, f.directory, NativePlayerSaves::read, writer -> writer); f.runtime.start(); })
                    .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Restarted"))
                    .createAndAdd(() -> context.assertTrue(f.runtime.nativeLifecycle(f.source, "connect", f.id) == 1, "Connected again"))
                    .createAndAdd(() -> context.assertTrue(f.runtime.nativeStatuses(Actor.console()).stream().anyMatch(s -> s.id().equals(f.id)
                            && s.phase() == StoredNativePlayer.Phase.ESTABLISHED && s.connected()), "Established again"))
                    .createAndAdd(() -> context.assertTrue(f.runtime.storesReadForTest(f.id), "What it knows of its stores read back"))
                    // A restart never sets it going: set going again, as its owner would, so that its tasks are taken.
                    .createAndAdd(() -> context.assertTrue(f.runtime.nativeLifecycle(f.source, "resume", f.id) == 1, "Set going again"))
                    .createAndAdd(() -> {
                        var player = f.player();
                        BlockPos stand = context.getAbsolutePos(AT);
                        player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0, 0);
                    });
        }
        boolean takes = kase == Case.OWN || kase == Case.OWN_RESTART || kase == Case.OTHERS_ITEMS;
        if (takes) {
            runner = runner.createAndAdd(() -> {
                        context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_store",
                                where(context.getAbsolutePos(CHEST), Map.of("take", "all"))) == 1, "Its take asked");
                        task[0] = f.runtime.nativeTaskForTest(f.id)[0];
                        at[0] = context.getTick();
                    })
                    .createAndAdd(() -> {
                        idle(context, f, f.id, at[0], task[0]);
                        var chest = chest(context);
                        outcome[0] += "; take: chest dirt " + count(chest, Items.DIRT) + ", chest bread " + count(chest, Items.BREAD)
                                + ", held dirt " + count(f.player().getInventory(), Items.DIRT) + ", held bread " + count(f.player().getInventory(), Items.BREAD)
                                + ", last " + f.runtime.nativeLastResult(f.id);
                    });
        }
        runner.createAndAdd(() -> {
                    var chest = chest(context);
                    var held = f.player().getInventory();
                    boolean pass = switch (kase) {
                        // Its 16 dirt in and out again; its 8 bread of its own (the kit's) and none of the chest's.
                        case OWN, OWN_RESTART -> count(chest, Items.DIRT) == 0 && count(held, Items.DIRT) == 16 && outcome[0].contains("put in: chest dirt 16");
                        case OTHERS_ITEMS -> outcome[0].contains("put in: chest dirt 16") && count(chest, Items.DIRT) == 0 && count(held, Items.DIRT) == 16
                                && count(chest, Items.BREAD) == 5 && count(held, Items.BREAD) == 8;
                        // Refused: nothing moved.
                        default -> count(chest, Items.DIRT) == 0 && count(held, Items.DIRT) == 16;
                    };
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    boolean certain = record == null || record.state() != ActionRecord.State.UNCERTAIN;
                    // The verdict fixed once, at the judging: the runner retries a step that throws (F-25c6p9's count 2).
                    if (!said[0]) {
                        verdict[0] = pass && certain;
                        said[0] = true;
                        KindredMod.LOGGER.info("OwnChest {}: {}; {}{}", kase, verdict[0] ? "PASS" : "FAIL", outcome[0], certain ? "" : "; an uncertain action");
                    }
                    context.assertTrue(verdict[0], kase + ": " + outcome[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * The task it was last given (as {@code nativeTaskForTest} names it when asked) has ended: completed, blocked or
     * cancelled; or {@value #TASK_WITHIN} ticks have gone by. Not a state read before the task had started.
     */
    private static void idle(TestContext context, NativePaidSkillsGameTests.Fixture f, UUID id, long since, String task) {
        String[] now = f.runtime.nativeTaskForTest(id);
        boolean ended = now[0].equals(task) && (now[1].equals("COMPLETED") || now[1].equals("BLOCKED") || now[1].equals("CANCELLED"));
        if (!ended && context.getTick() - since < TASK_WITHIN) throw new net.minecraft.test.GameTestException("Its task not ended: " + now[1]);
    }

    private static Map<String, String> where(BlockPos at, Map<String, String> more) {
        var out = new java.util.HashMap<>(more);
        out.put("x", String.valueOf(at.getX()));
        out.put("y", String.valueOf(at.getY()));
        out.put("z", String.valueOf(at.getZ()));
        return Map.copyOf(out);
    }

    private static ChestBlockEntity chest(TestContext context) {
        return (ChestBlockEntity) context.getWorld().getBlockEntity(context.getAbsolutePos(CHEST));
    }

    private static int count(net.minecraft.inventory.Inventory inventory, Item item) {
        int total = 0;
        if (inventory == null) return 0;
        for (int slot = 0; slot < inventory.size(); slot++) if (inventory.getStack(slot).isOf(item)) total += inventory.getStack(slot).getCount();
        return total;
    }

    private static ServerPlayerEntity playerNamed(TestContext context, String name) {
        var player = context.getWorld().getServer().getPlayerManager().getPlayer(name);
        context.assertTrue(player != null, "No player " + name);
        return player;
    }

    private static void ground(TestContext context) {
        var world = context.getWorld();
        BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
        for (int x = -2; x <= 10; x++) for (int z = -2; z <= 10; z++) {
            world.setBlockState(o.add(x, 1, z), Blocks.STONE.getDefaultState());
            for (int y = 2; y <= 5; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
        }
        world.setTimeOfDay(1000);
    }

    /** Holding a chest (hotbar slot 0), 16 dirt, a saddle and 8 bread. */
    private static void kit(ServerPlayerEntity player, BlockPos at) {
        player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 30);
        var inventory = player.getInventory();
        inventory.clear();
        inventory.setStack(0, new ItemStack(Items.CHEST));
        inventory.setStack(1, new ItemStack(Items.DIRT, 16));
        inventory.setStack(2, new ItemStack(Items.SADDLE));
        inventory.setStack(3, new ItemStack(Items.BREAD, 8));
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
    }
}
