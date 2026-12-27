package dev.kindred.fabric;

import dev.kindred.core.ActionAdmission;
import dev.kindred.core.ActionLease;
import dev.kindred.core.ActionRecord;
import dev.kindred.core.Checkpoint;
import dev.kindred.core.ClaimRegistry;
import dev.kindred.core.EditPolicy;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * In plain terms: an AI player putting things away in a chest of its own, as a human does: opening it, moving
 * the chosen items in, and closing it. It can also empty a chest it no longer trusts into its inventory, or
 * just open it to look. Exactly what left one side arrives in the other, and it only uses its own chests: the
 * one an administrator assigned it, or one in a base it built.
 *
 * Technical: Puts things away in a store of its own (E-43), as a player does at its chest: opened with a use
 * click, every stack of the items it puts away shift-clicked in, and shut. Or, moving what is left of a store
 * it no longer trusts, every stack in it shift-clicked out into its inventory. Or, with nothing to put in or
 * take out, only opened and shut, to see what is in it. What it saw in the chest as it opened it is kept: its
 * look. Exactly what left one side arrives in the other, recorded in the durable ledger; nothing else of
 * either moves. Only its own stores: the storage its administrator assigned it, or a chest of a base it
 * built.
 */
final class NativeStoreAction extends NativeRecordedAction {
    private final NativePlayerBody body;
    private final Supplier<ActionLease> lease;
    private final UUID worldId;
    private final Supplier<EditPolicy.ServerPolicy> policy;
    private final ClaimRegistry claims;
    private final ActionAdmission.Writer writer;
    private final Consumer<Runnable> dispatch;
    private final BlockPos chestPos;
    /** The items it puts away, all of each; none when it takes everything out, or only looks. */
    private final Set<String> items;
    private final boolean takeOut;
    /** Whether the chest is still a store of its own. */
    private final BooleanSupplier own;
    /**
     * For a chest it placed itself (F-25c6i10a), the ledger on the chest's mark: what it may take out, read as the chest
     * opens, and kept in the same tick as items move. None for its other stores, from which it takes everything as before.
     */
    private final Ledger ledger;

    /**
     * The ledger of a chest it placed itself (F-25c6i10a), asked as the chest opens, in the same tick as whether it is still
     * its own: never chosen earlier, when the task was made.
     */
    interface Ledger {
        /**
         * By item, how many it may take out, fallen to what is in the chest now; or null if the chest is not, this moment,
         * one it placed itself (a store of its own by another rule: everything, as before).
         */
        Map<String, Integer> allowed();

        /** What moved, by item, verified: put in, or taken out. */
        void moved(Map<String, Integer> byItem, boolean takenOut);

        /** An uncertain end: on a take, what it picked comes off; on a put-in, nothing is added. */
        void uncertain(Map<String, Integer> picked, boolean takenOut);
    }

    /** The ledger as the chest opened, or null for a chest that was not one it placed itself; and what it picked to take. */
    private Map<String, Integer> ledgerAtOpen;
    private final Map<String, Integer> picked = new LinkedHashMap<>();

    private Map<String, Integer> seen = Map.of(), moved = Map.of();
    private ActionAdmission admission;
    private InventoryEvidence before;
    private ClaimRegistry.Grant claim;
    private Step result;
    private boolean halted, unknown, opened;
    private CompletableFuture<ActionRecord> flush;

    /** Putting the given items into the chest at the given spot, or taking everything out of it. */
    NativeStoreAction(NativePlayerBody body, Supplier<ActionLease> lease, UUID worldId, Supplier<EditPolicy.ServerPolicy> policy,
                      ClaimRegistry claims, ActionAdmission.Writer writer, Consumer<Runnable> dispatch, BlockPos chestPos,
                      Set<String> items, boolean takeOut, BooleanSupplier own) {
        this(body, lease, worldId, policy, claims, writer, dispatch, chestPos, items, takeOut, own, null);
    }

    /** As above, at a chest it placed itself, under its {@code ledger} (F-25c6i10a). */
    NativeStoreAction(NativePlayerBody body, Supplier<ActionLease> lease, UUID worldId, Supplier<EditPolicy.ServerPolicy> policy,
                      ClaimRegistry claims, ActionAdmission.Writer writer, Consumer<Runnable> dispatch, BlockPos chestPos,
                      Set<String> items, boolean takeOut, BooleanSupplier own, Ledger ledger) {
        if (takeOut && !items.isEmpty()) throw new IllegalArgumentException("Put items away, or take everything out, not both");
        this.body = body;
        this.lease = lease;
        this.worldId = worldId;
        this.policy = policy;
        this.claims = claims;
        this.writer = writer;
        this.dispatch = dispatch;
        this.chestPos = chestPos.toImmutable();
        this.items = Set.copyOf(items);
        this.takeOut = takeOut;
        this.own = own;
        this.ledger = ledger;
    }

    private boolean inReach() {
        return body.entity().getEyePos().squaredDistanceTo(chestPos.getX() + 0.5, chestPos.getY() + 0.5, chestPos.getZ() + 0.5) <= 20.25;
    }

    private String denial() {
        return RoamingEdits.ownStoreDenial(body.entity(), chestPos, own.getAsBoolean(), policy.get());
    }

    /** Moves the storing on by one tick. */
    @Override
    public Step tick(Map<String, String> args, Optional<Checkpoint> checkpoint, boolean fresh) {
        if (halted || checkpoint.isPresent()) return Step.blocked("A recorded store cannot replay after cancellation/restart", true);
        var player = body.entity();
        if (admission == null) {
            if (!inReach()) return Step.blocked("The chest is out of reach", true);
            String denial = denial();
            if (denial != null) return Step.blocked("Storage policy denied: " + denial, true);
            String key = "block:" + worldId + ":" + player.getServerWorld().getRegistryKey().getValue() + ":" + chestPos.toShortString();
            claim = claims.acquire(lease.get().taskId(), lease.get().sessionEpoch(), List.of(key), System.currentTimeMillis(), 15_000).orElse(null);
            if (claim == null) return Step.blocked("Another task holds this resource claim", true);
            before = InventoryEvidence.capture(body);
            admission = new ActionAdmission(ActionRecord.prepare(UUID.randomUUID(), lease.get(), "native_store",
                    "store=" + chestPos.toShortString() + (takeOut ? "; everything taken out" : items.isEmpty() ? "; a look"
                            : "; put away " + String.join(",", new java.util.TreeSet<>(items)))),
                    before.description(), writer, dispatch);
        }
        if (admission.phase() == ActionAdmission.Phase.BLOCKED) {
            unknown = true;
            return Step.blocked("Durable store acknowledgement is uncertain; reconcile", true);
        }
        if (result != null) {
            if (flush != null) {
                if (!flush.isDone()) return waiting();
                if (flush.isCompletedExceptionally()) {
                    unknown = true;
                    return Step.blocked("Store close outcome uncertain", true);
                }
                return result;
            }
            if (admission.phase() == ActionAdmission.Phase.VERIFIED || admission.phase() == ActionAdmission.Phase.FAILED
                    || admission.phase() == ActionAdmission.Phase.UNCERTAIN) return result;
            return waiting();
        }
        if (admission.phase() != ActionAdmission.Phase.READY) return waiting();
        if (!valid()) {
            result = Step.blocked("The chest or the inventory changed before it was opened; nothing moved", true);
            flush = admission.close();
            return waiting();
        }
        if (admission.take().isEmpty()) return waiting();
        NativePlayerBody.Looted used;
        try {
            opened = true;
            used = body.useContainer(lease.get(), chestPos, null, this::out, this::in);
        } catch (RuntimeException failure) {
            unknown = true;
            result = Step.blocked("Store interrupted with an unknown outcome; reconcile", true);
            uncertainLedger();
            if (admission.phase() == ActionAdmission.Phase.ISSUED) admission.uncertain(result.reason());
            return waiting();
        }
        if (used == null) {
            if (before.matches(body)) {
                result = Step.blocked("The chest would not open", true);
                admission.noEffect(before.description() + "; nothing moved", result.reason());
            } else {
                unknown = true;
                result = Step.blocked("Store conservation could not be verified; reconcile", true);
                uncertainLedger();
                admission.uncertain(result.reason());
            }
            return waiting();
        }
        var after = InventoryEvidence.capture(body);
        var chestChange = change(used.opened(), used.shut());
        var held = change(List.of(before.stacks()), List.of(after.stacks()));
        // What the chest gained the inventory lost, or what it lost the inventory gained: one side's change is the other's.
        var opposite = new LinkedHashMap<String, Integer>();
        held.forEach((key, count) -> opposite.put(key, -count));
        if (!chestChange.equals(opposite) || chestChange.values().stream().anyMatch(n -> takeOut ? n > 0 : n < 0)) {
            unknown = true;
            result = Step.blocked("Store conservation could not be verified; reconcile", true);
            uncertainLedger();
            admission.uncertain(result.reason());
            return waiting();
        }
        // At a chest it placed itself, what it saw there is its own things only: its ledger as it opened (F-25c6i10a).
        seen = ledgerAtOpen != null ? ledgerAtOpen : counts(used.opened());
        var byItem = new LinkedHashMap<String, Integer>();
        chestChange.forEach((key, count) -> byItem.merge(key.substring(0, key.indexOf('|')), Math.abs(count), Integer::sum));
        moved = Map.copyOf(byItem);
        if (ledger != null && ledgerAtOpen != null) ledger.moved(moved, takeOut);
        String words = words(byItem);
        KindredMod.LOGGER.info("{} {} its chest at {}: {}", player.getName().getString(), takeOut ? "emptied" : items.isEmpty() ? "looked in" : "put away in",
                chestPos.toShortString(), byItem.isEmpty() ? "nothing" : words);
        result = Step.completed(Map.of("moved", words, "count", String.valueOf(byItem.values().stream().mapToInt(Integer::intValue).sum())));
        admission.verify(after.description() + "; " + (byItem.isEmpty() ? "nothing moved" : words + (takeOut ? " taken out of" : " put in"))
                + " the chest at " + chestPos.toShortString(), "Native store verified");
        return waiting();
    }

    /**
     * Taking everything out: every slot of the chest. From a chest it placed itself, only whole stacks of what it put in,
     * no more of a thing than it put in (F-25c6i10a): what someone else left there stays.
     */
    private List<Integer> out(List<ItemStack> contents) {
        // Every opening reads the ledger, so that it falls to what is there, a look and a put-away as well as a take.
        var allowed = ledger == null ? null : ledger.allowed();
        ledgerAtOpen = allowed == null ? null : Map.copyOf(allowed);
        if (!takeOut) return List.of();
        var slots = new ArrayList<Integer>();
        var left = new java.util.HashMap<String, Integer>();
        for (int i = 0; i < contents.size(); i++) {
            var stack = contents.get(i);
            if (stack.isEmpty()) continue;
            if (allowed != null) {
                String id = Valuables.id(stack);
                int may = left.computeIfAbsent(id, item -> allowed.getOrDefault(item, 0));
                if (stack.getCount() > may) continue;
                left.put(id, may - stack.getCount());
            }
            slots.add(i);
            picked.merge(Valuables.id(stack), stack.getCount(), Integer::sum);
        }
        return slots;
    }

    /** An uncertain end at a chest it placed itself: the ledger only falls (F-25c6i10a). */
    private void uncertainLedger() {
        if (ledger != null && ledgerAtOpen != null) ledger.uncertain(Map.copyOf(picked), takeOut);
    }

    /** Putting away: every slot of the inventory holding an item it puts away. */
    private List<Integer> in(List<ItemStack> held) {
        if (takeOut) return List.of();
        var slots = new ArrayList<Integer>();
        for (int i = 0; i < held.size(); i++) if (!held.get(i).isEmpty() && items.contains(Valuables.id(held.get(i)))) slots.add(i);
        return slots;
    }

    private static String key(ItemStack stack) {
        return Registries.ITEM.getId(stack.getItem()) + "|" + stack.getComponents();
    }

    /** How each item changed from {@code was} to {@code now}, by item and components; what did not change left out. */
    private static Map<String, Integer> change(List<ItemStack> was, List<ItemStack> now) {
        var out = new LinkedHashMap<String, Integer>();
        for (ItemStack stack : now) if (!stack.isEmpty()) out.merge(key(stack), stack.getCount(), Integer::sum);
        for (ItemStack stack : was) if (!stack.isEmpty()) out.merge(key(stack), -stack.getCount(), Integer::sum);
        out.values().removeIf(count -> count == 0);
        return out;
    }

    private static Map<String, Integer> counts(List<ItemStack> stacks) {
        var out = new LinkedHashMap<String, Integer>();
        for (ItemStack stack : stacks) if (!stack.isEmpty()) out.merge(Valuables.id(stack), stack.getCount(), Integer::sum);
        return Map.copyOf(out);
    }

    private static String words(Map<String, Integer> items) {
        var parts = new ArrayList<String>();
        items.forEach((id, count) -> parts.add(count + " " + id.substring(id.indexOf(':') + 1).replace('_', ' ')));
        return String.join(", ", parts);
    }

    /** What was in the chest as it opened it, item by item: its look. */
    Map<String, Integer> seen() { return seen; }

    /** What it moved, item by item, once verified. */
    Map<String, Integer> moved() { return moved; }

    boolean takesOut() { return takeOut; }

    BlockPos chest() { return chestPos; }

    private boolean valid() {
        var player = body.entity();
        if (!body.connected() || !player.isAlive() || !inReach() || !before.matches(body) || denial() != null) return false;
        return claim != null && claims.holdsAll(claim, System.currentTimeMillis());
    }

    @Override
    boolean permits(NativePlayerBody.Intent intent, BlockPos target) {
        return !halted && admission != null && admission.phase() == ActionAdmission.Phase.ISSUED && intent == NativePlayerBody.Intent.TAKE
                && chestPos.equals(target);
    }

    @Override boolean uncertain() { return unknown; }
    @Override ActionRecord snapshot() { return admission == null ? null : admission.snapshot(); }
    @Override String phase() { return admission == null ? "NOT_PREPARED" : admission.phase().name(); }

    private Step waiting() {
        return Step.running(Map.of("durableAction", phase()), false);
    }

    @Override
    CompletableFuture<ActionRecord> close() {
        halted = true;
        if (flush != null) return flush;
        if (admission != null && admission.phase() == ActionAdmission.Phase.ISSUED) {
            if (result != null && result.status() == Status.COMPLETED && !unknown) {
                admission.verify(InventoryEvidence.capture(body).description() + "; " + result.progress(), "Native store verified");
            } else if (!opened && before.matches(body)) {
                admission.noEffect(before.description() + "; nothing moved", "Store cancelled before the chest was opened");
            } else {
                unknown = true;
                admission.uncertain("Store cancelled with an unverified inventory");
            }
        }
        flush = admission == null ? CompletableFuture.completedFuture(null) : admission.close();
        return flush;
    }

    @Override public void halt() { close(); }
    @Override public boolean settled() { return true; }
}
