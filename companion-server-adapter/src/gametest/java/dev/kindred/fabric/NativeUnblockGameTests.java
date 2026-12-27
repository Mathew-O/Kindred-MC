package dev.kindred.fabric;

import dev.kindred.core.ActionRecord;
import dev.kindred.core.Actor;
import dev.kindred.persistence.StoredNativePlayer;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.WorldSavePath;

/**
 * An AI player blocked while the server ran is brought back by an operator's {@code settle}, once nothing about it is
 * unclear any more; where something still is, it stays blocked and says what (F-31n).
 */
public final class NativeUnblockGameTests implements FabricGameTest {

    /** How each case is staged. */
    private enum Case {
        /** An action's outcome write fails while the server runs; the operator settles it as done. Lifted. */
        UNCERTAIN_LIVE,
        /** Blocked with no action left to settle, as a passing fault blocks it. Lifted. */
        NO_ROW,
        /** As NO_ROW, its save then carrying another receipt than the one recorded. Stays blocked. */
        RECEIPT_DIFFERS,
        /** As NO_ROW, its save then in another dimension than its record. Stays blocked. */
        DIMENSION_DIFFERS,
        /** As UNCERTAIN_LIVE, the operator not yet choosing: an action left to settle. Stays blocked. */
        ROW_LEFT,
        /** An action's outcome written UNCERTAIN while the server runs, settled and lifted with no stop and start. Lifted. */
        UNCERTAIN_NOW
    }

    /**
     * In plain terms: a player stopped for good because one of its actions could not be written while the server ran comes
     * back once an operator settles that action, holding exactly what it held.
     *
     * Technical: F-31n, the lead's play. STAGED: a craft of oak planks whose outcome write fails while the server runs
     * ("Native action outcome requires reconciliation": the store's phase BLOCKED); the server's runtime stopped and
     * started; {@code settle} (not plain: no rule for a craft) and {@code settle done}. Passes if the block is lifted,
     * {@code connect} is accepted, the player holds exactly what it held when it was blocked, and it finishes a next task.
     * On main the connect is refused: "Reconcile incomplete native state first".
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "unblockLive", tickLimit = 2400)
    public void aPlayerBlockedByAnUncertainActionWhileTheServerRanComesBackOnceSettled(TestContext context) {
        run(context, Case.UNCERTAIN_LIVE);
    }

    /**
     * In plain terms: a player stopped for good by a fault that left nothing to settle comes back when an operator asks,
     * once its save is checked and agrees with its record.
     *
     * Technical: F-31n. STAGED: a native player blocked through {@code nativeFailure} with no ledger row (as a passing
     * fault blocks it); stop, start; {@code settle}. Passes as UNCERTAIN_LIVE. On main {@code settle} answers "has no
     * action to settle" and the connect is refused.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "unblockNoRow", tickLimit = 2400)
    public void aPlayerBlockedWithNothingLeftToSettleComesBackWhenItsSaveAgrees(TestContext context) {
        run(context, Case.NO_ROW);
    }

    /** Guard: its save carries another receipt than the one recorded; {@code settle} leaves it blocked and connect refused. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "unblockReceipt", tickLimit = 2400)
    public void aSaveWithAnotherReceiptStaysBlocked(TestContext context) {
        run(context, Case.RECEIPT_DIFFERS);
    }

    /** Guard: its save is in another dimension than its record (F-31l's case); it stays blocked and connect refused. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "unblockDimension", tickLimit = 2400)
    public void aSaveInAnotherDimensionThanItsRecordStaysBlocked(TestContext context) {
        run(context, Case.DIMENSION_DIFFERS);
    }

    /**
     * In plain terms: the same, with no restart: an operator settles it on the running server and it plays on at once.
     *
     * Technical: F-31n, the lead's case. STAGED: the craft's outcome written UNCERTAIN while the server runs (as a live
     * uncertain outcome is: "Durable native action requires reconciliation", the store's phase BLOCKED); no stop or
     * start; {@code settle} (not plain), {@code settle done}. Passes as UNCERTAIN_LIVE. On main {@code settle} answers that
     * it has no action to settle (the ledger read at the start was clear) and the connect is refused.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "unblockNow", tickLimit = 2400)
    public void aPlayerBlockedByAnUncertainActionIsSettledAndBackWithNoRestart(TestContext context) {
        run(context, Case.UNCERTAIN_NOW);
    }

    /** Guard: an action still left to settle; it stays blocked and connect refused. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "unblockRowLeft", tickLimit = 2400)
    public void anActionStillLeftToSettleStaysBlocked(TestContext context) {
        run(context, Case.ROW_LEFT);
    }

    private void run(TestContext context, Case staged) {
        boolean now = staged == Case.UNCERTAIN_NOW;
        boolean live = staged == Case.UNCERTAIN_LIVE || staged == Case.ROW_LEFT || now;
        boolean lifted = staged == Case.UNCERTAIN_LIVE || staged == Case.NO_ROW || now;
        boolean[] failed = {false};
        ActionRecord[] dispatched = {null};
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> new dev.kindred.core.ActionAdmission.Writer() {
            @Override public CompletableFuture<ActionRecord> prepare(ActionRecord intent) { return writer.prepare(intent); }
            @Override public CompletableFuture<ActionRecord> transition(ActionRecord next, long expectedRevision) {
                if ("native_craft".equals(next.kind()) && next.state() == ActionRecord.State.DISPATCHED) dispatched[0] = next;
                // UNCERTAIN_NOW: the craft's outcome written uncertain, once, as a live uncertain outcome is.
                if (now && "native_craft".equals(next.kind()) && next.state().terminal() && !failed[0] && dispatched[0] != null) {
                    failed[0] = true;
                    return writer.transition(dispatched[0].uncertain("F-31n staged: the outcome uncertain"), expectedRevision);
                }
                // The craft's outcome write fails, once, while the server runs.
                if (live && !now && "native_craft".equals(next.kind()) && next.state().terminal() && !failed[0]) {
                    failed[0] = true;
                    return CompletableFuture.failedFuture(new IllegalStateException("F-31n staged: the outcome's write failed"));
                }
                return writer.transition(next, expectedRevision);
            }
        }, false);
        var server = context.getWorld().getServer();
        String[] before = {null};
        ServerPlayerEntity[] body = {null};
        String[][] verdict = {null, null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Unblock"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = body[0] = f.player();
                    player.getInventory().clear();
                    var pick = new ItemStack(Items.STONE_PICKAXE);
                    pick.setDamage(9);
                    player.getInventory().setStack(0, new ItemStack(Items.OAK_LOG, 2));
                    player.getInventory().setStack(1, new ItemStack(Items.BREAD, 3));
                    player.getInventory().setStack(2, pick);
                    if (live) context.assertTrue(f.runtime.nativeCraft(f.source, f.id, "oak_planks") == 1, "Craft accepted");
                    else context.assertTrue(f.runtime.blockForFixtures(f.id, "Staged: a passing fault (F-31n)"), "Blocked");
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.reconciliationBlockedForFixtures(f.id) && f.player() == null, "Not yet blocked and out"))
                .createAndAdd(() -> {
                    // What it held as it was taken out, saved with its body.
                    before[0] = InventoryEvidence.capture(body[0].getInventory()).description();
                    if (!now) f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(now || f.runtime.shutdownComplete(), "Stopped"))
                .createAndAdd(() -> {
                    if (now) return; // UNCERTAIN_NOW: no stop and start.
                    if (staged == Case.RECEIPT_DIFFERS || staged == Case.DIMENSION_DIFFERS) {
                        Path save = server.getSavePath(WorldSavePath.PLAYERDATA).resolve(f.nativeId + ".dat");
                        try {
                            var nbt = NbtIo.readCompressed(save, NbtSizeTracker.ofUnlimitedBytes());
                            if (staged == Case.RECEIPT_DIFFERS) nbt.putUuid("KindredNativeSaveReceipt", UUID.randomUUID());
                            else nbt.putString("Dimension", "minecraft:the_nether");
                            NbtIo.writeCompressed(nbt, save);
                        } catch (java.io.IOException e) {
                            throw new IllegalStateException(e);
                        }
                    }
                    f.runtime = new PlayerRuntime(server, f.directory, NativePlayerSaves::read, writer -> writer);
                    f.runtime.start();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Restarted"))
                .createAndAdd(() -> {
                    var status = f.runtime.nativeStatuses(Actor.console()).getFirst();
                    KindredMod.LOGGER.info("F-31n fixture {}: after start: phase {}, ledger clear {}: {}", staged, status.phase(),
                            f.runtime.ledgerClearForTest(f.id), status.explanation());
                    context.assertTrue(status.phase() == StoredNativePlayer.Phase.BLOCKED, "Not blocked after the start: " + status.phase());
                    int settle = f.runtime.settleNative(f.source, f.id, null);
                    KindredMod.LOGGER.info("F-31n fixture {}: settle returned {}", staged, settle);
                })
                .createAndAdd(() -> context.assertTrue(!f.runtime.settlingForTest(f.id), "Settling"))
                .createAndAdd(() -> {
                    if (staged == Case.UNCERTAIN_LIVE || now) {
                        int chose = f.runtime.settleNative(f.source, f.id, "done");
                        KindredMod.LOGGER.info("F-31n fixture {}: settle done returned {}", staged, chose);
                    }
                })
                .createAndAdd(() -> context.assertTrue(!f.runtime.settlingForTest(f.id), "Settling"))
                .createAndAdd(() -> kept(context, verdict, 0, () -> {
                    var status = f.runtime.nativeStatuses(Actor.console()).getFirst();
                    int connect = f.runtime.nativeLifecycle(f.source, "connect", f.id);
                    KindredMod.LOGGER.info("F-31n fixture {}: settled: phase {}, connect {}: {}", staged, status.phase(), connect, status.explanation());
                    if (lifted) {
                        if (status.phase() != StoredNativePlayer.Phase.ESTABLISHED) return "Still " + status.phase() + ": " + status.explanation();
                        return connect == 1 ? null : "Connect refused: " + status.explanation();
                    }
                    if (status.phase() != StoredNativePlayer.Phase.BLOCKED) return "Lifted with something unclear: " + status.phase();
                    return connect == 0 ? null : "Connect accepted while blocked";
                }))
                .createAndAdd(() -> {
                    if (lifted) context.assertTrue(f.player() != null && f.runtime.nativeStatuses(Actor.console()).getFirst().connected(), "Not yet connected");
                })
                .createAndAdd(() -> kept(context, verdict, 1, () -> {
                    if (!lifted) return f.player() == null ? null : "In the game while blocked";
                    String held = InventoryEvidence.capture(f.player().getInventory()).description();
                    return held.equals(before[0]) ? null : "Holds other than it held: " + held + " against " + before[0];
                }))
                // Resumed as an operator resumes it, once its connection has settled (tried again until it is).
                .createAndAdd(() -> {
                    if (lifted) context.assertTrue(f.runtime.nativeLifecycle(f.source, "resume", f.id) == 1, "Not yet resumed");
                })
                .createAndAdd(() -> {
                    if (lifted) context.assertTrue(f.runtime.nativeSkill(f.source, f.id, "native_wait", 1) == 1,
                            "A next task refused: " + f.runtime.nativeStatuses(Actor.console()).getFirst().explanation());
                })
                .createAndAdd(() -> {
                    if (!lifted) return;
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    context.assertTrue(activity.phase().equals("IDLE") && String.valueOf(activity.work()).startsWith("Completed native_wait"),
                            "The next task not done: " + activity.phase() + " " + activity.work());
                })
                .createAndAdd(() -> f.runtime.stop()) // the runtime of the moment, not the first one, stopped already
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** A check judged once, at the first try of its step, and that verdict repeated at every try after (F-22c181). */
    private static void kept(TestContext context, String[][] verdict, int which, java.util.function.Supplier<String> check) {
        if (verdict[which] == null) verdict[which] = new String[] {check.get()};
        context.assertTrue(verdict[which][0] == null, String.valueOf(verdict[which][0]));
    }
}
