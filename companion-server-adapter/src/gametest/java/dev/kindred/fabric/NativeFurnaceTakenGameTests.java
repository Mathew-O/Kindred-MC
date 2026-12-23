package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: GameTests that a player takes its iron out of the furnace before it goes to spend it (F-25c6k7b). On
 * e40c13's ten seeds, 40 lives after a death gave the shield up; 18 of them loaded iron into a furnace, 31 times, and took
 * it out 4 times, in two lives: the only two that made a shield.
 *
 * Technical: F-25c6k7b, STAGED. The run's snapshot counts what a furnace near it has smelted among its ingots, so Prepare's
 * steps that spend iron see it as held and go on to the wood and the table, and nothing takes it out. The scene is
 * {@link NativePrepareMakingsGameTests}'s: a slab of stone, an oak of five logs in sight, a lit frame handed over as the
 * player's own portal. STAGED beyond it: a furnace, its own as one it had set down, 19 from the oak, and what each case says.
 *
 * Staging amended after the criteria, before any count (the criteria unchanged): the furnace first stood two from the player
 * and nine from the oak, and one uncounted run on the base made the shield, as the chestplate's step after the shield's, in
 * the furnace's sight all along, took the ingot out. The runs' trees were farther: after loading, most of the 18 lives set off
 * for logs 20 to 60 away or up a climb to the surface (seed 20261030 Echo's 21 off), past the {@code nearestWorkstation}'s 16
 * within which a furnace's iron is counted and can be taken. The furnace now stands 19 from the oak, still in sight of it.
 *
 * Criteria (committed before any run; this commit is named in F-25c6k7b's evidence), the branch at least 19 of 20 each:
 * <ul>
 *   <li>(a) Smelter: killed with nothing held and respawned on the slab, then STAGED: a stone sword, two stone pickaxes, 12
 *   cooked beef, 56 cobblestone, one raw iron and one coal; no plank, stick, log or table. Pass: a shield held within
 *   {@value #WATCH} ticks, its own make. Main is expected to fail at least 7 of 10.</li>
 *   <li>(b) Swordsmith, another spend than the shield: no death; a stone sword, two stone pickaxes, 64 cobblestone and 3 bread
 *   (short of the trip's food, so Prepare holds it), two finished ingots in the furnace. Pass: an iron sword held within
 *   {@value #WATCH} ticks. Main is expected to fail at least 7 of 10.</li>
 *   <li>(c) Unhurried, a guard: killed and respawned as (a), with an iron sword and a shield, so the kit wants the chestplate's
 *   eight ingots alone; three raw iron and a coal burning in the furnace. Pass: iron taken out within {@value #WATCH} ticks, and
 *   the first time all three at once, never an ingot at a time. It must pass on main too.</li>
 *   <li>(d) Laden, a guard added on the lead's question, before any count on the change: Swordsmith's, its pack full of bricks, so
 *   the furnace refuses to give the ingots up. Pass: it goes on to the logs within {@value #WATCH} ticks, not asking the furnace
 *   for ever. It must pass on main too.</li>
 * </ul>
 * The limit, from the design: one smelt 200; three logs by hand with their walks, about 450; planks, a table and its placing,
 * the item, about 150; a pass's latency over some 30 tasks, about 300. Some 1,100; {@value #WATCH} leaves more than twice that.
 */
public final class NativeFurnaceTakenGameTests implements FabricGameTest {
    static final int WATCH = 3000;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "furnaceTakenSmelter", tickLimit = WATCH + 1200)
    public void backFromADeathItTakesItsIngotOutAndMakesTheShield(TestContext context) {
        run(context, "Smelter", true, new ItemStack[] {new ItemStack(Items.STONE_SWORD), new ItemStack(Items.STONE_PICKAXE),
                new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.COOKED_BEEF, 12), new ItemStack(Items.COBBLESTONE, 56),
                new ItemStack(Items.RAW_IRON), new ItemStack(Items.COAL)}, 0, 0,
                (player, taken) -> player.getInventory().count(Items.SHIELD) > 0, (taken, done) -> { });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "furnaceTakenSwordsmith", tickLimit = WATCH + 1200)
    public void withTwoIngotsDoneInTheFurnaceItTakesThemOutAndMakesTheSword(TestContext context) {
        run(context, "Swordsmith", false, new ItemStack[] {new ItemStack(Items.STONE_SWORD), new ItemStack(Items.STONE_PICKAXE),
                new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.BREAD, 3), new ItemStack(Items.COBBLESTONE, 64)}, 0, 2,
                (player, taken) -> player.getInventory().count(Items.IRON_SWORD) > 0, (taken, done) -> { });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "furnaceTakenUnhurried", tickLimit = WATCH + 1200)
    public void whileItsIronSmeltsItWaitsAndTakesItOutAtOnce(TestContext context) {
        run(context, "Unhurried", true, new ItemStack[] {new ItemStack(Items.IRON_SWORD), new ItemStack(Items.STONE_PICKAXE),
                new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.COOKED_BEEF, 12), new ItemStack(Items.COBBLESTONE, 56),
                new ItemStack(Items.SHIELD)}, 3, 0,
                (player, taken) -> taken > 0, (taken, done) -> context.assertTrue(taken == 3, "All three taken out at once: " + done));
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "furnaceTakenLaden", tickLimit = WATCH + 1200)
    public void withNoRoomForItsIngotsItGoesOnToTheLogs(TestContext context) {
        ItemStack[] held = new ItemStack[36];
        java.util.Arrays.setAll(held, slot -> new ItemStack(Items.BRICK, 64));
        held[0] = new ItemStack(Items.STONE_SWORD);
        held[1] = new ItemStack(Items.STONE_PICKAXE);
        held[2] = new ItemStack(Items.STONE_PICKAXE);
        held[3] = new ItemStack(Items.BREAD, 3);
        held[4] = new ItemStack(Items.COBBLESTONE, 64);
        var logs = new boolean[1];
        run(context, "Laden", false, held, 0, 2, (player, taken) -> logs[0], (taken, done) -> { }, progress -> logs[0] |= progress.contains("logs at"));
    }

    interface Done {
        boolean done(ServerPlayerEntity player, int firstTaken);
    }

    interface Then {
        void check(int firstTaken, String done);
    }

    private static void run(TestContext context, String name, boolean respawned, ItemStack[] held, int smelting, int smelted, Done done, Then then) {
        run(context, name, respawned, held, smelting, smelted, done, then, progress -> { });
    }

    private static void run(TestContext context, String name, boolean respawned, ItemStack[] held, int smelting, int smelted, Done done, Then then,
                            java.util.function.Consumer<String> seen) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 900);
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = {0}, output = {0}, firstTaken = {0}, doneAt = {-1};
        ServerPlayerEntity[] dead = new ServerPlayerEntity[1];
        StringBuilder trail = new StringBuilder();
        String[] last = {""}, summary = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativePrepareMakingsGameTests.scene(context, f, origin);
                    f.player().getInventory().clear();
                    f.player().setSpawnPoint(context.getWorld().getRegistryKey(), origin[0], -90, true, false);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On its slab"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    if (!respawned) return;
                    dead[0] = f.player();
                    dead[0].getInventory().clear();
                    dead[0].kill();
                    context.assertFalse(dead[0].isAlive(), "Killed");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player != null && player != dead[0] && player.isAlive(), "Its body, a fresh one after a death");
                    // STAGED: what it holds, and a furnace of its own, as one it had set down.
                    player.getInventory().clear();
                    for (int slot = 0; slot < held.length; slot++) player.getInventory().setStack(slot, held[slot].copy());
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    BlockPos at = furnace(origin[0]);
                    context.getWorld().setBlockState(at, Blocks.FURNACE.getDefaultState());
                    var furnace = (AbstractFurnaceBlockEntity) context.getWorld().getBlockEntity(at);
                    if (smelting > 0) {
                        furnace.setStack(0, new ItemStack(Items.RAW_IRON, smelting));
                        furnace.setStack(1, new ItemStack(Items.COAL));
                    }
                    if (smelted > 0) furnace.setStack(2, new ItemStack(Items.IRON_INGOT, smelted));
                    output[0] = smelted;
                    f.runtime.campaignForTest(f.id).placedWorkstation(at);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(1000);
                    ticks[0]++;
                    int now = context.getWorld().getBlockEntity(furnace(origin[0])) instanceof AbstractFurnaceBlockEntity furnace
                            ? furnace.getStack(2).getCount() : 0;
                    if (now < output[0] && firstTaken[0] == 0) {
                        firstTaken[0] = output[0] - now;
                        trail.append(" @").append(ticks[0]).append(" TAKEN ").append(firstTaken[0]).append(';');
                    }
                    output[0] = now;
                    var bots = f.runtime.panelBots(Actor.console());
                    String progress = bots.isEmpty() ? last[0] : bots.getFirst().goalProgress();
                    seen.accept(progress);
                    if (!progress.equals(last[0]) && trail.length() < 1200) {
                        last[0] = progress;
                        trail.append(" @").append(ticks[0]).append(' ').append(progress).append(';');
                    }
                    if (doneAt[0] < 0 && player != null && done.done(player, firstTaken[0])) doneAt[0] = ticks[0];
                    context.assertTrue(doneAt[0] >= 0 || ticks[0] >= WATCH, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    summary[0] = "done at " + doneAt[0] + ", first taken out " + firstTaken[0] + ", left in the furnace " + output[0]
                            + "; its steps:" + trail;
                    KindredMod.LOGGER.info("Furnace taken fixture {}: {}", name, GameTestMessages.cap(summary[0]));
                    f.runtime.stop();
                })
                .createAndAdd(() -> {
                    context.assertTrue(doneAt[0] >= 0, "Done within " + WATCH + " ticks: " + GameTestMessages.cap(summary[0]));
                    then.check(firstTaken[0], GameTestMessages.cap(summary[0]));
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static BlockPos furnace(BlockPos origin) {
        return origin.add(10, 0, -6);
    }
}
