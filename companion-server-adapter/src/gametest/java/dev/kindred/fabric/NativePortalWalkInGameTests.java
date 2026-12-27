package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * Kept from walking into its own portal by a thin layer of lava along it, a player sets a block into the lava and walks in
 * (F-25c6n22).
 *
 * <p>STAGED, all of them, as {@link NativePortalLavaGameTests}: the player goes through a lit portal of the plot's on its own
 * End goal; as it arrives, seed 606's ground is laid round the portal it came by in a closed bedrock hall. Here that is the
 * ground of main-t72c (run 51928218500, kept moment Sol-60340: {@code portal-lava-t72c.txt}, its lava fall's foot a source),
 * where Sol stood on two cobblestones it had set in the portal's south side, refused by the lava along the north. It is set
 * there, nothing to eat on it, hurt or with its rods and pearls, so that its goal takes it home. Passes once it is in the Overworld within {@link #HOME_IN}
 * ticks; fails if it burns or is in lava.
 */
public final class NativePortalWalkInGameTests implements FabricGameTest {
    private static final int HOME_IN = 1_200;

    /**
     * In plain terms: at one health, a step from its portal, with lava along the far side, the player goes round, sets one
     * block into the lava and walks in.
     *
     * Technical: F-25c6n22. Sol's own ground, health and hunger.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalWalkInT72c", tickLimit = 3_000)
    public void atOneHealthWithLavaAlongItsPortalItSetsABlockInItAndGoesHome(TestContext context) {
        play(context, "Keptout", "t72c", 0, BEFORE, 64, 1.03f, 12, 1);
    }

    /**
     * In plain terms: penned in its portal by lava on both sides, the player goes out over one block to search on. Out there it is
     * hurt with nothing to eat, so it sets one more block, walks back in and goes home.
     *
     * Technical: F-25c6n26 and F-25c6n22 in one play, on F-25c6n26's ground. Its health and hunger are STAGED once it stands out
     * of the portal.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalWalkInOutAndBack", tickLimit = 3_000)
    public void outOverOneBlockAndBackHomeOverOneMore(TestContext context) {
        play(context, "Outandback", "606", 0, OUT_FIRST, 64, 5, 10, 2);
    }

    /**
     * In plain terms: a guard. Hurt and unfed while it is still penned in, the player goes home from where it stands, as before,
     * and does not go out over the lava first.
     *
     * Technical: F-25c6n26's way out comes after the crossing back's own last walk.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalWalkInPenned", tickLimit = 3_000)
    public void hurtWhilePennedInItGoesHomeFromWhereItStands(TestContext context) {
        play(context, "Straighthome", "606", 0, INSIDE, 64, 5, 10, 0);
    }

    /**
     * In plain terms: with no block to set, but well, the player steps slowly in beside the lava, home with its blaze rods and pearls.
     *
     * Technical: F-25c6n22's last way, at full health, sixteen blaze rods and pearls on it to take home. No block and no pickaxe to dig one with.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalWalkInNoBlock", tickLimit = 3_000)
    public void withNoBlockToSetAndWellItStepsInSlowlyBesideTheLava(TestContext context) {
        play(context, "Slowstep", "t72c", 0, BEFORE, 0, 20, 20, 0);
    }

    /**
     * In plain terms: a guard. With no block to set and hurt, the player does not step in beside the lava.
     *
     * Technical: F-25c6n22 only above six health. Passes when it is still out of the portal, and has not burned, after all the ticks.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalWalkInHurt", tickLimit = 3_000)
    public void withNoBlockToSetAndHurtItDoesNotStepInBesideTheLava(TestContext context) {
        play(context, "Stayout", "t72c", 0, BEFORE, 0, 5, 6, -1);
    }

    /**
     * In plain terms: the guard. With the far side dry the player walks in as before and sets nothing.
     *
     * Technical: F-25c6n22 changes nothing where the walk in is found.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalWalkInDry", tickLimit = 3_000)
    public void withTheFarSideDryItWalksInAndSetsNothing(TestContext context) {
        play(context, "Drywalk", "t72c", -1, BEFORE, 64, 1.03f, 12, 0);
    }

    /** Where it begins: on the stones before the portal, in the portal, or in it unhurt till it has got out. */
    private static final int BEFORE = 0, INSIDE = 1, OUT_FIRST = 2;

    /** {@code set}: how many blocks it is to set on its way home; under 0, it is to stay out of the portal instead. */
    private static void play(TestContext context, String name, String of, int dry, int from, int cobble, float health, int food, int set) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2_900);
        long[] at = {-1};
        BlockPos[] portal = new BlockPos[1];
        String[] burnt = new String[1], in = new String[1];
        boolean[] hurt = new boolean[1];
        long[] free = {-1};
        context.runAtEveryTick(() -> {
            if (at[0] < 0 || f.player() == null) return;
            var player = f.player();
            if (burnt[0] == null && (player.isOnFire() || player.isInLava())) burnt[0] = "at " + player.getPos() + " after " + (context.getTick() - at[0]);
            if (free[0] < 0 && !player.hasPortalCooldown()) free[0] = context.getTick() - at[0];
            if (in[0] == null && player.getServerWorld().getBlockState(player.getBlockPos()).isOf(Blocks.NETHER_PORTAL)) in[0] = "after " + (context.getTick() - at[0]);
        });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    // Its own portal to come out by: one it only finds there stood at y 117 once, too near the Nether's roof for the hall (F-22c203).
                    NetherHall.ownWayOut(context, NativeStrongholdGameTests.litPortal(context));
                    context.getWorld().setTimeOfDay(1000);
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    f.player().refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(f.player());
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    var nether = player.getServerWorld();
                    context.assertTrue(nether.getRegistryKey() == World.NETHER, "Through to the Nether");
                    context.assertTrue(nether.getBlockState(player.getBlockPos()).isOf(Blocks.NETHER_PORTAL), "In its portal");
                    var axis = nether.getBlockState(player.getBlockPos()).get(NetherPortalBlock.AXIS);
                    portal[0] = NativePortalLavaGameTests.lay(context, nether, player.getBlockPos(), axis, NativePortalLavaGameTests.ground(of, false, dry));
                    // On the stones in the portal's south side (east, for a portal along z), or in the portal.
                    BlockPos stand = from != BEFORE ? portal[0] : portal[0].offset(axis == Direction.Axis.X ? Direction.SOUTH : Direction.EAST).up();
                    player.extinguish();
                    player.setVelocity(0, 0, 0);
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, player.getYaw(), 0);
                    var inventory = player.getInventory();
                    for (int slot = 0; slot < inventory.size(); slot++) {
                        var stack = inventory.getStack(slot);
                        if (stack.contains(DataComponentTypes.FOOD) || cobble == 0 && (stack.isOf(Items.COBBLESTONE) || stack.isOf(Items.STONE_PICKAXE))) inventory.setStack(slot, ItemStack.EMPTY);
                    }
                    if (health == 20) {
                        inventory.setStack(7, new ItemStack(Items.ENDER_PEARL, 16));
                        inventory.setStack(8, new ItemStack(Items.BLAZE_ROD, 16));
                    }
                    player.setHealth(from == OUT_FIRST ? 20 : health);
                    player.getHungerManager().setFoodLevel(from == OUT_FIRST ? 20 : food);
                    player.getHungerManager().setSaturationLevel(0);
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (from != OUT_FIRST || hurt[0]) return;
                    var player = f.player();
                    long since = context.getTick() - at[0];
                    if (burnt[0] != null) throw new GameTestException("In lava or on fire " + burnt[0]);
                    context.assertTrue(player.isOnGround() && player.getBlockY() == portal[0].getY() && !player.getServerWorld().getBlockState(player.getBlockPos()).isOf(Blocks.NETHER_PORTAL),
                            "Out of its portal, after " + since + " ticks at " + player.getBlockPos().subtract(portal[0]).toShortString() + " from its west cell");
                    KindredMod.LOGGER.info("Portal walk in {}: out {} ticks after, hurt there", name, since);
                    hurt[0] = true;
                    player.setHealth(health);
                    player.getHungerManager().setFoodLevel(food);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long since = context.getTick() - at[0];
                    if (burnt[0] != null) throw new GameTestException("In lava or on fire " + burnt[0]);
                    boolean home = player.getServerWorld().getRegistryKey() == World.OVERWORLD;
                    int laid = cobble - player.getInventory().count(Items.COBBLESTONE);
                    String now = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (set < 0) {
                        if (in[0] != null) throw new GameTestException("In the portal beside the lava " + in[0] + " at " + health + " health");
                        context.assertTrue(since > HOME_IN, "Still out of the portal");
                    } else {
                        if (since > HOME_IN) throw new GameTestException("Not home in " + HOME_IN + " ticks" + (home ? ", home after " + since : ", at "
                                + player.getBlockPos().subtract(portal[0]).toShortString() + " from its portal's west cell") + ", blocks set " + laid + ": " + now);
                        context.assertTrue(home, "Home through its portal");
                    }
                    KindredMod.LOGGER.info("Portal walk in {}: {} {} ticks after, its portal's cooldown out after {}, health {}, blocks set {}: {}", name, home ? "home" : "out of it still", since, free[0], player.getHealth(), laid, now);
                    context.assertTrue(player.getHealth() >= health, "Unhurt: " + player.getHealth());
                    context.assertTrue(laid == Math.max(0, set), "Blocks set: " + laid + ", not " + set);
                    at[0] = -1;
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
