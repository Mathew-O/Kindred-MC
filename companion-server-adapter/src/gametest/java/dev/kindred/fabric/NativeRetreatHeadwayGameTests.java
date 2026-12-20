package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: an AI player that steps back and gets nowhere, a zombie in its way, does not keep pushing against it
 * while it is hit; and one that is knocked about as it steps back but gets away still gets away.
 *
 * Technical: F-25c4dh9. In the gate-main-8d5faef8 traces, 7 of 15 zombie deaths in winnable scenes were one
 * `native_retreat` running to the death: sprint on, horizontal speed about 0, a zombie within a block, health falling
 * two a second for 3 to 12 s (e40a17-7bc5b42-505-sol-120198: 12 s from 20 health, four zombies, armour 6). The retreat
 * claimed progress every tick and only blocks counted against its goal cell, so a zombie standing in the way held it
 * there. Both cases drive one retreat directly ({@code nativeRetreat}), as the survival layer offers it, and watch it
 * tick by tick: the skill running, the player's horizontal speed, the nearest zombie. STAGED (placed by the fixture).
 */
public final class NativeRetreatHeadwayGameTests implements FabricGameTest {

    /**
     * A 1-wide stone corridor running east from the player's cell to a dead end three cells on; two zombies in it, the
     * near one in the cell east of the player, both after the player and pressing in; the player told to retreat one block
     * east, into them. Passes if the retreat
     * does not run 20 ticks or more on end with no headway (speed under 0.06) while the zombie is within 1.6.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "retreatHeadwayInto", tickLimit = 1200)
    public void aRetreatIntoAZombieInItsWayEndsRatherThanPushingOn(TestContext context) {
        run(context, "Pinned", true);
    }

    /**
     * The same corridor opening east into an open stone room; a zombie (with its AI, after the player) in the cell west of
     * it; the player told to retreat one block east, away from it. Knocked about as it goes, it still gets there: passes
     * if the retreat completes (arrived).
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "retreatHeadwayAway", tickLimit = 1200)
    public void aRetreatAwayFromAZombieThatIsHitAsItGoesStillGetsThere(TestContext context) {
        run(context, "Chased", false);
    }

    /**
     * A retreat begun east from the player's cell, and the player then dropped into a 1-wide shaft three deep beside it
     * (e40a17-7bc5b42-505-sol-120198, traced inside the retreat: begun at y -48 by its stair tunnel, it went three down
     * the shaft east of it, and the retreat aimed 1.1 across and three up for 12 s at speed 0 until it died). Passes if
     * the retreat does not run 20 ticks or more on end with no headway (speed under 0.06).
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "retreatHeadwayKnocked", tickLimit = 1200)
    public void aRetreatWhoseBodyDroppedBelowItsGoalEndsRatherThanPushingOn(TestContext context) {
        run(context, "Knocked", null);
    }

    /**
     * Guard: a retreat begun east from the player's cell into the open room, and the player jumping two ticks on (vertical
     * velocity 0.42, a player's own jump), nothing in its way. In the air it is in the band its retreat runs through and
     * it still gets there: passes if the retreat completes (arrived).
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "retreatHeadwayJumped", tickLimit = 1200)
    public void aRetreatWhoseBodyJumpsAsItGoesStillGetsThere(TestContext context) {
        run(context, "Jumped", Boolean.FALSE, true);
    }

    private static void run(TestContext context, String name, Boolean into) {
        run(context, name, into, false);
    }

    private static void run(TestContext context, String name, Boolean into, boolean jump) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        ServerPlayerEntity[] body = {null};
        ZombieEntity[] zombie = {null, null};
        long[] since = {-1};
        int[] stuck = {0}, longest = {0}, retreatTicks = {0};
        String[] last = {""};
        String[] firstResult = {null};
        long[] knockAt = {Long.MAX_VALUE};
        StringBuilder trace = new StringBuilder();
        boolean[] logged = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    context.assertTrue(f.player().isOnGround(), "Standing");
                    since[0] = context.getWorld().getTime();
                })
                .createAndAdd(() -> context.assertTrue(context.getWorld().getTime() - since[0] >= 80, "Past the join's spared ticks"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = context.getAbsolutePos(new BlockPos(6, 3, 10));
                    stage(context, o, into == null || into);
                    // The jump's headroom: the corridor and the room open to the sky two above the floor.
                    if (jump) for (BlockPos c : BlockPos.iterate(o.add(-2, 2, -3), o.add(7, 4, 3))) world.setBlockState(c, net.minecraft.block.Blocks.AIR.getDefaultState());
                    if (into == null) {
                        // The shaft: a 1-wide hole three deep in the floor, south of the player's cell.
                        for (int y = -3; y <= -1; y++) world.setBlockState(o.add(0, y, 1), net.minecraft.block.Blocks.AIR.getDefaultState());
                        for (int y = 0; y <= 1; y++) world.setBlockState(o.add(0, y, 1), net.minecraft.block.Blocks.AIR.getDefaultState());
                    }
                    world.setTimeOfDay(18000);
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.selectedSlot = 0;
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.clearStatusEffects();
                    player.setHealth(player.getMaxHealth());
                    player.getHungerManager().setFoodLevel(16);
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, into == Boolean.FALSE ? -90 : 90, 0);
                    body[0] = player;
                    // Pinned: two zombies in the corridor east, the near one in the retreat's cell, both after the player and
                    // pressing in. Chased: one in the cell west, after it.
                    BlockPos[] at = into == null || jump ? new BlockPos[0] : into ? new BlockPos[]{o.east(), o.east(2)} : new BlockPos[]{o.west()};
                    for (int k = 0; k < at.length; k++) {
                        var z = EntityType.ZOMBIE.create(world);
                        z.refreshPositionAndAngles(at[k].getX() + 0.5, at[k].getY(), at[k].getZ() + 0.5, into ? 90 : -90, 0);
                        z.setPersistent();
                        z.setTarget(player);
                        world.spawnEntity(z);
                        zombie[k] = z;
                    }
                    since[0] = world.getTime();
                    int sent = f.runtime.nativeRetreat(f.source, f.id, "east", 1);
                    if (into == null || jump) knockAt[0] = world.getTime() + 2;
                    KindredMod.LOGGER.info("Retreat headway ({}): told to retreat east from {}, {}; sent {}", name, o.toShortString(),
                            into == null || jump ? "no zombie" : into ? "a zombie in the cell east" : "a zombie in the cell west", sent);
                })
                .createAndAdd(() -> {
                    var player = body[0];
                    long waited = context.getWorld().getTime() - since[0];
                    boolean dead = player.isDead() || player.isRemoved() || f.player() != player;
                    if (!dead && jump && context.getWorld().getTime() == knockAt[0]) {
                        // STAGED: a jump of its own height, mid-retreat.
                        player.setVelocity(player.getVelocity().x, 0.42, player.getVelocity().z);
                        player.velocityModified = true;
                        KindredMod.LOGGER.info("Retreat headway ({}): jumped, on the ground {}", name, player.isOnGround());
                    } else if (!dead && context.getWorld().getTime() == knockAt[0]) {
                        // STAGED: down the shaft beside it mid-retreat, as 120198 went.
                        BlockPos o = context.getAbsolutePos(new BlockPos(6, 3, 10));
                        player.requestTeleport(o.getX() + 0.5, o.getY() - 3, o.getZ() + 1.5);
                        KindredMod.LOGGER.info("Retreat headway ({}): dropped three down the shaft beside it", name);
                    }
                    String skill = dead ? "" : f.runtime.nativeSkillForTest(f.id);
                    if (!dead && waited <= 200) {
                        double speed = player.getVelocity().horizontalLength();
                        double near = java.util.Arrays.stream(zombie).filter(z -> z != null && z.isAlive()).mapToDouble(z -> z.distanceTo(player)).min().orElse(99);
                        boolean retreating = "native_retreat".equals(skill) && "RUNNING".equals(f.runtime.nativeTaskForTest(f.id)[1]);
                        if (retreating) retreatTicks[0]++;
                        stuck[0] = retreating && speed < 0.06 && (into == null || jump || near <= 1.6) ? stuck[0] + 1 : 0;
                        longest[0] = Math.max(longest[0], stuck[0]);
                        if (waited % 10 == 0 && trace.length() < 1200) trace.append(String.format(java.util.Locale.ROOT, " %d:%s/%s/v%.2f/d%.1f/%.1fhp",
                                waited, skill.replace("native_", ""), f.runtime.nativeTaskForTest(f.id)[1], speed, near, player.getHealth()));
                        last[0] = String.valueOf(f.runtime.nativeLastResult(f.id));
                        if (firstResult[0] == null && "native_retreat".equals(skill) && !"RUNNING".equals(f.runtime.nativeTaskForTest(f.id)[1])
                                && waited > 0) firstResult[0] = f.runtime.nativeTaskForTest(f.id)[1] + " " + last[0];
                    }
                    context.assertTrue(dead || waited > 200, "Watching: " + waited);
                    if (!logged[0]) {
                        logged[0] = true;
                        KindredMod.LOGGER.info("Retreat headway ({}): longest stretch with no headway and the zombie in reach {} ticks; retreat running {} ticks; last result {};{}",
                                name, longest[0], retreatTicks[0], last[0], trace);
                    }
                    if (into == null || into) {
                        context.assertTrue(longest[0] < 20, "The retreat pushed on " + longest[0] + " ticks with no headway:" + trace);
                    } else {
                        context.assertTrue(firstResult[0] != null && firstResult[0].contains("arrived=true"),
                                "Got there, knocked about as it went: " + firstResult[0] + ";" + trace);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> {
                    for (var z : zombie) if (z != null) z.discard();
                    FixtureGround.restore(context);
                })
                .completeIfSuccessful();
    }

    /**
     * Round {@code o}, the player's feet: stone all round, a stone floor, a stone roof at y 2; a 1-wide corridor from x -2
     * to x 2 at z 0. {@code into}: a dead end at x 3. Otherwise the corridor opens at x 2 into a room to x 7, z -3 to 3.
     */
    private static void stage(TestContext context, BlockPos o, boolean into) {
        var world = context.getWorld();
        FixtureGround.keep(context, o.add(-4, -2, -5), o.add(9, 4, 5));
        var stone = Blocks.STONE.getDefaultState();
        var air = Blocks.AIR.getDefaultState();
        for (BlockPos c : BlockPos.iterate(o.add(-4, -2, -5), o.add(9, 4, 5))) world.setBlockState(c, stone);
        for (int x = -2; x <= 2; x++) for (int y = 0; y <= 1; y++) world.setBlockState(o.add(x, y, 0), air);
        if (!into) for (BlockPos c : BlockPos.iterate(o.add(2, 0, -3), o.add(7, 1, 3))) world.setBlockState(c, air);
    }
}
