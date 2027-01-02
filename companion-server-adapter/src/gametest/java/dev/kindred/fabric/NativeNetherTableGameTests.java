package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

/**
 * In plain terms: in the Nether a player that set its crafting table down for its gold takes it along again. Not while it is hunted, and not across lava.
 *
 * Technical: F-25c6n49, STAGED. It crosses by its own portal to an open floor of netherrack walled and roofed in bedrock, and is set {@value #FROM} along with a table and nine
 * nuggets of gold in its pack, a pickaxe, fed and whole; it makes its ingot by its own step. No mob but the case's own. Judged from the tick the ingot is in its pack:
 * <ul>
 * <li>GOLD: its table in its pack within {@value #BACK} ticks, and a step of its trip again within {@value #ONWARD}.</li>
 * <li>MORE: 36 nuggets. Four ingots' worth made up with its table set down once, and the table in its pack {@value #BACK} after the last of them.</li>
 * <li>PICKAXE, a guard: no gold and no pickaxe, but planks, sticks and stone for one and no table. Its pickaxe made within {@value #INGOT_BY} ticks, its table set down once, and both in its pack
 * {@value #BACK} after. In the first look at its neighbors the table was taken up as often as it was set down, and no pickaxe made.</li>
 * <li>HUNTED, a guard: as the ingot is made a zombie stands {@value #NEAR} off, after it, and does nothing (no mind of its own). The table stands for as long as the zombie lives.</li>
 * <li>HOGLIN, a guard: as HUNTED, a hoglin that is not after it. The table stands for {@value #WATCH} ticks, or as long as the hoglin lives.</li>
 * <li>LAVA, a guard: as the ingot is made it is set three from its table, two columns of lava between (STAGED). Never in it, the table standing, alive after {@value #WATCH}.</li>
 * </ul>
 */
public final class NativeNetherTableGameTests implements FabricGameTest {
    static final int FROM = 8, NEAR = 8, BACK = 200, ONWARD = 400, WATCH = 600, INGOT_BY = 600, EAST = 27, SIDE = 12, HIGH = 11;

    enum Scene { GOLD, MORE, PICKAXE, HUNTED, HOGLIN, LAVA }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherTable", tickLimit = 3000)
    public void itsGoldMadeItTakesItsTableAlong(TestContext context) { run(context, "Golder", Scene.GOLD); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherTableMore", tickLimit = 3000)
    public void forMoreGoldItsTableStaysTillItIsAllMade(TestContext context) { run(context, "Moregold", Scene.MORE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherTablePickaxe", tickLimit = 3000)
    public void aPickaxeToMakeItsTableStaysTillItIsMade(TestContext context) { run(context, "Picksmith", Scene.PICKAXE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherTableHunted", tickLimit = 3000)
    public void huntedItLeavesItsTable(TestContext context) { run(context, "Huntee", Scene.HUNTED); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherTableHoglin", tickLimit = 3000)
    public void withAHoglinAboutItLeavesItsTable(TestContext context) { run(context, "Hogwary", Scene.HOGLIN); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherTableLava", tickLimit = 3000)
    public void withLavaBetweenItLeavesItsTable(TestContext context) { run(context, "Parted", Scene.LAVA); }

    private static BlockState at(int x, int y, int z) {
        return (x == -8 || x == EAST || y == -4 || y == HIGH || Math.abs(z) == SIDE ? Blocks.BEDROCK : y < 0 ? Blocks.NETHERRACK : Blocks.AIR).getDefaultState();
    }

    private static void ground(ServerWorld world, BlockPos portal, boolean build) {
        for (int x = (portal.getX() - 8) >> 4; x <= (portal.getX() + EAST) >> 4; x++)
            for (int z = (portal.getZ() - SIDE) >> 4; z <= (portal.getZ() + SIDE) >> 4; z++) world.setChunkForced(x, z, build);
        if (!build) return;
        for (int x = -8; x <= EAST; x++) for (int y = -4; y <= HIGH; y++) for (int z = -SIDE; z <= SIDE; z++)
            world.setBlockState(portal.add(x, y, z), at(x, y, z), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
    }

    private static boolean holds(ServerPlayerEntity player, net.minecraft.item.Item item) { return player.getInventory().count(item) > 0; }

    private static void run(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2900);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " goal at ", "F-25c6n49", "native_place COMPLETED [Place a crafting table]");
        BlockPos[] p = {null}, table = {null};
        MobEntity[] mob = {null};
        long[] arrived = {-1}, set = {-1}, made = {-1}, back = {-1}, onward = {-1};
        String[] verdict = {null};
        boolean[] hidden = {false}, lava = {false};
        float[] low = {20};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    BlockPos portal = p[0] = NativeFortressWalkGameTests.standFor(lit);
                    FixtureGround.keep(context, nether, portal.add(-9, -5, -SIDE - 1), portal.add(EAST + 1, HIGH + 1, SIDE + 1));
                    ground(nether, portal, true);
                    NativeFortressWalkGameTests.portal(context, nether, portal);
                    FixtureGround.whenDone(context, () -> ground(nether, portal, false));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER, "Through to the Nether: " + doing(f));
                    arrived[0] = context.getTick();
                })
                .createAndAdd(() -> { if (context.getTick() - arrived[0] < 40 || f.player().age <= 80) throw new GameTestException("Coming out"); })
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    for (int s = 0; s < 36; s++) if (inventory.getStack(s).isIn(ItemTags.PICKAXES)) inventory.setStack(s, ItemStack.EMPTY);
                    if (scene == Scene.PICKAXE) {
                        inventory.insertStack(new ItemStack(Items.CRIMSON_PLANKS, 4));
                        inventory.insertStack(new ItemStack(Items.STICK, 15));
                    } else {
                        inventory.insertStack(new ItemStack(Items.STONE_PICKAXE));
                        inventory.insertStack(new ItemStack(Items.CRAFTING_TABLE));
                        inventory.insertStack(new ItemStack(Items.GOLD_NUGGET, scene == Scene.MORE ? 36 : 9));
                    }
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    BlockPos from = p[0].add(FROM, 0, 0);
                    player.refreshPositionAndAngles(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long t = context.getTick() - set[0];
                    boolean dead = player == null || !player.isAlive(), standing = false;
                    if (!dead) {
                        var nether = player.getServerWorld();
                        for (var other : nether.getEntitiesByClass(MobEntity.class, new Box(p[0]).expand(48), m -> m != mob[0])) other.discard();
                        lava[0] |= player.isInLava();
                        low[0] = Math.min(low[0], player.getHealth());
                        if (table[0] == null) for (BlockPos near : BlockPos.iterate(player.getBlockPos().add(-5, -2, -5), player.getBlockPos().add(5, 3, 5)))
                            if (nether.getBlockState(near).isOf(Blocks.CRAFTING_TABLE)) { table[0] = near.toImmutable(); break; }
                        if (made[0] < 0 && !(scene == Scene.MORE && holds(player, Items.GOLD_NUGGET)) && (scene != Scene.MORE || FollowUps.goldPiece(player)) && holds(player, scene == Scene.MORE ? Items.STONE_PICKAXE : scene == Scene.PICKAXE ? Items.STONE_PICKAXE : Items.GOLD_INGOT)) {
                            made[0] = t;
                            if (table[0] != null) hidden[0] = !stage(scene, nether, player, p[0], table[0], mob);
                        }
                        standing = table[0] != null && nether.getBlockState(table[0]).isOf(Blocks.CRAFTING_TABLE);
                        if (scene == Scene.HUNTED && mob[0] != null && mob[0].isAlive()) mob[0].setTarget(player); // STAGED: after it all along.
                        if (made[0] >= 0 && back[0] < 0 && holds(player, Items.CRAFTING_TABLE)) back[0] = t;
                        if (made[0] >= 0 && onward[0] < 0 && doing(f).contains(" for a fortress")) onward[0] = t;
                    }
                    if (verdict[0] == null) {
                        boolean gone = mob[0] != null && !mob[0].isAlive();
                        long since = t - made[0];
                        String failure = hidden[0] ? "STAGING: its mob out of its sight" : dead ? "Died" : lava[0] ? "In the lava" : made[0] < 0 ? t >= INGOT_BY ? scene == Scene.PICKAXE ? "No pickaxe" : "STAGING: no ingot made" : null : table[0] == null ? "STAGING: no table set down" : switch (scene) {
                            case GOLD -> back[0] < 0 && since >= BACK ? "Its table left" : onward[0] < 0 && since >= ONWARD ? "Not on its trip again" : back[0] >= 0 && onward[0] >= 0 ? "" : null;
                            case MORE, PICKAXE -> lines.stream().filter(l -> l.contains("[Place a crafting table]")).count() > 1 ? "Its table set down more than once"
                                    : back[0] >= 0 ? "" : since >= BACK ? "Its table left" : null;
                            case HUNTED, HOGLIN -> gone ? since < 20 ? "STAGING: the mob gone at once" : "" : !standing ? "Its table taken up with the mob there" : since >= WATCH ? "" : null;
                            case LAVA -> !standing ? "Its table taken across the lava" : since >= WATCH ? "" : null;
                        };
                        if (failure == null) throw new GameTestException("Watching: " + t);
                        String told = String.format(Locale.ROOT, "%d ticks; ingot at %d, table back at %d, on at %d; table standing %s, mob gone %s, least health %.1f; %s; %s", t, made[0], back[0], onward[0],
                                standing, gone, low[0], dead ? "-" : doing(f), String.join("; ", lines.stream().filter(l -> l.startsWith("F-25c6n49")).limit(3).toList()));
                        KindredMod.LOGGER.info("Nether table fixture ({}): {}: {}", scene, failure.isEmpty() ? "AS MEANT" : failure, told);
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + told + "; " + String.join("; ", lines.stream().filter(l -> l.contains(" goal at "))
                                .map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList()));
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (mob[0] != null) mob[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** STAGED, in the tick its ingot is made: the case's own mob, or the lava between it and its table. */
    private static boolean stage(Scene scene, ServerWorld nether, ServerPlayerEntity player, BlockPos portal, BlockPos table, MobEntity[] mob) {
        if (scene == Scene.LAVA) {
            player.refreshPositionAndAngles(table.getX() - 2.5, portal.getY(), table.getZ() + 0.5, -90, 0);
            for (int x = -2; x <= -1; x++) for (int z = -SIDE + 1; z < SIDE; z++) nether.setBlockState(new BlockPos(table.getX() + x, portal.getY() - 1, portal.getZ() + z), Blocks.LAVA.getDefaultState());
        } else if (scene == Scene.HUNTED || scene == Scene.HOGLIN) {
            mob[0] = scene == Scene.HUNTED ? EntityType.ZOMBIE.create(nether) : EntityType.HOGLIN.create(nether);
            // On the side with room for it: eight on from a table set down late it stood behind the hall's wall, unseen, and the guard judged nothing (7 of the first count's 20).
            boolean room = player.getX() + NEAR < portal.getX() + EAST - 1;
            mob[0].refreshPositionAndAngles(player.getX() + (room ? NEAR : -NEAR), portal.getY(), player.getZ(), room ? 90 : -90, 0);
            mob[0].setPersistent();
            mob[0].setAiDisabled(true);
            nether.spawnEntity(mob[0]);
            return player.canSee(mob[0]);
        }
        return true;
    }

    private static String doing(NativePaidSkillsGameTests.Fixture f) { return f.runtime.panelBots(Actor.console()).getFirst().goalProgress(); }
}
