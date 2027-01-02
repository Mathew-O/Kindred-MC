package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * In plain terms: an AI player deep in the ground by its lit portal, with nothing to eat, is kept from going through hungry. By night it
 * climbs toward where the animals are and waits for day shut in near the top, instead of standing at the bottom till morning.
 *
 * Technical, STAGED (F-25c4ea5): a lit portal in a chamber {@value #DEPTH} under the grass, a stair of one cell a step from it up into the open, the player's own
 * way in (given it, or not); the trip's gathering given up, as in {@link NativeHungryCrossingGameTests}; night held; a shield, an iron chestplate and two stone
 * pickaxes, so it wants nothing else; food 4 and nothing to eat. Criteria, written before any run:
 * <ul>
 * <li>DEEP: within {@value #CLIMB} ticks no more than {@value #NEAR} under the open sky it knows, still under rock; shut in on every side within
 * {@value #SHUT} more; never under open sky by night in the {@value #HELD} after that; out under the sky within {@value #OUT} of day. Main: no higher than
 * two over its start in {@value #CLIMB} ticks.</li>
 * <li>NEAR THE SKY (its chamber {@value #SHALLOW} under it), NO SKY KNOWN: no higher than two over its start in {@value #WAITS} ticks, on main and with it.</li>
 * <li>BY DAY: near the top within {@value #CLIMB} ticks, on main and with it.</li>
 * <li>HURT, A ZOMBIE BESIDE IT: alive after {@value #WAITS} ticks, on main and with it.</li>
 * </ul>
 */
public final class NativeHeldNightClimbGameTests implements FabricGameTest {
    static final int DEPTH = 30, SHALLOW = 8, CLIMB = 3_000, NEAR = 9, SHUT = 400, HELD = 600, OUT = 1_200, WAITS = 1_200;
    private static final long NIGHT = 18_000, DAY = 1_000;

    private enum Kind { DEEP, NEARSKY, UNKNOWN, BYDAY, ZOMBIE }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "heldNightDeep", tickLimit = CLIMB + SHUT + HELD + OUT + 600)
    public void heldForFoodDeepByNightItClimbsOnAndWaitsNearTheTop(TestContext context) { run(context, "Nightfare", Kind.DEEP); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "heldNightNear", tickLimit = WAITS + 600)
    public void heldForFoodNearTheSkyByNightItWaitsAsBefore(TestContext context) { run(context, "Nearfare", Kind.NEARSKY); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "heldNightUnknown", tickLimit = WAITS + 600)
    public void heldForFoodKnowingNoSkyItWaitsAsBefore(TestContext context) { run(context, "Blindfare", Kind.UNKNOWN); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "heldNightByDay", tickLimit = CLIMB + 600)
    public void heldForFoodByDayItClimbsAsBefore(TestContext context) { run(context, "Dayfare", Kind.BYDAY); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "heldNightZombie", tickLimit = WAITS + 600)
    public void heldForFoodHurtWithAZombieBesideItItLives(TestContext context) { run(context, "Hurtfare", Kind.ZOMBIE); }

    /**
     * Where the chamber's corner is in its field, and how far the rock goes past its start on every side: farther than a climb of {@value #DEPTH} steps can wander.
     * First it was a plot's own few blocks: in 1 play of 40 the climb came out of the rock's side, one side open that no block could be set in, and it
     * waited there as F-25c6k13 has it, so whether it shuts itself in was not asked.
     */
    private static final int DX = 26, DZ = 30, ROCK = DEPTH + 1;

    private static BlockPos at(TestContext context, int x, int y, int z) { return context.getAbsolutePos(new BlockPos(DX + x, y, DZ + z)).toImmutable(); }

    /** A lit portal in a chamber of its own, 8 by 8 and 6 high, as {@link NativeStrongholdGameTests#litPortal}, at its place in the field. */
    private static void chamber(TestContext context) {
        var world = context.getWorld();
        for (int x = 0; x <= 7; x++) for (int z = 0; z <= 7; z++) for (int y = 2; y <= 7; y++) world.setBlockState(at(context, x, y, z), Blocks.AIR.getDefaultState());
        for (int x = 2; x <= 5; x++) for (int y = 2; y <= 6; y++) if (x == 2 || x == 5 || y == 2 || y == 6) world.setBlockState(at(context, x, y, 3), Blocks.OBSIDIAN.getDefaultState());
        var portal = Blocks.NETHER_PORTAL.getDefaultState().with(net.minecraft.block.NetherPortalBlock.AXIS, Direction.Axis.X);
        for (int x = 3; x <= 4; x++) for (int y = 3; y <= 5; y++) {
            world.setBlockState(at(context, x, y, 3), portal, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
    }

    /** The stair's cells from the chamber up, the last one in the open. */
    private static List<BlockPos> stair(TestContext context, int depth) {
        var way = new ArrayList<BlockPos>();
        for (int k = 0; k <= depth; k++) way.add(at(context, 8 + k, 2 + k, 7));
        return way;
    }

    /** For a count: which of the forty starts DEEP has, and "off" for main's rule in the same build. As it stands in CI: the first start, the rule on. */
    private static final int START = System.getenv("KINDRED_TEST_NIGHT_START") == null ? 0 : Integer.parseInt(System.getenv("KINDRED_TEST_NIGHT_START").trim());
    private static final boolean OFF = "off".equals(System.getenv("KINDRED_TEST_NIGHT_CLIMB"));

    private static void run(TestContext context, String name, Kind kind) {
        PortalRunCampaign.heldNightClimb = !OFF;
        FixtureGround.whenDone(context, () -> PortalRunCampaign.heldNightClimb = true);
        int place = kind == Kind.DEEP ? START % 20 : 0, sx = 6 - place % 5, sz = 7 - place / 5;
        float yaw = kind == Kind.DEEP && START >= 20 ? 270 : 90;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, CLIMB + SHUT + HELD + OUT + 590);
        var world = context.getWorld();
        int depth = kind == Kind.NEARSKY ? SHALLOW : DEPTH;
        List<BlockPos> stair = stair(context, depth);
        BlockPos daylight = stair.getLast();
        int[] on = {0}, near = {-1}, shut = {-1}, top = {Integer.MIN_VALUE};
        String[] verdict = {null}, last = {""};
        StringBuilder trail = new StringBuilder();
        BlockPos start = at(context, sx, 2, sz);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    int west = 6 - ROCK, east = 8 + depth + ROCK / 2, north = 7 - ROCK, south = 7 + ROCK, roof = 1 + depth;
                    FixtureGround.keep(context, at(context, west - 1, 0, north - 1), at(context, east + 1, roof + 5, south + 1));
                    for (int x = west; x <= east; x++) for (int z = north; z <= south; z++) {
                        for (int y = 1; y < roof; y++) world.setBlockState(at(context, x, y, z), Blocks.STONE.getDefaultState());
                        world.setBlockState(at(context, x, roof, z), Blocks.GRASS_BLOCK.getDefaultState());
                        for (int y = roof + 1; y <= roof + 5; y++) world.setBlockState(at(context, x, y, z), Blocks.AIR.getDefaultState());
                    }
                    chamber(context);
                    for (BlockPos step : stair) for (int up = 0; up <= 2; up++) world.setBlockState(step.up(up), Blocks.AIR.getDefaultState());
                    world.setTimeOfDay(kind == Kind.BYDAY ? DAY : NIGHT);
                })
                .createAndAdd(() -> context.assertTrue(++on[0] >= 60, "The light settling"))
                .createAndAdd(() -> {
                    on[0] = 0;
                    var player = f.player();
                    player.getInventory().clear();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.getInventory().setStack(3, ItemStack.EMPTY);
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.setHealth(kind == Kind.ZOMBIE ? 10 : 20);
                    player.getHungerManager().setFoodLevel(4);
                    player.getHungerManager().setSaturationLevel(0);
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, yaw, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var campaign = f.runtime.campaignForTest(f.id);
                    if (kind != Kind.UNKNOWN) {
                        List<BlockPos> way = new ArrayList<>(stair.reversed());
                        // Along the chamber's floor to where it stands, a cell at a time.
                        for (int x = 7; x >= sx; x--) way.add(at(context, x, 2, 7));
                        for (int z = 6; z >= sz; z--) way.add(at(context, sx, 2, z));
                        campaign.wayInForTest(start, way);
                    }
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    campaign.followUps().end(dev.kindred.core.guide.Objective.NETHER_TRIP, player, "STAGED: the trip's gathering given up");
                    if (kind == Kind.ZOMBIE) context.spawnEntity(EntityType.ZOMBIE, new BlockPos(DX + 1, 2, DZ + 6)).setPersistent();
                })
                .createAndAdd(() -> {
                    // Decided once: a runner asks again each tick, and a failed case must not pass on a later one.
                    if (verdict[0] != null) {
                        context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                        return;
                    }
                    int now = ++on[0];
                    var player = f.player();
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress(), wrong = null;
                    if (player == null || player.isDead()) wrong = "Dead";
                    BlockPos feet = player == null ? start : player.getBlockPos();
                    boolean home = player != null && player.getServerWorld().getRegistryKey() == World.OVERWORLD, open = home && world.isSkyVisible(feet.up());
                    top[0] = Math.max(top[0], feet.getY() - start.getY());
                    int below = daylight.getY() - feet.getY();
                    if (!progress.equals(last[0]) && trail.length() < 1_500) trail.append(" @").append(now).append(' ').append(feet.subtract(start).toShortString()).append(' ').append(progress).append(';');
                    last[0] = progress;
                    boolean closed = player != null && player.isOnGround();
                    for (Direction side : Direction.Type.HORIZONTAL) closed &= !world.getBlockState(feet.offset(side)).getCollisionShape(world, feet.offset(side)).isEmpty()
                            && !world.getBlockState(feet.up().offset(side)).getCollisionShape(world, feet.up().offset(side)).isEmpty();
                    closed &= !world.getBlockState(feet.up(2)).getCollisionShape(world, feet.up(2)).isEmpty();
                    if (near[0] < 0 && below <= NEAR && !open) near[0] = now;
                    if (shut[0] < 0 && near[0] >= 0 && closed) shut[0] = now;
                    boolean day = kind == Kind.BYDAY || kind == Kind.DEEP && shut[0] >= 0 && now > shut[0] + HELD;
                    world.setTimeOfDay(day ? DAY : NIGHT);
                    if (wrong == null && !home) wrong = "Through to the Nether";
                    if (wrong == null) switch (kind) {
                        case DEEP -> {
                            if (!day && open) wrong = "Under open sky by night";
                            else if (near[0] < 0 && now >= CLIMB) wrong = "Not near the top in " + CLIMB + " ticks of night";
                            else if (near[0] >= 0 && shut[0] < 0 && now > near[0] + SHUT) wrong = "Not shut in within " + SHUT + " ticks near the top";
                            else if (day && open) wrong = "";
                            else if (day && now > shut[0] + HELD + OUT) wrong = "Not out in " + OUT + " ticks of day";
                        }
                        case NEARSKY, UNKNOWN -> {
                            if (top[0] > 2) wrong = "It climbed";
                            else if (now >= WAITS) wrong = "";
                        }
                        case BYDAY -> {
                            if (below <= NEAR) wrong = "";
                            else if (now >= CLIMB) wrong = "Not near the top in " + CLIMB + " ticks of day";
                        }
                        case ZOMBIE -> { if (now >= WAITS) wrong = ""; }
                    }
                    String said = now + " ticks on, " + below + " under daylight, highest " + top[0] + " over its start, near the top at " + near[0] + ", shut in at " + shut[0]
                            + ", health " + (player == null ? 0 : player.getHealth()) + "; its steps:" + trail;
                    context.assertTrue(wrong != null, "Going on: " + said);
                    verdict[0] = wrong.isEmpty() ? "" : wrong + ": " + said;
                    KindredMod.LOGGER.info("Held night fixture {} (start " + START + ", rule " + (OFF ? "off" : "on") + "): {}: {}", kind, wrong.isEmpty() ? "held" : "FAILED (" + wrong + ")", said);
                    context.assertTrue(wrong.isEmpty(), verdict[0]);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
