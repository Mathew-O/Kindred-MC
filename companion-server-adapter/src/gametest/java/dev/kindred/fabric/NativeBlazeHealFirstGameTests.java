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
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

/**
 * In plain terms: in the Nether, an AI player worn down and still burning from a blaze's fire does not go for the blaze again
 * at once: it gets behind something and heals, then fights it. A player in fair health fights at once, and so does a worn one
 * with the blaze upon it, or with nothing to hide behind.
 *
 * Technical: F-25c4fh. In the third fortress batch 11 blaze fights were begun with under 12 health: one was won, eight broke
 * off hurt or were died in, and eight of the 13 players a blaze killed began their last fight so. What the fire on a player
 * will still take (a health each 20 ticks) was not counted.
 *
 * STAGED, in {@link NativeBlazeHurtGameTests}' hall, come to by the player's own End goal through a lit portal, stocked as
 * there (a stone sword, 16 bread, 64 cobblestone, a shield), no armour, food {@link NativeBlazeHurtGameTests#FOOD}; the portal
 * taken away. WORN: {@value #WORN} health and {@value #FIRE} ticks of fire, as 31102026 r2's last fight began (9.9, 6.9
 * counted), a blaze {@value #OFF} east and one up, its AI on and set on the player. The hall is given a passage's roof, {@value #HIGH} of air under
 * it, so the blaze cannot hang out of a blow's reach: that is another fault (F-25c4fi), and under the hall's own roof it kept the
 * healed player's fights from ending. Passes once the blaze is dead and the player alive, within {@value #WATCH}
 * ticks. FAIR: the same at {@value #FAIR} health and no fire; passes when it begins on the blaze within {@value #SOON}. UPON
 * IT: as WORN, the blaze one and a half blocks off; the same bound. NOTHING TO HIDE BEHIND: as WORN with no block to put up,
 * the hall bare; the same. CORNER: {@value #CORNER} health and no fire, no block to put up, the blaze {@value #NEAR} off and held still, a wall beside
 * a cell five off that hides it: passes when it stands out of the blaze's sight within {@value #HIDDEN_IN}, its walk there never
 * stopped and no fight begun. ALIGHT: as CORNER, burning for {@value #ALIGHT} ticks more. OVER: a fight just broken off, as in runs 31 and 35 of the first count: {@value #WORN} health and {@value #SPENT} ticks
 * of fire, one cobblestone up at its feet and the blaze 4.7 off, two up, seeing over it; passes as WORN does. In every case the longest spell of
 * ticks is told in which, too worn and seen by the blaze with no fight begun, it was neither placing a block nor moving,
 * a meal counted as neither; over {@value #IDLE} fails the case. STRUCK: as WORN with {@value #STRUCK_AT} health and no fire; once it has rested hidden {@value #RESTED} ticks at six health or more the blaze is set down
 * a block and a half behind it, off its block's side, and strikes it once for six from 9.8 (STAGED: the blow is dealt by the case), so under six; passes when alive
 * {@value #AFTER} ticks on, never having stood {@value #STRUCK_IDLE} on end in the blaze's sight doing nothing. CORNER also asks for its first bite within {@value #BITE_IN} ticks of hiding.
 */
public final class NativeBlazeHealFirstGameTests implements FabricGameTest {
    static final int WORN = 10, FAIR = 16, FIRE = 60, OFF = 14, WATCH = 2400, SOON = 100, HIGH = 4, CORNER = 9, NEAR = 8, HIDDEN_IN = 200, SPENT = 99, ALIGHT = 80, IDLE = 10, BITE_IN = 60;
    static final int STRUCK_AT = 11, RESTED = 20, AFTER = 400, STRUCK_IDLE = 20;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeHealWorn", tickLimit = 5200)
    public void wornAndBurningItHealsBeforeItFightsTheBlaze(TestContext context) {
        run(context, "Blazeworn", WORN, FIRE, OFF, true, true);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeHealFair", tickLimit = 3400)
    public void inFairHealthItFightsTheBlazeAtOnce(TestContext context) {
        run(context, "Blazefair", FAIR, 0, OFF, true, false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeHealUpon", tickLimit = 3400)
    public void wornWithTheBlazeUponItItFights(TestContext context) {
        run(context, "Blazeupon", WORN, FIRE, 1.5, true, false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeHealBare", tickLimit = 3400)
    public void wornWithNothingToHideBehindItFights(TestContext context) {
        run(context, "Blazebare", WORN, FIRE, OFF, false, false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeHealCorner", tickLimit = 3400)
    public void wornItWalksOutOfTheBlazesSightWithoutAStop(TestContext context) {
        run(context, "Blazecorner", CORNER, 0, NEAR, false, false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeHealAlight", tickLimit = 3400)
    public void burningItWalksOutOfTheBlazesSightAllTheSame(TestContext context) {
        run(context, "Blazealight", CORNER, ALIGHT, NEAR, false, false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeHealOver", tickLimit = 5200)
    public void brokenOffWithTheBlazeSeeingOverItsBlockItHealsFirst(TestContext context) {
        run(context, "Blazeover", WORN, SPENT, 4, true, true);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeHealStruck", tickLimit = 5200)
    public void struckUnderSixWhileItRestsItDoesNotRestInTheBlazesSight(TestContext context) {
        run(context, "Blazestruck", STRUCK_AT, 0, OFF, true, true);
    }

    /** A roof of nether brick over {@value #HIGH} of air, laid once the player is through and its portal taken away. */
    private static void lid(ServerWorld world, BlockPos p) {
        for (BlockPos at : BlockPos.iterate(p.add(-NativeBlazeHurtGameTests.WEST, HIGH, -NativeBlazeHurtGameTests.SIDE),
                p.add(NativeBlazeHurtGameTests.EAST, HIGH, NativeBlazeHurtGameTests.SIDE))) world.setBlockState(at, net.minecraft.block.Blocks.NETHER_BRICKS.getDefaultState());
    }

    private static void run(TestContext context, String name, int health, int fire, double off, boolean blocks, boolean toTheEnd) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name);
        BlockPos[] p = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] set = {-1}, begun = {-1};
        float[] least = {20}, atBegin = {-1};
        String[] verdict = {null};
        boolean corner = health == CORNER, over = fire == SPENT, struck = health == STRUCK_AT;
        long[] blowAt = {-1};
        int[] rested = {0};
        int[] idle = {0}, idlest = {0};
        net.minecraft.util.math.Vec3d[] was = {net.minecraft.util.math.Vec3d.ZERO};
        long[] hiddenAt = {-1}, biteAt = {-1}, stopped = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    FixtureGround.keep(context, nether, p[0].add(-NativeBlazeHurtGameTests.WEST - 1, -4, -NativeBlazeHurtGameTests.SIDE - 1), p[0].add(NativeBlazeHurtGameTests.EAST + 1, NativeBlazeHurtGameTests.ROOF + 1, NativeBlazeHurtGameTests.SIDE + 1));
                    NativeBlazeHurtGameTests.hall(nether, p[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = p[0];
                    FixtureGround.whenDone(context, () -> NativeBlazeHurtGameTests.hall(nether, built, false));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the hall: at " + player.getBlockPos() + ", the hall at " + p[0]);
                    NativeBlazeHurtGameTests.hall(nether, p[0], true);
                    // The hall staged bare: what its building knocked loose (a crimson root, a warped fungus off the netherrack
                    // it replaced) is not part of the scene. Picked up there, such a drop staged F-25c6i3g's refusal by chance;
                    // that is staged on purpose in NativeCoverStaleGameTests. Cleared only with F-25c6i3g's fix, never alone.
                    NativeBlazeHurtGameTests.clearDrops(nether, p[0]);
                    lid(nether, p[0]);
                    if (over) nether.setBlockState(p[0].east(), net.minecraft.block.Blocks.COBBLESTONE.getDefaultState());
                    if (corner) for (BlockPos at : BlockPos.iterate(p[0].add(1, 0, 4), p[0].add(1, HIGH - 1, 8))) nether.setBlockState(at, net.minecraft.block.Blocks.NETHER_BRICKS.getDefaultState());
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(health);
                    player.setFireTicks(fire);
                    player.getHungerManager().setFoodLevel(NativeBlazeHurtGameTests.FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    if (!blocks) player.getInventory().setStack(4, ItemStack.EMPTY);
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    mob.refreshPositionAndAngles(p[0].getX() + 0.5 + off, p[0].getY() + (off < 3 ? 0 : over ? 2 : 1), p[0].getZ() + (over ? 2 : 0.5), 90, 0);
                    mob.setPersistent();
                    mob.setAiDisabled(corner);
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    mob.setTarget(player);
                    blaze[0] = mob;
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long t = context.getTick() - set[0];
                    boolean died = player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
                    if (verdict[0] == null) {
                        least[0] = Math.min(least[0], player.getHealth());
                        String doing = f.runtime.goalTaskForTest(f.id);
                        if (struck && blowAt[0] < 0) {
                            rested[0] = !died && !blaze[0].canSee(player) && player.isOnGround() && player.getHealth() >= 6 && doing.startsWith("native_wait") ? rested[0] + 1 : 0;
                            if (rested[0] >= RESTED) {
                                blaze[0].refreshPositionAndAngles(player.getX() - 1.5, player.getY(), player.getZ(), -90, 0);
                                blaze[0].setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                                blaze[0].setTarget(player);
                                player.setHealth(9.8f);
                                player.timeUntilRegen = 0;
                                player.damage(player.getDamageSources().mobAttack(blaze[0]), 6);
                                blowAt[0] = t;
                                KindredMod.LOGGER.info("Blaze-heal fixture: {} struck at tick {}, {} health left", name, t, player.getHealth());
                            }
                        }
                        boolean worn = player.getHealth() - (Math.max(0, player.getFireTicks()) + 19) / 20 < 12;
                        boolean moved = player.getPos().subtract(was[0]).horizontalLength() > 0.03;
                        was[0] = player.getPos();
                        idle[0] = !died && worn && blaze[0].isAlive() && blaze[0].canSee(player) && !doing.startsWith("native_fight") && !doing.startsWith("native_place")
                                && !moved ? idle[0] + 1 : 0;
                        idlest[0] = Math.max(idlest[0], idle[0]);
                        if (begun[0] < 0 && lines.stream().anyMatch(l -> l.startsWith(name + " fight starts with blaze"))) {
                            begun[0] = t;
                            atBegin[0] = player.getHealth();
                        }
                        if (hiddenAt[0] < 0 && t > 5 && player.isOnGround() && !player.canSee(blaze[0])) hiddenAt[0] = t;
                        if (hiddenAt[0] >= 0 && biteAt[0] < 0 && player.isUsingItem() && player.getActiveItem().contains(net.minecraft.component.DataComponentTypes.FOOD)) biteAt[0] = t;
                        boolean hidden = corner && hiddenAt[0] >= 0;
                        // Its walk there: once it is hidden, a burning player's walk is called off as on main (F-25c4fh's word).
                        if (hiddenAt[0] < 0) stopped[0] = lines.stream().filter(l -> l.startsWith(name + " native_goto CANCELLED")).count();
                        long stops = stopped[0];
                        boolean ended = died || (struck ? blowAt[0] >= 0 && t - blowAt[0] >= AFTER || t >= WATCH : corner ? hidden && (biteAt[0] >= 0 || t - hiddenAt[0] >= BITE_IN) || begun[0] >= 0 || t >= HIDDEN_IN : toTheEnd ? !blaze[0].isAlive() || t >= WATCH : begun[0] >= 0 || t >= SOON);
                        if (!ended) throw new net.minecraft.test.GameTestException("Watching: " + t);
                        long starts = lines.stream().filter(l -> l.startsWith(name + " fight starts with blaze")).count();
                        String counts = String.format(java.util.Locale.ROOT, "%s, %d ticks in: died %s; health %.1f, least %.1f; first on the blaze at tick %d with %.1f; fights %d; bread %d; the blaze %s; hidden %s, walks stopped %d; idle in its sight %d at most; first hidden at %d, first bite after at %d; struck at %d",
                                name, t, died, player.getHealth(), least[0], begun[0], atBegin[0], starts, player.getInventory().count(Items.BREAD), blaze[0].isAlive() ? "alive" : "dead", hidden, stops, idlest[0], hiddenAt[0], biteAt[0], blowAt[0]);
                        KindredMod.LOGGER.info("Blaze-heal fixture: {}", counts);
                        boolean good = !died && idlest[0] <= (struck ? STRUCK_IDLE : IDLE) && (struck ? blowAt[0] >= 0 : corner ? hidden && biteAt[0] >= 0 && stops == 0 && begun[0] < 0 : toTheEnd ? !blaze[0].isAlive() : begun[0] >= 0);
                        verdict[0] = good ? "" : GameTestMessages.cap(counts);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (blaze[0].isAlive()) blaze[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
