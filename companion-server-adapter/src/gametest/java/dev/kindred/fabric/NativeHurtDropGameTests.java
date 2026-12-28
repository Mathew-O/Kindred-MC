package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * In plain terms: a badly hurt player with a full pack, just out of a fight, does not stop to throw out its surplus till it has been left alone for
 * five seconds. Well, it does as before.
 *
 * Technical: F-25c6p19, STAGED. Level stone ground by day, a pack full of stone and dirt with a stone sword, nothing to eat, the Nether portal's goal; a zombie
 * with a helmet, set on the player, {@value #OFF} off, its own AI on.
 *
 * <p>CHASED: {@value #HURT} health. Watched {@value #WATCH} ticks or to its death: no surplus drop begun within {@value #QUIET} ticks of a fight, a flight or a
 * mob's hit. Its health at the end, whether it died, and what it did meanwhile are told and judge nothing here.
 *
 * <p>AFTER, a guard: CHASED, the zombie taken away {@value #TAKEN} ticks after the start. Nothing dropped too soon, and a drop within {@value #COMES} ticks of
 * the zombie's going.
 *
 * <p>WELL, a guard: 20 health, held there. A drop within {@value #QUIET} ticks of its last fight, as before the rule, within {@value #WATCH} ticks.
 */
public final class NativeHurtDropGameTests implements FabricGameTest {
    static final int MID = 60, OFF = 5, HURT = 5, WATCH = 300, QUIET = 100, TAKEN = 100, COMES = 300;

    enum Scene { CHASED, AFTER, WELL }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "hurtDropChased", tickLimit = 1200)
    public void hurtAndChasedItDropsNoSurplus(TestContext context) { scene(context, "DropChased", Scene.CHASED); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "hurtDropAfter", tickLimit = 1200)
    public void leftAloneItDropsItsSurplusThen(TestContext context) { scene(context, "DropAfter", Scene.AFTER); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "hurtDropWell", tickLimit = 1200)
    public void wellItDropsItsSurplusAsBefore(TestContext context) { scene(context, "DropWell", Scene.WELL); }

    private static void scene(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, "F-25c6p19");
        ZombieEntity[] zombie = {null};
        boolean[] laid = {false};
        int[] ticks = {0}, read = {0}, gone = {-1}, dropped = {-1}, soon = {-1}, threat = {-1};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    if (laid[0]) return; // A step is asked again until it passes: the ground is laid once.
                    laid[0] = true;
                    for (int x = MID - 30; x <= MID + 30; x++) for (int z = MID - 30; z <= MID + 30; z++) {
                        context.setBlockState(x, 0, z, Blocks.STONE);
                        context.setBlockState(x, 1, z, Blocks.STONE);
                        for (int y = 2; y <= 8; y++) context.setBlockState(x, y, z, Blocks.AIR);
                    }
                    BlockPos at = context.getAbsolutePos(new BlockPos(MID, 2, MID));
                    f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                    context.getWorld().setTimeOfDay(6000);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    if (zombie[0] != null) return;
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    Item[] junk = {Items.COBBLESTONE, Items.ANDESITE, Items.DIORITE, Items.GRAVEL, Items.DIRT, Items.COBBLED_DEEPSLATE};
                    for (int slot = 1; slot < 36; slot++) inventory.setStack(slot, new ItemStack(junk[slot % junk.length], 64));
                    player.setHealth(scene == Scene.WELL ? 20 : HURT);
                    player.getHungerManager().setSaturationLevel(0);
                    player.getHungerManager().setFoodLevel(17); // It does not heal.
                    zombie[0] = FixtureGround.hostile(context, EntityType.ZOMBIE, new Vec3d(MID + 0.5 + OFF, 2, MID + 0.5));
                    zombie[0].equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET)); // It does not burn.
                    zombie[0].setTarget(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) verdict[0] = judge(f, name, scene, lines, zombie[0], ticks, read, gone, dropped, soon, threat);
                    if (verdict[0] == null) throw new GameTestException("Watching: " + ticks[0]);
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (zombie[0].isAlive()) zombie[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Null while it is watched, empty when it did as meant, else what went wrong; set once. */
    private static String judge(NativePaidSkillsGameTests.Fixture f, String name, Scene scene, List<String> lines, ZombieEntity zombie, int[] ticks, int[] read, int[] gone,
                                int[] dropped, int[] soon, int[] threat) {
        var player = f.player();
        int now = ticks[0]++;
        boolean dead = player == null || player.isDead() || player.getHealth() <= 0;
        if (!dead && scene == Scene.WELL) player.setHealth(20); // STAGED: it stays well.
        // A drop is held against what was before it: this tick's lines in their order.
        for (; read[0] < lines.size(); read[0]++) {
            String line = lines.get(read[0]);
            if (!line.startsWith(name + " goal at ")) continue;
            if (line.contains("fight back - ") || line.contains("outmatched - ")) threat[0] = now;
            else if (line.contains("Drop surplus")) {
                if (dropped[0] < 0) dropped[0] = now;
                if (soon[0] < 0 && threat[0] >= 0 && now - threat[0] < QUIET) soon[0] = now;
            }
        }
        if (!dead && player.getAttacker() != null) threat[0] = Math.max(threat[0], now - (player.age - player.getLastAttackedTime()));
        if (scene == Scene.AFTER && gone[0] < 0 && now >= TAKEN) {
            zombie.discard();
            gone[0] = now;
        }
        String failure = null;
        boolean over = dead || now >= WATCH;
        if (scene == Scene.WELL) {
            if (soon[0] >= 0) failure = "";
            else if (over) failure = "No drop within " + QUIET + " ticks of its fight";
        } else if (scene == Scene.CHASED) {
            if (over) failure = soon[0] >= 0 ? "A drop just out of a fight or a flight" : "";
        } else if (dead) failure = "Died";
        else if (soon[0] >= 0) failure = "A drop just out of a fight or a flight";
        else if (gone[0] >= 0 && dropped[0] >= gone[0]) failure = "";
        else if (gone[0] >= 0 && now - gone[0] >= COMES) failure = "No drop within " + COMES + " ticks of the zombie's going";
        if (failure == null) return null;
        List<String> did = lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^\\S+ goal at \\S+ \\S+ \\S+: ", "").replaceAll("-?\\d+, -?\\d+, -?\\d+", "#")).toList();
        String told = String.format(java.util.Locale.ROOT, "%s: at %d, %s, health %.1f, zombie %s, first drop %d, too soon %d, last threat %d, gone %d, held %d times; did: %s", name, now, dead ? "DEAD" : "alive",
                dead ? 0 : player.getHealth(), !zombie.isAlive() ? "gone" : dead ? "-" : String.format(java.util.Locale.ROOT, "%.1f off", zombie.distanceTo(player)), dropped[0], soon[0], threat[0], gone[0],
                lines.stream().filter(l -> l.startsWith("F-25c6p19: ")).count(), String.join("; ", did));
        KindredMod.LOGGER.info("HURTDROP {}: {}", failure.isEmpty() ? "AS MEANT" : failure, told);
        return failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + told + "; " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
    }
}
