package dev.kindred.fabric;

import dev.kindred.core.ActionRecord;
import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * A fault in one player's turn, on a real server, stops that player's action, not the server, and its items and its
 * world are as they were or as the action left them, never both, never twice (F-31m).
 */
public final class NativeTurnFaultGameTests implements FabricGameTest {

    /**
     * In plain terms: a bug that throws while an AI player is putting down a block costs that player its action, nothing
     * more: the block is either in the world or still in its pack, it is never put down twice, and the game does not say
     * the block went down unless it did.
     *
     * Technical: F-31m. STAGED: a native player with one crafting table in slot 0 and a stone floor; the catch round its
     * turn armed as on a real server ({@link PlayerRuntime#armTurnCatchForFixtures}); a place of the table accepted, and a
     * fault thrown in its turn at the point each case names (before or after its skill's step, this turn or the next, or
     * just after the step that ends it, before its outcome is read).
     * Passes if exactly one fault is caught, the table is in the world or in the pack (one in all, counted again 40 ticks
     * later), the action's record is VERIFIED only if the table is down and no record or activity claims it if not, and
     * the player is held for reconciliation only on an UNCERTAIN record.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "turnFault", tickLimit = 600)
    public void aFaultBeforeThePlaceStepThisTurn(TestContext context) { place(context, 0, false); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "turnFault", tickLimit = 600)
    public void aFaultAfterThePlaceStepThisTurn(TestContext context) { place(context, 0, true); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "turnFault", tickLimit = 600)
    public void aFaultBeforeThePlaceStepNextTurn(TestContext context) { place(context, 1, false); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "turnFault", tickLimit = 600)
    public void aFaultAfterThePlaceStepNextTurn(TestContext context) { place(context, 1, true); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "turnFault", tickLimit = 600)
    public void aFaultAfterThePlaceStepThatEndsIt(TestContext context) { place(context, ENDS, true); }

    /**
     * In plain terms: the same for a craft: one log is either one log or four planks, never both, never eight.
     *
     * Technical: F-31m. STAGED: one oak log in slot 0; the catch armed; a craft of oak planks accepted, and a fault thrown
     * as for the place. Passes if exactly one fault is caught, logs + planks / 4 is one (counted again 40 ticks later),
     * the record is VERIFIED only if the planks are there, and the player is held only on an UNCERTAIN record.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "turnFault", tickLimit = 600)
    public void aFaultBeforeTheCraftStepThisTurn(TestContext context) { craft(context, 0, false); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "turnFault", tickLimit = 600)
    public void aFaultAfterTheCraftStepThisTurn(TestContext context) { craft(context, 0, true); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "turnFault", tickLimit = 600)
    public void aFaultBeforeTheCraftStepNextTurn(TestContext context) { craft(context, 1, false); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "turnFault", tickLimit = 600)
    public void aFaultAfterTheCraftStepNextTurn(TestContext context) { craft(context, 1, true); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "turnFault", tickLimit = 600)
    public void aFaultAfterTheCraftStepThatEndsIt(TestContext context) { craft(context, ENDS, true); }

    /** The fault thrown just after the step that ends the skill, before its outcome is read. */
    private static final int ENDS = -1;

    private static boolean stage(NativePaidSkillsGameTests.Fixture f, int turns, boolean afterStep) {
        return turns == ENDS ? f.runtime.faultWhenItEndsForFixtures(f.id) : f.runtime.faultInTurnForFixtures(f.id, turns, afterStep);
    }

    /**
     * In plain terms: in a game test, as in an evaluation game, nothing is caught: the same fault goes up and the test
     * goes red, so no test passes over a bug.
     *
     * Technical: F-31m. STAGED: a native player, not armed; a fault staged for its next turn and the turn run through
     * {@link NativePlayerBody#turnForFixtures}. Passes if the staged fault comes out of the turn, uncaught and uncounted.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "turnFault", tickLimit = 300)
    public void unarmedAsInAGameTestTheFaultGoesUp(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context);
        String[][] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Unarmed"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> kept(context, verdict, 0, () -> {
                    if (PlayerRuntime.turnCatchArmed()) return "Armed in a game test";
                    if (!f.runtime.faultInTurnForFixtures(f.id, 0, false)) return "Fault not staged";
                    RuntimeException out = null;
                    try {
                        f.runtime.nativeBodyForTest(f.id).turnForFixtures();
                    } catch (RuntimeException fault) {
                        out = fault;
                    }
                    if (out == null || !String.valueOf(out.getMessage()).contains("F-31m staged fault")) return "The staged fault did not go up: " + out;
                    return f.runtime.turnFaultsForFixtures(f.id) == -1 ? null : "A fault was counted: " + f.runtime.turnFaultsForFixtures(f.id);
                }))
                .createAndAdd(f.runtime::stop)
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * In plain terms: a player whose turn keeps failing, five times in a minute, is taken out of the game with all it
     * carries in its save, and stays out until an operator connects it again; then it has every item it had, to the
     * item, and plays on.
     *
     * Technical: F-31m. STAGED: a native player with a known pack (an iron pickaxe worn by use, 7 bread, 20 cobblestone,
     * a shield in the offhand, iron boots), armed; a fault thrown at the start of each of its next 5 turns. Passes if its
     * body leaves the game, its store phase stays ESTABLISHED and it is not held for reconciliation, its status names
     * F-31m, it is still out 100 ticks later, and after an operator's connect and resume it has the same item in every slot
     * (components and all) and finishes a next task.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "turnFault", tickLimit = 900)
    public void fiveFaultsInAMinuteTakeThePlayerOutUntilAnOperatorConnectsIt(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context);
        String[][] verdict = {null, null, null};
        java.util.List<ItemStack> pack = new java.util.ArrayList<>();
        long[] out = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "FaultFive"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.getInventory().clear();
                    ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
                    pick.setDamage(37);
                    player.getInventory().setStack(0, pick);
                    player.getInventory().setStack(1, new ItemStack(Items.BREAD, 7));
                    player.getInventory().setStack(5, new ItemStack(Items.COBBLESTONE, 20));
                    player.getInventory().offHand.set(0, new ItemStack(Items.SHIELD));
                    player.equipStack(net.minecraft.entity.EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    for (int slot = 0; slot < player.getInventory().size(); slot++) pack.add(player.getInventory().getStack(slot).copy());
                    context.assertTrue(f.runtime.armTurnCatchForFixtures(f.id), "Armed");
                    context.assertTrue(f.runtime.faultEachTurnForFixtures(f.id, dev.kindred.core.TurnFaults.LIMIT), "Faults staged");
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player() == null, "Not yet out of the game");
                    out[0] = context.getWorld().getTime();
                })
                .createAndAdd(() -> kept(context, verdict, 0, () -> {
                    var status = f.runtime.nativeStatuses(Actor.console()).getFirst();
                    KindredMod.LOGGER.info("F-31m fixture: five faults: phase {}, connected {}, held {}, status: {}", status.phase(), status.connected(),
                            f.runtime.reconciliationBlockedForFixtures(f.id), status.explanation());
                    if (status.phase() != dev.kindred.persistence.StoredNativePlayer.Phase.ESTABLISHED) return "Phase " + status.phase();
                    if (status.connected()) return "Still connected";
                    if (f.runtime.reconciliationBlockedForFixtures(f.id)) return "Held for reconciliation: " + status.explanation();
                    return status.explanation().contains("F-31m") ? null : "Its status does not say why: " + status.explanation();
                }))
                .createAndAdd(() -> context.assertTrue(context.getWorld().getTime() - out[0] >= 100, "Waiting out of the game"))
                .createAndAdd(() -> kept(context, verdict, 1, () -> {
                    if (f.player() != null) return "Came back by itself";
                    return f.runtime.nativeLifecycle(f.source, "connect", f.id) == 1 ? null : "Connect refused: " + f.runtime.nativeStatuses(Actor.console()).getFirst().explanation();
                }))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Not yet connected"))
                .createAndAdd(() -> kept(context, verdict, 2, () -> {
                    var player = f.player();
                    for (int slot = 0; slot < player.getInventory().size(); slot++) {
                        if (!ItemStack.areEqual(pack.get(slot), player.getInventory().getStack(slot))) {
                            return "Slot " + slot + ": " + pack.get(slot) + " before, " + player.getInventory().getStack(slot) + " after";
                        }
                    }
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    return f.runtime.nativeSkill(f.source, f.id, "native_wait", 1) == 1 ? null : "A next task refused: " + f.runtime.nativeLastResult(f.id);
                }))
                .createAndAdd(() -> {
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    context.assertTrue(activity.phase().equals("IDLE") && String.valueOf(activity.work()).startsWith("Completed native_wait"),
                            "The next task not done: " + activity.phase() + " " + activity.work());
                })
                .createAndAdd(f.runtime::stop)
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static void place(TestContext context, int turns, boolean afterStep) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] target = {null};
        ServerPlayerEntity[] body = {null};
        long[] at = {-1};
        String[][] verdict = {null, null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready with enabled edits"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "FaultPlacer"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = body[0] = f.player();
                    context.assertTrue(player.isOnGround(), "Standing");
                    BlockPos feet = player.getBlockPos();
                    BlockPos support = feet.add(2, -1, 0);
                    target[0] = support.up();
                    context.getWorld().setBlockState(support, Blocks.STONE.getDefaultState());
                    context.getWorld().setBlockState(target[0], Blocks.AIR.getDefaultState());
                    context.getWorld().setBlockState(target[0].up(), Blocks.AIR.getDefaultState());
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.CRAFTING_TABLE, 1));
                    f.runtime.nativePatch(f.source, f.id, feet.add(-4, -2, -4), feet.add(4, 3, 4), "minecraft:stone");
                })
                .createAndAdd(() -> context.assertTrue(!f.runtime.nativeSetupStatus(Actor.console(), f.id).pending(), "Scope acknowledged"))
                .createAndAdd(() -> {
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    context.assertTrue(f.runtime.armTurnCatchForFixtures(f.id), "Armed");
                    context.assertTrue(f.runtime.nativePlace(f.source, f.id, target[0], "up", 0) == 1, "Place accepted: " + f.runtime.nativeLastResult(f.id));
                    context.assertTrue(stage(f, turns, afterStep), "Fault staged");
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.turnFaultsForFixtures(f.id) >= 1, "No fault caught yet");
                    at[0] = context.getWorld().getTime();
                })
                .createAndAdd(() -> context.assertTrue(context.getWorld().getTime() - at[0] >= 40, "Settling"))
                .createAndAdd(() -> kept(context, verdict, 0, () -> settled(f, body[0], "place",
                        () -> context.getWorld().getBlockState(target[0]).isOf(Blocks.CRAFTING_TABLE) ? 1 : 0,
                        () -> body[0].getInventory().count(Items.CRAFTING_TABLE), turns, afterStep)))
                .createAndAdd(() -> context.assertTrue(context.getWorld().getTime() - at[0] >= 80, "Watching for a replay"))
                .createAndAdd(() -> kept(context, verdict, 1, () -> {
                    int down = context.getWorld().getBlockState(target[0]).isOf(Blocks.CRAFTING_TABLE) ? 1 : 0;
                    if (down + body[0].getInventory().count(Items.CRAFTING_TABLE) != 1) return "Not one table 80 ticks on";
                    return f.runtime.turnFaultsForFixtures(f.id) == 1 ? null : "Faults caught: " + f.runtime.turnFaultsForFixtures(f.id);
                }))
                .createAndAdd(f.runtime::stop)
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static void craft(TestContext context, int turns, boolean afterStep) {
        var f = new NativePaidSkillsGameTests.Fixture(context);
        ServerPlayerEntity[] body = {null};
        long[] at = {-1};
        String[][] verdict = {null, null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "FaultCrafter"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = body[0] = f.player();
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.OAK_LOG, 1));
                    context.assertTrue(f.runtime.armTurnCatchForFixtures(f.id), "Armed");
                    context.assertTrue(f.runtime.nativeCraft(f.source, f.id, "oak_planks") == 1, "Craft accepted: " + f.runtime.nativeLastResult(f.id));
                    context.assertTrue(stage(f, turns, afterStep), "Fault staged");
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.turnFaultsForFixtures(f.id) >= 1, "No fault caught yet");
                    at[0] = context.getWorld().getTime();
                })
                .createAndAdd(() -> context.assertTrue(context.getWorld().getTime() - at[0] >= 40, "Settling"))
                .createAndAdd(() -> kept(context, verdict, 0, () -> {
                    int planks = body[0].getInventory().count(Items.OAK_PLANKS);
                    if (planks % 4 != 0) return "Planks not in fours: " + planks;
                    return settled(f, body[0], "craft", () -> planks / 4, () -> body[0].getInventory().count(Items.OAK_LOG), turns, afterStep);
                }))
                .createAndAdd(() -> context.assertTrue(context.getWorld().getTime() - at[0] >= 80, "Watching for a replay"))
                .createAndAdd(() -> kept(context, verdict, 1, () -> {
                    int planks = body[0].getInventory().count(Items.OAK_PLANKS);
                    if (planks % 4 != 0 || planks / 4 + body[0].getInventory().count(Items.OAK_LOG) != 1) return "Not one log's worth 80 ticks on: planks " + planks;
                    return f.runtime.turnFaultsForFixtures(f.id) == 1 ? null : "Faults caught: " + f.runtime.turnFaultsForFixtures(f.id);
                }))
                .createAndAdd(f.runtime::stop)
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * A check judged once, at the first try of its step, and that verdict repeated at every try after (F-22c181): a state
     * that is wrong at first and right later fails, not passes.
     */
    private static void kept(TestContext context, String[][] verdict, int which, java.util.function.Supplier<String> check) {
        if (verdict[which] == null) {
            String failure = check.get();
            verdict[which] = new String[] {failure};
        }
        String failure = verdict[which][0];
        context.assertTrue(failure == null, String.valueOf(failure));
    }

    /**
     * One of a kind in all, done or not; its record and activity claim it only if done; held only on an uncertain record.
     * Null if so, else what is wrong.
     */
    private static String settled(NativePaidSkillsGameTests.Fixture f, ServerPlayerEntity body, String what,
                                java.util.function.IntSupplier done, java.util.function.IntSupplier left, int turns, boolean afterStep) {
        int made = done.getAsInt(), still = left.getAsInt();
        var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
        ActionRecord.State state = record == null ? null : record.state();
        var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
        boolean held = f.runtime.reconciliationBlockedForFixtures(f.id);
        KindredMod.LOGGER.info("F-31m fixture: {} with a fault {} its step {}: done {}, left {}, record {}, activity {} {}, held {}, faults {}",
                what, afterStep ? "after" : "before", turns == ENDS ? "that ends it" : turns == 0 ? "this turn" : "next turn", made, still, state, activity.phase(),
                activity.work(), held, f.runtime.turnFaultsForFixtures(f.id));
        if (made + still != 1) return "Not one in all: done " + made + ", left " + still;
        if (f.runtime.turnFaultsForFixtures(f.id) != 1) return "Faults caught: " + f.runtime.turnFaultsForFixtures(f.id);
        if (made == 0 && state == ActionRecord.State.VERIFIED) return "Record VERIFIED with nothing done";
        if (made == 0 && String.valueOf(activity.work()).startsWith("Completed native_" + what)) return "Claimed done: " + activity.work();
        if (made == 1 && (state == ActionRecord.State.FAILED || state == ActionRecord.State.CANCELLED)) return "Record " + state + " with it done";
        if (held && state != ActionRecord.State.UNCERTAIN) return "Held for reconciliation on a " + state + " record";
        if (!held && (!body.isAlive() || body.isRemoved())) return "The body was taken out of play unheld";
        return null;
    }
}
