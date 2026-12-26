package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** F-25c4ep: getting out of the water, it keeps at it until it stands, each bob at the surface no other step's turn. */
public final class NativeCoveGameTests implements FabricGameTest {
    /**
     * The cove at 161, 62, 75 on seed 31102026 (e40c12r), x 146 to 186 along each row and z 56 to 95 down them: water, or how
     * high the sand stands over the water's top cell, no more than 14. STAGED at its south-west end only: a low shore where the
     * saved ground has steep sand and the river runs on out of it.
     */
    private static final String[] COVE = {
            "579999999999999999999aaaaaabbccddeeeeeeee",
            "4688889999999999999aaaaabbbccddeeeeeeeeee",
            "457788999999999999aaaaabbcdddeeeeeeeeeeee",
            "34677899999999999aaaaaabcdeeeeeeeeeeeeeee",
            "2456789999999999aaaaabbbdeeeeeeeeeeeeeeee",
            "24567899999999aaaaaabbbcdeeeeeeeeeeeeeeee",
            "245678999999aaaaaaabbbbcdeeeeeeeeeeeeeeee",
            "3356789999aaaaaaaaabbbcdeeeeeeeeeeeeeeeee",
            "334689999aaaaaaaabbbbccdeeeeeeeeeeeeeeeee",
            "334689999aaaaaaabbbbbccdeeeeeeeeeeeeeeeee",
            "23568999aaaaaabbbbbbbccdeeeeeeeeeeeeeeeee",
            "23578999aaaaabbbbbbbcccdeeeeeeeeeeeeeeeee",
            "23578999aaaabbbbbbbbcccdeeeeeeeeeeeeeeeee",
            "~456899aaaaaaabbbbbbbbbbdeeeeeeeeeeeeeeee",
            "4556789aaabaaaaaaaa~~~~~beeeeeeeeeeeeeeee",
            "5556789aaabaaa96~~~~~~~~eeeeeeeeeeeeeeeee",
            "5566789aaabaa96~~~~~~~~eeeeeeeeeeeeeeeeee",
            "6667789aaabaa11~~~~~~~~eeeeeeeeeeeeeeeeee",
            "667789aaabb300~~~~~~~~eeeeeeeeeeeeeeeeeee",
            "678889aaabba10~~~~~~~~eeeeeeeeeeeeeeeeeee",
            "669999aaabba1~~~~~~~~eeeeeeeeeeeeeeeeeeee",
            "678999aaaaa6~~~~~~~~~eeeeeeeeeeeeeeeeeeee",
            "678899aa9970~~~~~~~~eeeeeeeeeeeeeeeeeeeee",
            "677889a9860~~~~~~~~~eeeeeeeeeeeeeeeeeeeee",
            "667789a96~~~~~~~~~~eeeeeeeeeeeeeeeeeeeeee",
            "67777885~~~~~~~~~~~eeeeeeeeeeeeeeeeeeeeee",
            "6777764~~~~~~~~~~~~eeeeeeeeeeeeeeeeeeeeee",
            "778753~~~~~~~~~~~~eeeeeeeeeeeeeeeeeeeeeee",
            "89a6~~~~~~~~~~~~~~eeeeeeeeeeeeeeeeeeeeeee",
            "664~~~~~~~~~~~~~1eeeeeeeeeeeeeeeeeeeeeeee",
            "3~~~~~~~~~~~~~~9eeeeeeeeeeeeeeeeeeeeeeeee",
            "~~~~~~~~~~~~~3adeeeeeeeeeeeeeeeeeeeeeeeee",
            "~~~~~~~~~~~~7bdeeeeeeeeeeeeeeeeeeeeeeeeee",
            "~~~~~~~~~~48acdeeeeeeeeeeeeeeeeeeeeeeeeee",
            "~~~~~~~~37abbcdeeeeeeeeeeeeeeeeeeeeeeeeee",
            "~~~~~~369abccddeeeeeeeeeeeeeeeeeeeeeeeeee",
            "~~~~008abbccdddeeeeeeeeeeeeeeeeeeeeeeeeee",
            "~~~111aabcccddeeeeeeeeeeeeeeeeeeeeeeeeeee",
            "~11111bbbcccddeeeeeeeeeeeeeeeeeeeeeeeeeee",
            "111111bbccccddeeeeeeeeeeeeeeeeeeeeeeeeeee"
    };
    private static final int WEST = -20, NORTH = -20, DEEP = 5;

    /**
     * STAGED after e40c13's 404 Kindred, shot by a skeleton as the water step and "Back off" took turns: afloat in a pool five
     * deep, the shore level with the water four blocks off, a skeleton on it six off and after it; a stone sword, a shield, an
     * iron chestplate, full health. Alive after 1,200 ticks, and out of the water or rid of the skeleton.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "coveSkeleton", tickLimit = 2000)
    public void afloatByAShoreWithASkeletonOnItItLives(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 700);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 10, 40)); // The water's top cell in the pool's middle.
        var mob = new net.minecraft.entity.mob.SkeletonEntity[1];
        int[] n = new int[1];
        float[] least = {20};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Archer"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, o.add(-14, -7, -14), o.add(14, 8, 14));
                    FixtureGround.simulated(context, o.add(-14, -7, -14), o.add(14, -7, 14));
                    for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) for (int y = -7; y <= 8; y++) {
                        boolean pool = Math.abs(x) <= 3 && Math.abs(z) <= 3 && y >= -4 && y <= 0;
                        boolean wall = (Math.abs(x) == 14 || Math.abs(z) == 14) && y <= 4;
                        world.setBlockState(o.add(x, y, z), (wall ? Blocks.OBSIDIAN : pool ? Blocks.WATER : y > 0 ? Blocks.AIR : Blocks.STONE).getDefaultState());
                    }
                    world.setTimeOfDay(6000);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 8));
                    inventory.setStack(3, new ItemStack(Items.COBBLESTONE, 16));
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(PlayerRuntime.inDeepWater(f.player()) && !f.player().isOnGround(), "Afloat"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    var world = context.getWorld();
                    mob[0] = net.minecraft.entity.EntityType.SKELETON.create(world);
                    mob[0].refreshPositionAndAngles(o.getX() + 6.5, o.getY() + 1, o.getZ() + 0.5, 90, 0);
                    mob[0].equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                    mob[0].equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET)); // By day, it does not burn.
                    mob[0].setPersistent();
                    world.spawnEntity(mob[0]);
                    mob[0].setTarget(f.player());
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    context.assertTrue(player != null && !player.isDead() && player.getBlockPos().isWithinDistance(o, 40), "Shot: " + seen);
                    least[0] = Math.min(least[0], player.getHealth());
                    var bots = f.runtime.panelBots(Actor.console());
                    if (n[0]++ % 60 == 0) seen.append(n[0]).append(": ").append(bots.isEmpty() ? "" : bots.getFirst().goalProgress()).append(" @ ")
                            .append(player.getBlockPos().subtract(o).toShortString()).append(" health ").append((int) player.getHealth()).append("; ");
                    context.assertTrue(n[0] >= 1200, "Watching");
                    context.assertTrue(!mob[0].isAlive() || player.isOnGround() && !player.isTouchingWater(), "Still in the water, the skeleton alive: " + seen);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("F-25c4ep Skeleton: alive after {} ticks, least health {}, the skeleton {}", n[0], least[0], mob[0].isAlive() ? "alive" : "dead");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * STAGED as e40c12r's 31102026 Kindred was for 58 minutes: afloat in the cove, sand cliffs round it, a ledge level with the
     * water, no tool, 18 sand; a tree on the low shore at the river's end. On its feet out of the water within 300 ticks, back
     * in deep water no more than twice after that, and a log in its bag within 3,000.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "cove", tickLimit = 3800)
    public void inACoveItGetsOutAndStaysOutAndComesToATree(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 700);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 10, 40)); // The water's top cell in the middle.
        int[] n = {0, -1, 0, 0}; // ticks, when it first stood out, times back in deep water since, turns the water step took
        boolean[] was = {false, false};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Rower"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos low = o.add(WEST, -DEEP - 2, NORTH), high = o.add(WEST + 40, 20, NORTH + 39);
                    FixtureGround.keep(context, low, high);
                    FixtureGround.simulated(context, low, new BlockPos(high.getX(), low.getY(), high.getZ()));
                    for (int z = 0; z < COVE.length; z++) for (int x = 0; x < COVE[z].length(); x++) {
                        char c = COVE[z].charAt(x);
                        boolean water = c == '~', rim = x == 0 || z == 0 || x == 40 || z == COVE.length - 1;
                        int top = water ? 0 : Character.digit(c, 17);
                        for (int y = -DEEP - 2; y <= 20; y++) {
                            var block = y > top ? Blocks.AIR : y <= -DEEP ? Blocks.STONE : water ? rim ? Blocks.STONE : Blocks.WATER : y == top || y == top - 1 ? Blocks.SAND : Blocks.SANDSTONE;
                            world.setBlockState(o.add(WEST + x, y, NORTH + z), block.getDefaultState());
                        }
                    }
                    BlockPos tree = o.add(WEST + 2, 2, NORTH + 38);
                    world.setBlockState(tree.down(), Blocks.DIRT.getDefaultState());
                    for (int y = 0; y <= 4; y++) world.setBlockState(tree.up(y), Blocks.OAK_LOG.getDefaultState());
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = o.add(WEST + 15, 0, NORTH + 20);
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    inventory.setStack(0, new ItemStack(Items.SAND, 18));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(PlayerRuntime.inDeepWater(f.player()) && !f.player().isOnGround(), "Afloat"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null && !player.isDead(), "It died: " + seen);
                    var bots = f.runtime.panelBots(Actor.console());
                    String step = bots.isEmpty() ? "" : bots.getFirst().goalProgress();
                    boolean leaving = step.contains("Get out of the water"), deep = PlayerRuntime.inDeepWater(player);
                    if (leaving && !was[0]) n[3]++;
                    was[0] = leaving;
                    if (n[1] < 0 && player.isOnGround() && !player.isTouchingWater()) n[1] = n[0];
                    if (n[1] >= 0 && deep && !was[1]) n[2]++;
                    was[1] = n[1] >= 0 && (deep || was[1] && !player.isOnGround());
                    if (n[0]++ % 100 == 0) seen.append(n[0]).append(": ").append(step).append(" @ ").append(player.getBlockPos().subtract(o).toShortString()).append("; ");
                    boolean log = false;
                    for (int s = 0; s < 36; s++) log |= player.getInventory().getStack(s).isIn(ItemTags.LOGS);
                    String count = ", stood out at " + n[1] + ", back in " + n[2] + " times, the water step taken up " + n[3] + ": ";
                    context.assertTrue(n[1] >= 0 || n[0] <= 300, "Not on its feet out of the water in 300 ticks" + count + seen);
                    context.assertTrue(n[2] <= 2, "Back in deep water again" + count + seen);
                    context.assertTrue(n[0] <= 3000, "No log in 3000 ticks" + count + seen);
                    context.assertTrue(log, "No log yet");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("F-25c4ep Cove: a log after {} ticks, stood out at {}, back in {} times, the water step taken up {}", n[0], n[1], n[2], n[3]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
