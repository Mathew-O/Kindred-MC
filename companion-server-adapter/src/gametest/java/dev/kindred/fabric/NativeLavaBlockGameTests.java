package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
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
 * In plain terms: an AI player in a pool of lava one block deep sets a block of its own beside it and climbs out on that, instead of hopping at a bank too high for it until it is dead.
 *
 * Technical: F-25c6n36. STAGED: moments players died in, in the thirty games of e40c16 and e40c17, played again from their kept replays, which start where the player died, in the lava. The player first stands
 * dry beside the scene for longer than the 60 ticks in which nothing hurts a player just made, so that it burns as in a game. Criteria, fixed before any counted run:
 * <ul>
 *   <li><b>KINDRED-80037</b>: lava one deep, a floor under it, blocks in the hotbar, the bank nearest by two up. <b>KINDRED-130510</b>: on soul sand under lava. Each passes when the player is out of the lava and
 *   alive {@value #ALIVE} ticks later. Before the change 14 of 20 or more die; with it 40 of 40 pass.</li>
 *   <li><b>SOL-129033</b>: as 80037, in a channel of lava, a magma cube near. It passes when the player is out of the lava and standing within {@value #STAND_IN} ticks, which is what the rule promises: how many live
 *   on after that is the cube's doing as well, 9 of 10 in the last trial, and is told on the page. Before the change 14 of 20 or more fail; with it 40 of 40 pass.</li>
 *   <li><b>LAVABANK</b>, a guard by hand: a bank one up beside it, blocks in the hotbar. Out of the lava, and none of the row's lines. 40 of 40.</li>
 *   <li><b>LAVACREEP</b>, by hand, added after the gate's plays of 505 Echo 129201 were read: the pool of LAVABANK two deep in the floor, so its bank is two up, blocks in the hotbar, a creeper on the
 *   bank hissing and kept from going off (its fuse half an hour long, no mind of its own). Out of the lava and standing within {@value #STAND_IN} ticks. Before the mend 14 of 20 or more fail; with it 40 of 40
 *   pass.</li>
 *   <li><b>LAVABARE</b>, a guard by hand: the bank two off and one up, no block in the hotbar. The same. 40 of 40.</li>
 * </ul>
 */
public final class NativeLavaBlockGameTests implements FabricGameTest {
    static final int ALIVE = 200, STAND_IN = 60, OUT_IN = 400, MID = 20, HALF = 6;

    @GameTest(templateName = "kindred_gametest:f25c6n36/sol-129033", batchId = "lavaBlock101", tickLimit = 1800)
    public void whereSolDiedInAChannelOfLavaItStandsClearOfIt(TestContext context) { real(context, "sol-129033", true); }

    @GameTest(templateName = "kindred_gametest:f25c6n36/kindred-80037", batchId = "lavaBlock606b", tickLimit = 1800)
    public void whereKindredDiedUnderABankTwoUpItGetsOutOfTheLava(TestContext context) { real(context, "kindred-80037", false); }

    @GameTest(templateName = "kindred_gametest:f25c6n36/kindred-130510", batchId = "lavaBlock707", tickLimit = 1800)
    public void whereKindredDiedOnSoulSandItGetsOutOfTheLava(TestContext context) { real(context, "kindred-130510", false); }


    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaBlockBank", tickLimit = 1500)
    public void withABankOneUpBesideItItSetsNoBlock(TestContext context) { run(context, "Lavabank", 0, true, false); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaBlockCreep", tickLimit = 1500)
    public void withACreeperHissingByItItStillClimbsOutOnItsBlock(TestContext context) { run(context, "Lavacreep", 1, true, true); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaBlockBare", tickLimit = 1500)
    public void withNoBlockAtHandItMakesForTheBank(TestContext context) { run(context, "Lavabare", 1, false, false); }

    /** The kept moment played by the replay harness; {@code stands}: judged by its standing clear of the lava in time, not by its life after. */
    private static void real(TestContext context, String id, boolean stands) {
        com.google.gson.JsonObject replay;
        try {
            var file = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest")
                    .flatMap(mod -> mod.findPath("data/kindred_gametest/gametest/f25c6n36/" + id + ".json")).orElseThrow();
            replay = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException("The kept moment could not be read", unreadable);
        }
        int[] t = {0}, in = {0}, last = {0}, first = {-1};
        float[] left = {-1};
        String[] verdict = {null};
        ReplayGameTests.play(context, replay, "f25c6n36-" + id, 1, OUT_IN + ALIVE + 100, null, body -> {
            if (verdict[0] != null) return verdict[0];
            t[0]++;
            boolean died = body.isDead() || body.getHealth() <= 0;
            if (!died && body.isInLava()) {
                in[0]++;
                last[0] = t[0];
            } else if (!died && in[0] > 0 && body.isOnGround() && first[0] < 0) {
                first[0] = t[0];
                left[0] = body.getHealth();
            }
            boolean lived = stands ? first[0] >= 0 && first[0] <= STAND_IN : !died && in[0] > 0 && t[0] - last[0] >= ALIVE;
            if (!died && !lived && t[0] < (stands ? STAND_IN : OUT_IN + ALIVE)) return null;
            verdict[0] = lived ? "" : stands ? "Not out of the lava and standing within " + STAND_IN + " ticks" : "Not out of the lava and alive " + ALIVE + " ticks later";
            KindredMod.LOGGER.info("Lava block ({}): {}; first out and standing at {} on {} health; {} ticks in lava, the last at {}; {} after {}, health {}", id, lived ? "PASS" : "FAIL", first[0], left[0], in[0], last[0],
                    died ? "dead" : "alive", t[0], body.getHealth());
            return verdict[0];
        });
    }

    /** A stone floor, a pool one deep in it, five by five round the middle: its bank one up, or with the {@code creeper} two. */
    private static void run(TestContext context, String name, int off, boolean blocks, boolean creeper) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, "F-25c6n36");
        long[] set = {-1};
        int[] in = {0}, last = {0};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(MID - HALF - 1, 0, MID - HALF - 1)), context.getAbsolutePos(new BlockPos(MID + HALF + 1, 9, MID + HALF + 1)));
                    for (int x = -HALF - 1; x <= HALF + 1; x++) for (int z = -HALF - 1; z <= HALF + 1; z++) {
                        boolean wall = Math.abs(x) > HALF || Math.abs(z) > HALF, pool = Math.abs(x) <= 2 && Math.abs(z) <= 2;
                        context.setBlockState(MID + x, 0, MID + z, Blocks.STONE);
                        context.setBlockState(MID + x, 1, MID + z, pool ? Blocks.LAVA : Blocks.STONE);
                        for (int y = 2; y <= 9; y++) context.setBlockState(MID + x, y, MID + z, wall || creeper && y == 2 && !pool ? Blocks.STONE : Blocks.AIR);
                    }
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    if (set[0] < 0) {
                        set[0] = context.getTick();
                        var at = context.getAbsolutePos(new BlockPos(MID - 5, creeper ? 3 : 2, MID));
                        f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
                    }
                    context.assertTrue(context.getTick() - set[0] >= 80, "Past the ticks in which nothing hurts it");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(6000);
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    if (blocks) player.getInventory().setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                    player.getInventory().selectedSlot = 0;
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.getHungerManager().setSaturationLevel(20);
                    var at = context.getAbsolutePos(new BlockPos(MID - 2 + off, 1, MID));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    if (creeper) {
                        var mob = net.minecraft.entity.EntityType.CREEPER.create(context.getWorld());
                        var nbt = new net.minecraft.nbt.NbtCompound();
                        mob.writeCustomDataToNbt(nbt);
                        nbt.putShort("Fuse", (short) 30_000);
                        mob.readCustomDataFromNbt(nbt);
                        var by = context.getAbsolutePos(new BlockPos(MID - 4, 3, MID));
                        mob.refreshPositionAndAngles(by.getX() + 0.5, by.getY(), by.getZ() + 0.5, -90, 0);
                        mob.setAiDisabled(true);
                        mob.setPersistent();
                        mob.ignite();
                        context.getWorld().spawnEntity(mob);
                    }
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var player = f.player();
                        int t = (int) (context.getTick() - set[0]);
                        boolean died = player.isDead() || player.getHealth() <= 0;
                        if (!died && player.isInLava()) {
                            in[0]++;
                            last[0] = t;
                        }
                        long acts = lines.stream().filter(l -> l.startsWith("F-25c6n36")).count();
                        boolean stands = in[0] > 0 && !player.isInLava() && player.isOnGround();
                        String end = died ? "Died" : creeper ? stands ? "" : t >= STAND_IN ? "Not out of the lava and standing within " + STAND_IN + " ticks" : null : acts > 0 ? "It set a block" : in[0] > 0 && t - last[0] >= 40 ? "" : t >= OUT_IN ? "Not out of the lava" : null;
                        if (end == null) throw new GameTestException("Watching: " + t);
                        String told = String.format(Locale.ROOT, "%d ticks, %d in lava, the last at %d; health %.1f; lines of F-25c6n36 %d", t, in[0], last[0], player.getHealth(), acts);
                        KindredMod.LOGGER.info("Lava block ({}): {}; {}", name, end.isEmpty() ? "PASS" : "FAIL " + end, told);
                        verdict[0] = end.isEmpty() ? "" : GameTestMessages.cap(end + ": " + told);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
