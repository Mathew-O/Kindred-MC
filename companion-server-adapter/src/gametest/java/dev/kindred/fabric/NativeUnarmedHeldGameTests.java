package dev.kindred.fabric;

import dev.kindred.core.Actor;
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

/**
 * In plain terms: an AI player with no weapon, badly hurt, held to fight by a back-off that did not shake a spider, keeps
 * away from the spider while it is not yet on it (cover from the skeleton watching, a step away, its passage) rather than
 * turning to fight it with a block of gravel.
 *
 * Technical: F-25c4ee (a). In e40c12 pair 1 (RUNNER 2's consoles, seed 202, 11:32:29) Kindred, 131 s after a respawn, armour
 * 0, gravel in hand and no weapon in its inventory, at 1.0 health: "F-25c4dh7: Kindred held to fight at 1.0 health, the mob
 * 5.5 off", then "Fight spider", shot by the skeleton a second later. A1's gainless hold (`backOffGainlessUntil`) skips
 * `defend()`'s low-health block (a way off, else cover from the nearest hunter, else a pinched hold, else nothing: no fight
 * with none in reach), so it fell to the unarmed keep-away, whose one way, the back-off, had just failed ("No walkable route
 * toward -108, 62, 108" that same second), and then to the fight. Its passage hole-up and its cover from the skeleton had
 * both worked 8 to 15 seconds before; the skeleton was out of its sight ("under cover").
 *
 * STAGED, with #8's recorded values: a stone room under a roof, night; a passage one wide and two high into its west wall;
 * the player in the middle, health {@value #HEALTH}, food {@value #FOOD}, armour 0, gravel ×16 in hand and nothing else; a
 * spider after it at ({@value #SPIDER_X}, 0, {@value #SPIDER_Z}) from it, 5.5 off, out of its reach (3.0) and within A1's
 * box of 4; a skeleton after it at ({@value #SKELETON_X}, 0, {@value #SKELETON_Z}), 6.4 off, within 8, behind a stone wall
 * out of its sight; both with their AI off so they hold their places (the decision, not a race, is judged), each set on
 * the player with {@code setTarget}; the portal's goal; then, through fixture-only hooks, the hold
 * ({@code backOffGainlessForTest}, as a back-off that just ended gainless sets it) and the failed back-off
 * ({@code backOffFailedForTest}, as a blocked "Back off" walk sets it).
 *
 * UNARMED HELD fails when its first goal step after the hold is a fight while every mob on foot after it is out of reach;
 * passes when it is a keep-away step (cover, a back-off, a hole-up, a run) first. A STAGING ERROR when it dies, or a mob on
 * foot is in reach, before that step, or no such step comes within {@value #WATCH} ticks. Bar: main fails at least 7 of
 * 10; the branch passes at least 19 of 20. Guard: {@code NativeBackOffFlipGameTests} (A1's own), main at least 9 of 10,
 * the branch at least 19 of 20.
 */
public final class NativeUnarmedHeldGameTests implements FabricGameTest {
    static final float HEALTH = 1.0f;
    static final int FOOD = 16, WATCH = 60, MID = 30;
    static final double SPIDER_X = 4.0, SPIDER_Z = 3.8, SKELETON_X = -5.0, SKELETON_Z = 4.0;

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "unarmedHeld", tickLimit = 800)
    public void unarmedAndHeldWithTheSpiderNotYetOnItItKeepsAwayRatherThanFightWithGravel(TestContext context) {
        String name = "Gravelhand";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        MobEntity[] spider = new MobEntity[1], skeleton = new MobEntity[1];
        long[] held = {-1};
        String[] verdict = {null};
        StringBuilder steps = new StringBuilder();
        String[] lastStep = {""}, before = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    room(context);
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var at = context.getAbsolutePos(new BlockPos(MID, 2, MID));
                    f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround()
                        && f.player().getBlockPos().equals(context.getAbsolutePos(new BlockPos(MID, 2, MID))), "Standing in the room"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    inventory.setStack(0, new ItemStack(Items.GRAVEL, 16));
                    inventory.selectedSlot = 0;
                    player.setHealth(HEALTH);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    context.getWorld().setTimeOfDay(14000);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                // The goal's turn, current to the server's tick, then the hold and the failed back-off, as a gainless back-off
                // and a blocked one set them. Both are set from its last turn: before its first, 0, they ran out at once on a
                // server already thousands of ticks in (CI, the whole class's runs: main backed off, as without the hold).
                // Standing still, as its night's first step leaves it.
                .createAndAdd(() -> {
                    var campaign = f.runtime.campaignForTest(f.id);
                    context.assertTrue(campaign != null && server.getTicks() - campaign.lastTickForTest() <= 1 && f.player().isOnGround(), "Its campaign's turn, current, on its feet");
                    // Its first step cut before anything is set, waited for till it has begun: one only asked for isn't cut, and its dig ran on
                    // under the cover it was judged by, in most of CI's plays (F-22c275).
                    String going = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    context.assertTrue(f.runtime.interruptForFixtures(f.id, "Staged: the spider and the skeleton come on"), "Its first step cut short");
                    campaign.backOffGainlessForTest();
                    campaign.backOffFailedForTest();
                    // The mobs come only now, with both set: placed before, the goal's first turn backed off from them
                    // under neither, and the back-off ran on (CI). Its step under way, with no mob about, is stopped, so the
                    // next is decided under them; that one is judged.
                    var player = f.player();
                    spider[0] = held(context, EntityType.SPIDER, player.getPos().add(SPIDER_X, 0, SPIDER_Z), player);
                    skeleton[0] = held(context, EntityType.SKELETON, player.getPos().add(SKELETON_X, 0, SKELETON_Z), player);
                    before[0] = going;
                    held[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long t = context.getTick() - held[0];
                    if (verdict[0] == null) {
                        context.getWorld().setTimeOfDay(14000);
                        var bot = f.runtime.panelBots(Actor.console()).getFirst();
                        String progress = bot.goalProgress();
                        String step = step(progress);
                        double off = Math.sqrt(player.squaredDistanceTo(spider[0]));
                        if (!progress.equals(lastStep[0])) {
                            lastStep[0] = progress;
                            steps.append(String.format(java.util.Locale.ROOT, "@%d %s [%s; health %.1f, the spider %.1f off]; ", t, progress, bot.task(), player.getHealth(), off));
                        }
                        // The step decided before the hold, still shown until the next is decided, is not judged.
                        if (progress.equals(before[0])) step = "";
                        boolean dead = !player.isAlive() || player.getHealth() <= 0;
                        boolean inReach = off < 3.0;
                        boolean fight = step.startsWith("Fight") || step.startsWith("Close in");
                        boolean away = step.startsWith("Take cover") || step.startsWith("Back off") || step.startsWith("Hole up") || step.startsWith("Run from");
                        if (!dead && !inReach && !fight && !away && t < WATCH) throw new GameTestException("Watching: " + t);
                        String failure = dead ? "STAGING ERROR: died before its first step"
                                : inReach ? "STAGING ERROR: the spider in reach before its first step"
                                : fight ? "Unarmed and held, it fought the spider " + String.format(java.util.Locale.ROOT, "%.1f", off) + " off, out of its reach"
                                : away ? "" : "STAGING ERROR: no step within " + WATCH + " ticks";
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + steps);
                        KindredMod.LOGGER.info("Unarmed-held fixture ({}): {} ticks after the hold, first step {}; {}", name, t, step, GameTestMessages.cap(steps.toString()));
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    for (var mob : new MobEntity[] {spider[0], skeleton[0]}) if (mob != null && mob.isAlive()) mob.discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Its goal's step: the part after its stage and any reason ("Portal: badly hurt - Fight spider" gives "Fight spider"). */
    private static String step(String progress) {
        String s = progress.contains(": ") ? progress.substring(progress.indexOf(": ") + 2) : progress;
        if (s.contains(" - ")) s = s.substring(s.indexOf(" - ") + 3);
        return s.trim();
    }

    /** A mob set on the player and held at {@code at} (STAGED: its AI off). */
    private static MobEntity held(TestContext context, EntityType<? extends MobEntity> kind, Vec3d at, net.minecraft.server.network.ServerPlayerEntity player) {
        MobEntity mob = kind.create(context.getWorld());
        mob.refreshPositionAndAngles(at.x, at.y, at.z, 0, 0);
        mob.setPersistent();
        mob.setAiDisabled(true);
        context.getWorld().spawnEntity(mob);
        mob.setTarget(player);
        return mob;
    }

    /**
     * A stone room 21 across round {@code MID}, open to a roof four blocks up, walled, with a passage one wide and two high
     * four deep into its west wall; all of it inside the plot, kept and put back as the test ends.
     */
    private static void room(TestContext context) {
        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(MID - 16, 0, MID - 11)), context.getAbsolutePos(new BlockPos(MID + 11, 6, MID + 11)));
        for (int x = MID - 16; x <= MID + 11; x++) for (int z = MID - 11; z <= MID + 11; z++) {
            context.setBlockState(x, 0, z, Blocks.STONE);
            context.setBlockState(x, 1, z, Blocks.STONE);
            boolean wall = x < MID - 10 || x > MID + 10 || z < MID - 10 || z > MID + 10;
            for (int y = 2; y <= 5; y++) context.setBlockState(x, y, z, wall ? Blocks.STONE : Blocks.AIR);
            context.setBlockState(x, 6, z, Blocks.STONE);
        }
        for (int x = MID - 15; x <= MID - 11; x++) for (int y = 2; y <= 3; y++) context.setBlockState(x, y, MID, Blocks.AIR);
        // The skeleton's screen: a stone wall three across, floor to roof, two blocks from the player toward it.
        for (int x = MID - 3; x <= MID - 1; x++) for (int y = 2; y <= 5; y++) context.setBlockState(x, y, MID + 2, Blocks.STONE);
    }
}
