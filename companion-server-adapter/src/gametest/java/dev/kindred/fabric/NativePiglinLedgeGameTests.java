package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms: in the Nether, an AI player held back from the fortress because it sees piglins and wears no gold
 * does not jump down from its ledge toward them, and a walk on toward the fortress already under way stops when the
 * piglins come into its sight.
 *
 * Technical: F-25c6p1. In e40c11's seed 202 Sol (main `97a9e8f7`) had F-25c6p's hold fire ("held from the blazes: a
 * piglin seen 8.5 off, no gold worn"). Its walk on toward the fortress, set out a moment before, ran on. Its next plan
 * was "no way on from here - Jump down from the ledge", toward the piglins. A piglin struck within the second, and two
 * then four piglins killed it. STAGED, each in the Nether at this test's own spot, sealed in netherrack. The player wears
 * iron and no gold, holds a shield in its off hand and an iron sword, has its kit for the Nether, and has the stronghold
 * goal. A patch of nether bricks in the west wall is the fortress it knows ahead (STAGED).
 * <ul>
 * <li>LEDGE: it stands on a netherrack pillar 5 high, every way off a drop of 5. Three adult piglins, AI off (present and
 * seen, never staged to attack), are on the floor 7 to 8 blocks west of the pillar, in its sight, within their follow
 * range of it and of every landing. Watched 1,200 ticks: never a "Jump down from the ledge" planned, never off the
 * pillar.</li>
 * <li>LEDGE with AI: the same, the piglins' AI on. Reported, not judged (the lead's word): does it stay up, is it struck,
 * how hurt. The evidence F-25c6p2's keep-away starts from.</li>
 * <li>RUNNING: a corridor 80 long, the bricks at its west end, the player at its east end. Three adult piglins, AI off,
 * are in an alcove off the corridor's middle, behind a wall. Once a walk on toward the fortress is under way and the
 * player is 12 east of the alcove, the wall is taken out. From the tick it first sees a piglin, the walk then running is
 * to have stopped within 20 ticks.</li>
 * </ul>
 */
public final class NativePiglinLedgeGameTests implements FabricGameTest {
    /** The ledge's watch, in ticks. */
    private static final int WATCH = 1200;
    /** How soon a walk on under way is to stop once a piglin is seen, in ticks. */
    private static final int STOP_WITHIN = 20;
    /** The pillar's top: the floor it stands on is this many above the cavern's floor. */
    private static final int PILLAR = 5;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "piglinLedge", tickLimit = 2600)
    public void heldOnALedgeWithPiglinsSeenBelowItDoesNotJumpDownTowardThem(TestContext context) {
        ledge(context, "Ledger", false, false);
    }

    /**
     * Live piglins, armed as vanilla arms them: a counted guard for F-25c6p1 with F-25c6p2 (the lead's word). Vanilla's rule
     * ({@code PiglinEntity.makeInitialWeapon} in 1.21.1): an adult gets a crossbow when {@code random.nextFloat() < 0.5},
     * else a golden sword, at even odds. Fixed here at the nearest whole split of three, two crossbows and one golden
     * sword, the same on both sides. Counted across runs (amended, the lead's word): its deaths during the watch no more
     * than armed main's, one-sided Fisher p < 0.10. Reported: least health, and hits per minute alive (not strikes, which
     * reward dying early). A death is read in the watch itself: the final step is tried again until it passes, and a body
     * that died and respawned reads alive there, so "alive at the end" passed runs that died.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "piglinLedgeArmed", tickLimit = 2600)
    public void heldOnALedgeWithLiveArmedPiglinsBelowItLives(TestContext context) {
        ledge(context, "Ledgearmed", true, true);
    }

    /**
     * Live piglins as {@code EntityType.create} leaves them, unarmed: reported, not counted. The clean view of the threat
     * handling's own back-off stepping it off the pillar into them (the cause found on p1's runs).
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "piglinLedgeAi", tickLimit = 2600)
    public void heldOnALedgeWithLivePiglinsBelowWhatBecomesOfItReported(TestContext context) {
        ledge(context, "Ledgelive", true, false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "piglinRunning", tickLimit = 3600)
    public void aWalkOnTowardTheFortressStopsWhenPiglinsComeIntoSight(TestContext context) {
        running(context);
    }

    private static void ledge(TestContext context, String name, boolean ai, boolean armed) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2400);
        BlockPos[] c = {null};
        PiglinEntity[] piglins = new PiglinEntity[3];
        int[] ticks = {0}, seenTicks = {0}, jumps = {0}, struck = {0};
        float[] least = {20};
        boolean[] off = {false}, said = {false}, wasOff = {false}, died = {false};
        int[] aliveTicks = {0};
        String[] offHow = {"never"};
        StringBuilder hits = new StringBuilder();
        StringBuilder trail = new StringBuilder();
        String[] last = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    ServerWorld nether = context.getWorld().getServer().getWorld(World.NETHER);
                    c[0] = site(context, nether, 12, 12, 10);
                    for (int y = 1; y <= PILLAR; y++) nether.setBlockState(c[0].add(0, y, 0), Blocks.NETHERRACK.getDefaultState());
                    kit(f, nether, c[0].add(0, PILLAR + 1, 0));
                    piglins[0] = piglin(nether, c[0].add(-7, 1, 2), ai);
                    piglins[1] = piglin(nether, c[0].add(-7, 1, -2), ai);
                    piglins[2] = piglin(nether, c[0].add(-8, 1, 0), ai);
                    if (armed) {
                        piglins[0].equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
                        piglins[1].equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
                        piglins[2].equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
                    }
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ticks[0]++;
                    // A death during the watch, seen here as it happens: the final step is tried again until it passes, so a
                    // body that died and respawned reads alive there (F-25c6p2's criteria, amended).
                    if (!player.isAlive() || player.getHealth() <= 0) died[0] = true;
                    else aliveTicks[0]++;
                    boolean seen = seen(player, piglins);
                    if (seen) seenTicks[0]++;
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    String step = f.runtime.goalStepForTest(f.id);
                    if (seen && (progress.contains("Jump down from the ledge") || step != null && step.startsWith("Jump down from the ledge"))) jumps[0]++;
                    if (player.getY() < c[0].getY() + PILLAR + 0.5) off[0] = true;
                    if (player.hurtTime == player.maxHurtTime - 1) {
                        struck[0]++;
                        // What struck it, from where (F-25c6p2's cause): the source, the attacker, its range and height, and
                        // whether it stood on the pillar then.
                        var source = player.getRecentDamageSource();
                        var by = source == null ? null : source.getAttacker();
                        if (hits.length() < 1500) hits.append(" @").append(ticks[0]).append(' ').append(source == null ? "?" : source.getName())
                                .append(by == null ? "" : " by " + net.minecraft.registry.Registries.ENTITY_TYPE.getId(by.getType()).getPath()
                                        + String.format(java.util.Locale.ROOT, " %.1f off, %+.1f high", Math.sqrt(by.squaredDistanceTo(player)), by.getY() - player.getY()))
                                .append(player.getY() >= c[0].getY() + PILLAR + 0.5 ? ", on the pillar" : ", off it").append(';');
                    }
                    if (!wasOff[0] && player.getY() < c[0].getY() + PILLAR + 0.5) {
                        wasOff[0] = true;
                        offHow[0] = "@" + ticks[0] + " during \"" + progress + "\" (" + (step == null ? "" : step) + ")"
                                + (player.hurtTime > 0 ? ", hurt " + player.hurtTime + " ticks before" : "");
                    }
                    least[0] = Math.min(least[0], player.getHealth());
                    if (!progress.equals(last[0]) && trail.length() < 900) {
                        last[0] = progress;
                        trail.append(" @").append(ticks[0]).append(' ').append(progress).append(seen ? " (seen)" : " (unseen)").append(';');
                    }
                    context.assertTrue(ticks[0] >= WATCH || !player.isAlive(), "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    String done = "piglins seen " + seenTicks[0] + " of " + ticks[0] + " ticks; jumps down planned or under way with one seen " + jumps[0]
                            + "; off the pillar " + off[0] + " (first " + offHow[0] + "); struck " + struck[0] + " times (" + hits + "); least health " + least[0]
                            + "; died during the watch " + died[0] + String.format(java.util.Locale.ROOT, "; hits per minute alive %.1f", struck[0] * 1200.0 / Math.max(1, aliveTicks[0]))
                            + "; the piglins hold " + java.util.Arrays.stream(piglins).map(p -> p == null ? "-"
                                    : net.minecraft.registry.Registries.ITEM.getId(p.getMainHandStack().getItem()).getPath() + (p.isAlive() ? "" : " (dead)")).toList()
                            + "; its steps:" + trail;
                    if (!said[0]) KindredMod.LOGGER.info("{} piglin ledge (F-25c6p1 fixture{}): {}", name, !ai ? "" : armed ? ", AI on, armed, counted" : ", AI on, reported", done);
                    said[0] = true;
                    // Counted across runs, not per run (the lead's amended criteria): deaths during the watch no more than armed
                    // main's, one-sided Fisher p < 0.10; least health and hits per minute alive reported. Each run's is in its line.
                    if (!ai) {
                        context.assertTrue(seenTicks[0] > 0, "The piglins seen from the pillar: " + done);
                        context.assertTrue(jumps[0] == 0 && !off[0], "Not down from its ledge toward the piglins it sees: " + done);
                    }
                    for (var p : piglins) if (p != null) p.discard();
                    forced(context.getWorld().getServer().getWorld(World.NETHER), c[0], 12, false);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void running(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 3400);
        BlockPos[] c = {null};
        PiglinEntity[] piglins = new PiglinEntity[3];
        int[] ticks = {0}, seenAt = {-1}, stoppedAt = {-1}, openedAt = {-1};
        String[] task = {null}, label = {""};
        boolean[] said = {false};
        StringBuilder trail = new StringBuilder();
        String[] last = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Runner"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    ServerWorld nether = context.getWorld().getServer().getWorld(World.NETHER);
                    c[0] = site(context, nether, 40, 3, 5);
                    // The alcove off the corridor's middle (x -4..4, z 5..6), shut off by a wall at z 4.
                    for (int x = -4; x <= 4; x++) for (int z = 4; z <= 6; z++) for (int y = 1; y <= 3; y++)
                        nether.setBlockState(c[0].add(x, y, z), (z == 4 ? Blocks.NETHERRACK : Blocks.AIR).getDefaultState());
                    kit(f, nether, c[0].add(36, 1, 0));
                    piglins[0] = piglin(nether, c[0].add(0, 1, 5), false);
                    piglins[1] = piglin(nether, c[0].add(-2, 1, 6), false);
                    piglins[2] = piglin(nether, c[0].add(2, 1, 6), false);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    ticks[0]++;
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    String[] now = f.runtime.nativeTaskForTest(f.id);
                    boolean busy = "RUNNING".equals(now[1]);
                    if (!progress.equals(last[0]) && trail.length() < 900) {
                        last[0] = progress;
                        trail.append(" @").append(ticks[0]).append(' ').append(progress).append(';');
                    }
                    // The wall out once a walk on toward the fortress is under way and it is 12 east of the alcove.
                    if (openedAt[0] < 0 && busy && onward(progress) && player.getX() <= c[0].getX() + 12.5) {
                        openedAt[0] = ticks[0];
                        for (int x = -4; x <= 4; x++) for (int y = 1; y <= 3; y++) nether.setBlockState(c[0].add(x, y, 4), Blocks.AIR.getDefaultState());
                    }
                    if (openedAt[0] >= 0 && seenAt[0] < 0 && seen(player, piglins)) {
                        seenAt[0] = ticks[0];
                        task[0] = busy ? now[0] : null;
                        label[0] = progress;
                    }
                    if (seenAt[0] >= 0 && stoppedAt[0] < 0 && (task[0] == null || !busy || !task[0].equals(now[0]))) stoppedAt[0] = ticks[0];
                    context.assertTrue(seenAt[0] >= 0 && ticks[0] - seenAt[0] >= STOP_WITHIN + 5 || ticks[0] >= 3000, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    String done = "the wall out at tick " + openedAt[0] + "; a piglin first seen at " + seenAt[0] + " during \"" + label[0] + "\" (task "
                            + task[0] + "); that walk stopped at " + stoppedAt[0] + "; its steps:" + trail;
                    if (!said[0]) KindredMod.LOGGER.info("Runner piglin running (F-25c6p1 fixture): {}", done);
                    said[0] = true;
                    context.assertTrue(seenAt[0] >= 0 && task[0] != null, "A piglin seen with a walk on under way: " + done);
                    context.assertTrue(stoppedAt[0] >= 0 && stoppedAt[0] - seenAt[0] <= STOP_WITHIN, "The walk on stopped within " + STOP_WITHIN
                            + " ticks of a piglin seen: " + done);
                    for (var p : piglins) if (p != null) p.discard();
                    forced(context.getWorld().getServer().getWorld(World.NETHER), c[0], 40, false);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The stage's own steps toward the fortress or its blazes (F-25c6p's fixture's reading), not a follow-up. */
    private static boolean onward(String progress) {
        boolean stageStep = progress.startsWith("End: Fortress: ") || progress.startsWith("End: Blaze rods: ");
        String step = stageStep ? progress.substring(progress.indexOf(": ", 5) + 2).toLowerCase(java.util.Locale.ROOT) : "";
        return stageStep && !step.contains("gold") && !step.contains("waiting") && (step.contains("fortress") || step.contains("blaze"));
    }

    /** A piglin it sees from its own eyes within that piglin's follow range, wearing no gold (as F-25c6p's fixture reads it). */
    private static boolean seen(net.minecraft.server.network.ServerPlayerEntity player, PiglinEntity[] piglins) {
        for (var slot : java.util.List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET))
            if (FollowUps.golden(player.getEquippedStack(slot))) return false;
        for (var p : piglins) if (p != null && p.isAlive() && player.canSee(p)
                && p.squaredDistanceTo(player) <= Math.pow(p.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FOLLOW_RANGE), 2)) return true;
        return false;
    }

    /**
     * The site (STAGED), in the Nether at this test's own spot, y 100: air at x ±{@code ax}, z ±{@code az}, y 1..{@code h}
     * over a netherrack floor, sealed in netherrack; nether bricks in the west wall (x -ax-1, z -1..1, y 1..3), the fortress
     * it knows ahead. Returns the floor's centre.
     */
    private static BlockPos site(TestContext context, ServerWorld nether, int ax, int az, int h) {
        BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
        BlockPos c = new BlockPos(o.getX() / 8, 100, o.getZ() / 8);
        forced(nether, c, ax, true);
        nether.getEntitiesByClass(PiglinEntity.class, new net.minecraft.util.math.Box(c).expand(ax + 20), e -> true).forEach(net.minecraft.entity.Entity::discard);
        FixtureGround.keep(context, nether, c.add(-ax - 2, -1, -az - 4), c.add(ax + 2, h + 2, az + 4));
        for (int x = -ax - 2; x <= ax + 2; x++) for (int z = -az - 4; z <= az + 4; z++) for (int y = -1; y <= h + 2; y++) {
            boolean inside = Math.abs(x) <= ax && Math.abs(z) <= az && y >= 1 && y <= h;
            nether.setBlockState(c.add(x, y, z), inside ? Blocks.AIR.getDefaultState() : Blocks.NETHERRACK.getDefaultState());
        }
        for (int z = -1; z <= 1; z++) for (int y = 1; y <= 3; y++) nether.setBlockState(c.add(-ax - 1, y, z), Blocks.NETHER_BRICKS.getDefaultState());
        return c;
    }

    /** Its kit: iron worn (no gold), an iron sword, a shield in its off hand, its kit for the Nether; set down at {@code at}, facing west. */
    private static void kit(NativePaidSkillsGameTests.Fixture f, ServerWorld nether, BlockPos at) {
        var player = f.player();
        var inventory = player.getInventory();
        inventory.clear();
        NativeStrongholdGameTests.stockedForTheNether(player);
        inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
        player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
        player.teleport(nether, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, java.util.Set.of(), 90, 0);
        f.runtime.syncNativeDimensionAfterTransit(f.id);
    }

    private static void forced(ServerWorld nether, BlockPos c, int ax, boolean forced) {
        for (int x = (c.getX() - ax - 18) >> 4; x <= (c.getX() + ax + 18) >> 4; x++)
            for (int z = (c.getZ() - 22) >> 4; z <= (c.getZ() + 22) >> 4; z++) nether.setChunkForced(x, z, forced);
    }

    /** An adult piglin, kept from despawning and from zombifying; its AI off unless {@code ai} (STAGED). */
    private static PiglinEntity piglin(ServerWorld nether, BlockPos at, boolean ai) {
        var piglin = net.minecraft.entity.EntityType.PIGLIN.create(nether);
        piglin.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
        piglin.setBaby(false);
        piglin.setPersistent();
        piglin.setAiDisabled(!ai);
        piglin.setImmuneToZombification(true);
        nether.spawnEntity(piglin);
        return piglin;
    }
}
