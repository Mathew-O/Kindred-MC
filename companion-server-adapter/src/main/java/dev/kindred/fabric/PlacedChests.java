package dev.kindred.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.enums.ChestType;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * In plain terms (F-25c6i10a): a chest an AI player placed itself carries a mark of whose placing it is, kept with the
 * chest in the world's save. Broken, the chest and its mark go together; one set again in its place has none. So the
 * player can tell its own chest from one standing where its own stood, after a restart as well as before.
 *
 * Technical: the owner's ruling of 2026-12-23 ("May the AI players open and use chests they placed themselves?" "Yes"). The
 * mark is a persistent Fabric data attachment, {@code kindred:placed_by}, on the chest's block entity: the player, the
 * placement it made, and what it has put in (its ledger). The ledger is saved in the same chunk as the contents, so a crash
 * cannot leave one ahead of the other. The mark is never synced to clients (no {@code syncWith}), and a chest sends clients no
 * block-entity data of its own. Its own still is a single chest, with no half joined to it by anyone, bearing that same
 * player and placement. A world opened without Kindred drops the mark and keeps the chest and its items.
 */
final class PlacedChests {
    private PlacedChests() { }

    /**
     * Whose placing a chest is: the player's UUID and the placement's own. Also {@code putIn}: by item id, how many it put in
     * that it may take out again. Only this ledger allows a take, never the player's own file.
     */
    record Mark(UUID player, UUID placement, Map<String, Integer> putIn) {
        static final Codec<Mark> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Uuids.STRING_CODEC.fieldOf("player").forGetter(Mark::player),
                Uuids.STRING_CODEC.fieldOf("placement").forGetter(Mark::placement),
                Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("put_in", Map.of()).forGetter(Mark::putIn))
                .apply(instance, Mark::new));

        Mark {
            putIn = Map.copyOf(new TreeMap<>(putIn));
        }

        /** The same player's same placement, whatever its ledger holds now. */
        boolean sameAs(UUID player, UUID placement) {
            return this.player.equals(player) && this.placement.equals(placement);
        }

        Mark withPutIn(Map<String, Integer> ledger) {
            var kept = new TreeMap<String, Integer>();
            ledger.forEach((item, count) -> { if (count > 0) kept.put(item, count); });
            return new Mark(player, placement, kept);
        }
    }

    static final AttachmentType<Mark> MARK = AttachmentRegistry.<Mark>builder().persistent(Mark.CODEC)
            .buildAndRegister(Identifier.of("kindred", "placed_by"));

    /** Loads the class, so that the mark is registered as the mod starts, before any world is read. */
    static void init() { }

    /** A plain chest standing alone at {@code pos}: no half joined to it. */
    static boolean single(ServerWorld world, BlockPos pos) {
        var state = world.getBlockState(pos);
        return state.isOf(Blocks.CHEST) && state.get(ChestBlock.CHEST_TYPE) == ChestType.SINGLE;
    }

    /** No chest of any kind beside {@code pos}, that a chest there could join or be joined by. */
    static boolean clear(ServerWorld world, BlockPos pos) {
        for (Direction side : Direction.Type.HORIZONTAL) {
            if (world.getBlockState(pos.offset(side)).getBlock() instanceof ChestBlock) return false;
        }
        return true;
    }

    /** Marks the chest at {@code pos} as of {@code mark}'s placing; false if there is no chest there to mark. */
    static boolean mark(ServerWorld world, BlockPos pos, Mark mark) {
        if (!(world.getBlockEntity(pos) instanceof ChestBlockEntity chest)) return false;
        chest.setAttached(MARK, mark);
        chest.markDirty();
        return true;
    }

    /** The mark on the chest at {@code pos}, or null: no chest there, or one with no mark. */
    static Mark markAt(ServerWorld world, BlockPos pos) {
        return world.getBlockEntity(pos) instanceof ChestBlockEntity chest ? chest.getAttached(MARK) : null;
    }

    /**
     * Whether the chest at {@code pos} is still of that player's placing: a single chest whose mark names the player and the
     * placement. Asked of the state now, so a chest joined to another is not its own while joined, and is again once single.
     */
    static boolean stillItsOwn(ServerWorld world, BlockPos pos, UUID player, UUID placement) {
        if (!single(world, pos)) return false;
        Mark mark = markAt(world, pos);
        return mark != null && mark.sameAs(player, placement);
    }

    /**
     * The ledger as the chest stands (F-25c6i10a): each item's count falls to what is in the chest now, never rises, and the
     * lowered ledger is written back to the mark. So items a person took and later replaced with their own are not taken as its
     * own. Empty if the chest is not that player's own.
     */
    static Map<String, Integer> ledger(ServerWorld world, BlockPos pos, UUID player, UUID placement) {
        if (!stillItsOwn(world, pos, player, placement) || !(world.getBlockEntity(pos) instanceof ChestBlockEntity chest)) return Map.of();
        Mark mark = chest.getAttached(MARK);
        var there = new TreeMap<String, Integer>();
        for (int slot = 0; slot < chest.size(); slot++) {
            var stack = chest.getStack(slot);
            if (!stack.isEmpty()) there.merge(Registries.ITEM.getId(stack.getItem()).toString(), stack.getCount(), Integer::sum);
        }
        var fallen = new TreeMap<String, Integer>();
        mark.putIn().forEach((item, count) -> fallen.put(item, Math.min(count, there.getOrDefault(item, 0))));
        Mark lowered = mark.withPutIn(fallen);
        if (!lowered.equals(mark)) {
            chest.setAttached(MARK, lowered);
            chest.markDirty();
        }
        return lowered.putIn();
    }

    /**
     * After a store at its own chest: what it put in is added to the ledger, and what it took out is taken from it. The
     * ledger then falls to what is there.
     */
    static void stored(ServerWorld world, BlockPos pos, UUID player, UUID placement, Map<String, Integer> putIn, Map<String, Integer> takenOut) {
        if (!stillItsOwn(world, pos, player, placement) || !(world.getBlockEntity(pos) instanceof ChestBlockEntity chest)) return;
        Mark mark = chest.getAttached(MARK);
        var ledger = new TreeMap<>(mark.putIn());
        putIn.forEach((item, count) -> ledger.merge(item, count, Integer::sum));
        takenOut.forEach((item, count) -> ledger.merge(item, -count, Integer::sum));
        chest.setAttached(MARK, mark.withPutIn(ledger));
        chest.markDirty();
        ledger(world, pos, player, placement);
    }
}
