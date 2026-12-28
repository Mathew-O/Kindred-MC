package dev.kindred.fabric;

import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;

import java.util.Locale;

/**
 * In plain terms: a player fighting a magma cube beside lava is not thrown into it from its own jump, does not step into it as it backs off, and does not walk over an
 * edge after the cube; and away from lava it fights as before.
 *
 * Technical: F-25c6n32. STAGED in the Nether, by hand, after three deaths in e40c16: the places' own measures, not their blocks one for one. NORMAL difficulty, a full
 * set of iron armour and an iron sword, food 20, no shield, a middling magma cube (four health) after the player; the fight asked for directly and again whenever it ends.
 * Where it says kept: player and cube healed every tick, the player on fire resistance, which nothing in the fight reads.
 * <ul>
 * <li>Ledge, kept (101 Kindred, 107515): a ledge six long and three wide, walled on three sides, its open end fourteen over lava; the player 1.9 from that end, the cube
 * before it. {@value #BLOWS} of the cube's blows. Restaged once: a killed cube leaves no small ones, (they had piled up, and threw it from all sides).</li>
 * <li>Frame (606 Sol, 142986; 606 Kindred, 103297): a portal's frame, a sign in each of its cells for the panes (as they do, it lets a player through and no lava in), two wide, lava level with the feet along both its sides; the cube 3.5 off over the
 * lava and held there (no mind of its own), so that no blow falls. {@value #WATCH} ticks.</li>
 * <li>Gap (606 Kindred, 80037): a way three wide with a gap two across, lava three down in it; it walks over, and as it jumps the cube is there, 3.5 before it. Asked each tick as
 * its goal is, {@code PortalRunCampaign.stopFor} cuts the walk or doesn't, and the fight is begun {@value #TURN} ticks after, as in the game (cancelled 110 ticks before its death, the fight begun 103 before).
 * Until the cube is dead, or {@value #AFTER} ticks from the jump. Restaged twice: at first it stood on a step by a gap one wide and fought over it; then the fight was begun on the very tick
 * and a dead cube put back, so that main crossed all the same and was thrown in later by the third or fourth cube. Neither is what happened.</li>
 * <li>Cubeopen: the cube on a plain floor, no lava and no drop within 14.</li>
 * <li>Cubecost: the same floor with lava 3 off to either side of the player, nothing healed, so nowhere is better.</li>
 * </ul>
 * Asserted (the criteria, committed before any run):
 * <ul>
 * <li>Ledge, Frame: never in lava nor off the edge. For each, main fails at least 7 of 10 and the change passes 40 of 40.</li>
 * <li>Gap: the same, and the change 40 of 40; a guard, main's told beside it. In the trials main crossed five of five: the fall in the game is not shown here.</li>
 * <li>Cubeopen: alive, every cube killed, and no line of F-25c6n32's. The change 40 of 40, its blows landed and taken told against main's.</li>
 * <li>Cubecost: alive and never in lava when the cubes are dead or {@link #WATCH} ticks are up. 20 a side: no worse than main (one-sided Fisher p under 0.10 is worse), at
 * least 80% of main's blows landed, and no more damage taken at the median.</li>
 * </ul>
 */
public final class NativeLavaFootingGameTests implements FabricGameTest {
    static final int BLOWS = 20, WATCH = 600, LIMIT = 6_000, AFTER = 200, TURN = 7;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "footingLedge", tickLimit = LIMIT + 400)
    public void onALedgeOverLavaACubeNeverThrowsItOff(TestContext context) { run(context, "Ledge"); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "footingFrame", tickLimit = WATCH + 400)
    public void backingOffInItsPortalsFrameItNeverStepsIntoTheLavaBesideIt(TestContext context) { run(context, "Frame"); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "footingGap", tickLimit = WATCH + 400)
    public void afterACubeAcrossAGapItNeverGoesDownIntoTheLava(TestContext context) { run(context, "Gap"); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "footingOpen", tickLimit = WATCH + 400)
    public void withNoLavaAboutItFightsACubeAsBefore(TestContext context) { run(context, "Cubeopen"); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "footingCost", tickLimit = WATCH + 400)
    public void betweenTwoLavasItFightsACubeNoWorse(TestContext context) { run(context, "Cubecost"); }

    private static void set(ServerWorld world, BlockPos o, int x, int y, int z, Block block) {
        world.setBlockState(o.add(x, y, z), block.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
    }

    /** The ground round {@code o}, the feet's cell of the player's floor: rock all about with the case's own hollow in it; {@code clear} puts air back. */
    private static void ground(ServerWorld world, BlockPos o, String name, boolean clear) {
        boolean ledge = name.equals("Ledge"), wide = name.startsWith("Cube");
        int r = wide ? 16 : 8, down = ledge ? 17 : 6;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) for (int y = -down; y <= 6; y++) {
            boolean shell = Math.abs(x) == r || Math.abs(z) == r || y == -down || y == 6;
            Block block = Blocks.AIR;
            if (clear) block = Blocks.AIR;
            else if (shell) block = Blocks.BLACKSTONE;
            else if (ledge) {
                if (Math.abs(z) >= 2 || x >= 5) block = y < 5 && x >= -1 ? Blocks.BLACKSTONE : Blocks.AIR; // The walls, along the ledge only.
                else if (x >= -1 && y < 0) block = Blocks.BLACKSTONE;
                if (x < -1 && y <= -14) block = Blocks.LAVA;
            } else if (name.equals("Frame")) {
                if (y < 0) block = Blocks.BASALT;
                else if (z == 0 && (x == -1 || x == 2) && y < 3) block = Blocks.OBSIDIAN;
                else if (z == 0 && (x == 0 || x == 1) && y == 3) block = Blocks.OBSIDIAN;
                else if (z == 0 && (x < -1 || x > 2) && y < 1) block = Blocks.BASALT;
                else if (y == 0 && z != 0) block = Blocks.LAVA;
                if (y == -1 && z == 0 && (x == 0 || x == 1)) block = Blocks.OBSIDIAN;
                if (y == 0 && z == 0 && (x == 0 || x == 1)) block = Blocks.OAK_SIGN;
            } else if (name.equals("Gap")) {
                if (Math.abs(z) > 1) block = y < 5 ? Blocks.BASALT : Blocks.AIR;
                else if (x == -1 || x == -2) block = y < -3 ? Blocks.BASALT : y == -3 ? Blocks.LAVA : Blocks.AIR;
                else block = y < 0 ? Blocks.BASALT : Blocks.AIR;
            } else {
                if (y < 0) block = Blocks.BLACKSTONE;
                if (name.equals("Cubecost") && y == -1 && (x < -3 && x >= -6 || x > 3 && x <= 6)) block = Blocks.LAVA;
                if (name.equals("Cubecost") && y >= 0 && Math.abs(x) > 6) block = Blocks.BLACKSTONE;
            }
            set(world, o, x, y, z, block);
        }
    }

    private static void run(TestContext context, String name) {
        boolean ledge = name.equals("Ledge"), frame = name.equals("Frame"), gap = name.equals("Gap"), kept = ledge, costs = name.startsWith("Cube");
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(Difficulty.NORMAL, true);
        ServerWorld nether = server.getWorld(World.NETHER);
        BlockPos[] o = {null};
        MagmaCubeEntity[] cube = {null};
        int[] tick = {0}, taken = {0}, landed = {0}, asked = {0}, back = {0}, hurtBefore = {0, 0}, lastBlow = {-99};
        float[] lost = {0, 20};
        int[] leapt = {0}, cut = {0};
        boolean[] grounded = {true};
        double[] was = {0};
        var trail = new java.util.ArrayDeque<String>();
        String[] cutAt = {"no stop"};
        PortalRunCampaign.Task[] walk = {null};
        String[] verdict = {null};
        var said = watch(context, name);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var player = f.player();
                    o[0] = NativeFortressWalkGameTests.standFor(player.getBlockPos()).withY(90);
                    int r = costs ? 17 : 9;
                    FixtureGround.keep(context, nether, o[0].add(-r, -18, -r), o[0].add(r, 7, r));
                    ground(nether, o[0], name, false);
                    FixtureGround.whenDone(context, () -> ground(nether, o[0], name, true));
                    double x = ledge ? 0.9 : gap ? 5.5 : 0.5, y = 0;
                    player.teleport(nether, o[0].getX() + x, o[0].getY() + y, o[0].getZ() + 0.5, frame ? 180 : gap ? 90 : -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
                    inventory.selectedSlot = 0;
                    player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                    player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    if (kept) player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 60_000));
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld() == nether && f.player().isOnGround(), "In the Nether, standing: " + f.player().getPos()))
                // Its ground ticks before a mob is put on it: laid and entered that very tick it doesn't yet, the mob isn't found for its fight, and the player takes it on by itself meanwhile (F-22c273).
                .createAndAdd(() -> context.assertTrue(nether.shouldTickEntity(o[0]), "Its ground ticks"))
                .createAndAdd(() -> {
                    // Once: this step runs again each tick until the fight is taken up, and put down a cube each time (F-22c273).
                    boolean first = cube[0] == null;
                    if (first) {
                        cube[0] = EntityType.MAGMA_CUBE.create(nether);
                        cube[0].setSize(2, true);
                        cube[0].setPersistent();
                        home(cube[0], o[0], ledge, frame, gap);
                        cube[0].setAiDisabled(frame);
                        cube[0].setNoGravity(frame);
                    }
                    if (gap) {
                        BlockPos to = o[0].add(-6, 0, 0);
                        walk[0] = new PortalRunCampaign.Task("native_goto", java.util.Map.of("x", String.valueOf(to.getX()), "y", String.valueOf(to.getY()), "z", String.valueOf(to.getZ()), "range", "0.5"), "Explore west for a fortress");
                        context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, walk[0].skill(), walk[0].args()) == 1, "Walk requested");
                        return;
                    }
                    if (first) nether.spawnEntity(cube[0]);
                    context.assertTrue(f.runtime.nativeFight(f.source, f.id, cube[0].getUuid(), 0) == 1, "Fight requested");
                })
                .createAndAdd(() -> {
                    if (verdict[0] != null) return;
                    var player = f.player();
                    tick[0]++;
                    if (gap && leapt[0] == 0) { // Its walk to the gap; the cube is there once it is over it.
                        context.assertTrue(!player.isOnGround() && player.getX() < o[0].getX() + 0.2 || tick[0] >= WATCH, "On its way to the gap: " + tick[0]);
                        leapt[0] = tick[0];
                        cube[0].refreshPositionAndAngles(player.getX() - 3.5, o[0].getY(), o[0].getZ() + 0.5, -90, 0);
                        nether.spawnEntity(cube[0]);
                    }
                    if (gap && cut[0] == 0) {
                        cube[0].setTarget(player);
                        String stop = f.runtime.campaignForTest(f.id).stopFor(f.runtime.nativeBodyForTest(f.id), walk[0]);
                        if (stop != null) {
                            cut[0] = tick[0];
                            cutAt[0] = String.format(Locale.ROOT, "\"%s\" %d ticks into its jump, at %.2f %.2f", stop, tick[0] - leapt[0], player.getX() - o[0].getX(), player.getY() - o[0].getY());
                            f.runtime.interruptForFixtures(f.id, stop);
                        }
                    }
                    boolean died = !player.isAlive(), killed = !cube[0].isAlive();
                    boolean off = player.isInLava() || (ledge || gap) && player.getY() < o[0].getY() - 1.5;
                    var blow = player.getRecentDamageSource();
                    if (!died && player.hurtTime > hurtBefore[0] && blow != null && blow.getAttacker() instanceof MagmaCubeEntity) {
                        taken[0]++;
                        lastBlow[0] = tick[0];
                        if (ledge) KindredMod.LOGGER.info(String.format(Locale.ROOT, "Lava footing blow %d: struck %s, %.2f from the edge, the cube %.2f off", taken[0], grounded[0] ? "standing" : "in the air", was[0] + 1, player.distanceTo(cube[0])));
                    }
                    if (off || ledge) {
                        trail.addLast(String.format(Locale.ROOT, "%d:%.2f/%.2f/%.2f%s%s c%.1f", tick[0], player.getX() - o[0].getX(), player.getY() - o[0].getY(), player.getZ() - o[0].getZ(),
                                player.isOnGround() ? "g" : "a", player.hurtTime == 9 ? "!" : "", player.distanceTo(cube[0])));
                        if (trail.size() > 60) trail.removeFirst();
                        if (off) KindredMod.LOGGER.info("Lava footing trail ({}): {}", name, String.join(" ", trail));
                    }
                    grounded[0] = player.isOnGround();
                    was[0] = player.getX() - o[0].getX();
                    if (cube[0].hurtTime > hurtBefore[1]) landed[0]++;
                    hurtBefore[0] = player.hurtTime;
                    hurtBefore[1] = cube[0].hurtTime;
                    if (player.getHealth() < lost[1]) lost[0] += lost[1] - player.getHealth();
                    lost[1] = player.getHealth();
                    if (kept && !died && !off) {
                        player.setHealth(20);
                        lost[1] = 20;
                        player.getHungerManager().setFoodLevel(20);
                        if (!killed) cube[0].setHealth(cube[0].getMaxHealth()); // Not a dead one: healed, it lived on beside the next.
                        // A cube that has gone over the edge itself, or a kept one killed in one blow, is put back where it began.
                        if (killed || cube[0].getY() < o[0].getY() - 1.5) {
                            back[0]++;
                            if (killed) {
                                cube[0].setSize(1, false); // It leaves no small ones: put back ten times over, one cube had become twenty of them round the player.
                                cube[0] = EntityType.MAGMA_CUBE.create(nether);
                                cube[0].setSize(2, true);
                                cube[0].setPersistent();
                                home(cube[0], o[0], ledge, false, gap);
                                nether.spawnEntity(cube[0]);
                                killed = false;
                            } else home(cube[0], o[0], ledge, false, gap);
                        }
                    }
                    if (costs && killed) { // The small ones it splits into are fought in turn, as in a game.
                        var next = nether.getEntitiesByClass(MagmaCubeEntity.class, player.getBoundingBox().expand(20), MagmaCubeEntity::isAlive).stream()
                                .min(java.util.Comparator.comparingDouble(player::squaredDistanceTo));
                        if (next.isPresent()) {
                            cube[0] = next.get();
                            killed = false;
                            hurtBefore[1] = cube[0].hurtTime;
                        } else if (cube[0].deathTime < 20 && !cube[0].isRemoved()) killed = false; // It has yet to split.
                    }
                    if (!died && !killed && (!gap || cut[0] > 0 && tick[0] >= cut[0] + TURN)) {
                        cube[0].setTarget(player);
                        if (!f.runtime.nativeActivityStatus(Actor.console(), f.id).work().startsWith("Running") && tick[0] - asked[0] > 5) {
                            asked[0] = tick[0];
                            f.runtime.nativeFight(f.source, f.id, cube[0].getUuid(), 0);
                        }
                    }
                    boolean over = off || died || (costs || gap && player.isOnGround()) && killed || (ledge ? taken[0] >= BLOWS && player.isOnGround() || tick[0] >= LIMIT : tick[0] >= (gap ? leapt[0] + AFTER : WATCH));
                    context.assertTrue(over, "The fight goes on: " + tick[0]);
                    String report = String.format(Locale.ROOT, "in lava or off the edge %s, %s, died %s, killed %s; %d ticks, %d blows taken, %d landed, %.1f health lost, the cube put back %d; at %.2f %.2f %.2f; %s%d lines of F-25c6n32's%s",
                            off, off ? tick[0] - lastBlow[0] <= 25 ? "after a blow" : "by its own step" : "-", died, killed, tick[0], taken[0], landed[0], lost[0], back[0], player.getX() - o[0].getX(), player.getY() - o[0].getY(),
                            player.getZ() - o[0].getZ(), gap ? cutAt[0] + "; " : "", said.size(), said.isEmpty() ? "" : ": " + said.getFirst());
                    KindredMod.LOGGER.info("Lava footing ({}): {}", name, report);
                    String failure = off ? "Into the lava" : died ? "Died" : ledge && taken[0] < BLOWS ? "Too few blows" : name.equals("Cubeopen") && !killed ? "Not all killed"
                            : name.equals("Cubeopen") && !said.isEmpty() ? "It minded lava where there is none" : "";
                    verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + report);
                })
                .createAndAdd(() -> {
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    nether.getEntitiesByClass(MagmaCubeEntity.class, f.player().getBoundingBox().expand(24), e -> true).forEach(net.minecraft.entity.Entity::discard);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Where the case's cube begins. */
    private static void home(MagmaCubeEntity cube, BlockPos o, boolean ledge, boolean frame, boolean gap) {
        double x = ledge ? 3.6 : frame ? 0.5 : gap ? -4.5 : 3.1, y = frame ? 1 : 0, z = frame ? -3.2 : 0.5;
        cube.refreshPositionAndAngles(o.getX() + x, o.getY() + y, o.getZ() + z, 90, 0);
        cube.setVelocity(Vec3d.ZERO);
    }

    /** Its own lines of F-25c6n32 as they are logged, until the fixture ends. */
    private static java.util.List<String> watch(TestContext context, String name) {
        var said = new java.util.concurrent.CopyOnWriteArrayList<String>();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("lavaFooting" + name, null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith("F-25c6n32: " + name + " ")) said.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return said;
    }
}
