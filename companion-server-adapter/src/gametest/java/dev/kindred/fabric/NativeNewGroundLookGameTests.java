package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * In plain terms: hurt, with nothing to eat and no animal known, a player looks for one where it has not looked already, and is not turned
 * back at the only way on because home is far.
 *
 * Technical: F-25c4hv, STAGED; the read, the criteria and the bars are in {@code docs/evidence/F-25c4hv.md}. Home, the ground it has stood on and the way
 * its look goes are written into its campaign. On a build without the memory of ground stood on, that part of the staging does nothing.
 */
public final class NativeNewGroundLookGameTests implements FabricGameTest {
    static final int NECK_WATCH = 1200, NEW_WATCH = 500, SEEN_WATCH = 400, BARRED_WATCH = 2_000, REACH = 192;
    private static final int LOW = 6, HIGH = 114, MID = 60, START = 34, COW = 108, BEHIND = 150, WALL = 46;

    private enum Case { NECK, NEW, ISLAND, SEEN, LOGS, BARRED }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "newGroundNeck", tickLimit = NECK_WATCH + 600)
    public void pastTheReachFromHomeItGoesOnByTheOnlyWay(TestContext context) { run(context, "Necker", Case.NECK); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "newGroundNew", tickLimit = NEW_WATCH + 600)
    public void itLooksWhereItHasNotStood(TestContext context) { run(context, "Newlook", Case.NEW); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "newGroundIsland", tickLimit = NECK_WATCH + 600)
    public void withNoNewGroundItKeepsOutOfTheWater(TestContext context) { run(context, "Islander", Case.ISLAND); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "newGroundSeen", tickLimit = SEEN_WATCH + 600)
    public void aCowInSightOnOldGroundIsTaken(TestContext context) { run(context, "Seencow", Case.SEEN); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "newGroundLogs", tickLimit = NECK_WATCH + 600)
    public void aLookForLogsKeepsToTheReachFromHome(TestContext context) { run(context, "Logger", Case.LOGS); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "newGroundBarred", tickLimit = BARRED_WATCH + 600)
    public void newGroundItCannotGetToIsNotTriedOverAndOver(TestContext context) { run(context, "Barred", Case.BARRED); }

    /** Whether the case's ground at {@code x, z} of its field is land. */
    private static boolean land(Case kind, int x, int z) {
        return switch (kind) {
            case NEW, SEEN, BARRED -> true;
            case ISLAND -> Math.abs(x - MID) <= 30 && Math.abs(z - MID) <= 30;
            case NECK, LOGS -> z >= 30 && z < 80 ? Math.abs(x - MID) <= 6 : z >= 80 && Math.abs(x - MID) <= 30;
        };
    }

    private static boolean stood(Case kind, int x, int z) {
        return land(kind, x, z) && switch (kind) {
            case NEW, SEEN -> x >= 56; // Its squares of eight reach four farther: well off the place it looks at to the west, 28 from its start.
            case ISLAND -> true;
            case BARRED -> z > WALL + 6;
            case NECK, LOGS -> z < 70;
        };
    }

    private static void run(TestContext context, String name, Case kind) {
        int watch = switch (kind) { case NEW -> NEW_WATCH; case SEEN -> SEEN_WATCH; case BARRED -> BARRED_WATCH; default -> NECK_WATCH; };
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, watch + 500);
        BlockPos o = context.getAbsolutePos(new BlockPos(0, 14, 0));
        boolean strip = kind == Case.NECK || kind == Case.LOGS, look = kind != Case.LOGS;
        BlockPos start = o.add(MID, 0, strip ? START : MID), home = strip ? start.north(BEHIND) : start;
        CowEntity[] cow = {null};
        long[] began = {0};
        double[] far = {0};
        int[] looks = {0};
        String[] verdict = {null}, last = {""};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    NativeFoodStockGameTests.ground(context, world, o.add(LOW, 0, LOW), o.add(HIGH, 0, HIGH));
                    for (int x = LOW; x <= HIGH; x++) for (int z = LOW; z <= HIGH; z++) {
                        if (!land(kind, x, z)) for (int y = -3; y < 0; y++) world.setBlockState(o.add(x, y, z), Blocks.WATER.getDefaultState());
                    }
                    if (kind == Case.NECK) cow[0] = NativeFoodStockGameTests.cow(context, world, o.add(MID, 0, COW));
                    if (kind == Case.NEW) cow[0] = NativeFoodStockGameTests.cow(context, world, o.add(10, 0, 40));
                    if (kind == Case.BARRED) {
                        for (int x = LOW; x <= HIGH; x++) for (int y = -9; y < 4; y++) world.setBlockState(o.add(x, y, WALL), Blocks.BEDROCK.getDefaultState());
                        cow[0] = NativeFoodStockGameTests.cow(context, world, o.add(MID, 0, COW - 4));
                    }
                    if (kind == Case.SEEN) cow[0] = NativeFoodStockGameTests.cow(context, world, o.add(MID + 14, 0, MID));
                    var player = f.player();
                    NativeFoodStockGameTests.set(player, start);
                    if (look) {
                        player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                        player.setHealth(6);
                        player.getHungerManager().setFoodLevel(10);
                        player.getHungerManager().setSaturationLevel(0);
                    }
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player().isOnGround(), "Set in place");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.homeForTest(home);
                    if (kind == Case.NEW || kind == Case.SEEN) NativeLifeLookGameTests.write(campaign, "exploreHeading", Direction.SOUTH);
                    if (kind == Case.BARRED) NativeLifeLookGameTests.write(campaign, "exploreHeading", Direction.NORTH);
                    for (int x = LOW; x <= HIGH; x += 4) for (int z = LOW; z <= HIGH; z += 4) if (stood(kind, x, z)) remember(context, campaign, o.add(x, 0, z));
                    // Past its field's own edges too: behind the wall alone is there new ground.
                    if (kind == Case.BARRED) for (int x = LOW - 48; x <= HIGH + 48; x += 4) for (int z = WALL + 6; z <= HIGH + 48; z += 4) remember(context, campaign, o.add(x, 0, z));
                    began[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    long t = context.getTick() - began[0];
                    if (player == null || !player.isAlive()) verdict[0] = "Died";
                    else {
                        String progress = f.runtime.panelBots(Actor.console()).stream().filter(b -> b.id().equals(f.id)).findFirst().map(PlayerRuntime.PanelBot::goalProgress).orElse("");
                        if (!progress.equals(last[0])) {
                            if (progress.contains("Explore ") && progress.contains(look ? "for animals" : "for logs")) looks[0]++;
                            if (seen.length() < 1_600) seen.append(' ').append(t).append(" @").append(player.getBlockPos().subtract(o).toShortString().replace(" ", "")).append(' ').append(progress).append(';');
                        }
                        last[0] = progress;
                        far[0] = Math.max(far[0], Math.hypot(player.getX() - home.getX(), player.getZ() - home.getZ()));
                        boolean struck = cow[0] != null && (!cow[0].isAlive() || cow[0].getHealth() < cow[0].getMaxHealth());
                        verdict[0] = switch (kind) {
                            case NECK, NEW, SEEN, BARRED -> struck ? "" : t >= watch ? "No cow struck" : null;
                            case ISLAND -> player.isTouchingWater() ? "In the water" : t < watch ? null : looks[0] == 0 ? "NOT TESTED: no look" : "";
                            case LOGS -> far[0] > REACH + 3 ? "Past the reach from home" : t < watch ? null : looks[0] == 0 ? "NOT TESTED: no look for logs" : "";
                        };
                    }
                    context.assertTrue(verdict[0] != null, "Looking, " + t + ";" + seen);
                    KindredMod.LOGGER.info("New ground look ({}, {}): {} after {} ticks, {} looks, {} from home at the farthest, at {};{}", name, kind, verdict[0].isEmpty() ? "PASS" : verdict[0], t, looks[0],
                            Math.round(far[0]), player == null ? "-" : player.getBlockPos().subtract(o).toShortString(), seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> context.assertTrue(verdict[0].isEmpty(), GameTestMessages.cap(name + ": " + verdict[0] + ";" + seen)))
                .completeIfSuccessful();
    }

    /** STAGED: ground it has stood on just now; nothing on a build that keeps no such memory. */
    private static void remember(TestContext context, PortalRunCampaign campaign, BlockPos at) {
        try {
            PortalRunCampaign.class.getDeclaredMethod("stoodOnForTest", BlockPos.class, long.class).invoke(campaign, at, (long) context.getWorld().getServer().getTicks());
        } catch (NoSuchMethodException without) {
            // The build before F-25c4hv.
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
