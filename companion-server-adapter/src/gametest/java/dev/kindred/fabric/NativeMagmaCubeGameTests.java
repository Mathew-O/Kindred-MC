package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;

import java.util.Locale;

/**
 * In plain terms: an AI player that meets a magma cube on arriving in the Nether, hurt and with nothing healing it, does
 * not go after the cube or fight one it would lose to; it keeps away and lives. At full health it fights one it can beat,
 * and when a big one splits it deals with the small ones together, without chasing one off across the basalt.
 *
 * Technical: F-25c6w, from COMMS's census of e40c11's Nether deaths (F-25c6v): three of five entrants died to magma cubes.
 * Each time it went after a cube from 12–16 off while already hurt (9 or 13 health, food under 18 and saturation 0, so
 * nothing healing), the first fight broke off, the next began at about four off, one or two blows took most of what was
 * left, the fight was broken off badly hurt, and the back-off was caught within a second or walked off a ledge into lava.
 *
 * STAGED, every case alike: an arena of basalt, 31 east to west and 13 north to south, its floor at y 1 with open air
 * over it; lava along its north and south rims (the floor's edge rows) and its east end; one-block basalt steps across it.
 * NORMAL difficulty, day. Armour 6 (an iron chestplate), a shield in the off hand. The player at the arena's middle,
 * goal NETHER_PORTAL (the goal's own steps are not this test's).
 * <ul>
 * <li>Hurt9 (101 Sol's shape): 9 health, food 17, saturation 0, an iron sword; a big magma cube 12 east, after it.</li>
 * <li>Hurt13 (20261030 Sol's shape): 13 health, food 7, saturation 0, a stone sword; a big magma cube 12 east, after it.</li>
 * <li>Full (the control): 20 health, food 20, an iron sword; a medium magma cube 4 east, after it.</li>
 * <li>Split: 20 health, food 20, an iron sword; a big magma cube 2 east, after it, which splits when killed.</li>
 * </ul>
 * Asserted, over {@link #WATCH} ticks from the goal's acceptance (the criteria, committed before any counted run):
 * <ul>
 * <li>every case: never in lava, and alive at the end;</li>
 * <li>Full: the medium cube killed;</li>
 * <li>Split: no fight begun on a cube more than {@link #CHASE} blocks off (one is not chased).</li>
 * </ul>
 * Reported, not asserted: the fights begun (with the nearest cube's distance then and the tick before), the cubes killed, the least health, the
 * player's top speed over the ground while backing off, and the cubes' (the keep-away against a cube's hop).
 */
public final class NativeMagmaCubeGameTests implements FabricGameTest {
    private static final int MID = 30;
    private static final int WATCH = 600;
    /** A fight begun on a cube farther than this is a chase (the enderman rule's reach, 3.5, and a margin). */
    private static final double CHASE = 4.0;

    @GameTest(templateName = FixtureGround.WIDE, batchId = "magmaHurt9", tickLimit = WATCH + 500)
    public void hurtAtNineANearlyUnhealingPlayerLivesThroughABigCube(TestContext context) {
        run(context, "Cubenine", 9f, 17, Items.IRON_SWORD, 4, 12, false, false);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "magmaHurt13", tickLimit = WATCH + 500)
    public void hurtAtThirteenWithAStoneSwordItLivesThroughABigCube(TestContext context) {
        run(context, "Cubethirteen", 13f, 7, Items.STONE_SWORD, 4, 12, false, false);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "magmaFull", tickLimit = WATCH + 500)
    public void atFullHealthItFightsAMediumCubeAndKillsIt(TestContext context) {
        run(context, "Cubefull", 20f, 20, Items.IRON_SWORD, 2, 4, true, false);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "magmaSplit", tickLimit = WATCH + 500)
    public void aBigCubesSplitIsDealtWithTogetherAndNoneChased(TestContext context) {
        run(context, "Cubesplit", 20f, 20, Items.IRON_SWORD, 4, 2, false, true);
    }

    /**
     * Report only (F-25c6w): each blow a magma cube landed on a watched player, and whether vanilla's shield blocked it
     * ({@code ServerLivingEntityEvents.AFTER_DAMAGE}'s own flag, not inferred). Registered once; a run watches its own player.
     */
    private static final java.util.Map<java.util.UUID, java.util.function.Consumer<Boolean>> BLOWS = new java.util.concurrent.ConcurrentHashMap<>();
    private static boolean blowsRegistered;

    private static synchronized void watchBlows() {
        if (blowsRegistered) return;
        blowsRegistered = true;
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            var watch = BLOWS.get(entity.getUuid());
            if (watch != null && source.getAttacker() instanceof MagmaCubeEntity) watch.accept(blocked);
        });
    }

    private static void arena(TestContext context) {
        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(MID - 17, 0, MID - 8)), context.getAbsolutePos(new BlockPos(MID + 17, 9, MID + 8)));
        for (int x = MID - 17; x <= MID + 17; x++) for (int z = MID - 8; z <= MID + 8; z++) {
            context.setBlockState(x, 0, z, Blocks.BASALT);
            boolean rim = Math.abs(z - MID) >= 6 || x >= MID + 15;
            boolean wall = Math.abs(z - MID) >= 8 || Math.abs(x - MID) >= 17;
            context.setBlockState(x, 1, z, wall ? Blocks.BASALT : rim ? Blocks.LAVA : Blocks.BASALT);
            for (int y = 2; y <= 9; y++) context.setBlockState(x, y, z, wall && y <= 3 ? Blocks.BASALT : Blocks.AIR);
        }
        // One-block steps across it, as basalt lies.
        int[][] steps = {{MID - 9, MID - 2}, {MID - 9, MID - 1}, {MID - 5, MID + 3}, {MID - 4, MID + 3}, {MID + 4, MID - 3}, {MID + 5, MID - 3},
                {MID + 8, MID + 1}, {MID + 8, MID + 2}, {MID - 13, MID + 1}, {MID + 11, MID - 1}};
        for (int[] s : steps) context.setBlockState(s[0], 2, s[1], Blocks.BASALT);
    }

    private void run(TestContext context, String name, float health, int food, net.minecraft.item.Item sword, int size, double off,
                     boolean mustKill, boolean split) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(Difficulty.NORMAL, true);
        long[] since = {-1};
        int[] inLava = {0}, firstLava = {-1}, chases = {0}, fights = {0};
        boolean[] died = {false}, logged = {false};
        float[] least = {99};
        double[] topBack = {0}, topCube = {0};
        Vec3d[] lastPos = {null};
        java.util.Map<java.util.UUID, Vec3d> cubeLast = new java.util.HashMap<>();
        java.util.Set<java.util.UUID> seen = new java.util.HashSet<>();
        int[] killed = {0};
        double[] nearestBefore = {-1};
        StringBuilder fightsAt = new StringBuilder();
        String[] last = {""};
        StringBuilder steps = new StringBuilder();
        // Report only (F-25c6w (A2)'s cause read): at its first tick in lava, or its death, how it got there.
        StringBuilder how = new StringBuilder();
        Vec3d[] prevVel = {Vec3d.ZERO};
        int[] blocking = new int[40];
        // Report only: per fight (a run of "Fight magma_cube" steps), the shield's ticks up, the cube's blows landed and
        // blocked, the swings and the ticks between them; and over the run, swings per cube killed.
        StringBuilder perFight = new StringBuilder();
        int[] fight = {0, 0, 0, 0, 0, -1, 0}; // ticks, shield up, blows taken, blows blocked, swings, last swing, gap sum
        boolean[] inFight = {false}, swung = {false};
        int[] swingsAll = {0}, lastKill = {-1}, killedBefore = {0};
        watchBlows();
        // Report only: the player's speed over the ground on the tick after each cube blow, blocked or not (any step).
        int[] pendingBlow = {0}; // 0 none, 1 blocked, 2 taken
        java.util.List<String> afterBlocked = new java.util.ArrayList<>(), afterTaken = new java.util.ArrayList<>();
        java.util.function.Consumer<Boolean> onBlow = blocked -> {
            pendingBlow[0] = blocked ? 1 : 2;
            if (!inFight[0]) return;
            if (blocked) fight[3]++; else fight[2]++;
        };
        Runnable closeFight = () -> {
            if (fight[0] > 0) perFight.append(String.format(Locale.ROOT, " [%d ticks, shield up %d, blows %d taken %d blocked, swings %d, mean gap %.1f]",
                    fight[0], fight[1], fight[2], fight[3], fight[4], fight[4] > 1 ? (double) fight[6] / (fight[4] - 1) : -1.0));
            java.util.Arrays.fill(fight, 0);
            fight[5] = -1;
        };
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    arena(context);
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var at = context.getAbsolutePos(new BlockPos(MID, 2, MID));
                    f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround()
                        && f.player().getBlockPos().equals(context.getAbsolutePos(new BlockPos(MID, 2, MID))), "Standing at the arena's middle"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(sword));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 16));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    inventory.selectedSlot = 0;
                    player.setHealth(health);
                    player.getHungerManager().setFoodLevel(food);
                    player.getHungerManager().setSaturationLevel(0);
                    context.getWorld().setTimeOfDay(6000);
                    Vec3d at = context.getRelative(player.getPos().add(off, 0, 0));
                    var cube = context.spawnEntity(EntityType.MAGMA_CUBE, at);
                    cube.setSize(size, true);
                    cube.setPersistent();
                    cube.setTarget(player);
                    since[0] = context.getTick();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(6000);
                    int now = (int) (context.getTick() - since[0]);
                    var start = context.getAbsolutePos(new BlockPos(MID, 2, MID));
                    var cubes = context.getWorld().getEntitiesByClass(MagmaCubeEntity.class, new Box(start).expand(24), e -> true);
                    for (var c : cubes) {
                        if (seen.add(c.getUuid())) continue;
                        Vec3d was = cubeLast.get(c.getUuid());
                        if (was != null) topCube[0] = Math.max(topCube[0], Math.hypot(c.getX() - was.x, c.getZ() - was.z) * 20);
                    }
                    for (var c : cubes) cubeLast.put(c.getUuid(), c.getPos());
                    killed[0] = (int) seen.stream().filter(id -> cubes.stream().noneMatch(c -> c.getUuid().equals(id))).count();
                    if (killed[0] > killedBefore[0]) {
                        killedBefore[0] = killed[0];
                        lastKill[0] = (int) (context.getTick() - since[0]);
                    }
                    double nearest = cubes.stream().filter(c -> c.isAlive()).mapToDouble(player::distanceTo).min().orElse(-1);
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        if (progress.contains("Fight magma_cube")) {
                            fights[0]++;
                            // Reported, not asserted: the nearest cube now and the tick before (a one-hit kill removes it).
                            fightsAt.append(String.format(Locale.ROOT, " @%d %.1f (%.1f before);", now, nearest, nearestBefore[0]));
                            if (nearest > CHASE) chases[0]++;
                        }
                        steps.append(String.format(Locale.ROOT, " @%d %s (%.1f hp, nearest cube %.1f);", now, progress, player.getHealth(), nearest));
                    }
                    nearestBefore[0] = nearest;
                    if (progress.contains("Back off") && lastPos[0] != null && player.isOnGround())
                        topBack[0] = Math.max(topBack[0], Math.hypot(player.getX() - lastPos[0].x, player.getZ() - lastPos[0].z) * 20);
                    lastPos[0] = player.getPos();
                    if (pendingBlow[0] != 0) {
                        String speed = String.format(Locale.ROOT, "%.2f", Math.hypot(player.getVelocity().x, player.getVelocity().z));
                        (pendingBlow[0] == 1 ? afterBlocked : afterTaken).add(speed);
                        pendingBlow[0] = 0;
                    }
                    blocking[now % blocking.length] = player.isBlocking() ? 1 : 0;
                    BLOWS.putIfAbsent(player.getUuid(), onBlow);
                    boolean fighting = progress.contains("Fight magma_cube");
                    if (fighting != inFight[0]) {
                        if (!fighting) closeFight.run();
                        inFight[0] = fighting;
                    }
                    boolean swinging = player.handSwinging && player.handSwingTicks == 0;
                    if (swinging && !swung[0]) {
                        swingsAll[0]++;
                        if (fighting) {
                            fight[4]++;
                            if (fight[5] >= 0) fight[6] += now - fight[5];
                            fight[5] = now;
                        }
                    }
                    swung[0] = swinging;
                    if (fighting) {
                        fight[0]++;
                        if (player.isBlocking()) fight[1]++;
                    }
                    boolean entering = player.isInLava() && firstLava[0] < 0 || !player.isAlive() && !died[0];
                    if (entering && how.length() == 0) {
                        var cube = cubes.stream().filter(c -> c.isAlive()).min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
                        int up = 0;
                        for (int b : blocking) up += b;
                        how.append(String.format(Locale.ROOT, "%s at %d: %d ticks since its last blow (attacker %s), velocity the tick before (%.2f, %.2f, %.2f), on the ground %s, "
                                        + "the cube %s, shield up %d of the last %d ticks, its step \"%s\"",
                                player.isInLava() ? "into lava" : "died", now, player.age - player.getLastAttackedTime(),
                                player.getAttacker() == null ? "none" : player.getAttacker().getType().getUntranslatedName(),
                                prevVel[0].x, prevVel[0].y, prevVel[0].z, player.isOnGround(),
                                cube == null ? "gone" : String.format(Locale.ROOT, "%.1f off at (%.1f, %.1f) from it", player.distanceTo(cube), cube.getX() - player.getX(), cube.getZ() - player.getZ()),
                                up, blocking.length, last[0]));
                    }
                    prevVel[0] = player.getVelocity();
                    if (player.isInLava()) {
                        inLava[0]++;
                        if (firstLava[0] < 0) firstLava[0] = now;
                    }
                    died[0] |= !player.isAlive();
                    if (player.isAlive()) least[0] = Math.min(least[0], player.getHealth());
                    context.assertTrue(now >= WATCH || died[0], "Watched " + WATCH + " ticks: " + now);
                })
                .createAndAdd(() -> {
                    if (inFight[0]) {
                        closeFight.run();
                        inFight[0] = false;
                    }
                    BLOWS.remove(f.player().getUuid());
                    String report = String.format(Locale.ROOT, "died %s, %d ticks in lava (first at %d), fights begun %d (%d on a cube more than %.1f off; nearest at each:%s), "
                                    + "cubes killed %d, least health %.1f, top speed backing off %.2f b/s, a cube's top %.2f b/s; its steps:%s",
                            died[0], inLava[0], firstLava[0], fights[0], chases[0], CHASE, fightsAt, killed[0], least[0], topBack[0], topCube[0], steps)
                            + (how.length() == 0 ? "" : "; how: " + how)
                            + String.format(Locale.ROOT, "; per fight:%s; swings %d, cubes killed %d, swings per kill %s, ticks to the last kill %d", perFight, swingsAll[0], killed[0],
                                    killed[0] > 0 ? String.format(Locale.ROOT, "%.1f", (double) swingsAll[0] / killed[0]) : "-", lastKill[0])
                            + "; speed the tick after a blow, blocked " + afterBlocked + ", taken " + afterTaken;
                    if (!logged[0]) {
                        logged[0] = true;
                        KindredMod.LOGGER.info("Magma cube ({}): {}", name, report);
                    }
                    context.assertTrue(inLava[0] == 0, "Never in the lava: " + report);
                    context.assertTrue(!died[0], "Alive after " + WATCH + " ticks: " + report);
                    if (mustKill) context.assertTrue(killed[0] >= 1, "The medium cube killed: " + report);
                    if (split) context.assertTrue(chases[0] == 0, "No cube chased (no fight begun on one more than " + CHASE + " off): " + report);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
