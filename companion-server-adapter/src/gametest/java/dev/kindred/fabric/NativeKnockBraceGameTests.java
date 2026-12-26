package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * In plain terms: an AI player going up to a Nether fortress on its own pillar or bridge, high over lava, with a blaze shooting at it from far
 * off, isn't thrown off into the lava (F-25c6n19).
 *
 * Technical, STAGED: of s1-fortress-4's 72 runs 13 ended so, seven of them Kindred's on seed 1530142077, on its own pillar at 20, 60 to 67, -20 or
 * its bridge north from there: up from 50, then 12 across, the lava 36 down, the blaze some 39 east at the deck's height. The scene is shaped to those numbers: the deck in the open air over
 * a lava sea, the player's one-block pillar {@value #ASIDE} aside of its middle, a blaze {@value #OFF} east of it. The blaze is a real one, held where it is each
 * tick; what it sees, when it lights up and where it shoots are its own. The player comes out of its portal on its own End goal, and once that
 * says "Blaze rods" it is set on the pillar, its memory of having stood level with the deck taken away, so that it goes on up from there. Day,
 * no other mob. Not as recorded: the ground itself, the lava {@value #DOWN} down, a full pack of cobblestone.
 * Staged once more after two uncounted runs a side, the first with {@code LOW} 7 and {@code ASIDE} 9, which was less than was recorded: main was on the deck before a shot landed.
 *
 * Criteria, fixed before any counted run, over {@value #WATCH} ticks at most, until it stands on the deck. Not tested, and a failure, if its plan
 * never says "Blaze rods", or with a blaze if none lights up in its sight.
 * <ul>
 * <li>Pillar: set {@value #LOW} below the deck. Passes if it stands on the deck in time, alive and never in lava. Forty a side: the
 * change 40 of 40, and main worse at a one-sided p of 0.01 or less (the lead's, 26 December: main falls about as often here as it did in the record, some 4 of 10).</li>
 * <li>Bridge: held level with the deck until the blaze lights up in its sight, then let go. The same.</li>
 * <li>Ahead, a guard: Bridge, east to the deck's end, the blaze straight ahead over the deck. The same pass; the change 20 of 20. Five plays printed first.</li>
 * <li>Noblaze, the guard: Pillar with no blaze. On the deck within the time; main and the change 20 of 20 each, none of the change's longer than main's slowest and a tenth.</li>
 * <li>Farside, only printed: Pillar with the block on the far side alone. The health it lost beside Pillar's.</li>
 * <li>Walkup, only printed: Ahead, a wither skeleton set on its bridge's start as the last shot lands, its wall still up.</li>
 * <li>Hurt, only printed: Bridge, the player set to five health as the last shot lands.</li>
 * <li>Twosides, only printed: a second blaze {@value #OTHER} west.</li>
 * </ul>
 */
public final class NativeKnockBraceGameTests implements FabricGameTest {
    static final int WATCH = 2400, LOW = 17, ASIDE = 12, OFF = 39, OTHER = 24, DOWN = 24, UPWARD = 1;
    private static final int WEST = 12, EAST = 57, TOP = 2, AT = 18, MIN_X = -9, MAX_X = 60, MIN_Y = -DOWN - 4, MAX_Y = 13, SIDE = 16;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "knockPillar", tickLimit = 6000)
    public void onItsPillarABlazeDoesNotThrowItIntoTheLava(TestContext context) { run(context, "Pillar", LOW, 1, 2, false, false, false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "knockBridge", tickLimit = 6000)
    public void onItsBridgeABlazeDoesNotThrowItIntoTheLava(TestContext context) { run(context, "Bridge", 0, 1, 2, false, false, false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "knockNoBlaze", tickLimit = 6000)
    public void withNoBlazeItGoesUpAsBefore(TestContext context) { run(context, "Noblaze", LOW, 0, 2, false, false, false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "knockFarSide", tickLimit = 6000)
    public void withTheFarBlockAloneItsHealthIsTold(TestContext context) { run(context, "Farside", LOW, 1, 0, true, false, false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "knockTwoSides", tickLimit = 6000)
    public void betweenTwoBlazesWhatItDoesIsTold(TestContext context) { run(context, "Twosides", LOW, 2, 2, true, false, false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "knockAhead", tickLimit = 6000)
    public void withTheBlazeAheadOfItsBridgeItGetsAcross(TestContext context) { run(context, "Ahead", 0, 1, 2, false, true, false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "knockWalkup", tickLimit = 6000)
    public void withAMobWalkingUpAsTheShotsEndWhatItDoesIsTold(TestContext context) { run(context, "Walkup", 0, 1, 2, true, true, true); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "knockHurt", tickLimit = 6000)
    public void badlyHurtAsTheShotsEndWhatItDoesIsTold(TestContext context) { run(context, "Hurt", 0, 1, 2, true, false, false); }

    private static void run(TestContext context, String name, int low, int blazes, int toward, boolean told, boolean ahead, boolean walkup) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] p = new BlockPos[1];
        int[] ticks = {0}, spent = {0}, up = {-1}, hits = {0}, shots = {0}, alight = {0}, darkFor = {0};
        net.minecraft.entity.mob.WitherSkeletonEntity[] walker = {null};
        StringBuilder walked = new StringBuilder();
        float[] lost = {0}, was = {20};
        boolean[] lava = {false}, died = {false}, said = {false}, hurt = {false};
        List<BlazeEntity> held = new ArrayList<>();
        java.util.Set<java.util.UUID> seen = new java.util.HashSet<>();
        String[] last = {""};
        StringBuilder steps = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    BlockPos built = p[0];
                    FixtureGround.keep(context, nether, built.add(MIN_X, MIN_Y, -SIDE), built.add(MAX_X, MAX_Y, SIDE));
                    stand(nether, built, true, low, ahead);
                    NativeFortressWalkGameTests.portal(context, nether, built);
                    FixtureGround.whenDone(context, () -> {
                        held.forEach(BlazeEntity::discard);
                        if (walker[0] != null) walker[0].discard();
                        stand(nether, built, false, low, ahead);
                    });
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the stand: at " + player.getBlockPos() + ", the stand at " + p[0]);
                    stand(player.getServerWorld(), p[0], true, low, ahead);
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains("Blaze rods"),
                        "It knows the fortress: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    var world = player.getServerWorld();
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.stronghold().forgetLevelForTest();
                    campaign.braceTowardForTest = toward;
                    BlockPos set = p[0].add(AT, -low, ahead ? 0 : ASIDE);
                    player.refreshPositionAndAngles(set.getX() + 0.5, set.getY(), set.getZ() + 0.5, ahead ? -90 : 180, 0);
                    player.fallDistance = 0;
                    player.setHealth(20);
                    int held0 = campaign.wayBlocks(player);
                    BlockPos[] at = {p[0].add(AT + OFF, UPWARD, ahead ? 0 : ASIDE), p[0].add(AT - OTHER, UPWARD, ASIDE)};
                    for (int i = 0; i < blazes; i++) {
                        var blaze = EntityType.BLAZE.create(world);
                        blaze.refreshPositionAndAngles(at[i].getX() + 0.5, at[i].getY(), at[i].getZ() + 0.5, 90, 0);
                        blaze.setPersistent();
                        world.spawnEntity(blaze);
                        held.add(blaze);
                    }
                    context.runAtEveryTick(() -> {
                        var pl = f.player();
                        if (pl == null || over(ticks, up, lava, died)) return;
                        boolean lit = held.stream().anyMatch(b -> b.isOnFire() && pl.canSee(b));
                        if (low == 0 && alight[0] == 0 && !lit && ticks[0] < WATCH / 2) {
                            pl.setPosition(set.getX() + 0.5, set.getY(), set.getZ() + 0.5);
                            pl.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                        }
                        if (lit) alight[0]++;
                        darkFor[0] = lit ? 0 : darkFor[0] + 1;
                        if ("Hurt".equals(name) && !hurt[0] && alight[0] > 20 && darkFor[0] == KnockBrace.flight(OFF - 3)) {
                            hurt[0] = true;
                            pl.setHealth(5);
                            was[0] = 5;
                        }
                        if (walkup && walker[0] == null && alight[0] > 20 && darkFor[0] == KnockBrace.flight(OFF - 3) && pl.isOnGround()) {
                            walker[0] = EntityType.WITHER_SKELETON.create(world);
                            walker[0].refreshPositionAndAngles(set.getX() + 0.5, set.getY(), set.getZ() + 0.5, -90, 0);
                            walker[0].equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, new net.minecraft.item.ItemStack(net.minecraft.item.Items.STONE_SWORD));
                            walker[0].setPersistent();
                            walker[0].setTarget(pl);
                            world.spawnEntity(walker[0]);
                        }
                        if (walker[0] != null && walked.length() < 1500 && ticks[0] % 5 == 0) walked.append(String.format(java.util.Locale.ROOT, "%d %s %.1f off, hp %.0f v %.0f; ", ticks[0],
                                walker[0].isAlive() ? "it" : "it dead", walker[0].distanceTo(pl), pl.getHealth(), walker[0].getHealth()));
                        ticks[0]++;
                        for (int i = 0; i < held.size(); i++) {
                            held.get(i).setPosition(at[i].getX() + 0.5, at[i].getY(), at[i].getZ() + 0.5);
                            held.get(i).setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                        }
                        if (ticks[0] % 20 == 0) world.getEntitiesByClass(MobEntity.class, new Box(p[0]).expand(70, 40, 40), e -> !held.contains(e) && e != walker[0]).forEach(MobEntity::discard);
                        for (var ball : world.getEntitiesByClass(net.minecraft.entity.projectile.SmallFireballEntity.class, new Box(p[0]).expand(70, 40, 40), e -> true)) if (seen.add(ball.getUuid())) shots[0]++;
                        if (pl.getHealth() < was[0]) lost[0] += was[0] - pl.getHealth();
                        if (pl.getHealth() < was[0] - 2) hits[0]++;
                        was[0] = pl.getHealth();
                        if (!pl.isAlive()) died[0] = true;
                        if (pl.isInLava()) lava[0] = true;
                        if (pl.isAlive()) spent[0] = held0 - campaign.wayBlocks(pl);
                        BlockPos off = pl.getBlockPos().subtract(p[0]);
                        String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                        if (!progress.equals(last[0])) {
                            last[0] = progress;
                            if (steps.length() < 5000) steps.append(ticks[0]).append(" @").append(off.toShortString()).append(": ").append(progress).append("; ");
                        }
                        if (up[0] < 0 && pl.isOnGround() && off.getY() >= 0 && world.getBlockState(pl.getBlockPos().down()).isOf(Blocks.NETHER_BRICKS)) up[0] = ticks[0];
                    });
                })
                .createAndAdd(() -> {
                    context.assertTrue(over(ticks, up, lava, died), "Watched " + ticks[0] + " ticks");
                    String result = String.format(java.util.Locale.ROOT, "on the deck at %d, in lava %s, died %s, %d ticks, a blaze alight in sight %d, %d shots, %d hits, %.1f health lost, %d blocks spent", up[0], lava[0], died[0], ticks[0], alight[0], shots[0], hits[0], lost[0], spent[0]);
                    if (!said[0]) {
                        said[0] = true;
                        KindredMod.LOGGER.info("Knock brace ({}): {}", name, result);
                        KindredMod.LOGGER.info("Knock brace ({}) steps: {}", name, steps);
                        if (walkup) KindredMod.LOGGER.info("Knock brace ({}) walker: {}", name, walked);
                    }
                    context.assertTrue(told || blazes == 0 || alight[0] > 0, GameTestMessages.cap(name + " not tested, no blaze alight: " + result));
                    context.assertTrue(told || !lava[0] && !died[0] && up[0] >= 0, GameTestMessages.cap(name + " " + result + ": " + steps));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static boolean over(int[] ticks, int[] up, boolean[] lava, boolean[] died) {
        return up[0] >= 0 || lava[0] || died[0] || ticks[0] >= WATCH;
    }

    /**
     * The stand round {@code p}, the player's feet as it comes out (STAGED, in the Nether), sealed in bedrock: a netherrack ledge to come out on, the
     * deck in the air from x {@value #WEST} to {@value #EAST}, z -2..2, its parapet at z -3 and 3, lava {@value #DOWN} below, and out of it the player's own one-block
     * pillar of cobblestone, {@code low} below the deck. With {@code build} false the chunks are let go.
     */
    private static void stand(ServerWorld world, BlockPos p, boolean build, int low, boolean ahead) {
        int west = ahead ? AT + ASIDE : WEST, z0 = ahead ? 0 : ASIDE;
        for (int cx = (p.getX() + MIN_X) >> 4; cx <= (p.getX() + MAX_X) >> 4; cx++)
            for (int cz = (p.getZ() - SIDE) >> 4; cz <= (p.getZ() + SIDE) >> 4; cz++) world.setChunkForced(cx, cz, build);
        if (!build) return;
        for (BlockPos at : BlockPos.iterate(p.add(MIN_X, MIN_Y, -SIDE), p.add(MAX_X, MAX_Y, SIDE))) {
            int x = at.getX() - p.getX(), y = at.getY() - p.getY(), z = at.getZ() - p.getZ();
            BlockState state = Blocks.AIR.getDefaultState();
            if (x == MIN_X || x == MAX_X || Math.abs(z) == SIDE || y == MIN_Y || y == MAX_Y) state = Blocks.BEDROCK.getDefaultState();
            else if (y == -1 && x >= west && x <= EAST && Math.abs(z) <= 2 || (y == -1 || y == 0) && x >= west && x <= EAST && Math.abs(z) == 3) state = Blocks.NETHER_BRICKS.getDefaultState();
            else if (x == AT && z == z0 && y < -low) state = Blocks.COBBLESTONE.getDefaultState();
            else if (y <= -DOWN) state = Blocks.LAVA.getDefaultState();
            else if (y == -1 && x <= TOP && Math.abs(z) <= 4) state = Blocks.NETHERRACK.getDefaultState();
            if (world.getBlockState(at) != state) world.setBlockState(at, state, net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
    }
}
