package dev.kindred.fabric;

import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.Stats;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * In plain terms: what an AI player has tossed to someone is theirs to pick up. It leaves it lying for them, and takes it for loose like anything else
 * only once they are gone or a minute is over.
 *
 * Technical: F-25c4ij. In 21 of 58 hand-overs of e40c9 to e40c22 the giver's own plan asked for "Pick up iron sword" as its gift landed, and it had the piece
 * first. A gift is followed as the entity thrown. The game merges stacks of one kind that lie together, and the entity thrown may be the one that goes: then the
 * stack of that kind lying where it was is the gift from there on, all of it, as nobody can tell one ingot of a pile from another. Taken is what the game
 * counts: the receiver's own {@code minecraft:picked_up} for the item, as in {@link GiftWatch}. Nothing is written on the item. Server thread only, never saved.
 */
final class GiftsLeft {
    /** Turned off only by a fixture, for its control. */
    static volatile boolean on = true;
    /** How long a gift is left lying. */
    static final long LEFT_TICKS = 1_200;
    /** How far from where it lay the stack it went into may lie: the game merges within half a block. */
    private static final double MERGED = 1.5, FEET = 2;

    static final class Gift {
        final Item item;
        final int count;
        final ServerPlayerEntity to;
        final UUID toId;
        private final int pickedBefore;
        final long at;
        private ItemEntity lies;
        private Vec3d where;
        private boolean loose;

        private Gift(ItemEntity lies, int count, ServerPlayerEntity to, long at) {
            this.lies = lies;
            this.item = lies.getStack().getItem();
            this.count = count;
            this.to = to;
            this.toId = to.getUuid();
            this.pickedBefore = picked(to, item);
            this.at = at;
            this.where = lies.getPos();
        }

        /** Its receiver has picked that much of it up. */
        boolean taken() { return picked(to, item) - pickedBefore >= count; }

        /** Its receiver is there to take it: alive, in the world it lies in. */
        boolean awaited() { return to.isAlive() && !to.isRemoved() && !to.isDisconnected() && to.getWorld() == lies.getWorld(); }

        /** What lies there of it now, or null. */
        ItemEntity lies() {
            if (lies.isAlive()) {
                where = lies.getPos();
                return lies;
            }
            var into = lies.getWorld().getEntitiesByClass(ItemEntity.class, new net.minecraft.util.math.Box(where, where).expand(MERGED), d -> d.isAlive() && d.getStack().isOf(item));
            if (into.isEmpty()) return null;
            lies = into.stream().min(java.util.Comparator.comparingDouble(d -> d.squaredDistanceTo(where))).orElseThrow();
            where = lies.getPos();
            return lies;
        }

        /** No longer left for them. */
        void letLoose() { loose = true; }
    }

    private final List<Gift> gifts = new ArrayList<>();
    private Gift last;

    Gift tossed(ItemEntity thrown, int count, ServerPlayerEntity to) {
        var gift = new Gift(thrown, count, to, to.getServer().getTicks());
        gifts.add(gift);
        last = gift;
        while (gifts.size() > 16) gifts.removeFirst();
        return gift;
    }

    /** The last one tossed, or null. */
    Gift last() { return last; }

    /** Each tick: where each lies now, so that the stack it goes into is known by the place. Ended ones are forgotten. */
    void tick() {
        if (gifts.isEmpty()) return;
        gifts.removeIf(g -> g.loose || g.to.getServer().getTicks() - g.at > LEFT_TICKS || g.taken() || !g.awaited() || g.lies() == null);
    }

    /**
     * Whether {@code drop} is a gift of its own it leaves lying, or a thing of that kind by it or at its receiver's feet: gone for, the giver stood on its gift, and
     * the two are one pile a moment later.
     */
    boolean leaves(ItemEntity drop) {
        return on && gifts.stream().anyMatch(g -> drop.getStack().isOf(g.item) && !g.loose && !g.taken() && g.awaited() && g.lies() != null
                && (g.lies == drop || drop.squaredDistanceTo(g.where) <= MERGED * MERGED || drop.squaredDistanceTo(g.to) <= FEET * FEET));
    }

    void clear() {
        gifts.clear();
        last = null;
    }

    private static int picked(ServerPlayerEntity player, Item item) {
        return player.getStatHandler().getStat(Stats.PICKED_UP.getOrCreateStat(item));
    }
}
