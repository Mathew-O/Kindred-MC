package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.List;
import java.util.Locale;

/**
 * In plain terms: a badly hurt AI player hides behind a fortress wall from a blaze, and the blaze comes round the wall. It goes
 * on hiding, at once, and does not walk out into the open where the blaze shoots it.
 *
 * Technical: F-25c6i3f4, from Blazewall played 200 times with its watch written down (run 51259261275). In all three deaths
 * after a first cover, the blaze had come round the wall's south end to within three blocks; "Back off from blaze the way it
 * came" took the player out past the wall, and once it had begun nothing stopped it for the withdraw the plan gave next. And a
 * player seen behind its cover stood still 13 ticks at the median before it moved, until its second's wait had run out.
 *
 * STAGED, all: Blazewall's hall, crossing, portal and player ({@link NativeBlazeWorldCoverGameTests}: health 5, food 16, nothing
 * to eat, a shield, the blaze ten east and three up, its AI on, set on the player). Then:
 * <ul>
 *   <li><b>CLOSE</b> ({@link NativeBlazeRoundWallGameTests}): once it has kept still behind the wall, out of the blaze's sight, for {@value #STILL} ticks, the blaze is set
 *   {@value #CLOSE_X} east and {@value #CLOSE_Z} south of the player, as in the clearest of the deaths on record as it saw the player, 2.8 off (up to {@value #CLOSE_WEST} further west where the wall's corner is between them),
 *   its AI on (a new one in the first one's place, no shot loaded, as after a while unseen). Fails on a death, or on more than {@value #LONG_SPELL} ticks in the blaze's sight in one spell, within {@value #WATCH}.</li>
 *   <li><b>STEP BACK</b>: the same, but the blaze is set at the first of the places on record from which it sees the player and is
 *   over four off, within {@value #FRESH} ticks of a new second's wait begun. Passes when the player has moved {@value #MOVED} of a block
 *   within {@value #QUICK} ticks, a live server's, or, for a cell with no ground out of the blaze's sight near it, when within {@value #COVERED} a block it put up itself stands on
 *   the line from the blaze's eyes to its own: a block where there was none as the blaze was set, by the fixture's own reading.</li>
 *   <li><b>NO CELL</b>, a guard: the hall without its wall and with its portal taken away, the blaze set 2.5 off the player as it is set
 *   down. Passes when, within {@value #GUARD_WATCH} ticks, it backs off from the blaze, fights it or puts up cover, as before.</li>
 * </ul>
 * A STAGING ERROR when it dies, or never keeps still behind the wall, before the blaze is set, or no such place sees it; CLOSE is NOT TESTED, which fails, if the blaze never saw it. A CLOSE failure
 * says its kind: UNSEEN, a blaze come unseen (F-25c6i3f2: out of its sight {@value #UNSEEN_FOR} ticks or more, then seen by one within
 * {@value #UNSEEN_NEAR}), or not. The blaze's sight is the
 * fixture's own reading; each case tells the longest spell, the shots in it, how near the blaze came and what killed the player.
 */
public final class NativeBlazeInReachGameTests implements FabricGameTest {
    static final int STILL = 40, WATCH = 200, LONG_SPELL = 40, FRESH = 3, QUICK = 6, COVERED = 15, GUARD_WATCH = 60, STAGE_BY = 600, HURT = 5, FOOD = 16, OFF = 10, SETTLE = 10;
    static final double CLOSE_X = 1.99, CLOSE_Z = 2.03, CLOSE_WEST = 0.8, MOVED = 0.03;
    /** COMES ROUND and STAY ({@link NativeBlazeShadowGameTests}): hidden this long before the blaze sets off; where from and to, from the hall's middle; STAY's watch. */
    static final int HIDDEN = 40, STAY_WATCH = 160;
    static final double FACE_X = 2.55, FACE_FROM_Z = 5.9, FACE_TO_Z = 3.6;
    /** UNSEEN: out of the blaze's sight this long, then seen by one this near. */
    static final int UNSEEN_FOR = 40;
    static final double UNSEEN_NEAR = 2.5;
    private static final int WEST = 10, EAST = 16, SIDE = 9, ROOF = 9, PORTAL_BACK = NativeBlazeWorldCoverGameTests.PORTAL_BACK;
    /** Where the blaze stood as it saw the player again, from the hall's middle, on record (F-25c6i3f1's table). */
    private static final double[][] SEEN_FROM = {{8.0, -2.6}, {10.0, -4.6}, {7.7, 8.9}, {8.7, -8.5}, {-1.6, 8.5}};

    enum Case { CLOSE, STEP_BACK, NO_CELL, COMES_ROUND, STAY }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeInReachStep", tickLimit = 3800)
    public void seenBehindItsCoverItStepsBackAtOnce(TestContext context) { run(context, "Blazestep", Case.STEP_BACK); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeInReachNoCell", tickLimit = 3800)
    public void withNowhereToHideFromABlazeInReachItDefendsItselfAsBefore(TestContext context) { run(context, "Blazeopen", Case.NO_CELL); }

    static void run(TestContext context, String name, Case kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name);
        BlockPos[] p = new BlockPos[1], c = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        StringBuilder trace = new StringBuilder();
        FixtureGround.whenDone(context, () -> KindredMod.LOGGER.info("PACE TRACE {}\n{}", name, trace));
        long[] offAt = {-1}, arrived = {-1}, set = {-1}, at = {-1}, stillSince = {-1}, waitBegan = {-1};
        Vec3d[] stood = {null};
        String[] verdict = {null}, was = {""};
        boolean[] there = {false};
        int[] spell = {0}, longest = {0}, seenAll = {0}, balls = {0}, hiddenFor = {0}, hiddenBefore = {0};
        double[] near = {99}, seenAt = {99};
        // STEP BACK: the cells about the player with no block in them as the blaze is set, and how soon it moved.
        var open = new java.util.HashSet<BlockPos>();
        long[] movedAt = {-1};
        var known = new java.util.HashSet<Integer>();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    c[0] = p[0].add(PORTAL_BACK, 0, 0);
                    FixtureGround.keep(context, nether, c[0].add(-WEST - 1, -4, -SIDE - 1), c[0].add(EAST + 1, ROOF + 1, SIDE + 1));
                    NativeBlazeWorldCoverGameTests.hall(nether, c[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = c[0];
                    FixtureGround.whenDone(context, () -> NativeBlazeWorldCoverGameTests.hall(nether, built, false));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos by = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(by.getX() + 0.5, by.getY(), by.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER, "Through to the Nether: " + progress(f));
                    arrived[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (context.getTick() - arrived[0] < SETTLE) throw new GameTestException("Coming out");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the hall: at " + player.getBlockPos() + ", the hall at " + p[0]);
                    NativeBlazeWorldCoverGameTests.hall(nether, c[0], true);
                    if (kind == Case.NO_CELL) {
                        // No wall, no portal: nothing in the hall stops a line.
                        for (BlockPos cell : BlockPos.iterate(c[0].add(-WEST, 0, -SIDE), c[0].add(EAST, ROOF, SIDE))) nether.setBlockState(cell, Blocks.AIR.getDefaultState());
                    } else {
                        NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    }
                    if (kind == Case.STAY) {
                        // One cell to hide in: brick from the wall eastward, and from beside that cell northward.
                        for (BlockPos cell : BlockPos.iterate(c[0].add(3, 0, -SIDE), c[0].add(EAST, ROOF, SIDE)))
                            if (cell.getX() > c[0].getX() + 3 || cell.getZ() < c[0].getZ() + 2) nether.setBlockState(cell, Blocks.NETHER_BRICKS.getDefaultState());
                    }
                    player.refreshPositionAndAngles(c[0].getX() + 0.5, c[0].getY(), c[0].getZ() + (kind == Case.STAY ? 4.5 : 0.5), -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(HURT);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    if (kind == Case.NO_CELL) mob.refreshPositionAndAngles(c[0].getX() + 3.0, c[0].getY(), c[0].getZ() + 0.5, 90, 0);
                    else if (kind == Case.STAY) {
                        mob.refreshPositionAndAngles(c[0].getX() + 0.5 + CLOSE_X, c[0].getY(), c[0].getZ() + 4.5 + CLOSE_Z, 90, 0);
                        mob.setAiDisabled(true); // STAGED: it does not come, so what the player does alone is judged.
                    } else mob.refreshPositionAndAngles(c[0].getX() + 0.5 + OFF, c[0].getY() + 3, c[0].getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    mob.setTarget(player); // STAGED: set on the player.
                    long seed = Long.getLong("kindred.paceSeed", 1L);
                    mob.getRandom().setSeed(seed);
                    player.getRandom().setSeed(seed + 1L);
                    trace.append("seed=").append(seed).append(" world=").append(nether.getSeed()).append(" origin=").append(c[0]).append('\n');
                    blaze[0] = mob;
                    lines.clear();
                    set[0] = context.getTick();
                    if (kind == Case.NO_CELL || kind == Case.STAY) at[0] = set[0];
                })
                // Behind the wall, still, out of its sight; then the blaze comes round it (STAGED: set there).
                .createAndAdd(() -> {
                    if (at[0] >= 0 || verdict[0] != null) return;
                    var player = f.player();
                    var mob = blaze[0];
                    long t = context.getTick() - set[0];
                    if (dead(player, lines, name) || t > STAGE_BY || !mob.isAlive()) {
                        verdict[0] = "STAGING ERROR: " + (dead(player, lines, name) ? "died" : mob.isAlive() ? "never still behind the wall" : "the blaze dead") + " before the blaze was set, " + t + " ticks in";
                        return;
                    }
                    String progress = progress(f);
                    boolean waits = progress.contains("Keep behind cover from blaze");
                    Vec3d here = player.getPos();
                    boolean still = waits && stood[0] != null && here.squaredDistanceTo(stood[0]) < 1e-4 && !seen(mob, player);
                    stood[0] = here;
                    if (!still) stillSince[0] = context.getTick();
                    // A new second's wait: the runtime's own task for it, by its number.
                    String task = f.runtime.nativeTaskForTest(f.id)[0] + "";
                    if (!task.equals(was[0])) {
                        was[0] = task;
                        waitBegan[0] = context.getTick();
                    }
                    if (context.getTick() - stillSince[0] < STILL || kind == Case.STEP_BACK && context.getTick() - waitBegan[0] >= FRESH) throw new GameTestException("Not yet still: " + t + " " + progress);
                    if (kind == Case.COMES_ROUND) {
                        // In the cell west of the wall's own, as in all four: from the other it hides elsewhere.
                        player.refreshPositionAndAngles(c[0].getX() + 0.5, c[0].getY(), c[0].getZ() + 4.3, player.getYaw(), player.getPitch());
                        here = player.getPos();
                        stood[0] = here;
                    }
                    Vec3d to = null;
                    if (kind == Case.CLOSE || kind == Case.COMES_ROUND) {
                        // From the wall's east cell its corner may be between them there: then a little further west, to where it sees the player.
                        for (double west = 0; west <= CLOSE_WEST && to == null; west += 0.1) {
                            var place = new Vec3d(here.x + CLOSE_X - west, c[0].getY(), here.z + CLOSE_Z);
                            if (line(player, place.add(0, mob.getStandingEyeHeight(), 0))) to = place;
                        }
                        // Hidden further along the wall, its corner is between them at all of those: then as far off, further round, the nearest such place that sees it.
                        for (int turn = 10; turn <= 180 && to == null; turn += 10) for (int side = -1; side <= 1 && to == null; side += 2) {
                            double angle = Math.atan2(CLOSE_Z, CLOSE_X) + side * Math.toRadians(turn), off = Math.hypot(CLOSE_X, CLOSE_Z);
                            var place = new Vec3d(here.x + off * Math.cos(angle), c[0].getY(), here.z + off * Math.sin(angle));
                            if (player.getServerWorld().isSpaceEmpty(EntityType.BLAZE.getDimensions().getBoxAt(place)) && line(player, place.add(0, mob.getStandingEyeHeight(), 0))) to = place;
                        }
                    }
                    else for (double[] from : SEEN_FROM) {
                        var place = new Vec3d(c[0].getX() + from[0], c[0].getY(), c[0].getZ() + from[1]);
                        if (to == null && place.distanceTo(here) > 4 && line(player, place.add(0, mob.getStandingEyeHeight(), 0))) to = place;
                    }
                    if (to == null) {
                        verdict[0] = "STAGING ERROR: no place for the blaze sees it at " + player.getBlockPos().subtract(c[0]).toShortString();
                        return;
                    }
                    // A new blaze in its place: the first one's shot was already loaded from its look at the start, and it fired at
                    // once; in the three deaths the first shot came 61 to 69 ticks after the blaze saw the player.
                    mob.discard();
                    var next = new BlazeEntity(EntityType.BLAZE, player.getServerWorld());
                    next.refreshPositionAndAngles(to.x, to.y, to.z, 90, 0);
                    next.setPersistent();
                    context.assertTrue(player.getServerWorld().spawnEntity(next), "Blaze set again");
                    next.setTarget(player);
                    next.getRandom().setSeed(Long.getLong("kindred.paceSeed", 1L) + 2L);
                    blaze[0] = next;
                    for (BlockPos cell : BlockPos.iterateOutwards(player.getBlockPos(), 5, 3, 5))
                        if (player.getServerWorld().getBlockState(cell).getCollisionShape(player.getServerWorld(), cell).isEmpty()) open.add(cell.toImmutable());
                    lines.clear();
                    // Its answer is counted in ticks and goes by way of the store and back two or three times: at a live server's pace from here,
                    // where all of that fits between two ticks (F-22c198).
                    if (kind == Case.STEP_BACK) GameTestPacing.live(context);
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var mob = blaze[0];
                    if (verdict[0] == null) {
                        long t = context.getTick() - at[0];
                        boolean died = dead(player, lines, name);
                        trace.append(t).append(' ').append(player.getPos()).append(' ').append(mob.getPos()).append(" hp=").append(player.getHealth()).append(" sight=").append(player.getServerWorld() == mob.getWorld() && seen(mob, player)).append(" io=").append(dev.kindred.persistence.SqliteCompanionStore.workInFlight()).append(' ').append(progress(f)).append('\n');
                        String progress = progress(f);
                        if (!died && mob.isAlive() && player.getServerWorld() == mob.getWorld()) {
                            near[0] = Math.min(near[0], player.distanceTo(mob));
                            if (seen(mob, player)) {
                                seenAll[0]++;
                                if (spell[0] == 0) {
                                    hiddenBefore[0] = hiddenFor[0];
                                    seenAt[0] = player.distanceTo(mob);
                                }
                                hiddenFor[0] = 0;
                                longest[0] = Math.max(longest[0], ++spell[0]);
                            } else {
                                spell[0] = 0;
                                hiddenFor[0]++;
                            }
                            for (var ball : mob.getWorld().getEntitiesByClass(SmallFireballEntity.class, new Box(c[0]).expand(24), e -> true)) if (known.add(ball.getId())) balls[0]++;
                        }
                        // COMES ROUND, STAGED: held still from the tick the player is hidden from it. Left to itself, in one play of 40 it hunted the player
                        // the whole time and the walk round never came to be tried; the walk is what is tested, not the hiding.
                        if (kind == Case.COMES_ROUND && offAt[0] < 0 && !died && hiddenFor[0] > 0 && !mob.isAiDisabled()) {
                            mob.setAiDisabled(true);
                            mob.setVelocity(Vec3d.ZERO);
                        }
                        // Once hidden a while, its target taken from it (it hovers with one, and cannot walk; in the four it had none), up the wall's west face by its own walking, to where it saw the player, and no farther by us.
                        if (kind == Case.COMES_ROUND && offAt[0] < 0 && !died && hiddenFor[0] >= HIDDEN) {
                            mob.setAiDisabled(false);
                            mob.setTarget(null);
                            offAt[0] = context.getTick();
                            mob.refreshPositionAndAngles(c[0].getX() + FACE_X, c[0].getY(), c[0].getZ() + FACE_FROM_Z, 180, 0);
                            mob.setVelocity(Vec3d.ZERO);
                        }
                        long since = offAt[0] < 0 ? -1 : context.getTick() - offAt[0];
                        // Its walk's end lies well past that place (one block past, it stopped about 0.2 short of it in most plays, and what it saw was luck); the order is given again
                        // while it walks to nowhere or, by its own wandering, elsewhere, and taken back there.
                        if (kind == Case.COMES_ROUND && since >= 0 && !there[0] && !died) {
                            there[0] = mob.getZ() - c[0].getZ() <= FACE_TO_Z || since > 60;
                            if (there[0]) mob.getNavigation().stop();
                            else {
                                BlockPos end = c[0].add(2, 0, 0);
                                if (mob.getNavigation().isIdle() || !end.equals(mob.getNavigation().getTargetPos())) mob.getNavigation().startMovingTo(end.getX() + 0.5, end.getY(), end.getZ() + 0.5, 0, 1.0);
                            }
                        }
                        if (kind == Case.COMES_ROUND && since >= 0 && since % 10 == 0) KindredMod.LOGGER.info("Comes round {}: blaze {} {}, {} off, sees it {}", since,
                                String.format(Locale.ROOT, "%.2f", mob.getX() - c[0].getX()), String.format(Locale.ROOT, "%.2f", mob.getZ() - c[0].getZ()), String.format(Locale.ROOT, "%.1f", player.distanceTo(mob)), seen(mob, player));
                        boolean nearSeen = since > 0 && !died && seen(mob, player) && player.distanceTo(mob) <= UNSEEN_NEAR;
                        double moved = stood[0] == null ? 0 : player.getPos().distanceTo(stood[0]);
                        if (movedAt[0] < 0 && moved >= MOVED) movedAt[0] = t;
                        boolean covered = kind == Case.STEP_BACK && !died && mob.isAlive() && open.contains(stoppedBy(player, mob.getEyePos()));
                        boolean defends = lines.stream().anyMatch(l -> l.contains("Back off from blaze") || l.contains("Fight blaze") || l.contains("Take cover from blaze"));
                        String end = switch (kind) {
                            case CLOSE -> died ? "Died" : longest[0] > LONG_SPELL ? "Over " + LONG_SPELL + " ticks in the blaze's sight" : t >= WATCH ? seenAll[0] > 0 ? "" : "NOT TESTED: never in the blaze's sight" : null;
                            case STEP_BACK -> died ? "Died" : movedAt[0] >= 0 && movedAt[0] <= QUICK || covered && t <= COVERED ? "" : t >= COVERED ? "Stood still in the blaze's sight, no block of its own put up" : null;
                            case COMES_ROUND -> died ? "Died" : nearSeen ? "Seen within " + UNSEEN_NEAR : since >= WATCH ? "" : t >= WATCH + 200 ? "NOT TESTED: never hidden " + HIDDEN + " ticks" : null;
                            case STAY -> died ? "Died" : seenAll[0] > 0 && hiddenFor[0] == 0 && hiddenBefore[0] > 0 ? "Walked into the blaze's sight" : t >= STAY_WATCH ? hiddenFor[0] >= STAY_WATCH / 2 ? "" : "NOT TESTED: hidden only " + hiddenFor[0] + " ticks" : null;
                            case NO_CELL -> defends ? "" : died || t >= GUARD_WATCH ? "No defence of its own" : null;
                        };
                        if (end == null) throw new GameTestException("Watching: " + t + " " + progress);
                        // Which kind (the lead's, before any count): both fail alike, and are counted apart.
                        if (kind == Case.CLOSE && (died || longest[0] > LONG_SPELL)) end += (hiddenBefore[0] >= UNSEEN_FOR && seenAt[0] <= UNSEEN_NEAR ? ", UNSEEN" : ", not unseen")
                                + String.format(Locale.ROOT, " (its last spell in sight began %.1f off, after %d ticks out of it)", seenAt[0], hiddenBefore[0]);
                        String cause = lines.stream().filter(l -> l.startsWith(name + " died at ")).findFirst().map(l -> l.contains("slain by") ? "a strike" : l.contains("fireball") || l.contains("burn") ? "a shot or its fire" : l).orElse("nothing");
                        String steps = String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList());
                        String told = String.format(Locale.ROOT, "%d ticks after the blaze was set (it %d ticks in, the player at %s), killed by %s; in sight %d ticks, the longest %d, %d shot(s); nearest %.1f; moved %.2f, first after %d; %s; steps: %s",
                                t, at[0] - set[0], stood[0] == null ? "the middle" : String.format(Locale.ROOT, "%.1f, %.1f", stood[0].x - c[0].getX(), stood[0].z - c[0].getZ()), cause, seenAll[0], longest[0], balls[0], near[0], moved, movedAt[0], covered ? "behind a block of its own" : "no block of its own on the line", steps);
                        KindredMod.LOGGER.info("Blaze-in-reach fixture ({}): {}; {}", name, end.isEmpty() ? "PASS" : end, GameTestMessages.cap(told));
                        verdict[0] = end.isEmpty() ? "" : GameTestMessages.cap(end + ": " + told);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (mob.isAlive()) mob.discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static String progress(NativePaidSkillsGameTests.Fixture f) {
        return f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
    }

    private static boolean dead(ServerPlayerEntity player, List<String> lines, String name) {
        return player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
    }

    /** Whether a sight line from the blaze's eyes reaches the player's (the fixture's own reading; the player is never told). */
    private static boolean seen(BlazeEntity mob, ServerPlayerEntity player) { return line(player, mob.getEyePos()); }

    private static boolean line(ServerPlayerEntity player, Vec3d eye) { return stoppedBy(player, eye) == null; }

    /** The first block on the line from {@code eye} to the player's eyes, or null with a clear line. */
    private static BlockPos stoppedBy(ServerPlayerEntity player, Vec3d eye) {
        var hit = player.getServerWorld().raycast(new RaycastContext(eye, player.getEyePos(), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == HitResult.Type.MISS ? null : hit.getBlockPos();
    }
}
