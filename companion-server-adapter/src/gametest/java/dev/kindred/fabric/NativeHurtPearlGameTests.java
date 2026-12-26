package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: a badly hurt player after ender pearls, with an enderman in sight and food in its pack, eats and heals
 * rather than starting the fight its own guard breaks off at once, over and over.
 *
 * Technical: F-25c6k3i. The pearl step offered FIGHT_ENDERMAN whatever the player's health, and the native fight's guard
 * broke it off "Badly hurt" at once: e40c10 606 Echo, 7,251 "fight starts with enderman" lines at health 2.2 and 4.2, food
 * 15 and saturation 0, 7,247 cancelled at once, about 56 minutes until slice (d)'s spell set the endermen aside. The blaze
 * fight was already held off in a hurt spell (F-25c6i3); the enderman's was not. The criterion, fixed before any code:
 * over the {@value #WATCH} ticks after the goal, at most {@value #CANCELS} fight broken off "Badly hurt" (tightened from
 * fewer than ten, before its branch count, at the lead's word), and its food eaten (its food level up to {@value #FED} or
 * more), and alive. A control: it passes on main (the runtime eats what it holds), and must on the branch.
 *
 * STAGED: raised 105 above the test's floor, a closed box of barrier round a floor of grass, its own lit portal inside
 * handed over (the leg under way); the kit of a player back from the Nether with its rods (six) and no pearl, an iron sword,
 * two pickaxes and eight bread; health 2.2, food 15, saturation 0, as Echo's; and an enderman six off with its AI off, so it
 * neither teleports nor attacks, in sight of it. Every block set is put back as the case ends ({@link FixtureGround#keep}).
 */
public final class NativeHurtPearlGameTests implements FabricGameTest {
    /** The ticks watched after the goal. */
    static final int WATCH = 1200;
    /**
     * At most this many fights broken off "Badly hurt" in the watch (the lead, 2026-12-21): with the fight never started
     * while hurt, the count is 0; the one tolerates a fight already under way at the goal's first tick.
     */
    static final int CANCELS = 1;
    /** The food level its eating must reach: natural healing wants eighteen. */
    static final int FED = 18;
    /** Half the inside of the box, each way across. */
    static final int REACH = 7;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hurtPearl", tickLimit = 3000)
    public void badlyHurtWithAnEndermanInSightItEatsRatherThanStartTheFightItsGuardBreaksOff(TestContext context) {
        String name = "Bruised";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        java.util.List<String> cancels = new java.util.concurrent.CopyOnWriteArrayList<>();
        watchCancels(context, name, cancels);
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = {-1};
        int[] topFood = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    int r = REACH + 1;
                    FixtureGround.keep(context, o.add(-r - 1, -3, -r - 1), o.add(r + 1, 9, r + 1));
                    var barrier = Blocks.BARRIER.getDefaultState();
                    for (BlockPos cell : BlockPos.iterate(o.add(-r, -2, -r), o.add(r, 8, r))) {
                        int x = cell.getX() - o.getX(), y = cell.getY() - o.getY(), z = cell.getZ() - o.getZ();
                        boolean face = y == -2 || y == 8 || Math.abs(x) == r || Math.abs(z) == r;
                        world.setBlockState(cell, face ? barrier : y == -1 ? Blocks.GRASS_BLOCK.getDefaultState() : Blocks.AIR.getDefaultState());
                    }
                    BlockPos frame = o.add(-6, -1, -2);
                    litFrame(world, frame);
                    var site = new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1));
                    world.getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class, new net.minecraft.util.math.Box(o).expand(r + 32), e -> true)
                            .forEach(net.minecraft.entity.mob.MobEntity::discard);
                    world.setTimeOfDay(1000);
                    var enderman = EntityType.ENDERMAN.create(world);
                    context.assertTrue(enderman != null, "An enderman");
                    enderman.refreshPositionAndAngles(o.getX() + 6.5, o.getY(), o.getZ() + 0.5, 90, 0);
                    enderman.setAiDisabled(true);
                    enderman.setPersistent();
                    world.spawnEntity(enderman);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
                    inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(3, new ItemStack(Items.BREAD, 8));
                    inventory.setStack(4, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(5, new ItemStack(Items.BLAZE_ROD, 6));
                    player.setHealth(2.2f);
                    player.getHungerManager().setFoodLevel(15);
                    player.getHungerManager().setSaturationLevel(0);
                    f.runtime.campaignForTest(f.id).portalSiteForTest(site);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "In its box"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    ticks[0] = 0;
                    context.runAtEveryTick(() -> {
                        var pl = f.player();
                        if (pl == null || ticks[0] < 0 || ticks[0] > WATCH) return;
                        ticks[0]++;
                        topFood[0] = Math.max(topFood[0], pl.getHungerManager().getFoodLevel());
                    });
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    context.assertTrue(ticks[0] > WATCH, "Watching: " + ticks[0] + " of " + WATCH + " ticks");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    KindredMod.LOGGER.info("Hurt pearl ({}): over {} ticks, {} fight(s) broken off badly hurt, food up to {}, health {} - {}", name, WATCH,
                            cancels.size(), topFood[0], player == null ? "gone" : String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()),
                            f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    context.assertTrue(player != null && player.isAlive(), "Alive");
                    context.assertTrue(cancels.size() <= CANCELS, "At most " + CANCELS + " fight(s) broken off badly hurt: " + cancels.size());
                    context.assertTrue(topFood[0] >= FED, "Its food eaten, up to " + FED + ": " + topFood[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * In plain terms: badly hurt in the Nether with nothing to eat, a player after ender pearls goes home through its portal
     * for food rather than starting, over and over, the enderman fight its own guard breaks off at once.
     *
     * Technical: F-25c6k3i, e40c10 606 Echo's case (in the Nether, food 15, nothing to eat). Hurt and unfed in the Nether,
     * the plan's "Back through the portal for food" (F-25c6i3a) came after FIGHT_ENDERMAN, which was offered whatever its
     * health: the fight was picked first and broken off "Badly hurt" at once, pass after pass. The criterion (tightened at
     * the lead's word before any count of it on main): over the {@value #WATCH} ticks after its hall, at most
     * {@value #CANCELS} fight broken off "Badly hurt", back in the Overworld through its own portal by then, and alive. STAGED: across on its own End goal through a lit portal (stocked as {@link
     * NativeStrongholdGameTests#stockedForTheNether} stocks it), then, at the height it came out at, a closed hall of bedrock
     * ({@link NetherHall#build}, the portal it came out of kept, so its way home stands); its food taken, six rods and an
     * iron sword handed over, health 2.2, food 15, saturation 0; an enderman five off in the hall with its AI off.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hurtPearlNether", tickLimit = 5000)
    public void badlyHurtAndUnfedInTheNetherItGoesHomeRatherThanStartTheFightItsGuardBreaksOff(TestContext context) {
        String name = "Spent";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        java.util.List<String> cancels = new java.util.concurrent.CopyOnWriteArrayList<>();
        watchCancels(context, name, cancels);
        int[] ticks = {-1};
        boolean[] home = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NetherHall.ownWayOut(context, NativeStrongholdGameTests.litPortal(context));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos start = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == net.minecraft.world.World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    var nether = player.getServerWorld();
                    BlockPos feet = NetherHall.build(context, player, 6, 6, 1, Blocks.BEDROCK.getDefaultState(), null, true).toImmutable();
                    var enderman = EntityType.ENDERMAN.create(nether);
                    context.assertTrue(enderman != null, "An enderman");
                    enderman.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 5.5, 180, 0);
                    enderman.setAiDisabled(true);
                    enderman.setPersistent();
                    nether.spawnEntity(enderman);
                    var inventory = player.getInventory();
                    for (int slot = 0; slot < inventory.size(); slot++) if (inventory.getStack(slot).getComponents()
                            .contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(slot, ItemStack.EMPTY);
                    inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
                    inventory.insertStack(new ItemStack(Items.BLAZE_ROD, 6));
                    player.setHealth(2.2f);
                    player.getHungerManager().setFoodLevel(15);
                    player.getHungerManager().setSaturationLevel(0);
                    ticks[0] = 0;
                    context.runAtEveryTick(() -> {
                        var pl = f.player();
                        if (pl == null || ticks[0] < 0 || ticks[0] > WATCH) return;
                        ticks[0]++;
                        if (pl.getServerWorld().getRegistryKey() == net.minecraft.world.World.OVERWORLD) home[0] = true;
                    });
                })
                .createAndAdd(() -> context.assertTrue(ticks[0] > WATCH, "Watching: " + ticks[0] + " of " + WATCH + " ticks"))
                .createAndAdd(() -> {
                    var player = f.player();
                    KindredMod.LOGGER.info("Hurt pearl ({}): over {} ticks, {} fight(s) broken off badly hurt, home {}, health {} - {}", name, WATCH,
                            cancels.size(), home[0], player == null ? "gone" : String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()),
                            f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    context.assertTrue(player != null && player.isAlive(), "Alive");
                    context.assertTrue(cancels.size() <= CANCELS, "At most " + CANCELS + " fight(s) broken off badly hurt: " + cancels.size());
                    context.assertTrue(home[0], "Home through its own portal for food within " + WATCH + " ticks");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** A 4x5 obsidian frame along Z from {@code frame}, its portal lit. */
    static void litFrame(net.minecraft.server.world.ServerWorld world, BlockPos frame) {
        for (int a = 0; a <= 3; a++) {
            world.setBlockState(frame.south(a), Blocks.OBSIDIAN.getDefaultState());
            world.setBlockState(frame.south(a).up(4), Blocks.OBSIDIAN.getDefaultState());
        }
        for (int up = 1; up <= 3; up++) {
            world.setBlockState(frame.up(up), Blocks.OBSIDIAN.getDefaultState());
            world.setBlockState(frame.south(3).up(up), Blocks.OBSIDIAN.getDefaultState());
        }
        var portal = Blocks.NETHER_PORTAL.getDefaultState().with(NetherPortalBlock.AXIS, Direction.Axis.Z);
        for (int a = 1; a <= 2; a++) for (int up = 1; up <= 3; up++) {
            world.setBlockState(frame.south(a).up(up), portal, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
    }

    /** {@code name}'s fights broken off "Badly hurt", as logged, until the case ends. */
    private static void watchCancels(TestContext context, String name, java.util.List<String> lines) {
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("hurtPearl-" + name, null, null, true,
                org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " native_fight CANCELLED: Badly hurt")) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
    }
}
