package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * In plain terms: an AI player with almost no food gets some before it starts its work below for iron, or goes through
 * its portal to the Nether, while it is well and it is day; where there is no food to be had, it still goes on
 * (F-25c4ea).
 *
 * Technical, STAGED: e40c10's five deaths that began hurt and out of food (`docs/evidence/e40c10-deaths.md`, deaths 1,
 * 6, 9, 15, 20) had gone below or through with none. A flat field of grass over stone, {@value #FIELD} out each way, open
 * to the sky, kept and put back, day held, no hostile mobs; the player in its middle at full health. Round it at
 * {@value #RING} out a stone wall {@value #WALL} high with a one-wide way out in the middle of each side, so nothing
 * beyond is in sight from the middle; beyond it, in the cases with game, four cows (still: no AI, STAGED) on each side,
 * off the line of the way out. The cases:
 * <ul>
 *   <li>(a) Below: its iron to get (two stone pickaxes, a stone sword, cobblestone, sticks, coal, a crafting table and a
 *   furnace), no food; the cows {@value #COWS} out. Fails if its first step of the iron's work ("Iron: Mine iron ore")
 *   comes while it holds fewer than {@value #FLOOR} edible items, or it dies; not tested if that work never starts in
 *   {@value #WATCH} ticks.</li>
 *   <li>(b) Through: the End goal with its own lit portal (a 4x5 frame along Z, its interior's foot level with the field,
 *   two east of the middle), the crossing kit but one bread, its gathering for the trip given up (as e40c10 606 Echo's
 *   "goes on without"). The ring here is {@value #RING_IN} out, the cows {@value #COWS_IN} out, and the whole of it
 *   walled at {@value #ROOFED} out, too high to climb, open to the sky: the walk into a portal on open ground is refused
 *   for the portal cost's search on main (F-25c6q1), not this case's to measure; a closed field keeps that search small.
 *   (A glass roof over it was tried first and read as below ground, and a ring at four as a pit, so nothing was offered.) Fails
 *   if it crosses holding fewer than the floor, or dies; not tested if it never crosses.</li>
 *   <li>(c) No game: as (a) with no cows anywhere. Fails if its iron's work never starts in {@value #WATCH} ticks, or it
 *   dies: with no food to be had, the floor must not hold it. Logs the ticks to the iron's work, to set against main's.</li>
 * </ul>
 */
public final class NativeFoodFloorGameTests implements FabricGameTest {
    /** The field's reach round the middle. */
    static final int FIELD = 36;
    /** The ring wall's reach and height. */
    static final int RING = 12, WALL = 3;
    /** How far out the cows stand. */
    static final int COWS = 22;
    /** (b)'s ring, cows and closing wall. */
    static final int RING_IN = 5, COWS_IN = 8, ROOFED = 10;
    /** The food floor, as F-25c4ea sets it (three edible items); fixed here so main runs the same case. */
    static final int FLOOR = 3;
    /** Ticks watched once the goal starts. */
    static final int WATCH = 6000;

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "foodFloorBelow", tickLimit = WATCH + 800)
    public void underTheFoodFloorItGetsFoodBeforeItsWorkBelowForIron(TestContext context) {
        run(context, "Floorbelow", true, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "foodFloorThrough", tickLimit = WATCH + 800)
    public void underTheFoodFloorItGetsFoodBeforeGoingThroughItsPortal(TestContext context) {
        run(context, "Floorthrough", true, true);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "foodFloorNoGame", tickLimit = WATCH + 800)
    public void withNoFoodToBeHadTheFoodFloorDoesNotHoldItFromItsWork(TestContext context) {
        run(context, "Floornogame", false, false);
    }

    private static void run(TestContext context, String name, boolean game, boolean through) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 700);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 15, 40));
        long[] started = {-1};
        String[] verdict = {null};
        boolean[] logged = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    FixtureGround.keep(context, o.add(-FIELD, -14, -FIELD), o.add(FIELD, 8, FIELD));
                    FixtureGround.simulated(context, o.add(-FIELD, 0, -FIELD), o.add(FIELD, 0, FIELD));
                    field(world, o, through);
                    if (game) cows(context, world, o, through ? COWS_IN : COWS, through ? 2 : 6);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) {
                        if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    }
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    if (through) {
                        BlockPos frame = o.add(2, -1, -1);
                        litFrame(world, frame);
                        inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                        inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                        inventory.setStack(2, new ItemStack(Items.STONE_PICKAXE));
                        inventory.setStack(3, new ItemStack(Items.BREAD, 1));
                        inventory.setStack(4, new ItemStack(Items.COBBLESTONE, 64));
                        var campaign = f.runtime.campaignForTest(f.id);
                        campaign.portalSiteForTest(new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                        campaign.followUps().end(dev.kindred.core.guide.Objective.NETHER_TRIP, player, "STAGED: gathering given up, as e40c10 606 Echo's");
                    } else {
                        inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                        inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                        inventory.setStack(2, new ItemStack(Items.STONE_SWORD));
                        inventory.setStack(3, new ItemStack(Items.COBBLESTONE, 32));
                        inventory.setStack(4, new ItemStack(Items.STICK, 8));
                        inventory.setStack(5, new ItemStack(Items.COAL, 8));
                        inventory.setStack(6, new ItemStack(Items.CRAFTING_TABLE));
                        inventory.setStack(7, new ItemStack(Items.FURNACE));
                        inventory.setStack(8, new ItemStack(Items.TORCH, 16));
                    }
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Set in place"))
                .createAndAdd(() -> {
                    var goal = through ? SurvivalGoal.STRONGHOLD : SurvivalGoal.NETHER_PORTAL;
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, goal) == 1, "Goal accepted");
                    started[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (logged[0]) {
                        context.assertTrue(pass(verdict[0]), name + ": " + verdict[0]);
                        return;
                    }
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    long since = context.getTick() - started[0];
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (verdict[0] == null) {
                        if (player == null || !player.isAlive()) {
                            verdict[0] = "died at " + since + " ticks; " + progress;
                        } else if (through ? player.getServerWorld().getRegistryKey() == World.NETHER : progress.startsWith("Iron: Mine iron ore")) {
                            int edible = edible(player);
                            verdict[0] = (through ? "crossed" : "began its iron's work") + " at " + since + " ticks holding " + edible + " edible";
                            if (game && edible < FLOOR) verdict[0] += " (under the floor)";
                        } else if (since >= WATCH) {
                            verdict[0] = (through ? "never crossed" : "never began its iron's work") + " in " + WATCH + " ticks; holding "
                                    + edible(player) + " edible; " + progress;
                        }
                    }
                    if (verdict[0] == null) throw new net.minecraft.test.GameTestException("Watching, " + since + " ticks: " + progress);
                    logged[0] = true;
                    KindredMod.LOGGER.info("Food floor ({}): {}", name, verdict[0]);
                    f.runtime.stop();
                    context.assertTrue(pass(verdict[0]), name + ": " + verdict[0]);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static boolean pass(String verdict) {
        return !verdict.startsWith("died") && !verdict.startsWith("never") && !verdict.endsWith("(under the floor)");
    }

    /** Edible items held, as the campaign counts safe food: anything with a food component but the harmful kinds. */
    static int edible(ServerPlayerEntity player) {
        int n = 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty() || !stack.contains(DataComponentTypes.FOOD)) continue;
            if (stack.isOf(Items.ROTTEN_FLESH) || stack.isOf(Items.SPIDER_EYE) || stack.isOf(Items.POISONOUS_POTATO)
                    || stack.isOf(Items.PUFFERFISH) || stack.isOf(Items.CHICKEN)) continue;
            n += stack.getCount();
        }
        return n;
    }

    /**
     * Grass over dirt over stone to 12 below, bedrock under; air over it; the field's edge walled; the ring wall with its
     * four ways out. For (b), the ring at {@value #RING_IN} and a wall at {@value #ROOFED}, {@value #WALL} + 1 high, round it.
     */
    private static void field(ServerWorld world, BlockPos o, boolean roofed) {
        int ring = roofed ? RING_IN : RING;
        for (int x = -FIELD; x <= FIELD; x++) for (int z = -FIELD; z <= FIELD; z++) {
            int r = Math.max(Math.abs(x), Math.abs(z));
            for (int y = -14; y <= 8; y++) {
                var state = y == -14 ? Blocks.BEDROCK.getDefaultState()
                        : y < -3 ? Blocks.STONE.getDefaultState()
                        : y < -1 ? Blocks.DIRT.getDefaultState()
                        : y == -1 ? Blocks.GRASS_BLOCK.getDefaultState() : Blocks.AIR.getDefaultState();
                boolean wall = r == ring && y >= 0 && y < WALL && Math.min(Math.abs(x), Math.abs(z)) != 0;
                boolean edge = (r == FIELD || roofed && r == ROOFED) && y >= 0 && y < WALL + 1;
                world.setBlockState(o.add(x, y, z), wall || edge ? Blocks.STONE.getDefaultState() : state);
            }
        }
    }

    /** Four still cows on each side at {@code out}, {@code aside} to three more off the way out's line. */
    private static void cows(TestContext context, ServerWorld world, BlockPos o, int out, int aside) {
        for (Direction side : new Direction[] {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            Direction across = side.rotateYClockwise();
            for (int i = 0; i < 4; i++) {
                BlockPos at = o.offset(side, out).offset(across, aside + i);
                CowEntity cow = EntityType.COW.create(world);
                if (cow == null) continue;
                cow.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                cow.setAiDisabled(true);
                cow.setPersistent();
                world.spawnEntity(cow);
                FixtureGround.whenDone(context, () -> { if (cow.isAlive()) cow.discard(); });
            }
        }
    }

    /** A 4x5 obsidian frame along Z from {@code frame} on the field, its portal lit. */
    private static void litFrame(ServerWorld world, BlockPos frame) {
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
}
