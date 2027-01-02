package dev.kindred.fabric;

import com.google.gson.JsonArray;
import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: a player with no pickaxe that has shut itself in from more mobs than it can fight gets away from them, though they stay after
 * it; and it opens its own wall again with its bare hands once they are gone.
 *
 * Technical: F-25c4hx, after e40c19's 606 Sol at 255, 0, -143 (iron sword, shield, some armour, 497 cobblestone, no pickaxe, 18.5 health, nothing to
 * eat). STAGED: a tunnel one wide and two high in solid stone, a dead end three behind the player, opening five before it on a dark cave with
 * three zombies in it, their AI on, their target set on the player each tick; easy. The wall it puts up is its own. The mobs come once it has noted its
 * tunnel as a narrow place by its own look, as in {@link NativeFightsFromDigGameTests}. Judged from the tick its wall is closed.
 */
public final class NativeShutInGameTests implements FabricGameTest {
    /** Ticks it has to be this far from the nearest of them, blocks. */
    static final int WITHIN = 9_000, AWAY = 16;
    private static final int REACHES = 30, SEEN_FOR = 1_000, WAITS = 1_200, SEEN_LEAST = 20, UNSEEN = 60, REOPENS = 8;

    /** The crowd outside: alive and {@value #AWAY} from the nearest of them within {@value #WITHIN} ticks. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "shutInCrowd", tickLimit = WITHIN + 2_500)
    public void withACrowdAfterItAndNoPickaxeItGetsAway(TestContext context) { run(context, "Shutter", false); }

    /** The same in the end of its dig, a hole over its head as 606 Sol's had, so that a block of its own wall is there, set aside. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "shutInRoof", tickLimit = WITHIN + 2_500)
    public void withABlockOfItsWallOverItsHeadItGetsAwayToo(TestContext context) { run(context, "Roofer", false); }

    /**
     * The guard: once it waits no longer, its wall on the far side is broken open and one of them stands down that way (STAGED, both then; that end runs
     * ten back). Shut in again with too little seen, that side is broken open again, {@value #REOPENS} times at most (F-22c280). While it sees one of them it begins no step of its plan, it defends itself as before; and it lives. With a pickaxe it digs away as before: {@link NativeFightsFromDigGameTests#onceItDigsAwayItDoesNotStepBackIntoTheDigItLeft}.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "shutInSeen", tickLimit = WITHIN + 2_500)
    public void withOneOfThemInSightItsPlanWaits(TestContext context) { run(context, "Seer", true); }

    /**
     * Nothing outside, no pickaxe: it leaves by its own wall. {@link NativeOwnShelterGameTests}' first case, STAGED further: no pickaxe and nothing to make
     * one of, its early moves elsewhere (F-25c4fp) spent, as e40c19's 404 Sol had them, and its wall of cobblestone, which a bare hand digs but doesn't harvest.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "shutInAlone", tickLimit = NativeOwnShelterGameTests.WITHIN + 600)
    public void withNothingOutsideItOpensItsWallByHand(TestContext context) { alone(context, false); }

    /**
     * The same after a crowd it has waited long enough for, gone again: the side they were on is no longer shut to it. STAGED: that wait over as it starts, and
     * they are taken to have been north-west, where both its walls that open lie: on the far side it has none.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "shutInGone", tickLimit = NativeOwnShelterGameTests.WITHIN + 600)
    public void onceTheyAreGoneItOpensItsWallTowardThem(TestContext context) { alone(context, true); }

    private static void alone(TestContext context, boolean gone) {
        NativeNoStepGameTests.play(context, "kindred-8675309", new BlockPos(44, 21, 3), "shelter-out", NativeOwnShelterGameTests.WITHIN, replay -> {
            var wall = new JsonArray();
            for (var aside : replay.getAsJsonObject("memory").getAsJsonArray("blocked")) wall.add(aside.getAsJsonObject().get("at"));
            replay.getAsJsonObject("memory").add("wall", wall);
            replay.addProperty("shelter", "out");
            var kept = new JsonArray();
            for (var one : replay.getAsJsonArray("inventory")) {
                String id = one.getAsJsonObject().getAsJsonObject("stack").get("id").getAsString();
                if (!id.endsWith("_pickaxe") && !id.endsWith("_planks") && !id.endsWith("stick")) kept.add(one);
            }
            replay.add("inventory", kept);
        }, (world, feet, campaign) -> {
            if (gone) campaign.waitedForTest(feet, Vec3d.ofCenter(feet.add(-28, 0, -28)));
            // STAGED: its early moves spent, as 404 Sol's were, each refused from behind its wall.
            context.runAtEveryTick(() -> {
                var early = campaign.noStepForTest();
                while (early.moves() < dev.kindred.core.survival.NoStep.MOVES) for (long tick : new long[] {0, dev.kindred.core.survival.NoStep.STAND}) {
                    early.none(tick, () -> new dev.kindred.core.survival.NoStep.Seen(true, false, false, false, false, false, 20, false, false, false, false, false, false, false));
                }
            });
            for (BlockPos cell : BlockPos.iterate(feet.add(-3, -2, -3), feet.add(3, 4, 3))) {
                if (world.getBlockState(cell).isOf(Blocks.DIRT)) world.setBlockState(cell, Blocks.COBBLESTONE.getDefaultState());
            }
        });
    }

    private static void run(TestContext context, String name, boolean opened) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WITHIN + 2_000);
        BlockPos[] origin = new BlockPos[1];
        String[] doing = {""};
        List<MobEntity> mobs = new ArrayList<>();
        int[] joined = {0}, ticks = {-1}, shut = {-1}, away = {-1}, died = {-1}, open = {-1}, began = {0}, seen = {0}, inSight = {0}, noted = {0}, unseen = {0}, reopened = {0};
        double[] nearest = {0};
        float[] lowest = {20};
        boolean[] told = {false};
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
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    int r = REACHES;
                    FixtureGround.keep(context, o.add(-r - 1, -9, -r - 1), o.add(r + 1, 25, r + 1));
                    for (BlockPos cell : BlockPos.iterate(o.add(-r, -8, -r), o.add(r, 24, r))) {
                        int x = cell.getX() - o.getX(), y = cell.getY() - o.getY(), z = cell.getZ() - o.getZ();
                        boolean tunnel = z == 0 && x >= (opened ? -10 : name.equals("Roofer") ? 0 : -3) && x <= 4 && y >= 0 && y <= 1 || name.equals("Roofer") && x == 0 && z == 0 && y >= 2 && y <= 4, cave = x >= 5 && x <= 14 && Math.abs(z) <= 5 && y >= 0 && y <= 3;
                        world.setBlockState(cell, tunnel || cave ? Blocks.AIR.getDefaultState() : Blocks.STONE.getDefaultState(), 2);
                    }
                    world.getEntitiesByClass(MobEntity.class, new Box(o).expand(r + 32), e -> true).forEach(MobEntity::discard);
                    world.setTimeOfDay(1000);
                    var server = world.getServer();
                    var difficulty = world.getDifficulty();
                    FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true)); // The server's own, for the tests after this one.
                    server.setDifficulty(net.minecraft.world.Difficulty.EASY, true);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(2, new ItemStack(Items.COBBLESTONE, 64));
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.setHealth(18.5F);
                    player.getHungerManager().setFoodLevel(17);
                    player.getHungerManager().setSaturationLevel(0);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "In its tunnel"))
                .createAndAdd(() -> FixtureGround.lightSettled(context, f.player().getBlockPos()))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    noted[0] = context.getWorld().getServer().getTicks();
                })
                .createAndAdd(() -> {
                    context.assertTrue(NativeFightsFromDigGameTests.snug(f) != null || context.getWorld().getServer().getTicks() - noted[0] > 100, "Its own look at its tunnel");
                    if (ticks[0] >= 0) return;
                    ticks[0] = 0;
                    for (int z = -1; z <= 1; z++) mobs.add(NativeFightsFromDigGameTests.spawn(context, EntityType.ZOMBIE, origin[0].add(9, 0, 2 * z), f));
                    context.runAtEveryTick(() -> {
                        if (told[0] || died[0] >= 0) return;
                        ticks[0]++;
                        var player = f.player();
                        if (player == null || !player.isAlive()) { died[0] = ticks[0]; return; }
                        var world = context.getWorld();
                        world.setTimeOfDay(1000);
                        lowest[0] = Math.min(lowest[0], player.getHealth());
                        mobs.stream().filter(MobEntity::isAlive).forEach(mob -> mob.setTarget(player));
                        nearest[0] = mobs.stream().filter(MobEntity::isAlive).mapToDouble(player::distanceTo).min().orElse(99);
                        String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                        if (shut[0] < 0 && progress.contains("wait behind the wall")) shut[0] = ticks[0];
                        if (shut[0] >= 0 && away[0] < 0 && nearest[0] >= AWAY) away[0] = ticks[0] - shut[0];
                        boolean sees = mobs.stream().anyMatch(mob -> mob.isAlive() && player.canSee(mob));
                        if (opened && open[0] < 0 && shut[0] >= 0 && ticks[0] - shut[0] > WAITS && progress.endsWith("by hand")) {
                            open[0] = ticks[0];
                            for (BlockPos cell : BlockPos.iterate(player.getBlockPos().west(), origin[0].add(-10, 1, 0))) world.setBlockState(cell, Blocks.AIR.getDefaultState());
                            mobs.add(NativeFightsFromDigGameTests.spawn(context, EntityType.ZOMBIE, origin[0].add(-9, 0, 0), f));
                        }
                        inSight[0] = sees ? inSight[0] + 1 : 0;
                        if (open[0] >= 0 && sees) seen[0]++;
                        // STAGED: shut in again before it had seen one long enough to be asked about, the same side broken open once more (F-22c280).
                        unseen[0] = open[0] < 0 || sees ? 0 : unseen[0] + 1;
                        if (unseen[0] >= UNSEEN && seen[0] <= SEEN_LEAST && reopened[0] < REOPENS) {
                            unseen[0] = 0;
                            reopened[0]++;
                            for (BlockPos cell : BlockPos.iterate(player.getBlockPos().west(), origin[0].add(-10, 1, 0))) world.setBlockState(cell, Blocks.AIR.getDefaultState());
                        }
                        // Five ticks on: it looks once in a few.
                        if (open[0] >= 0 && inSight[0] > 5 && progress.contains("Gather logs") && !progress.equals(doing[0])) began[0]++;
                        doing[0] = progress;
                    });
                })
                .createAndAdd(() -> context.assertTrue(died[0] >= 0 || (opened ? open[0] >= 0 && ticks[0] - open[0] > SEEN_FOR : away[0] >= 0) || shut[0] < 0 && ticks[0] > 1_500
                        || shut[0] >= 0 && ticks[0] - shut[0] > WITHIN, "Watched: " + ticks[0]))
                .createAndAdd(() -> {
                    if (!told[0]) {
                        told[0] = true;
                        KindredMod.LOGGER.info("SHUTIN {}: shut at {}, away {} ticks after, died at {}, nearest {} at the end, {} alive, lowest health {}, opened at {} and again {} times, one in sight for {} ticks, {} steps of its plan begun then, at {} from its start after {} ticks | {}",
                                name, shut[0], away[0], died[0], String.format("%.1f", nearest[0]), mobs.stream().filter(MobEntity::isAlive).count(), lowest[0], open[0], reopened[0], seen[0], began[0],
                                f.player() == null ? "-" : f.player().getBlockPos().subtract(origin[0]).toShortString(), ticks[0], f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    }
                    mobs.forEach(MobEntity::discard);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> {
                    context.assertTrue(shut[0] >= 0, name + ": STAGING: it never shut itself in");
                    context.assertTrue(died[0] < 0, name + ": died at " + died[0] + ", shut in at " + shut[0]);
                    if (opened) {
                        context.assertTrue(open[0] >= 0 && seen[0] > SEEN_LEAST, name + ": STAGING: opened at " + open[0] + ", one in sight for " + seen[0] + " ticks");
                        context.assertTrue(began[0] == 0, name + ": " + began[0] + " steps of its plan begun with one of them in sight");
                    }
                    else context.assertTrue(away[0] >= 0, name + ": the nearest " + String.format("%.1f", nearest[0]) + " off " + (ticks[0] - shut[0]) + " ticks after it shut itself in");
                })
                .completeIfSuccessful();
    }
}
