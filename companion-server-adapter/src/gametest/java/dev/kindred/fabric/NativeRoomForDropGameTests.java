package dev.kindred.fabric;

import dev.kindred.core.ActionArbiter;
import dev.kindred.core.Companion;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.SlabType;
import net.minecraft.block.SlabBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: a player with every slot of its bag taken sees a blaze rod on the floor. It throws away a stack of something it has plenty
 * of and picks the rod up; while a blaze is about it throws nothing and comes back to it after. What it doesn't need it passes by.
 *
 * Technical: F-25c6i35a. STAGED, after 202 Echo in e40c18, which walked three times into the cell of each of three rods and left them. The bag is its own as
 * a kept moment has it 1,817 ticks later, with six changes: the slot free by then is given cooked beef back, as it was eaten in between; its arrows are a name
 * tag, as they are on the list of junk where nothing wants them; of its two torches it has 32, or lighting its room would free their slot; its one log and one plank are an ink sac and a dye, or crafting would; and where a case says so its 149 netherrack are clay, which is on no list, or three things it
 * never throws. A closed box of stone 105 up, the player in a room nine across (with the blaze three wide, so that they see each other), the drop three off on the floor.
 */
public final class NativeRoomForDropGameTests implements FabricGameTest {
    private static final int WITHIN = 600, BLAZE_GOES = 200, GOES_ON = 100;

    /** What stands in the three slots its netherrack had. */
    private enum Bulk { NETHERRACK, CLAY, KEPT }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "roomForRod", tickLimit = 1800)
    public void withItsBagFullOfNetherrackItGetsTheRod(TestContext context) { run(context, "Rodbag", Bulk.NETHERRACK, new ItemStack(Items.BLAZE_ROD), false, false); }

    /** Seen and shot at by a blaze through a gap neither gets through, till it is taken away. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "roomForRodBlaze", tickLimit = 1800)
    public void withABlazeAboutItThrowsNothingAndGetsTheRodAfter(TestContext context) { run(context, "Blazebag", Bulk.NETHERRACK, new ItemStack(Items.BLAZE_ROD), true, false); }

    /** The same with nothing over a stack that a full bag throws by itself: the rod held for the blaze is asked for again. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "roomForRodLater", tickLimit = 1800)
    public void aRodLeftForABlazeIsAskedForAgain(TestContext context) { run(context, "Laterbag", Bulk.CLAY, new ItemStack(Items.BLAZE_ROD), true, false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "roomForTable", tickLimit = 1800)
    public void withItsBagFullItGetsItsTable(TestContext context) { run(context, "Tablebag", Bulk.CLAY, new ItemStack(Items.CRAFTING_TABLE), false, false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "roomFree", tickLimit = 1800)
    public void withASlotFreeItGetsTheRodAndThrowsNothing(TestContext context) { run(context, "Freebag", Bulk.KEPT, new ItemStack(Items.BLAZE_ROD), false, true); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "roomNone", tickLimit = 1800)
    public void withNothingItMayThrowItGoesOn(TestContext context) { run(context, "Nonebag", Bulk.KEPT, new ItemStack(Items.BLAZE_ROD), false, false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "roomBone", tickLimit = 1800)
    public void aBoneWithTheBagFullIsPassedBy(TestContext context) { run(context, "Bonebag", Bulk.CLAY, new ItemStack(Items.BONE, 8), false, false); }

    private static void run(TestContext context, String name, Bulk bulk, ItemStack drop, boolean blaze, boolean free) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] origin = {null};
        ItemEntity[] lies = {null};
        MobEntity[] mob = {null};
        long[] start = {0};
        int[] joined = {0}, had = {0}, thrownByThen = {-1}, firstOther = {-1}, inAt = {-1}, hidden = {0};
        String[] verdict = {null};
        Item what = drop.getItem();
        boolean gets = bulk != Bulk.KEPT && what != Items.BONE || free;
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_", " picked up", "F-25c6i35a");
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                // The game lets nothing hurt a player for 60 ticks after it joins.
                .createAndAdd(() -> {
                    if (joined[0] == 0) joined[0] = context.getWorld().getServer().getTicks();
                    context.assertTrue(context.getWorld().getServer().getTicks() - joined[0] > 80, "Its joining shield over");
                })
                .createAndAdd(() -> {
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    box(context, o, Blocks.STONE);
                    var world = context.getWorld();
                    for (BlockPos cell : BlockPos.iterate(o.add(-4, 0, blaze ? -1 : -4), o.add(4, 2, blaze ? 1 : 4))) world.setBlockState(cell, Blocks.AIR.getDefaultState());
                    if (blaze) {
                        // Its cell beyond the east wall, open to the room by a gap half a block high at their eyes, and two high, or it hovers out of sight.
                        for (BlockPos cell : BlockPos.iterate(o.add(6, 0, -1), o.add(8, 1, 1))) world.setBlockState(cell, Blocks.AIR.getDefaultState());
                        for (int z = -1; z <= 1; z++) world.setBlockState(o.add(5, 1, z), Blocks.STONE_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM), Block.NOTIFY_LISTENERS);
                    }
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    pack(player.getInventory(), bulk, free);
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS)); // Worn in the game too: the pair in its bag stays there.
                    player.getHungerManager().setFoodLevel(18);
                    player.getHungerManager().setSaturationLevel(0);
                    had[0] = player.getInventory().count(what);
                    if (blaze) {
                        mob[0] = EntityType.BLAZE.create(world);
                        mob[0].refreshPositionAndAngles(o.getX() + 7.5, o.getY(), o.getZ() + 0.5, 90, 0);
                        mob[0].setPersistent();
                        world.spawnEntity(mob[0]);
                        mob[0].setTarget(player);
                    }
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "In its room"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    BlockPos o = origin[0];
                    lies[0] = new ItemEntity(context.getWorld(), o.getX() - 2.5, o.getY() + 0.05, o.getZ() - 0.5, drop.copy(), 0, 0, 0);
                    lies[0].setPickupDelay(0);
                    context.getWorld().spawnEntity(lies[0]);
                    lines.clear();
                    start[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    long t = context.getTick() - start[0];
                    var player = f.player();
                    if (mob[0] != null && mob[0].isAlive()) {
                        if (player != null && t < BLAZE_GOES && !player.canSee(mob[0])) hidden[0]++;
                        if (t < BLAZE_GOES) mob[0].setTarget(player);
                        else {
                            thrownByThen[0] = thrown(lines);
                            mob[0].discard();
                        }
                    } else if (mob[0] != null && thrownByThen[0] < 0) thrownByThen[0] = thrown(lines); // Killed through the gap: gone as well.
                    if (firstOther[0] < 0 && lines.stream().anyMatch(l -> l.startsWith(name + " native_") && l.contains(" COMPLETED ") && !l.contains("[Pick up "))) firstOther[0] = (int) t;
                    boolean alive = player != null && player.isAlive();
                    boolean in = inAt[0] >= 0 || alive && player.getInventory().count(what) > had[0]; // Its table it may set down again.
                    if (in && inAt[0] < 0) inAt[0] = (int) t;
                    // What it did for it is logged as its step ends, a moment after.
                    context.assertTrue(!alive || inAt[0] >= 0 && t >= inAt[0] + 20 || t > WITHIN + (blaze ? BLAZE_GOES : 0), "Watching: " + t);
                    int thrown = Math.max(thrown(lines), count(lines, " threw ")), walks = count(lines, "native_goto COMPLETED [Pick up " + (what == Items.BONE ? "bone" : "blaze rod")),
                            said = (int) lines.stream().filter(l -> l.startsWith("F-25c6i35a") && l.contains("nothing it may throw")).count();
                    boolean onByThen = firstOther[0] >= 0 && firstOther[0] <= GOES_ON;
                    String told = t + " ticks; in " + in + " at " + inAt[0] + "; thrown " + thrown + (blaze ? ", with the blaze about " + thrownByThen[0] + " (out of its sight " + hidden[0] + " ticks)" : "") + "; walks to it " + walks + "; said " + said;
                    String end = !alive ? "Dead" : gets && !in ? "Not picked up" : !gets && in ? "Picked up: not what is staged here"
                            : free && thrown > 0 ? "Something thrown with a slot free"
                            : gets && !free && thrown == 0 ? "Nothing thrown: not what is staged here"
                            : blaze && thrownByThen[0] != 0 ? "Thrown with the blaze about"
                            : !gets && walks > 0 ? "Walked to it"
                            : what == Items.BONE && thrown > 0 ? "Something thrown for a bone"
                            : bulk == Bulk.KEPT && !free && (said != 1 || !onByThen) ? "Not said once, or not on with its work" : "";
                    KindredMod.LOGGER.info("Room-for-drop fixture ({}): {}; {}", name, end.isEmpty() ? "PASS" : "FAIL " + end, told);
                    verdict[0] = end.isEmpty() ? "" : GameTestMessages.cap(end + ": " + told + "; " + String.join("; ", lines.stream().limit(16).toList()));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(verdict[0].isEmpty(), verdict[0]))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Its way dug through netherrack with one slot free: of what it digs a stack is kept, and room stays. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "roomDig", tickLimit = 3600)
    public void diggingThroughNetherrackItKeepsAStackAndASlotFree(TestContext context) {
        String name = "Digbag";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] origin = {null};
        long[] start = {0}, dug = {-1};
        String[] verdict = {null};
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_", " picked up", "F-25c6i35a");
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    box(context, o, Blocks.NETHERRACK);
                    for (BlockPos cell : BlockPos.iterate(o.add(-1, 0, -1), o.add(1, 2, 1))) context.getWorld().setBlockState(cell, Blocks.AIR.getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var held = player.getInventory();
                    pack(held, Bulk.KEPT, false);
                    player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
                    held.setStack(2, new ItemStack(Items.NETHERRACK, 64));
                    held.setStack(22, new ItemStack(Items.NETHERRACK, 60));
                    held.setStack(32, new ItemStack(Items.COBBLESTONE, 64));
                    held.setStack(19, ItemStack.EMPTY);
                    player.getHungerManager().setFoodLevel(18);
                    player.getHungerManager().setSaturationLevel(0);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "In its hole"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    lines.clear();
                    start[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    long t = context.getTick() - start[0];
                    var player = f.player();
                    boolean alive = player != null && player.isAlive();
                    int breaks = count(lines, "native_break COMPLETED");
                    if (dug[0] < 0 && breaks >= DIGS) dug[0] = t;
                    boolean room = alive && player.getInventory().getEmptySlot() >= 0;
                    // The last one dug may lie there yet, and a throw is a step of its own.
                    context.assertTrue(!alive || dug[0] >= 0 && t >= dug[0] + 20 && (room || t > dug[0] + 200) || t > 2400, "Dug " + breaks + " in " + t);
                    int rack = alive ? player.getInventory().count(Items.NETHERRACK) : 0, stone = alive ? player.getInventory().count(Items.COBBLESTONE) : 0;
                    String told = t + " ticks; the " + DIGS + "th block at " + dug[0] + "; dug " + breaks + "; a slot free " + room + "; netherrack " + rack + ", cobblestone " + stone + "; thrown " + count(lines, "native_discard COMPLETED");
                    String end = !alive ? "Dead" : dug[0] < 0 ? "STAGING: it dug too little" : !room ? "No slot free" : rack < 64 ? "Too little netherrack kept" : lines.stream().anyMatch(l -> l.contains("native_discard COMPLETED") && l.contains("cobblestone")) || stone < 32 ? "Its cobblestone thrown" : "";
                    KindredMod.LOGGER.info("Room-for-drop fixture ({}): {}; {}", name, end.isEmpty() ? "PASS" : "FAIL " + end, told);
                    verdict[0] = end.isEmpty() ? "" : GameTestMessages.cap(end + ": " + told + "; " + String.join("; ", lines.stream().limit(16).toList()));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(verdict[0].isEmpty(), verdict[0]))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The unit: with stacks upon stacks of what it wants, values or eats, and nothing else, a rod gets no room. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "roomKeeps", tickLimit = 60)
    public void whatItWantsValuesOrEatsIsNeverThrown(TestContext context) {
        var world = context.getWorld();
        BlockPos p = context.getAbsolutePos(new BlockPos(3, 2, 3));
        var identity = Companion.create(UUID.randomUUID(), UUID.randomUUID(), "Keeper", UUID.randomUUID(), world.getRegistryKey().getValue().toString()).withEntityId(UUID.randomUUID());
        NativePlayerBody body = new NativePlayerBody(world, identity, Vec3d.ofBottomCenter(p), (lease, intent, target) -> false);
        body.bind(new ActionArbiter(identity, body));
        body.connect(Optional.empty(), false);
        var held = body.entity().getInventory();
        held.clear();
        Item[] kept = {Items.NETHERRACK, Items.CLAY_BALL, Items.QUARTZ, Items.COAL, Items.REDSTONE, Items.GOLD_INGOT, Items.COOKED_BEEF, Items.BREAD, Items.NETHER_BRICK};
        for (int slot = 0; slot < 36; slot++) held.setStack(slot, new ItemStack(kept[slot % kept.length], 64));
        var campaign = new PortalRunCampaign();
        campaign.policy(dev.kindred.core.EditPolicy.ServerPolicy.deferredD4().withEdits(true));
        campaign.wanted(Set.of(Items.NETHERRACK, Items.CLAY_BALL));
        var rod = new ItemEntity(world, p.getX() + 2.5, p.getY() + 0.05, p.getZ() + 0.5, new ItemStack(Items.BLAZE_ROD), 0, 0, 0);
        world.spawnEntity(rod);
        List<String> asked = new ArrayList<>();
        context.runAtTick(5, () -> asked.add(campaign.pickUpLooseForTest(body).map(Object::toString).orElse("nothing")));
        // The same bag with its clay no longer wanted: one whole stack of that.
        context.runAtTick(10, () -> {
            campaign.wanted(Set.of(Items.NETHERRACK));
            asked.add(campaign.pickUpLooseForTest(body).map(task -> task.skill() + " " + task.args() + " " + task.label()).orElse("nothing"));
            rod.discard();
            body.disconnect();
            KindredMod.LOGGER.info("Room-for-drop fixture (Keeper): {}", asked);
            context.assertTrue(asked.get(0).equals("nothing"), "Something thrown of what it keeps: " + asked.get(0));
            context.assertTrue(asked.get(1).startsWith("native_discard") && asked.get(1).contains("clay ball") && asked.get(1).contains("count=64"), "Its clay, no longer wanted, thrown whole: " + asked.get(1));
            context.complete();
        });
    }

    private static final int DIGS = 14;

    /** Stacks thrown, but for its crafts' own room (F-25c4dn), which is no matter of the drop's. */
    private static int thrown(List<String> lines) {
        return (int) lines.stream().filter(l -> l.contains("native_discard COMPLETED") && !l.contains("to make room for crafting table") && !l.contains("to make room for stone")).count();
    }

    private static int count(List<String> lines, String part) { return (int) lines.stream().filter(l -> l.contains(part)).count(); }

    /** A closed box of one block, nothing alive in it, by day. */
    private static void box(TestContext context, BlockPos o, Block of) {
        var world = context.getWorld();
        int r = 12;
        FixtureGround.keep(context, o.add(-r - 1, -r, -r - 1), o.add(r + 1, r - 2, r + 1));
        for (BlockPos cell : BlockPos.iterate(o.add(-r, 1 - r, -r), o.add(r, r - 3, r))) world.setBlockState(cell, of.getDefaultState());
        world.getEntitiesByClass(MobEntity.class, new Box(o).expand(r + 32), e -> true).forEach(MobEntity::discard);
        long before = world.getTimeOfDay();
        FixtureGround.whenDone(context, () -> world.setTimeOfDay(before));
        world.setTimeOfDay(1000);
        var server = world.getServer();
        var difficulty = world.getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(net.minecraft.world.Difficulty.EASY, true);
    }

    private static void pack(net.minecraft.entity.player.PlayerInventory held, Bulk bulk, boolean free) {
        held.clear();
        Object[] bag = {Items.WATER_BUCKET, 1, Items.TORCH, 32, null, 21, Items.BUCKET, 1, Items.FLINT_AND_STEEL, 1, Items.BASALT, 3, Items.STONE_PICKAXE, 1, Items.GOLDEN_SWORD, 1, Items.STONE_SWORD, 1,
                Items.EGG, 1, Items.COOKED_BEEF, 3, Items.INK_SAC, 1, Items.FISHING_ROD, 1, Items.PUFFERFISH, 3, Items.RAIL, 1, Items.BROWN_WOOL, 1, Items.FLINT, 16, Items.BOW, 1, Items.NAME_TAG, 1,
                Items.OAK_FENCE, 2, Items.LILY_PAD, 1, Items.LEATHER, 4, null, 64, Items.LEATHER_BOOTS, 1, null, 64, Items.CRIMSON_FUNGUS, 1, Items.WHITE_BED, 1, Items.CRIMSON_ROOTS, 1, Items.IRON_INGOT, 1,
                Items.BROWN_DYE, 1, Items.POINTED_DRIPSTONE, 10, Items.COAL, 1, Items.COBBLESTONE, 27, Items.GRAVEL, 8, Items.CHERRY_BOAT, 1, Items.STICK, 13};
        Item[] kept = {Items.SADDLE, Items.JUKEBOX, Items.PAINTING};
        int next = 0;
        for (int slot = 0; slot < 36; slot++) {
            Item item = (Item) bag[2 * slot];
            int count = (Integer) bag[2 * slot + 1];
            if (item == null) held.setStack(slot, bulk == Bulk.KEPT ? new ItemStack(kept[next++]) : new ItemStack(bulk == Bulk.CLAY ? Items.CLAY_BALL : Items.NETHERRACK, count));
            else held.setStack(slot, new ItemStack(item, count));
        }
        if (free) held.setStack(19, ItemStack.EMPTY);
    }
}
