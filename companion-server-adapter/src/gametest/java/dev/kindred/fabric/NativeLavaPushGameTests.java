package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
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
 * In plain terms: an AI player that an arrow pushes into lava while it steps aside from it climbs out, and doesn't press at the bank until it is dead.
 *
 * STAGED by hand (F-25c6n34a): a pool of lava one deep in a stone floor, no mob. The player is let go in the air over the pool's edge, past its first ticks, in a small hop toward the bank, as one that has just jumped out of it.
 * <ul>
 *   <li><b>PUSHED</b>: as its step to the bank begins, an arrow is let fly at it from the bank. Good: out of the lava {@value #CLEAR} ticks on end, alive, within {@value #OUT_IN}.</li>
 *   <li><b>OVER</b>, a guard: no arrow. Never in the lava, its step is finished and none is cut for the way out. Its step given only once it has fallen in by itself: out alive, as DIP. Which of the two it was is told.</li>
 *   <li><b>LEVEL</b>, a guard: in the lava, beside it a cell on its own level that a sign keeps dry. That step is the way out: finished, none cut.</li>
 *   <li><b>DIP</b>, a guard: no arrow, let go lower and further out, so that its step dips into the lava by itself, and with main's rule is finished all the same. Good: as PUSHED.</li>
 * </ul>
 */
public final class NativeLavaPushGameTests implements FabricGameTest {
    static final int CLEAR = 20, OUT_IN = 100, MID = 20, HALF = 8;
    /** For a count: which of the forty starts, four sides by ten places along the edge, and "off" for main's rule in the same build. */
    private static final int START = System.getenv("KINDRED_TEST_PUSH_START") == null ? 0 : Integer.parseInt(System.getenv("KINDRED_TEST_PUSH_START").trim());
    private static final boolean OFF = "off".equals(System.getenv("KINDRED_TEST_PUSH_ENDS"));

    enum Case { PUSHED, OVER, LEVEL, DIP }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaPushed", tickLimit = 1200)
    public void pushedIntoLavaDuringItsStepAsideItClimbsOut(TestContext context) { run(context, "Lavapushed", Case.PUSHED); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaPushOver", tickLimit = 1200)
    public void overLavaAndNotPushedItsStepIsFinished(TestContext context) { run(context, "Lavaover", Case.OVER); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaPushLevel", tickLimit = 1200)
    public void inLavaWithALevelCellBesideItThatStepIsFinished(TestContext context) { run(context, "Lavalevel", Case.LEVEL); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaPushDip", tickLimit = 1200)
    public void aStepThatDipsIntoLavaByItselfStillGetsOut(TestContext context) { run(context, "Lavadip", Case.DIP); }

    /** A stone floor two thick, walled; the pool, one deep, {@code 7} by {@code 7} round the middle; for LEVEL one cell of it, on the player's side, a sign on the pool's floor. */
    private static void ground(TestContext context, boolean lava, BlockPos sign) {
        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(MID - HALF - 1, 0, MID - HALF - 1)), context.getAbsolutePos(new BlockPos(MID + HALF + 1, 9, MID + HALF + 1)));
        for (int x = -HALF - 1; x <= HALF + 1; x++) for (int z = -HALF - 1; z <= HALF + 1; z++) {
            boolean wall = Math.abs(x) > HALF || Math.abs(z) > HALF, pool = lava && Math.abs(x) <= 3 && Math.abs(z) <= 3;
            BlockPos at = new BlockPos(MID + x, 1, MID + z);
            context.setBlockState(at.down(), Blocks.STONE);
            context.setBlockState(at, at.equals(sign) ? Blocks.CRIMSON_SIGN : pool ? Blocks.LAVA : Blocks.STONE);
            for (int y = 2; y <= 9; y++) context.setBlockState(MID + x, y, MID + z, wall ? Blocks.STONE : Blocks.AIR);
        }
    }

    private static void run(TestContext context, String name, Case kind) {
        PlayerRuntime.endsStepPushedIn = !OFF;
        FixtureGround.whenDone(context, () -> PlayerRuntime.endsStepPushedIn = true);
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_retreat ", " native_lava_escape ", "F-25c6n34");
        // Toward the bank, and the place along it.
        Vec3d bank = new Vec3d[] {new Vec3d(-1, 0, 0), new Vec3d(1, 0, 0), new Vec3d(0, 0, -1), new Vec3d(0, 0, 1)}[START % 4];
        Vec3d along = new Vec3d(-bank.z, 0, bank.x);
        double aside = -1.8 + 0.4 * (START / 4);
        int[] t = {0}, inLava = {0}, clear = {0}, out = {-1}, shot = {-1}, waited = {0}, began = {-1}, fell = {-1};
        String[] verdict = {null};
        StringBuilder way = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    ground(context, false, null);
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var at = context.getAbsolutePos(new BlockPos(MID - 6, 2, MID));
                    f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(++waited[0] > 80 && f.player().isOnGround(), "Past its first ticks"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var world = context.getWorld();
                    world.setTimeOfDay(6000);
                    Vec3d middle = Vec3d.ofBottomCenter(context.getAbsolutePos(new BlockPos(MID, kind == Case.LEVEL ? 1 : 2, MID)));
                    Vec3d at = kind == Case.LEVEL ? middle.add(bank.multiply(2)).add(along.multiply(aside * 0.1)) : middle.add(bank.multiply(kind == Case.DIP ? 2.9 : 3.05)).add(along.multiply(aside)).add(0, kind == Case.DIP ? 0.25 : 0.02, 0);
                    ground(context, true, kind == Case.LEVEL ? new BlockPos(MID, 1, MID).add((int) bank.x * 3, 0, (int) bank.z * 3) : null);
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    player.getInventory().selectedSlot = 0;
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.getHungerManager().setSaturationLevel(5);
                    player.refreshPositionAndAngles(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-bank.x, bank.z)), 0);
                    player.setVelocity(kind == Case.LEVEL ? Vec3d.ZERO : kind == Case.DIP ? bank.multiply(0.1) : bank.multiply(0.04).add(0, 0.12, 0));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    lines.clear();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var player = f.player();
                        int now = ++t[0];
                        boolean died = player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
                        String doing = f.runtime.nativeActivityStatus(dev.kindred.core.Actor.console(), f.id).work();
                        if (kind == Case.PUSHED && shot[0] < 0 && "native_retreat".equals(f.runtime.runningSkillForTest(f.id))) {
                            shot[0] = now;
                            var arrow = EntityType.ARROW.create(context.getWorld());
                            Vec3d from = player.getPos().add(bank.multiply(0.9)).add(0, 1.2, 0);
                            arrow.refreshPositionAndAngles(from.x, from.y, from.z, 0, 0);
                            arrow.setVelocity(bank.multiply(-1.6));
                            context.assertTrue(context.getWorld().spawnEntity(arrow), "The arrow let fly");
                        }
                        if (now <= 25) way.append(String.format(Locale.ROOT, " %.2f/%.2f", player.getPos().subtract(Vec3d.ofBottomCenter(context.getAbsolutePos(new BlockPos(MID, 2, MID)))).dotProduct(bank), player.getY() - context.getAbsolutePos(new BlockPos(MID, 2, MID)).getY()));
                        boolean lava = !died && player.isInLava();
                        // In this order: a step given in the same tick as it falls in was asked for while it was out of it.
                        if (began[0] < 0 && "native_retreat".equals(f.runtime.runningSkillForTest(f.id))) began[0] = now;
                        if (began[0] < 0 && lines.stream().anyMatch(l -> l.startsWith(name + " native_retreat "))) began[0] = now;
                        if (lava && fell[0] < 0) fell[0] = now;
                        if (lava) inLava[0]++;
                        boolean judged = switch (kind) { case PUSHED -> shot[0] >= 0 && inLava[0] > 0; case LEVEL, DIP -> inLava[0] > 0; case OVER -> true; };
                        clear[0] = died || lava || !judged ? 0 : clear[0] + 1;
                        if (out[0] < 0 && clear[0] >= CLEAR) out[0] = now - CLEAR + 1;
                        if (!died && out[0] < 0 && now < OUT_IN) throw new GameTestException("Watching: " + now);
                        long finished = lines.stream().filter(l -> l.startsWith(name + " native_retreat COMPLETED")).count(), ended = lines.stream().filter(l -> l.startsWith("F-25c6n34")).count();
                        boolean fellFirst = kind == Case.OVER && fell[0] >= 0 && (began[0] < 0 || fell[0] < began[0]), whole = kind == Case.LEVEL || kind == Case.OVER && !fellFirst;
                        String end = kind == Case.PUSHED && (shot[0] < 0 || inLava[0] == 0) || kind == Case.DIP && inLava[0] == 0 ? "NOT TESTED: " + (kind == Case.PUSHED && shot[0] < 0 ? "no step aside" : "never in the lava")
                                : died ? "died" : out[0] < 0 ? "not out of the lava" : whole && ended > 0 ? "its step was cut for the way out" : whole && finished == 0 ? "no step finished" : "";
                        String told = String.format(Locale.ROOT, "%s%d ticks, its step begun at %d, first in lava at %d, the arrow at %d, %d in lava, out of it at %d, health %.1f; steps finished %d, ended for the way out %d, now %s; way%s; %s", kind != Case.OVER ? "" : fellFirst ? "FELL IN FIRST, " : "stayed over it till its step, ", now, began[0], fell[0], shot[0], inLava[0], out[0],
                                died ? 0 : player.getHealth(), finished, ended, doing, way, lines);
                        KindredMod.LOGGER.info("LAVA PUSH {} (start {}, rule {}) {}: {}", kind, START, OFF ? "off" : "on", end.isEmpty() ? "held" : "FAILED: " + end, told);
                        verdict[0] = end.isEmpty() ? "" : GameTestMessages.cap(end + ": " + told);
                    }
                    if (!verdict[0].isEmpty()) FixtureGround.failNow(context, verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
