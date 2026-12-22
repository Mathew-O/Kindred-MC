package dev.kindred.fabric;

import dev.kindred.core.factions.FactionSettings;
import dev.kindred.core.market.MarketLedger;
import dev.kindred.core.market.Pricing;
import dev.kindred.core.record.WorldEvent;
import dev.kindred.persistence.SqliteCompanionStore;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potions;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: GameTests of the market: a person sells the whole of their iron and cobblestone at once, the items and
 * the coins moving together and the price falling for the next seller; a person who leaves in the middle of a sale
 * keeps their items and their coins; and an item the market cannot value (a potion without a price, a full shulker box,
 * a command block) is refused with its reason and nothing moves.
 *
 * Technical: M-06g's native fixtures, through the market's own counter ({@link MarketDesk}); the commands are thin
 * wrappers on it. The Record is read back from the file after the stop for the sale's events.
 */
public final class NativeMarketGameTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "marketSellAll", tickLimit = 600)
    public void aSellAllSettlesAtomicallyAndMovesThePrice(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, false, 580);
        var server = context.getWorld().getServer();
        ServerPlayerEntity[] cleo = new ServerPlayerEntity[1];
        long[] before = new long[3];
        List<String> replies = new ArrayList<>();
        @SuppressWarnings("unchecked") CompletableFuture<List<WorldEvent>>[] read = new CompletableFuture[1];
        FixtureGround.whenDone(context, () -> { if (cleo[0] != null && server.getPlayerManager().getPlayer(cleo[0].getUuid()) != null) server.getPlayerManager().remove(cleo[0]); });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    f.runtime.factionsWorldForTest(FactionSettings.DEFAULTS);
                    cleo[0] = MockPlayers.survival(context, "Cleo", new BlockPos(2, 2, 2));
                    f.runtime.factionsTickForTest();
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.projected().coins().of(cleo[0].getUuid()) == 50_000, "500 coins to start");
                    var inv = cleo[0].getInventory();
                    inv.setStack(0, new ItemStack(Items.IRON_INGOT, 64));
                    inv.setStack(1, new ItemStack(Items.COBBLESTONE, 64));
                    inv.setStack(2, new ItemStack(Items.COBBLESTONE, 64));
                    before[0] = Pricing.sellPrice(f.runtime.market().pricing().price(f.runtime.market().book(), "minecraft:iron_ingot", System.currentTimeMillis()).orElseThrow().mid());
                    var estimate = f.runtime.market().estimate(cleo[0], allSlots(cleo[0]));
                    before[1] = estimate.cents();
                    context.assertTrue(estimate.quotes().size() == 2 && estimate.refused().isEmpty(), "Two kinds quoted: " + estimate.quotes().keySet());
                    f.runtime.market().sell(cleo[0], allSlots(cleo[0]), "minecraft:overworld", replies::add);
                })
                .createAndAdd(() -> {
                    context.assertTrue(replies.size() == 1 && replies.getFirst().startsWith("Sold for "), "Settled: " + replies);
                    context.assertTrue(f.runtime.recordWritten(), "Written");
                    var inv = cleo[0].getInventory();
                    context.assertTrue(inv.count(Items.IRON_INGOT) == 0 && inv.count(Items.COBBLESTONE) == 0, "The items taken");
                    long coins = f.runtime.projected().coins().of(cleo[0].getUuid());
                    context.assertTrue(coins == 50_000 + before[1], "Paid exactly the estimate: " + coins + " against " + (50_000 + before[1]));
                    long after = Pricing.sellPrice(f.runtime.market().pricing().price(f.runtime.market().book(), "minecraft:iron_ingot", System.currentTimeMillis()).orElseThrow().mid());
                    context.assertTrue(after < before[0], "The next ingot pays less: " + after + " < " + before[0]);
                    before[2] = coins;
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Stopped"))
                .createAndAdd(() -> read[0] = SqliteCompanionStore.open(f.directory.resolve("companions.sqlite"), 128).thenCompose(store ->
                        store.allWorldEvents(Set.of(MarketDesk.INTENT, MarketDesk.CANCEL, MarketLedger.SALE, "coins")).thenCompose(events -> store.closeAsync().thenApply(i -> events))))
                .createAndAdd(() -> {
                    context.assertTrue(read[0].isDone() && !read[0].isCompletedExceptionally(), "Record read");
                    // Cleo's own events: other tests' players on the same server get their starting coins in the same Record.
                    var hers = read[0].join().stream().filter(e -> cleo[0].getUuid().equals(e.actor())).toList();
                    var kinds = hers.stream().map(WorldEvent::kind).toList();
                    context.assertTrue(kinds.equals(List.of("coins", MarketDesk.INTENT, MarketLedger.SALE, "coins", MarketLedger.SALE, "coins")),
                            "The start, the intent, then each kind's sale with its coins: " + kinds);
                    var sales = read[0].join().stream().filter(e -> e.kind().equals(MarketLedger.SALE)).toList();
                    context.assertTrue(sales.size() == 2 && sales.stream().allMatch(e -> !e.get("intent", "").isEmpty()), "Two sales, each carrying its intent");
                })
                .completeIfSuccessful();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "marketDisconnect", tickLimit = 600)
    public void aDisconnectMidSaleLeavesBothSidesWhole(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, false, 580);
        var server = context.getWorld().getServer();
        ServerPlayerEntity[] cleo = new ServerPlayerEntity[1];
        List<String> replies = new ArrayList<>();
        long[] estimate = new long[1];
        boolean[] settledFirst = new boolean[1];
        FixtureGround.whenDone(context, () -> { if (cleo[0] != null && server.getPlayerManager().getPlayer(cleo[0].getUuid()) != null) server.getPlayerManager().remove(cleo[0]); });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    f.runtime.factionsWorldForTest(FactionSettings.DEFAULTS);
                    cleo[0] = MockPlayers.survival(context, "Cleo", new BlockPos(2, 2, 2));
                    f.runtime.factionsTickForTest();
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.projected().coins().of(cleo[0].getUuid()) == 50_000, "500 coins to start");
                    cleo[0].getInventory().setStack(0, new ItemStack(Items.IRON_INGOT, 64));
                    cleo[0].getInventory().selectedSlot = 0;
                    estimate[0] = f.runtime.market().estimate(cleo[0], List.of(0)).cents();
                    f.runtime.market().sell(cleo[0], List.of(0), "minecraft:overworld", replies::add);
                    // The intent's write can already be done when its callback is attached, and the sale then settles at
                    // once, inside sell, before anyone could leave: whole the other way (sold, paid exactly). Otherwise
                    // the seller is gone before the intent is written: the sale must not happen, and nothing may move.
                    // Settled is told from the seller's stacks, never from a reply: a sale settled inside sell takes the
                    // ingots at once and says "Sold" only once the seller's file is written, a tick or more later
                    // (M-06g3; "Cancelled: [Sold for 306.68 coins]", #599's run 50680833995).
                    settledFirst[0] = cleo[0].getInventory().count(Items.IRON_INGOT) == 0;
                    server.getPlayerManager().remove(cleo[0]);
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.recordWritten(), "Written");
                    long coins = f.runtime.projected().coins().of(cleo[0].getUuid());
                    if (settledFirst[0]) {
                        context.assertTrue(replies.size() == 1 && replies.getFirst().startsWith("Sold for "), "Settled before the disconnect: " + replies);
                        context.assertTrue(cleo[0].getInventory().count(Items.IRON_INGOT) == 0, "The ingots taken");
                        context.assertTrue(coins == 50_000 + estimate[0], "Paid exactly the estimate: " + coins);
                    } else {
                        context.assertTrue(replies.size() == 1 && replies.getFirst().startsWith("Sale cancelled (the seller left)"), "Cancelled: " + replies);
                        context.assertTrue(cleo[0].getInventory().count(Items.IRON_INGOT) == 64, "The 64 ingots still the seller's");
                        context.assertTrue(coins == 50_000, "No coins paid");
                        context.assertTrue(f.runtime.market().book().states().isEmpty(), "The market untouched");
                    }
                })
                .completeIfSuccessful();
    }

    /**
     * In plain terms: a sale whose coins cannot be written after its seller has left is held for an operator to
     * reconcile, and the seller is told so when it is next on, never that its items are back.
     *
     * Technical, STAGED (M-06g4): the failure is forced. Cleo sells 64 iron ingots. The desk's fixture seam fails the sale's coin record, after the
     * seller's file is written without the ingots, and logs Cleo out just before (the seam's {@code first}). Asserted:
     * the reply is the held one; the Record holds one {@code market.uncertain} for the sale, carrying the 64 ingots and the
     * estimate, and no cancel and no sale for it; no coins paid. Cleo joins again (the same id, its file read back): it
     * holds no ingots (they are in the uncertain record, not back and not made again), and it is told once that the
     * sale is held for reconciliation.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "marketHeld", tickLimit = 600)
    public void aSaleWhoseCoinsCannotBeWrittenAfterItsSellerLeftIsHeldForReconciliation(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, false, 580);
        var server = context.getWorld().getServer();
        UUID id = UUID.randomUUID();
        ServerPlayerEntity[] cleo = new ServerPlayerEntity[2];
        List<String> replies = new ArrayList<>(), toldFirst = new ArrayList<>(), toldAgain = new ArrayList<>();
        long[] estimate = new long[1];
        java.util.concurrent.CompletableFuture<?>[] record = new java.util.concurrent.CompletableFuture<?>[1];
        FixtureGround.whenDone(context, () -> { if (server.getPlayerManager().getPlayer(id) != null) server.getPlayerManager().remove(server.getPlayerManager().getPlayer(id)); });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    f.runtime.factionsWorldForTest(FactionSettings.DEFAULTS);
                    cleo[0] = MockPlayers.survival(context, "Cleo", new BlockPos(2, 2, 2), id, toldFirst);
                    f.runtime.factionsTickForTest();
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.projected().coins().of(id) == 50_000, "500 coins to start");
                    cleo[0].getInventory().setStack(0, new ItemStack(Items.IRON_INGOT, 64));
                    cleo[0].getInventory().selectedSlot = 0;
                    estimate[0] = f.runtime.market().estimate(cleo[0], List.of(0)).cents();
                    f.runtime.market().failNextCoinsForTest(() -> server.getPlayerManager().remove(cleo[0]));
                    f.runtime.market().sell(cleo[0], List.of(0), "minecraft:overworld", replies::add);
                })
                .createAndAdd(() -> {
                    context.assertTrue(replies.equals(List.of("The sale is held for reconciliation; it is on the record and in the server log for an operator")), "Held, not \"the items are back\": " + replies);
                    context.assertTrue(server.getPlayerManager().getPlayer(id) == null, "Cleo gone before its coins");
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.recordWritten(), "Written");
                    record[0] = f.runtime.worldEventsForTest(java.util.Set.of(MarketDesk.UNCERTAIN, MarketDesk.CANCEL, dev.kindred.core.market.MarketLedger.SALE));
                })
                .createAndAdd(() -> {
                    context.assertTrue(record[0].isDone(), "Read");
                    @SuppressWarnings("unchecked")
                    var events = (List<dev.kindred.core.record.WorldEvent>) record[0].join();
                    var held = events.stream().filter(e -> e.kind().equals(MarketDesk.UNCERTAIN) && id.equals(e.actor())).toList();
                    context.assertTrue(held.size() == 1, "One uncertain record for the sale: " + events);
                    String intent = held.getFirst().subject(), items = held.getFirst().get("items", "");
                    context.assertTrue(items.contains("minecraft:iron_ingot") && items.contains("64"), "The 64 ingots in it: " + items);
                    context.assertTrue(held.getFirst().get("cents", "").equals(String.valueOf(estimate[0])), "Its coins the estimate: " + held.getFirst());
                    context.assertTrue(events.stream().noneMatch(e -> e.kind().equals(MarketDesk.CANCEL) && e.subject().equals(intent)), "No cancel for it: " + events);
                    context.assertTrue(events.stream().noneMatch(e -> e.kind().equals(dev.kindred.core.market.MarketLedger.SALE) && e.get("intent", "").equals(intent)), "No sale for it: " + events);
                    context.assertTrue(f.runtime.projected().coins().of(id) == 50_000, "No coins paid");
                })
                .createAndAdd(() -> {
                    cleo[1] = MockPlayers.survival(context, "Cleo", new BlockPos(2, 2, 2), id, toldAgain);
                    f.runtime.playerJoined(cleo[1]);
                    f.runtime.playerJoined(cleo[1]);
                })
                .createAndAdd(() -> {
                    context.assertTrue(cleo[1].getInventory().count(Items.IRON_INGOT) == 0, "Back with no ingots: not returned, not made again");
                    var held = toldAgain.stream().filter(l -> l.startsWith("Your sale could not be finished")).toList();
                    context.assertTrue(held.size() == 1 && held.getFirst().contains("held for an operator to reconcile") && !held.getFirst().contains("items are back"),
                            "Told once, on its return, that the sale is held: " + toldAgain);
                    context.assertTrue(f.runtime.projected().coins().of(id) == 50_000, "Still no coins paid");
                })
                .completeIfSuccessful();
    }

    /**
     * In plain terms: a seller told of a sale held for reconciliation is told even when the server restarted before it
     * came back, and told once, not again after a later restart.
     *
     * Technical, STAGED (M-06g4a): as {@link #aSaleWhoseCoinsCannotBeWrittenAfterItsSellerLeftIsHeldForReconciliation},
     * the sale's coin record failed by the desk's fixture seam with Cleo logged out just before. Then the runtime is
     * stopped and a new one started on the same directory, before Cleo joins again. Asserted: on that join, and a second
     * join, Cleo is told once that the sale is held; after a second restart and a third join, not told again.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "marketHeldRestart", tickLimit = 900)
    public void aSellerIsToldOfASaleHeldForReconciliationAfterARestart(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, false, 880);
        var server = context.getWorld().getServer();
        UUID id = UUID.randomUUID();
        ServerPlayerEntity[] cleo = new ServerPlayerEntity[3];
        List<String> replies = new ArrayList<>(), toldFirst = new ArrayList<>(), toldAgain = new ArrayList<>(), toldLast = new ArrayList<>();
        java.util.concurrent.CompletableFuture<?>[] record = new java.util.concurrent.CompletableFuture<?>[1];
        FixtureGround.whenDone(context, () -> { if (server.getPlayerManager().getPlayer(id) != null) server.getPlayerManager().remove(server.getPlayerManager().getPlayer(id)); });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    f.runtime.factionsWorldForTest(FactionSettings.DEFAULTS);
                    cleo[0] = MockPlayers.survival(context, "Cleo", new BlockPos(2, 2, 2), id, toldFirst);
                    f.runtime.factionsTickForTest();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.projected().coins().of(id) == 50_000, "500 coins to start"))
                .createAndAdd(() -> {
                    cleo[0].getInventory().setStack(0, new ItemStack(Items.IRON_INGOT, 64));
                    cleo[0].getInventory().selectedSlot = 0;
                    f.runtime.market().failNextCoinsForTest(() -> server.getPlayerManager().remove(cleo[0]));
                    f.runtime.market().sell(cleo[0], List.of(0), "minecraft:overworld", replies::add);
                })
                .createAndAdd(() -> context.assertTrue(replies.equals(List.of("The sale is held for reconciliation; it is on the record and in the server log for an operator")), "Held: " + replies))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.recordWritten(), "Written");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Stopped"))
                .createAndAdd(() -> { f.runtime = new PlayerRuntime(server, f.directory, NativePlayerSaves::read, writer -> writer); f.runtime.start(); })
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Restarted"))
                .createAndAdd(() -> {
                    f.runtime.factionsWorldForTest(FactionSettings.DEFAULTS);
                    cleo[1] = MockPlayers.survival(context, "Cleo", new BlockPos(2, 2, 2), id, toldAgain);
                    f.runtime.playerJoined(cleo[1]);
                    f.runtime.playerJoined(cleo[1]);
                })
                .createAndAdd(() -> {
                    var held = toldAgain.stream().filter(l -> l.startsWith("Your sale could not be finished")).toList();
                    context.assertTrue(held.size() == 1 && held.getFirst().contains("held for an operator to reconcile"),
                            "Told once, on its return after the restart, that the sale is held: " + toldAgain);
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.recordWritten(), "Its telling written");
                    server.getPlayerManager().remove(cleo[1]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Stopped again"))
                .createAndAdd(() -> { f.runtime = new PlayerRuntime(server, f.directory, NativePlayerSaves::read, writer -> writer); f.runtime.start(); })
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Restarted again"))
                .createAndAdd(() -> {
                    f.runtime.factionsWorldForTest(FactionSettings.DEFAULTS);
                    cleo[2] = MockPlayers.survival(context, "Cleo", new BlockPos(2, 2, 2), id, toldLast);
                    f.runtime.playerJoined(cleo[2]);
                })
                .createAndAdd(() -> {
                    context.assertTrue(toldLast.stream().noneMatch(l -> l.startsWith("Your sale could not be finished")), "Not told again after a second restart: " + toldLast);
                    record[0] = f.runtime.worldEventsForTest(java.util.Set.of(MarketDesk.UNCERTAIN, MarketDesk.CANCEL, MarketDesk.TOLD, dev.kindred.core.market.MarketLedger.SALE));
                })
                .createAndAdd(() -> {
                    // Only told, never settled or replayed: still held, in reconciliation, after both restarts.
                    context.assertTrue(record[0].isDone(), "Read");
                    @SuppressWarnings("unchecked")
                    var events = (List<dev.kindred.core.record.WorldEvent>) record[0].join();
                    var held = events.stream().filter(e -> e.kind().equals(MarketDesk.UNCERTAIN) && id.equals(e.actor())).toList();
                    context.assertTrue(held.size() == 1, "Still one uncertain record for the sale: " + events);
                    String intent = held.getFirst().subject();
                    context.assertTrue(events.stream().filter(e -> e.kind().equals(MarketDesk.TOLD) && e.subject().equals(intent)).count() == 1, "Told once, on the record: " + events);
                    context.assertTrue(events.stream().noneMatch(e -> e.kind().equals(MarketDesk.CANCEL) && e.subject().equals(intent)), "No cancel: " + events);
                    context.assertTrue(events.stream().noneMatch(e -> e.kind().equals(dev.kindred.core.market.MarketLedger.SALE) && e.get("intent", "").equals(intent)), "No sale: " + events);
                    context.assertTrue(f.runtime.projected().coins().of(id) == 50_000, "No coins paid");
                    context.assertTrue(cleo[2].getInventory().count(Items.IRON_INGOT) == 0, "No ingots back or made again");
                    f.runtime.stop();
                })
                .completeIfSuccessful();
    }

    /**
     * In plain terms: a world from before this change, holding a sale held for reconciliation with no mark to tell its
     * seller, still starts, and its seller is not told (nothing it was not told before).
     *
     * Technical (M-06g4a): an unmarked {@code market.uncertain} is written as before this change (the desk's
     * {@code uncertain} without {@code tellOnReturn}, as a file that could not be written still writes it). After a
     * restart the runtime is ready, and Cleo joining is told nothing of it; the record is still there, unchanged.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "marketHeldOld", tickLimit = 600)
    public void aWorldWithAnUnmarkedHeldSaleStillStartsAndToldNothing(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, false, 580);
        var server = context.getWorld().getServer();
        UUID id = UUID.randomUUID();
        ServerPlayerEntity[] cleo = new ServerPlayerEntity[1];
        List<String> told = new ArrayList<>();
        java.util.concurrent.CompletableFuture<?>[] record = new java.util.concurrent.CompletableFuture<?>[1];
        FixtureGround.whenDone(context, () -> { if (server.getPlayerManager().getPlayer(id) != null) server.getPlayerManager().remove(server.getPlayerManager().getPlayer(id)); });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    f.runtime.factionsWorldForTest(FactionSettings.DEFAULTS);
                    f.runtime.market().uncertain(id, "old-intent-1", "minecraft:overworld", "the seller's file could not be written",
                            List.of(new ItemStack(Items.IRON_INGOT, 64)), 30_668);
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.recordWritten(), "Written");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Stopped"))
                .createAndAdd(() -> { f.runtime = new PlayerRuntime(server, f.directory, NativePlayerSaves::read, writer -> writer); f.runtime.start(); })
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Restarted on a world with an unmarked held sale"))
                .createAndAdd(() -> {
                    f.runtime.factionsWorldForTest(FactionSettings.DEFAULTS);
                    cleo[0] = MockPlayers.survival(context, "Cleo", new BlockPos(2, 2, 2), id, told);
                    f.runtime.playerJoined(cleo[0]);
                })
                .createAndAdd(() -> {
                    context.assertTrue(told.stream().noneMatch(l -> l.startsWith("Your sale could not be finished")), "Told nothing of an unmarked held sale: " + told);
                    record[0] = f.runtime.worldEventsForTest(java.util.Set.of(MarketDesk.UNCERTAIN, MarketDesk.TOLD));
                })
                .createAndAdd(() -> {
                    context.assertTrue(record[0].isDone(), "Read");
                    @SuppressWarnings("unchecked")
                    var events = (List<dev.kindred.core.record.WorldEvent>) record[0].join();
                    context.assertTrue(events.stream().filter(e -> e.kind().equals(MarketDesk.UNCERTAIN) && "old-intent-1".equals(e.subject())).count() == 1, "The record kept: " + events);
                    context.assertTrue(events.stream().noneMatch(e -> e.kind().equals(MarketDesk.TOLD)), "No told written: " + events);
                    f.runtime.stop();
                })
                .completeIfSuccessful();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "marketPending", tickLimit = 400)
    public void anItemTheMarketCannotValueIsRefusedWithItsReason(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, false, 380);
        var server = context.getWorld().getServer();
        ServerPlayerEntity[] cleo = new ServerPlayerEntity[1];
        List<String> replies = new ArrayList<>();
        FixtureGround.whenDone(context, () -> { if (cleo[0] != null && server.getPlayerManager().getPlayer(cleo[0].getUuid()) != null) server.getPlayerManager().remove(cleo[0]); });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    f.runtime.factionsWorldForTest(FactionSettings.DEFAULTS);
                    cleo[0] = MockPlayers.survival(context, "Cleo", new BlockPos(2, 2, 2));
                    var potion = new ItemStack(Items.POTION);
                    potion.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(Potions.SWIFTNESS));
                    var shulker = new ItemStack(Items.SHULKER_BOX);
                    shulker.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(List.of(new ItemStack(Items.DIAMOND, 3))));
                    var inv = cleo[0].getInventory();
                    inv.setStack(0, potion);
                    inv.setStack(1, shulker);
                    inv.setStack(2, new ItemStack(Items.COMMAND_BLOCK));
                    var named = new ItemStack(Items.DIAMOND);
                    named.set(DataComponentTypes.CUSTOM_NAME, net.minecraft.text.Text.literal("Priceless"));
                    inv.setStack(3, named);
                    inv.setStack(4, new ItemStack(Items.DIAMOND));
                    var estimate = f.runtime.market().estimate(cleo[0], List.of(0, 1, 2, 3, 4));
                    context.assertTrue(estimate.refused().get(0).equals("Valuation pending: minecraft:potion#minecraft:swiftness has no price yet"), "The potion: " + estimate.refused().get(0));
                    context.assertTrue(estimate.refused().get(1).equals("A container with things in it: empty it first"), "The shulker: " + estimate.refused().get(1));
                    context.assertTrue(estimate.refused().get(2).equals("Never paid for: an admin-only item"), "The command block: " + estimate.refused().get(2));
                    context.assertTrue(estimate.quotes().keySet().equals(Set.of("minecraft:diamond")) && estimate.quotes().get("minecraft:diamond").count() == 2,
                            "A renamed diamond is a diamond: " + estimate.quotes().keySet());
                    f.runtime.market().sell(cleo[0], List.of(0), "minecraft:overworld", replies::add);
                })
                .createAndAdd(() -> {
                    context.assertTrue(replies.equals(List.of("Refused: Valuation pending: minecraft:potion#minecraft:swiftness has no price yet")), "Told why: " + replies);
                    context.assertTrue(cleo[0].getInventory().getStack(0).isOf(Items.POTION), "The potion kept");
                    context.assertTrue(f.runtime.projected().coins().of(cleo[0].getUuid()) == 0, "Nothing paid (no start coins asked for in this fixture)");
                })
                .completeIfSuccessful();
    }

    /**
     * The two-phase save (M-06g): the seller's file is written off the server thread and is already without the sold
     * ingots when the coins are paid; a second request while the first is under way is held; once it is settled the
     * hold is gone, and a purchase's items are in the file by the time its receipt is written.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "marketSaveFirst", tickLimit = 600)
    public void theSellersFileIsWrittenBeforeTheCoinsAndFurtherTradesWait(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, false, 580);
        var server = context.getWorld().getServer();
        ServerPlayerEntity[] cleo = new ServerPlayerEntity[1];
        List<String> replies = new ArrayList<>();
        List<String> held = new ArrayList<>();
        String[] bought = new String[1];
        FixtureGround.whenDone(context, () -> { if (cleo[0] != null && server.getPlayerManager().getPlayer(cleo[0].getUuid()) != null) server.getPlayerManager().remove(cleo[0]); });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    f.runtime.factionsWorldForTest(FactionSettings.DEFAULTS);
                    cleo[0] = MockPlayers.survival(context, "Cleo", new BlockPos(2, 2, 2));
                    f.runtime.factionsTickForTest();
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.projected().coins().of(cleo[0].getUuid()) == 50_000, "500 coins to start");
                    cleo[0].getInventory().setStack(0, new ItemStack(Items.IRON_INGOT, 16));
                    cleo[0].getInventory().setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                    f.runtime.market().sell(cleo[0], List.of(0), "minecraft:overworld", replies::add);
                    f.runtime.market().sell(cleo[0], List.of(1), "minecraft:overworld", held::add);
                    String buy = f.runtime.market().buy(cleo[0], "minecraft:cobblestone", 1, "minecraft:overworld", held::add);
                    context.assertTrue(held.equals(List.of(MarketDesk.HELD)) && MarketDesk.HELD.equals(buy), "Both further trades held: " + held + ", " + buy);
                })
                .createAndAdd(() -> {
                    context.assertTrue(replies.size() == 1 && replies.getFirst().startsWith("Sold for "), "Settled: " + replies);
                    var saved = playerFile(server, cleo[0]);
                    context.assertTrue(!saved.contains("minecraft:iron_ingot") && saved.contains("minecraft:cobblestone"),
                            "The file written without the ingots, the cobblestone still in it");
                    context.assertTrue(!f.runtime.market().holds().held(cleo[0].getUuid()), "The hold released");
                    bought[0] = f.runtime.market().buy(cleo[0], "minecraft:iron_ingot", 2, "minecraft:overworld", replies::add);
                    context.assertTrue(bought[0] == null, "The purchase taken: " + bought[0]);
                })
                .createAndAdd(() -> {
                    context.assertTrue(replies.size() == 2 && replies.get(1).startsWith("Bought 2 minecraft:iron_ingot"), "Bought: " + replies);
                    context.assertTrue(f.runtime.recordWritten(), "Written");
                    context.assertTrue(playerFile(server, cleo[0]).contains("minecraft:iron_ingot"), "The bought ingots in the file");
                    context.assertTrue(cleo[0].getInventory().count(Items.IRON_INGOT) == 2, "Two ingots held");
                })
                .completeIfSuccessful();
    }

    /** The player's file as it is on disk, as text. */
    private static String playerFile(net.minecraft.server.MinecraftServer server, ServerPlayerEntity player) {
        var file = server.getSavePath(net.minecraft.util.WorldSavePath.PLAYERDATA).resolve(player.getUuidAsString() + ".dat");
        try {
            return net.minecraft.nbt.NbtIo.readCompressed(file, net.minecraft.nbt.NbtSizeTracker.ofUnlimitedBytes()).toString();
        } catch (java.io.IOException unreadable) {
            throw new net.minecraft.test.GameTestException("The player's file unreadable: " + unreadable);
        }
    }

    private static List<Integer> allSlots(ServerPlayerEntity player) {
        var slots = new ArrayList<Integer>();
        for (int i = 0; i < player.getInventory().main.size(); i++) slots.add(i);
        return slots;
    }
}
