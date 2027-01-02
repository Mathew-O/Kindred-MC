package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.Locale;

/**
 * In plain terms: an AI player in lava with a mob at it gets out of the lava before it fights on.
 *
 * Technical: F-25c6n34. Its fight, or its step back from a mob, and its way out: the fight cut for the hazard was given again as the task at hand, the step back was never cut. Criteria, fixed before any counted
 * run:
 * <ul>
 *   <li><b>ECHO-77521</b>, the moment e40c16's 303 Echo died in (arm B), played again from its kept replay: in the lava, its bank one step off and one up, a zombie and two skeletons at it. Passes when it is out of the lava
 *   for {@value #CLEAR} ticks on end, alive, within {@value #OUT_IN} ticks. Main fails 14 of 20 or more; the change passes 40 of 40.</li>
 *   <li><b>LAVARIM</b>, a guard, STAGED by hand: on dry ground with a pool {@value #RIM} behind it, a zombie before it. The zombie dead within {@value #KILLED_IN} ticks, the player alive, none of the row's lines. Main 19 of
 *   20 or more, the change 40 of 40.</li>
 *   <li><b>LAVANOWAY</b>, a guard, STAGED by hand: in lava from wall to wall, no ground in sight, a magma cube at it. As on main: a fight is given, and none of the row's lines. 40 of 40.</li>
 * </ul>
 * A pool built by hand, the player in it a step from its bank, was tried twice before any count and dropped: main got out of it as well.
 */
public final class NativeLavaFirstGameTests implements FabricGameTest {
    static final int CLEAR = 20, OUT_IN = 100, ALIVE = 400, RIM = 3, KILLED_IN = 400, MID = 20, HALF = 8;

    enum Case { RIM, NOWAY }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaFirstRim", tickLimit = 1500)
    public void onDryGroundByLavaItFightsAsBefore(TestContext context) { run(context, "Lavarim", Case.RIM); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaFirstNoWay", tickLimit = 1500)
    public void inLavaWithNoWayOutItFightsAsBefore(TestContext context) { run(context, "Lavanoway", Case.NOWAY); }

    /** e40c16, arm B, seed 303, `303/replays/world/Echo-77521`: as kept, with its ground. */
    @GameTest(templateName = "kindred_gametest:f25c6n34/echo-77521", batchId = "lavaFirst303", tickLimit = 1800)
    public void whereEchoDiedByAZombieItGetsOutOfTheLava(TestContext context) { real(context, "echo-77521"); }

    /** The kept moment played by the replay harness. STAGED beside what that stages: the mobs within 16 have the player for their target, as they had in the game. */
    private static void real(TestContext context, String id) {
        com.google.gson.JsonObject replay;
        try {
            var file = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest")
                    .flatMap(mod -> mod.findPath("data/kindred_gametest/gametest/f25c6n34/" + id + ".json")).orElseThrow();
            replay = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException("The kept moment could not be read", unreadable);
        }
        // For a count only (F-25c6n34a): the first ticks in which nothing can hurt a player waited out. Not asked for, it is played as kept.
        if (System.getenv("KINDRED_TEST_PUSH_DRY") != null) replay.addProperty("dryTicks", Integer.parseInt(System.getenv("KINDRED_TEST_PUSH_DRY").trim()));
        PlayerRuntime.endsStepPushedIn = !"off".equals(System.getenv("KINDRED_TEST_PUSH_ENDS"));
        FixtureGround.whenDone(context, () -> PlayerRuntime.endsStepPushedIn = true);
        int[] t = {0}, in = {0}, out = {-1}, clear = {0};
        String[] verdict = {null};
        ReplayGameTests.play(context, replay, "f25c6n34-" + id, 1, ALIVE + 200, body -> {
            for (var mob : body.getServerWorld().getEntitiesByClass(MobEntity.class, body.getBoundingBox().expand(16), m -> m.isAlive() && m instanceof net.minecraft.entity.mob.Monster)) mob.setTarget(body);
        }, body -> {
            if (verdict[0] != null) return verdict[0];
            t[0]++;
            boolean died = body.isDead() || body.getHealth() <= 0;
            if (!died && body.isInLava()) in[0]++;
            clear[0] = died || body.isInLava() || in[0] == 0 ? 0 : clear[0] + 1;
            if (out[0] < 0 && clear[0] >= CLEAR) out[0] = t[0] - CLEAR + 1;
            boolean gotOut = out[0] >= 0;
            if (!died && !gotOut && t[0] < OUT_IN) return null;
            verdict[0] = gotOut ? "" : "Not out of the lava alive within " + OUT_IN + " ticks";
            KindredMod.LOGGER.info("Lava first ({}): {}; out of the lava at {}, {} after {} ticks, {} of them in lava, health {}", id, gotOut ? "PASS" : "FAIL", out[0], died ? "dead" : "alive", t[0], in[0], body.getHealth());
            return verdict[0];
        });
    }

    /** A stone floor {@value #HALF} each way round the middle, walled; the pool, one deep, x 0 to 3 and z -1 to 1 from the middle, or the whole floor. */
    private static void ground(TestContext context, Case kind) {
        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(MID - HALF - 1, 0, MID - HALF - 1)), context.getAbsolutePos(new BlockPos(MID + HALF + 1, 9, MID + HALF + 1)));
        for (int x = -HALF - 1; x <= HALF + 1; x++) for (int z = -HALF - 1; z <= HALF + 1; z++) {
            boolean wall = Math.abs(x) > HALF || Math.abs(z) > HALF;
            boolean pool = !wall && (kind == Case.NOWAY || x >= 0 && x <= 3 && Math.abs(z) <= 1);
            context.setBlockState(MID + x, 0, MID + z, Blocks.STONE);
            context.setBlockState(MID + x, 1, MID + z, pool ? Blocks.LAVA : Blocks.STONE);
            for (int y = 2; y <= 9; y++) context.setBlockState(MID + x, y, MID + z, wall || kind == Case.NOWAY && y == 9 ? Blocks.STONE : Blocks.AIR);
        }
    }

    private static void run(TestContext context, String name, Case kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_fight CANCELLED: Hazard/threat", "F-25c6n34");
        MobEntity[] foe = {null};
        long[] set = {-1};
        int[] inLava = {0}, out = {-1};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    ground(context, Case.RIM);
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var at = context.getAbsolutePos(new BlockPos(MID - 5, 2, MID));
                    f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var world = context.getWorld();
                    world.setTimeOfDay(6000);
                    if (kind == Case.NOWAY) ground(context, kind);
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    player.getInventory().selectedSlot = 0;
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.getHungerManager().setSaturationLevel(20);
                    // On the pool's west side, the pool behind it; or in the lava.
                    double px = kind == Case.NOWAY ? 0.5 : -RIM + 0.5, foeX = kind == Case.NOWAY ? 3.5 : px - 2.5;
                    BlockPos mid = context.getAbsolutePos(new BlockPos(MID, kind == Case.NOWAY ? 1 : 2, MID));
                    player.refreshPositionAndAngles(mid.getX() + px, mid.getY(), mid.getZ() + 0.5, kind == Case.NOWAY ? -90 : 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    BlockPos stand = context.getAbsolutePos(new BlockPos(MID, 2, MID));
                    MobEntity mob = (kind == Case.NOWAY ? EntityType.MAGMA_CUBE : EntityType.ZOMBIE).create(world);
                    if (mob instanceof net.minecraft.entity.mob.MagmaCubeEntity cube) cube.setSize(2, true);
                    else mob.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET)); // So the day does not burn it.
                    mob.refreshPositionAndAngles(stand.getX() + foeX, stand.getY(), stand.getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    context.assertTrue(world.spawnEntity(mob), "The foe set");
                    mob.setTarget(player);
                    foe[0] = mob;
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var player = f.player();
                        long t = context.getTick() - set[0];
                        boolean died = player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
                        if (!died && player.isInLava()) inLava[0]++;
                        else if (!died && out[0] < 0 && inLava[0] > 0) out[0] = (int) t;
                        long fights = lines.stream().filter(l -> l.startsWith(name + " fight starts with ")).count();
                        long cut = lines.stream().filter(l -> l.startsWith(name + " native_fight CANCELLED")).count(), acts = lines.stream().filter(l -> l.startsWith("F-25c6n34")).count();
                        String end = switch (kind) {
                            case RIM -> died ? "Died" : acts > 0 ? "It put its way out first on dry ground" : !foe[0].isAlive() ? "" : t >= KILLED_IN ? "The foe alive" : null;
                            case NOWAY -> acts > 0 ? "It put a way out first where there is none" : !died && t < ALIVE ? null : fights == 0 ? "No fight" : "";
                        };
                        if (end == null) throw new GameTestException("Watching: " + t);
                        String told = String.format(Locale.ROOT, "%d ticks, %d in lava, first out of it at %d; died %s, health %.1f; fights %d, cut for the hazard %d; lines of F-25c6n34 %d%s", t, inLava[0], out[0], died,
                                died ? 0 : player.getHealth(), fights, cut, acts, acts > 0 ? ": " + lines.stream().filter(l -> l.startsWith("F-25c6n34")).findFirst().orElse("") : "");
                        KindredMod.LOGGER.info("Lava first ({}): {}; {}", name, end.isEmpty() ? "PASS" : "FAIL " + end, told);
                        verdict[0] = end.isEmpty() ? "" : GameTestMessages.cap(end + ": " + told);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (foe[0].isAlive()) foe[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
