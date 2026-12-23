package dev.kindred.fabric;

import dev.kindred.core.ActionRecord;
import dev.kindred.core.Actor;
import dev.kindred.persistence.StoredNativePlayer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.UUID;

/**
 * In plain terms: a player that has come up to someone standing still hands over what it brought, wherever in their
 * blocks the two stand; it does not stand there with it, sent again and again on a walk that is over.
 *
 * Technical: F-22c178. Both hand-overs, to one who asked for an item (E-01) and to a teammate (E-40a). STAGED: the two at the
 * far corners of blocks two along and one across, {@value #ACROSS} apart, where the walk to the other's block has ended; the other
 * held where it stands. Judged {@value #WITHIN} ticks from there at most: the other has it, and nothing is lost or doubled.
 */
public final class NativeHandOverCornerGameTests implements FabricGameTest {
    static final int WITHIN = 200;
    static final String ACROSS = "3.47";

    private static ServerPlayerEntity body(TestContext context, UUID nativeId) {
        return context.getWorld().getServer().getPlayerManager().getPlayer(nativeId);
    }

    private static void put(ServerPlayerEntity player, Vec3d at) {
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance = 0;
        player.refreshPositionAndAngles(at.x, at.y, at.z, player.getYaw(), 0);
    }

    /** All of {@code item} the two hold or wear and on the ground about {@code o}. */
    private static int all(TestContext context, BlockPos o, Item item, ServerPlayerEntity... players) {
        int n = 0;
        for (var p : players) n += p.getInventory().count(item);
        for (var drop : context.getWorld().getEntitiesByClass(ItemEntity.class, new Box(o).expand(16), e -> e.getStack().isOf(item))) n += drop.getStack().getCount();
        return n;
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "handOverCornerPerson", tickLimit = 1600)
    public void theOneWhoAskedStandingStillAtTheFarCornerIsHandedIt(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1500);
        UUID[] wren = new UUID[1];
        BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
        Vec3d here = new Vec3d(o.getX() + 3.05, o.getY() + 2, o.getZ() + 4.05), there = new Vec3d(o.getX() + 5.95, o.getY() + 2, o.getZ() + 5.95);
        long[] asked = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Hal"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Wren"))
                .createAndAdd(() -> {
                    var found = f.runtime.nativeStatuses(Actor.console()).stream().filter(s -> s.name().equals("Wren")).findFirst();
                    context.assertTrue(found.isPresent() && found.get().phase() == StoredNativePlayer.Phase.ESTABLISHED
                            && body(context, found.get().nativeId()) != null, "Wren in the world");
                    wren[0] = found.get().nativeId();
                    floor(context, o);
                    var hal = f.player();
                    hal.getInventory().clear();
                    hal.getInventory().setStack(0, new ItemStack(Items.IRON_INGOT, 5));
                    hal.getInventory().setStack(8, new ItemStack(Items.BREAD, 4));
                    var receiver = body(context, wren[0]);
                    receiver.getInventory().clear();
                    put(hal, here);
                    put(receiver, there);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    context.assertTrue(f.runtime.nativeDeliver(f.source, f.id, "minecraft:iron_ingot", 5, wren[0]) == 1, "Asked to bring 5 iron");
                    staged(context, hal, receiver);
                    asked[0] = context.getTick();
                    context.runAtEveryTick(() -> { var r = body(context, wren[0]); if (r != null && f.runtime.running()) put(r, there); });
                })
                .createAndAdd(() -> {
                    var hal = f.player();
                    var receiver = body(context, wren[0]);
                    judged(context, "person", context.getTick() - asked[0], receiver.getInventory().count(Items.IRON_INGOT) == 5, hal, receiver, f.runtime.nativeLastResult(f.id));
                    context.assertTrue(all(context, o, Items.IRON_INGOT, hal, receiver) == 5 && hal.getInventory().count(Items.IRON_INGOT) == 0, "Five iron in all, none kept back");
                    context.assertTrue(f.runtime.deliveryStatus(f.id) == null, "Its delivery done");
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    context.assertTrue(record == null || record.state() != ActionRecord.State.UNCERTAIN, "No uncertain action: " + record);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "handOverCornerTeam", tickLimit = 3000)
    public void aTeammateStandingStillAtTheFarCornerIsHandedItsPieces(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2900);
        UUID[] ids = new UUID[2], players = new UUID[2]; // Mason, Wren
        BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
        Vec3d here = new Vec3d(o.getX() + 3.05, o.getY() + 2, o.getZ() + 4.05), there = new Vec3d(o.getX() + 5.95, o.getY() + 2, o.getZ() + 5.95);
        int[] waited = {0};
        long[] placed = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Runtime ready"))
                .createAndAdd(() -> {
                    floor(context, o);
                    context.getWorld().setBlockState(o.add(1, 2, 1), Blocks.CRAFTING_TABLE.getDefaultState());
                    f.runtime.createNative(f.source, "Mason");
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeStatuses(Actor.console()).size() == 1, "Mason allocated"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Wren"))
                .createAndAdd(() -> {
                    var statuses = f.runtime.nativeStatuses(Actor.console());
                    context.assertTrue(statuses.size() == 2 && statuses.stream().allMatch(s -> s.phase() == StoredNativePlayer.Phase.ESTABLISHED && s.connected()),
                            "Both established");
                    for (var status : statuses) {
                        int i = status.name().equals("Mason") ? 0 : 1;
                        ids[i] = status.id();
                        players[i] = status.nativeId();
                    }
                    var mason = body(context, players[0]);
                    var wren = body(context, players[1]);
                    mason.getInventory().clear();
                    wren.getInventory().clear();
                    // As NativeTeamShareGameTests: Mason in full iron, Wren without boots or helmet, so both are promised.
                    mason.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    mason.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    mason.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                    mason.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    mason.getInventory().setStack(0, new ItemStack(Items.DIAMOND_PICKAXE));
                    mason.getInventory().setStack(1, new ItemStack(Items.IRON_SWORD));
                    mason.getInventory().setStack(2, new ItemStack(Items.STICK, 4));
                    mason.getInventory().setStack(3, new ItemStack(Items.BREAD, 8));
                    wren.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    wren.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                    wren.getInventory().setStack(0, new ItemStack(Items.IRON_PICKAXE));
                    wren.getInventory().setStack(1, new ItemStack(Items.IRON_SWORD));
                    wren.getInventory().setStack(2, new ItemStack(Items.BREAD, 8));
                    // Mason by its table; Wren across the floor, till the pieces are made.
                    put(mason, new Vec3d(o.getX() + 2.5, o.getY() + 2, o.getZ() + 2.5));
                    put(wren, new Vec3d(o.getX() + 10.5, o.getY() + 2, o.getZ() + 10.5));
                    context.assertTrue(f.runtime.nativeLifecycle(f.source, "resume", ids[0]) == 1
                            && f.runtime.nativeLifecycle(f.source, "resume", ids[1]) == 1, "Both resumed");
                    context.runAtEveryTick(() -> {
                        var w = body(context, players[1]);
                        if (w != null && f.runtime.running()) put(w, placed[0] >= 0 ? there : new Vec3d(o.getX() + 10.5, o.getY() + 2, o.getZ() + 10.5));
                    });
                })
                .createAndAdd(() -> context.assertTrue(++waited[0] >= 60, "Settling"))
                .createAndAdd(() -> body(context, players[0]).getInventory().setStack(8, new ItemStack(Items.DIAMOND, 11)))
                .createAndAdd(() -> {
                    var mason = body(context, players[0]);
                    context.assertTrue(mason.getInventory().count(Items.DIAMOND_BOOTS) == 1 && mason.getInventory().count(Items.DIAMOND_HELMET) == 1
                            && mason.getInventory().count(Items.DIAMOND_SWORD) == 1, "The three pieces made: " + f.runtime.nativeActivityStatus(Actor.console(), ids[0]).work());
                    placed[0] = context.getTick();
                    put(mason, here);
                    put(body(context, players[1]), there);
                    staged(context, mason, body(context, players[1]));
                })
                .createAndAdd(() -> {
                    var mason = body(context, players[0]);
                    var wren = body(context, players[1]);
                    // Put on as it comes, or in its pack: either is had.
                    judged(context, "teammate", context.getTick() - placed[0], wren.getInventory().count(Items.DIAMOND_BOOTS) + wren.getInventory().count(Items.DIAMOND_HELMET) == 2,
                            mason, wren, f.runtime.nativeLastResult(ids[0]));
                    for (Item piece : new Item[] {Items.DIAMOND_BOOTS, Items.DIAMOND_HELMET})
                        context.assertTrue(all(context, o, piece, mason, wren) == 1, "One of each piece in all: " + piece + " " + all(context, o, piece, mason, wren));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** Stone underfoot and air over it, kept ticking, for a stack that comes to rest over a chunk's line. */
    private static void floor(TestContext context, BlockPos o) {
        FixtureGround.simulated(context, o.add(-2, 0, -2), o.add(12, 0, 12));
        FixtureGround.keep(context, o.add(-2, 1, -2), o.add(12, 5, 12));
        for (int x = -2; x <= 12; x++) for (int z = -2; z <= 12; z++) {
            context.getWorld().setBlockState(o.add(x, 1, z), Blocks.STONE.getDefaultState());
            for (int y = 2; y <= 5; y++) context.getWorld().setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
        }
        context.getWorld().setTimeOfDay(1000);
    }

    private static void staged(TestContext context, ServerPlayerEntity giver, ServerPlayerEntity to) {
        context.assertTrue(String.format(java.util.Locale.ROOT, "%.2f", giver.distanceTo(to)).equals(ACROSS)
                && giver.getBlockPos().getSquaredDistance(to.getBlockPos()) == 5, "Staged: " + ACROSS + " apart, two blocks along and one across: " + giver.distanceTo(to));
    }

    /** Had within the time: throws while it waits, and for good once the time is up. */
    private static void judged(TestContext context, String to, long waited, boolean had, ServerPlayerEntity giver, ServerPlayerEntity other, Object last) {
        String where = String.format(java.util.Locale.ROOT, "%.2f off after %d ticks", giver.distanceTo(other), waited);
        if (!had && waited >= WITHIN) {
            if (waited % 100 == 0) KindredMod.LOGGER.info("Hand-over corner ({}): not handed over, {}; {}", to, where, last);
            throw new GameTestException("Not handed to the " + to + ": " + where + "; " + last);
        }
        context.assertTrue(had, "Waiting for the hand-over: " + where);
        KindredMod.LOGGER.info("Hand-over corner ({}): handed over, {}", to, where);
        context.assertTrue(waited <= WITHIN, "Handed over late, " + where);
    }
}
