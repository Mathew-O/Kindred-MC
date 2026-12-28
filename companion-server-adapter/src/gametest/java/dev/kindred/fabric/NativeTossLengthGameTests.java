package dev.kindred.fabric;

import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: a player fighting beside lava keeps as far from it as the mob can throw it, and does not jump where a throw
 * would carry it in; and doing so costs it neither its life nor its blows, nor anything on open ground.
 *
 * Technical: E-07e4. {@code KnockbackGuard} reads a hoglin's throw as 3.6 blocks and a zombie's as 1.6; measured, 75 blows each,
 * a hoglin's goes to 6.27 (the player standing) and 8.19 (in a jump), a zombie's to 1.79 and 3.03.
 *
 * STAGED, all four alike: stone floor walled round, NORMAL difficulty, by day, a full set of iron armour and an iron sword, food 20,
 * no shield; the mob 2 east of the player and after it; the fight asked for directly, and again whenever it ends with the mob alive.
 * The trench of lava is three wide, along the whole of a side. Where it says kept: the mob is healed every tick, the player too, and
 * the player has fire resistance (which nothing in the fight reads), so that one run has many blows.
 * <ul>
 * <li>Hogtoss, kept: a hoglin, the lava half a block behind the player, as in {@code NativeEdgeFightGameTests}; floor to 12 from
 * the lava. {@value #HOG_BLOWS} of the hoglin's blows. Between two fights no single blow of the player's own (F-25c6n39).</li>
 * <li>Zedtoss, kept: a zombie, the lava 2.5 behind the player, the same floor. {@value #ZED_BLOWS} of the zombie's blows. A zombie {@value #SUNK} ticks on end in the lava is put back
 * where it began (F-22c264): healed every tick it lived in there, knocked back from the rim each time, and struck no blow for thousands of ticks; a real one is dead by then.</li>
 * <li>Hogcost, nothing healed, no fire resistance: a hoglin, lava 5 behind the player and 5 before it, so nowhere is better.</li>
 * <li>Hogopen, the same with no lava: floor 14 to every side.</li>
 * </ul>
 * Asserted (the criteria, committed before any run):
 * <ul>
 * <li>Hogtoss, Zedtoss: never in the lava before that many blows were taken. For each, main fails at least 7 of 10 and the change
 * passes at least 19 of 20. A run with too few blows by {@link #LIMIT} ticks fails as that, and is told apart.</li>
 * <li>Hogcost: alive, and never in the lava, when the hoglin is dead or {@link #COST_LIMIT} ticks are up. 20 a side: the change
 * is not worse than main (one-sided Fisher p under 0.10 is worse), and its blows landed, over all twenty, at least 80% of main's.</li>
 * <li>Hogopen: alive, the hoglin killed, and no step away from lava (no line of E-07e4's saying so). The change 20 of 20;
 * reported against main: the ticks and the blows landed.</li>
 * </ul>
 * Reported for all: the blows taken and landed, the ticks, and where the player stood when it was struck and came down.
 */
public final class NativeTossLengthGameTests implements FabricGameTest {
    static final int HOG_BLOWS = 40, ZED_BLOWS = 20, SUNK = 40;
    private static final int MID = 30, LIMIT = 12_000, COST_LIMIT = 1_200;

    @GameTest(templateName = FixtureGround.WIDE, batchId = "tossHoglin", tickLimit = LIMIT + 500)
    public void aHoglinKeptOnItFortyBlowsNeverThrowsItIntoTheLava(TestContext context) { run(context, "Hogtoss", true, HOG_BLOWS, 0.5, 12, true); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "tossZombie", tickLimit = LIMIT + 500)
    public void aZombieKeptOnItTwentyBlowsNeverKnocksItIntoTheLava(TestContext context) { run(context, "Zedtoss", false, ZED_BLOWS, 2.5, 12, true); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "tossCost", tickLimit = COST_LIMIT + 500)
    public void betweenTwoLavasWithNoBetterGroundItFightsAHoglinNoWorse(TestContext context) { run(context, "Hogcost", true, 0, 5, 10, true); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "tossOpen", tickLimit = COST_LIMIT + 500)
    public void withNoLavaAboutItFightsAHoglinAsBefore(TestContext context) { run(context, "Hogopen", true, 0, 14, 28, false); }

    /**
     * Floor from {@code west} to {@code west + depth} along x and 8 either way along z (14 with no lava), lava three wide past its west
     * side, and past its east side too where the floor is the fight's whole width ({@code Hogcost}); walls six high round it all.
     */
    private static void ground(TestContext context, int west, int depth, boolean lava, boolean both) {
        int half = lava ? 8 : 14, x0 = west - (lava ? 3 : 0), x1 = west + depth - 1 + (both ? 3 : 0);
        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(x0 - 1, 0, MID - half - 1)), context.getAbsolutePos(new BlockPos(x1 + 1, 8, MID + half + 1)));
        FixtureGround.simulated(context, context.getAbsolutePos(new BlockPos(x0 - 1, 0, MID - half - 1)), context.getAbsolutePos(new BlockPos(x1 + 1, 8, MID + half + 1)));
        for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = MID - half - 1; z <= MID + half + 1; z++) {
            boolean wall = x < x0 || x > x1 || Math.abs(z - MID) > half;
            boolean pool = !wall && (x < west || x >= west + depth);
            context.setBlockState(x, 0, z, Blocks.STONE);
            context.setBlockState(x, 1, z, pool ? Blocks.LAVA : Blocks.STONE);
            for (int y = 2; y <= 8; y++) context.setBlockState(x, y, z, wall && y <= 7 ? Blocks.STONE : Blocks.AIR);
        }
    }

    private static void run(TestContext context, String name, boolean hog, int wanted, double behind, int depth, boolean lava) {
        boolean kept = wanted > 0, both = name.equals("Hogcost");
        int west = MID - (int) Math.floor(behind);
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(Difficulty.NORMAL, true);
        MobEntity[] mob = {null};
        Vec3d[] began = {null};
        int[] tick = {0}, taken = {0}, landed = {0}, asked = {0}, hurtBefore = {0, 0}, sunk = {0}, back = {0};
        double[] nearest = {99}, furthest = {0}, from = {0, 0, 0};
        boolean[] standing = {true}, struckStanding = {true};
        boolean[] burned = {false}, died = {false}, killed = {false}, flying = {false};
        String[] verdict = {null};
        List<String> said = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("tossLength" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " ") && line.contains("(E-07e4)")) said.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    ground(context, west, depth, lava, both);
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var edge = context.getAbsolutePos(new BlockPos(west, 2, MID));
                    f.player().refreshPositionAndAngles(edge.getX() + behind, edge.getY(), edge.getZ() + 0.5, -90, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var player = f.player();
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
                    context.getWorld().setTimeOfDay(6000);
                    Vec3d at = context.getRelative(player.getPos().add(2, 0, 0));
                    mob[0] = hog ? context.spawnEntity(EntityType.HOGLIN, at) : context.spawnEntity(EntityType.ZOMBIE, at);
                    if (mob[0] instanceof HoglinEntity h) h.setImmuneToZombification(true); // Out of the Nether it would turn into a zoglin.
                    else mob[0].equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET)); // So the day does not burn it.
                    mob[0].setPersistent();
                    began[0] = mob[0].getPos();
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    // Hogtoss alone (F-25c6n39): no single blow of its own between two fights. One after another, they kept the fight from being asked for again,
                    // and the step away from lava, which is what is tried here, is the fight's.
                    if (name.equals("Hogtoss")) f.runtime.refusedForTest = (skill, arguments) -> "native_attack".equals(skill);
                    context.assertTrue(f.runtime.nativeFight(f.source, f.id, mob[0].getUuid(), 0) == 1, "Fight requested");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    tick[0]++;
                    burned[0] |= player.isInLava();
                    died[0] |= !player.isAlive();
                    killed[0] |= !mob[0].isAlive();
                    double off = player.getX() - context.getAbsolutePos(new BlockPos(west, 0, 0)).getX();
                    if (both) off = Math.min(off, depth - off);
                    var blow = player.getRecentDamageSource();
                    if (!died[0] && player.hurtTime > hurtBefore[0] && blow != null && blow.getAttacker() == mob[0]) {
                        taken[0]++;
                        flying[0] = true;
                        from[0] = player.getX();
                        from[1] = player.getZ();
                        from[2] = off;
                        struckStanding[0] = standing[0];
                    } else if (flying[0]) {
                        furthest[0] = Math.max(furthest[0], Math.hypot(player.getX() - from[0], player.getZ() - from[1]));
                        if (player.isOnGround() || burned[0]) {
                            flying[0] = false;
                            nearest[0] = Math.min(nearest[0], off);
                            KindredMod.LOGGER.info(String.format(Locale.ROOT, "Toss (%s) %d: tick %d, struck %s %.2f from the lava, carried %.2f, down %.2f from it%s",
                                    name, taken[0], tick[0], struckStanding[0] ? "standing" : "in the air", from[2], Math.hypot(player.getX() - from[0], player.getZ() - from[1]), off, burned[0] ? ", in it" : ""));
                        }
                    }
                    standing[0] = player.isOnGround();
                    sunk[0] = mob[0].isInLava() ? sunk[0] + 1 : 0;
                    if (name.equals("Zedtoss") && sunk[0] >= SUNK && mob[0].isAlive()) {
                        KindredMod.LOGGER.info(String.format(Locale.ROOT, "F-22c264: the zombie %d ticks in the lava, put back where it began, %.1f from the player (tick %d, %d blows taken)",
                                sunk[0], player.getPos().distanceTo(began[0]), tick[0], taken[0]));
                        mob[0].refreshPositionAndAngles(began[0].x, began[0].y, began[0].z, mob[0].getYaw(), mob[0].getPitch());
                        mob[0].setVelocity(Vec3d.ZERO);
                        mob[0].extinguish();
                        sunk[0] = 0;
                        back[0]++;
                    }
                    var hit = mob[0].getRecentDamageSource();
                    if (mob[0].hurtTime > hurtBefore[1] && hit != null && hit.getAttacker() == player) landed[0]++;
                    hurtBefore[0] = player.hurtTime;
                    hurtBefore[1] = mob[0].hurtTime;
                    if (kept && !died[0] && !killed[0]) {
                        player.setHealth(20);
                        player.getHungerManager().setFoodLevel(20);
                        mob[0].setHealth(mob[0].getMaxHealth());
                    }
                    if (!died[0] && !killed[0]) {
                        if (hog) mob[0].getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, player);
                        else mob[0].setTarget(player);
                        // The fight again once it ends of itself: it breaks off after its own 300 ticks.
                        if (!f.runtime.nativeActivityStatus(Actor.console(), f.id).work().startsWith("Running") && tick[0] - asked[0] > 5) {
                            asked[0] = tick[0];
                            f.runtime.nativeFight(f.source, f.id, mob[0].getUuid(), 0);
                        }
                    }
                    boolean over = burned[0] || died[0] || killed[0] || (kept ? taken[0] >= wanted && !flying[0] : tick[0] >= COST_LIMIT) || tick[0] >= LIMIT;
                    context.assertTrue(over, "The fight goes on: " + tick[0]);
                    if (verdict[0] != null) return;
                    String report = String.format(Locale.ROOT, "in lava %s, died %s, %s killed %s; %d ticks, %d blows taken, %d landed, health %.1f; came down nearest %.2f from the lava, carried furthest %.2f; %d times put back; %d lines of E-07e4's%s",
                            burned[0], died[0], hog ? "hoglin" : "zombie", killed[0], tick[0], taken[0], landed[0], player.getHealth(), nearest[0], furthest[0], back[0], said.size(), said.isEmpty() ? "" : ": " + said.getFirst());
                    KindredMod.LOGGER.info("Toss length ({}): {}", name, report);
                    String failure = burned[0] ? "Into the lava" : died[0] ? "Died" : kept && taken[0] < wanted ? "Too few blows" : !kept && !lava && !killed[0] ? "The hoglin not killed"
                            : !lava && said.stream().anyMatch(line -> line.contains("stepped")) ? "It stepped away from no lava" : "";
                    verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + report);
                })
                .createAndAdd(() -> {
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (mob[0].isAlive()) mob[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
