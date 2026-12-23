package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

/**
 * In plain terms: hurt by a blaze with nothing to eat, an AI player hidden from it does not wait there for ever because the
 * blaze once stood where it could see the way home: when it has not seen it for half a minute, it goes.
 *
 * Technical: F-25c6n14. In a hurt spell, unfed, the way home is judged by where the blaze was last seen; nothing ended that. e40c14's 202
 * Sol kept its cover 61,600 ticks, to its death. (F-25c6i7 frees one more than 48 from its portal; this is for one nearer.)
 *
 * STAGED: {@link NativeBlazeWithdrawGameTests}' crossing, hall, passage, hurt, hunger and blaze; but its portal, the one it came out by,
 * stands lit flush in the hall's west wall, north of the passage's mouth, open to where the blaze is, not to the passage it hides in. {@value #SETTLE} ticks after it comes
 * out it is set {@value #BACK} west of the hall's middle, two cells into the passage, the blaze {@value #OFF} east of it. (In the middle, as first staged, it found no ground out of the
 * blaze's sight in two of the first four trials, kept its cover and died in some 75 ticks with and without the change, before what is judged here begins. With the portal standing free in the hall, in either of two places, it hid behind the portal's own frame, so there was no walk home to judge. By the passage's mouth, one of five with the change died in the open in 264 ticks, before it had hidden at all.)
 * <ul>
 * <li>Near: once the blaze has not seen it for {@value #GONE} ticks the blaze is taken away. Passes when it is in the Overworld within
 * {@value #WATCH} ticks of that; fails when it is not, or dies. A STAGING ERROR when it is not out of the blaze's sight in {@value #OUT_BY} ticks, or
 * dies before. Kept if the code without it fails at least 7 of 10; the change at least 19 of 20.</li>
 * <li>Guard: the blaze stays, its AI on, but no nearer than {@value #TETHER} blocks from its place (put back there: loose, in two trials it followed the player into the passage and killed it, once with
 * the change and once without). Passes when it is alive {@value #GUARD} ticks after it was set there, wherever it is, or home. The code without it at least 9
 * of 10, the change at least 19 of 20.</li>
 * </ul>
 */
public final class NativeBlazeBarGameTests implements FabricGameTest {
    static final int HURT = 5, FOOD = 16, OFF = 10, BACK = 12, TETHER = 3, SETTLE = 10, GONE = 20, OUT_BY = 400, WATCH = 1000, GUARD = 3000;
    /** The portal from the hall's middle: flush in its west wall, north of the passage's mouth, with nothing beside it to hide behind. */
    private static final int PORTAL_X = -11, PORTAL_Z = -6;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeBarNear", tickLimit = GUARD + 2400)
    public void hiddenFromABlazeLongGoneItGoesHome(TestContext context) {
        run(context, "Nearhome", false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeBarGuard", tickLimit = GUARD + 2400)
    public void hiddenFromABlazeStillThereItLives(TestContext context) {
        run(context, "Barguard", true);
    }

    private static void run(TestContext context, String name, boolean stays) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, GUARD + 2000);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name);
        BlockPos[] p = new BlockPos[1], c = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] set = {-1}, arrived = {-1}, unseen = {-1}, gone = {-1};
        int[] seenTicks = {0};
        double[] from = {0}, nearest = {Double.MAX_VALUE};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    c[0] = p[0].add(-PORTAL_X, 0, -PORTAL_Z);
                    FixtureGround.keep(context, nether, c[0].add(-18, -4, -10), c[0].add(17, 10, 10));
                    NativeBlazeWithdrawGameTests.hall(nether, c[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = c[0];
                    FixtureGround.whenDone(context, () -> NativeBlazeWithdrawGameTests.hall(nether, built, false));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                            "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    arrived[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (context.getTick() - arrived[0] < SETTLE) throw new GameTestException("Coming out");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the hall: at " + player.getBlockPos() + ", the portal at " + p[0]);
                    NativeBlazeWithdrawGameTests.hall(nether, c[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    player.refreshPositionAndAngles(c[0].getX() + 0.5 - BACK, c[0].getY(), c[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(HURT);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    mob.refreshPositionAndAngles(c[0].getX() + 0.5 + OFF - BACK, c[0].getY() + 3, c[0].getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    mob.setTarget(player); // STAGED: set on the player.
                    blaze[0] = mob;
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var player = f.player();
                        long now = context.getTick(), t = now - set[0];
                        boolean dead = player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
                        boolean home = !dead && player.getServerWorld().getRegistryKey() == World.OVERWORLD;
                        double off = home || dead ? 0 : Math.sqrt(player.getBlockPos().getSquaredDistance(p[0]));
                        String failure = null;
                        // STAGED: kept by its place, facing the way home; loose, it flew into the passage after a player it had lost.
                        if (blaze[0].isAlive() && gone[0] < 0 && blaze[0].getX() < c[0].getX() + 0.5 + OFF - BACK - TETHER)
                            blaze[0].refreshPositionAndAngles(c[0].getX() + 0.5 + OFF - BACK, c[0].getY() + 3, c[0].getZ() + 0.5, blaze[0].getYaw(), blaze[0].getPitch());
                        boolean sees = !dead && !home && blaze[0].isAlive() && NativeBlazeWithdrawGameTests.seen(blaze[0], player);
                        if (sees) seenTicks[0]++;
                        if (stays) {
                            if (dead) failure = "Died";
                            else if (home || t >= GUARD) failure = "";
                        } else if (gone[0] < 0) {
                            if (dead) failure = "STAGING ERROR: died in the blaze's sight";
                            else if (sees) unseen[0] = -1;
                            else if (unseen[0] < 0) unseen[0] = now;
                            else if (now - unseen[0] >= GONE) {
                                blaze[0].discard(); // STAGED: out of its sight a second, the blaze is taken away.
                                gone[0] = now;
                                from[0] = off;
                            }
                            if (failure == null && gone[0] < 0 && t >= OUT_BY) failure = "STAGING ERROR: not out of the blaze's sight in " + OUT_BY + " ticks";
                        } else {
                            nearest[0] = Math.min(nearest[0], off);
                            if (home) failure = "";
                            else if (dead) failure = "Died on its way home";
                            else if (now - gone[0] >= WATCH) failure = "Not home in " + WATCH + " ticks";
                        }
                        if (failure == null) throw new GameTestException("Watching: " + t);
                        String steps = String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList());
                        String counts = String.format(java.util.Locale.ROOT, "%s, %d ticks in: from %.0f off, %d ticks after; nearest %.0f; health %.1f; in the blaze's sight %d ticks; in %s", name, t, from[0],
                                gone[0] < 0 ? -1 : now - gone[0], home ? 0.0 : nearest[0] == Double.MAX_VALUE ? -1 : nearest[0], player.getHealth(), seenTicks[0],
                                player.getServerWorld().getRegistryKey().getValue().getPath());
                        KindredMod.LOGGER.info("Blaze-bar fixture: {}: {}; its steps: {}", failure.isEmpty() ? "PASSED" : failure, counts, GameTestMessages.cap(steps));
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + counts + "; " + steps);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (blaze[0].isAlive()) blaze[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
