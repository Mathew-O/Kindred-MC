package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * In plain terms: a player that only meant to throw some stone down, and never did, doesn't take it for thrown when it needs room for a pickaxe.
 *
 * Technical: F-25c4hd, STAGED: stone round it, a corridor two high and six long lit by torches, a table of its own at the far end, no pickaxe, four sticks, stone
 * of three kinds and every slot of its pack taken, the rest by one stack each of colours, which it never throws, the portal goal, daylight held.
 *
 * <p>OFFERED: the three kinds marked as thrown there a moment ago, as the plain "inventory full" drop marks what it offers, and all of it still held: it
 * makes room and its pickaxe within {@value #WITHIN} ticks. THROWN, the guard: no such mark, and what it throws lies in the corridor with it: it makes its pickaxe,
 * and throws no kind twice in the {@value #AFTER} ticks after.
 */
public final class NativeOfferedDropGameTests implements FabricGameTest {
    static final int WITHIN = 600, AFTER = 400;
    private static final String[] COLOURS = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};

    @GameTest(templateName = FixtureGround.FIELD, batchId = "offeredDrop", tickLimit = WITHIN + AFTER + 600)
    public void whatItOnlyMeantToThrowIsStillThereToThrow(TestContext context) { run(context, "Offered", true); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "thrownDrop", tickLimit = WITHIN + AFTER + 600)
    public void whatItThrewAndHasAgainIsNotThrownByTurns(TestContext context) { run(context, "Thrown", false); }

    @SuppressWarnings("unchecked")
    private static void markOffered(PortalRunCampaign campaign, Holds player, BlockPos at, long now) {
        try {
            var field = PortalRunCampaign.class.getDeclaredField("droppedSurplus");
            field.setAccessible(true);
            var marks = (Map<Item, long[]>) field.get(campaign);
            for (Item item : List.of(Items.COBBLESTONE, Items.COBBLED_DEEPSLATE, Items.ANDESITE))
                marks.put(item, new long[] {now, at.asLong(), player.count(item) - 64, 0});
        } catch (ReflectiveOperationException missing) {
            throw new GameTestException("STAGING ERROR: " + missing);
        }
    }

    private interface Holds { int count(Item item); }

    private static void run(TestContext context, String name, boolean offered) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WITHIN + AFTER + 500);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_", " cannot make", " picked up", "F-25c4hd");
        BlockPos o = context.getAbsolutePos(new BlockPos(30, 8, 40)), table = o.add(5, 0, 0);
        long[] at = {-1, -1};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    FixtureGround.keep(context, o.add(-3, -2, -3), o.add(9, 4, 3));
                    for (BlockPos cell : BlockPos.iterate(o.add(-3, -2, -3), o.add(9, 4, 3))) world.setBlockState(cell, Blocks.STONE.getDefaultState());
                    for (BlockPos cell : BlockPos.iterate(o, o.add(5, 1, 0))) world.setBlockState(cell, Blocks.AIR.getDefaultState());
                    for (int x = 0; x <= 4; x += 4) {
                        world.setBlockState(o.add(x, 1, -1), Blocks.AIR.getDefaultState());
                        world.setBlockState(o.add(x, 1, -1), Blocks.TORCH.getDefaultState());
                    }
                    world.setBlockState(table, Blocks.CRAFTING_TABLE.getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STICK, 4));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(2, new ItemStack(Items.COBBLED_DEEPSLATE, 64));
                    inventory.setStack(3, new ItemStack(Items.ANDESITE, 64));
                    inventory.setStack(4, new ItemStack(Items.BREAD, 8));
                    for (int slot = 5; slot < 36; slot++) // One stack of each, nothing it throws.
                        inventory.setStack(slot, new ItemStack(net.minecraft.registry.Registries.ITEM.get(net.minecraft.util.Identifier.ofVanilla(COLOURS[(slot - 5) % 16] + (slot < 21 ? "_terracotta" : "_dye"))), 64));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(o), "In place"))
                .createAndAdd(() -> FixtureGround.lightSettled(context, f.player().getBlockPos()))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.placedWorkstation(table); // STAGED: its own, as one it set down.
                    campaign.knowledge().remember(WorldKnowledge.Kind.CRAFTING_TABLE, table);
                    if (offered) markOffered(campaign, item -> f.player().getInventory().count(item), o.add(2, 0, 0), context.getWorld().getServer().getTicks());
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.assertTrue(verdict[0] == null, verdict[0]); // Once it has failed, it has failed.
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    long ticks = context.getTick() - at[0];
                    boolean dead = player == null || !player.isAlive(), pickaxe = false;
                    if (!dead) for (int i = 0; i < player.getInventory().size(); i++) pickaxe |= player.getInventory().getStack(i).isIn(ItemTags.PICKAXES);
                    if (pickaxe && at[1] < 0) at[1] = ticks;
                    Map<String, Integer> thrown = new HashMap<>();
                    for (String l : lines) if (l.startsWith(name + " native_discard COMPLETED")) thrown.merge(l.replaceAll(".*Drop surplus | to make room.*|\\].*", ""), 1, Integer::sum);
                    boolean twice = thrown.values().stream().anyMatch(n -> n > 1);
                    String failure = dead ? "The player died" : at[1] < 0 ? ticks >= WITHIN ? "No pickaxe" : null
                            : offered ? "" : twice ? "The same thrown twice" : ticks >= at[1] + AFTER ? "" : null;
                    if (failure == null) throw new GameTestException("Watching: " + ticks);
                    String told = name + ": a pickaxe after " + at[1] + " ticks, thrown " + thrown + ", watched " + ticks;
                    KindredMod.LOGGER.info("Offered-drop fixture: {}: {}", failure.isEmpty() ? "AS MEANT" : failure, told);
                    if (!failure.isEmpty()) verdict[0] = GameTestMessages.cap(failure + ": " + told + "; " + String.join("; ", lines.subList(Math.max(0, lines.size() - 8), lines.size())));
                    context.assertTrue(failure.isEmpty(), verdict[0]);
                })
                .createAndAdd(f.runtime::stop)
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
