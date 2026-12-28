package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;

/**
 * In plain terms: a hurt player that has walled itself in from a danger eats what it has in its bag there, for with too little eaten waiting heals nothing; and it
 * shuts itself in first.
 *
 * Technical: F-25c4ho. The waits of a hole-up rank with its sealing, over any meal: in thirty whole games 21 waits of 200 ticks or more had food in the bag, and in one
 * of them it ate. STAGED: the dead end of a tunnel in rock, a dark cave beyond its passage, a mob in it that is after the player; eight health and a bar of 12.
 * <ul>
 * <li>RECOVER: walled in from a creeper, and then given its health, its hunger and three bread. A bite within {@value #BITE} ticks, still walled in.</li>
 * <li>OPEN_SIDE: hurt and with its bread from the start, its passage open and a zombie coming through it. It lives and eats within {@value #WATCH} ticks, and its
 * passage is shut as it takes its first bite.</li>
 * </ul>
 */
public final class NativeMealBehindWallGameTests implements FabricGameTest {
    static final int BITE = 100, WATCH = 1_200;

    @GameTest(templateName = FixtureGround.FIELD, batchId = "mealBehindWallRecover", tickLimit = 2_000)
    public void hurtBehindItsWallItEatsItsBread(TestContext context) { run(context, "Healer", false); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "mealBehindWallOpenSide", tickLimit = 3_000)
    public void withOneSideOpenAndAZombieComingItShutsItBeforeItEats(TestContext context) { run(context, "Shutter", true); }

    private static void run(TestContext context, String name, boolean openSide) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        PortalRunCampaign[] campaign = new PortalRunCampaign[1];
        MobEntity[] mob = new MobEntity[1];
        BlockPos[] at = new BlockPos[1];
        int[] settle = {0}, watched = {0};
        int deep = openSide ? 10 : 4;
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().age > 80, "Standing, past the join's grace"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos p = f.player().getBlockPos().toImmutable();
                    at[0] = p;
                    FixtureGround.keep(context, p.add(-4, -2, -3), p.add(4, 5, deep + 2));
                    for (int x = -3; x <= 3; x++) for (int z = -2; z <= deep + 1; z++) for (int y = -1; y <= 3; y++) {
                        boolean air = x == 0 && (z == 0 || z == 1) && (y == 0 || y == 1) || Math.abs(x) <= 2 && z >= 2 && z <= deep && y >= 0 && y <= 2;
                        world.setBlockState(p.add(x, y, z), (air ? Blocks.AIR : Blocks.STONE).getDefaultState());
                    }
                    var inventory = f.player().getInventory();
                    inventory.clear();
                    Item[] bag = {Items.STONE_SWORD, Items.STONE_PICKAXE, Items.CRAFTING_TABLE};
                    for (int slot = 0; slot < bag.length; slot++) inventory.setStack(slot, new ItemStack(bag[slot]));
                    inventory.setStack(4, new ItemStack(Items.COBBLESTONE, 16));
                    campaign[0] = f.runtime.campaignForTest(f.id);
                })
                .createAndAdd(() -> context.assertTrue(++settle[0] >= 20, "Light settles"))
                .createAndAdd(() -> {
                    if (openSide) hurtWithBread(f.player());
                    mob[0] = openSide ? EntityType.ZOMBIE.create(context.getWorld()) : EntityType.CREEPER.create(context.getWorld());
                    mob[0].refreshPositionAndAngles(at[0].getX() + 0.5, at[0].getY(), at[0].getZ() + deep + 0.5 - (openSide ? 0.5 : 0), 180, 0);
                    if (openSide) mob[0].equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    mob[0].setPersistent();
                    context.getWorld().spawnEntity(mob[0]);
                    mob[0].setTarget(f.player());
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    if (openSide) return;
                    context.assertTrue(campaign[0].shutInForTest() && shut(context, at[0]), "Walled in: " + progress(f));
                    hurtWithBread(f.player());
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    int t = ++watched[0], bread = player.getInventory().count(Items.BREAD);
                    String now = (openSide ? "OPEN_SIDE" : "RECOVER") + " after " + t + " ticks: " + String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()) + " health, bar "
                            + player.getHungerManager().getFoodLevel() + ", " + bread + " bread, walled in " + shut(context, at[0]) + ", its " + mob[0].getType().getUntranslatedName() + " "
                            + (mob[0].isAlive() ? "alive" : "dead") + "; " + progress(f);
                    if (!player.isAlive()) ReplayGameTests.failNow(context, "Dead: " + now);
                    if (bread == 3 && t > (openSide ? WATCH : BITE)) ReplayGameTests.failNow(context, "Nothing eaten: " + now);
                    context.assertTrue(bread < 3, now);
                    if (!shut(context, at[0]) && mob[0].isAlive()) ReplayGameTests.failNow(context, "Eaten with its side open: " + now);
                    KindredMod.LOGGER.info("MEALWALL met: {}", now);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> mob[0].discard())
                .completeIfSuccessful();
    }

    private static void hurtWithBread(net.minecraft.server.network.ServerPlayerEntity player) {
        player.getInventory().insertStack(new ItemStack(Items.BREAD, 3));
        player.setHealth(8);
        player.getHungerManager().setFoodLevel(12);
        player.getHungerManager().setSaturationLevel(0);
    }

    private static String progress(NativePaidSkillsGameTests.Fixture f) {
        return f.runtime.panelBots(dev.kindred.core.Actor.console()).getFirst().goalProgress();
    }

    /** No way through its passage: both cells of one of its two columns filled. */
    private static boolean shut(TestContext context, BlockPos p) {
        var world = context.getWorld();
        for (int z = 1; z <= 2; z++) if (!world.getBlockState(p.add(0, 0, z)).isAir() && !world.getBlockState(p.add(0, 1, z)).isAir()) return true;
        return false;
    }
}
