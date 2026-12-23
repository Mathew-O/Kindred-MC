package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * Safety steps given over and over to no effect are time stuck (F-25c4es): the watchdog sees them, and its move elsewhere is
 * carried out.
 *
 * <p>STAGED, all of them: a lit obsidian hall, the player unhurt in it with nothing in hand; the plan's own step replaced by the
 * case's ({@code planForTest}) while the player is within two blocks of where it began, and by a wait once it is away; the
 * watchdog's clock set to {@link #STUCK} ticks (three minutes in play). Everything after the plan, the clock, the spell, the
 * rescue and the move elsewhere, is as in play. Main is measured with the same replacement of the plan's step and nothing else.
 */
public final class NativeNoEffectGameTests implements FabricGameTest {
    private static final long STUCK = 600, WATCH = 2_000;

    private enum Case { BACK_OFF, RESCUE, HURT, REST, ANOTHER }

    /**
     * In plain terms: a player backs off from something to the very spot it stands on, again and again. After a few tries that
     * change nothing it counts as stuck and goes somewhere else.
     *
     * Technical: F-25c4es, F-25c4ev's step: in e40c13 101's Echo did so 3,268 times running, about eight minutes, and the watchdog
     * counted none of it. Passes once a spell is counted and the player is over four blocks away, with one rescue wanted at most;
     * fails if not in {@link #WATCH} ticks.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "noEffect", tickLimit = 2_800)
    public void backingOffToWhereItStandsOverAndOverCountsAsStuck(TestContext context) {
        play(context, "Backsteps", Case.BACK_OFF);
    }

    /**
     * In plain terms: with the adviser on, a player stuck so asks for one way out, once, not again and again.
     *
     * Technical: F-25c4es, F-29b's rule kept: one rescue a stuck spell. The watchdog's clock longer than the case, so only the
     * rescue's minute runs out in it. Passes with exactly one rescue wanted in {@link #WATCH} ticks. No adviser answers.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "noEffectRescue", tickLimit = 2_800)
    public void stuckSoItWantsOneRescueAndNoMore(TestContext context) {
        play(context, "Askonce", Case.RESCUE);
    }

    /**
     * In plain terms: the first control. The same while something keeps hurting it: its safety step still comes first.
     *
     * Technical: F-25c4es, in danger. Hurt half a heart every sixty ticks. Fails if the move elsewhere is given out in
     * {@link #WATCH} ticks.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "noEffectHurt", tickLimit = 2_800)
    public void hurtMeanwhileItsSafetyStepStillGoesFirst(TestContext context) {
        play(context, "Struckat", Case.HURT);
    }

    /**
     * In plain terms: the second control. A player resting to heal is not stuck, however long it rests.
     *
     * Technical: F-25c4es counts no wait. "Rest to heal" over and over; fails if a spell is counted in {@link #WATCH} ticks.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "noEffectRest", tickLimit = 2_800)
    public void restingToHealIsNotStuckHoweverLong(TestContext context) {
        play(context, "Restful", Case.REST);
    }

    /**
     * In plain terms: the third control, the lead's. On its way elsewhere a zombie it has not met comes at it from the side. It
     * turns and strikes before it is struck.
     *
     * Technical: F-25c4es passes over only the mobs its row was about. As its move elsewhere begins, the plan's own steps are back
     * and a zombie, its AI on, is set down four off to the side, the player with an iron sword. Main never counts the back-offs, so
     * after {@link #UNCOUNTED} ticks with no spell the plan gives nothing instead, which main counts. Fails if the zombie's blow
     * lands first.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "noEffectAnother", tickLimit = 2_800)
    public void onItsWayElsewhereAnotherMobIsStillFought(TestContext context) {
        play(context, "Sidecome", Case.ANOTHER);
    }

    private static final long UNCOUNTED = 900;

    private static void play(TestContext context, String name, Case what) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        long[] at = {-1};
        int[] given = new int[3];
        BlockPos[] p = new BlockPos[1];
        var rescues = new java.util.TreeSet<Integer>();
        var zombie = new net.minecraft.entity.mob.ZombieEntity[1];
        String[] first = new String[1];
        context.runAtEveryTick(() -> {
            if (at[0] < 0 || f.player() == null) return;
            var campaign = f.runtime.campaignForTest(f.id);
            if (campaign != null && campaign.peek().filter(t -> t.label().contains("elsewhere")).isPresent()) given[1]++;
            if (campaign != null && campaign.rescueWanted() > 0) rescues.add(campaign.rescueWanted());
            if (zombie[0] != null && first[0] == null) {
                if (zombie[0].getAttacker() == f.player()) first[0] = "the player";
                else if (f.player().getAttacker() == zombie[0]) first[0] = "the zombie";
            }
            if (what == Case.ANOTHER && zombie[0] == null && given[1] > 0) {
                var player = f.player();
                zombie[0] = net.minecraft.entity.EntityType.ZOMBIE.create(context.getWorld());
                boolean alongX = Math.abs(player.getVelocity().x) >= Math.abs(player.getVelocity().z);
                zombie[0].refreshPositionAndAngles(player.getX() + (alongX ? 0 : 4), player.getY(), player.getZ() + (alongX ? 4 : 0), 180, 0);
                zombie[0].setBaby(false);
                zombie[0].setPersistent();
                zombie[0].setTarget(player);
                context.getWorld().spawnEntity(zombie[0]);
            }
            if (what == Case.HURT && context.getTick() % 60 == 0) {
                f.player().timeUntilRegen = 0;
                f.player().damage(context.getWorld().getDamageSources().generic(), 0.5f);
            }
        });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    p[0] = f.player().getBlockPos().toImmutable();
                    hall(context, p[0]);
                    var player = f.player();
                    player.refreshPositionAndAngles(p[0].getX() - 3.5, p[0].getY(), p[0].getZ() - 3.5, 0, 0);
                    p[0] = player.getBlockPos().toImmutable();
                    player.getInventory().clear();
                    if (what == Case.ANOTHER) player.getInventory().setStack(0, new net.minecraft.item.ItemStack(net.minecraft.item.Items.IRON_SWORD));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(17); // Fed, and not so full that it heals.
                    player.getHungerManager().setSaturationLevel(0);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.stuckTicksForTest(what == Case.RESCUE ? 2 * WATCH : STUCK);
                    campaign.planForTest(() -> {
                        // Every pass: with no adviser the server puts it off again each tick.
                        if (what == Case.RESCUE) campaign.rescueOn(true);
                        if (zombie[0] != null) return null; // The plan's own from here.
                        if (what == Case.ANOTHER && campaign.stuckSpells() == 0 && context.getTick() - at[0] > UNCOUNTED) return java.util.Optional.empty();
                        if (!f.player().getBlockPos().isWithinDistance(p[0], 2.5)) return java.util.Optional.of(new PortalRunCampaign.Task("native_wait",
                                java.util.Map.of("seconds", "1"), "Wait for daylight"));
                        given[0]++;
                        return java.util.Optional.of(what == Case.REST ? new PortalRunCampaign.Task("native_wait", java.util.Map.of("seconds", "1"), "Rest to heal")
                                : PortalRunCampaign.go(p[0], 3, true, "Back off from zombie"));
                    });
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    long since = context.getTick() - at[0];
                    var campaign = f.runtime.campaignForTest(f.id);
                    int spells = campaign.stuckSpells();
                    boolean gone = !f.player().getBlockPos().isWithinDistance(p[0], 4);
                    String said = spells + " spell(s), " + given[1] + " ticks on its move elsewhere, " + (gone ? "gone" : "where it was") + ", " + given[0]
                            + " steps asked, " + rescues.size() + " rescue(s) wanted, health " + f.player().getHealth();
                    if (what == Case.ANOTHER) {
                        context.assertTrue(first[0] != null, "A blow either way: " + since + " ticks, " + said);
                        if (given[2]++ == 0) KindredMod.LOGGER.info("No effect {}: {} struck first, {} ticks, {}", name, first[0], since, said);
                        context.assertTrue(first[0].equals("the player"), "Struck first by the zombie: " + said);
                        f.runtime.stop();
                        return;
                    }
                    if (since > WATCH && what == Case.BACK_OFF) throw new net.minecraft.test.GameTestException("Not seen in " + since + " ticks: " + said);
                    context.assertTrue(what == Case.BACK_OFF ? spells > 0 && gone : since > WATCH, "Watching: " + since + " ticks, " + said);
                    if (given[2]++ == 0) KindredMod.LOGGER.info("No effect {}: {} ticks, {}", name, since, said);
                    if (what == Case.RESCUE) context.assertTrue(rescues.size() == 1, "One rescue wanted: " + said);
                    if (what == Case.HURT) context.assertTrue(given[1] == 0, "Its move elsewhere given out while it was being hurt: " + said);
                    if (what == Case.REST) context.assertTrue(spells == 0 && given[1] == 0, "Counted as stuck at rest: " + said);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** An obsidian hall, nine across inside and three high, a stone floor, a torch in two corners. */
    private static void hall(TestContext context, BlockPos p) {
        var world = context.getWorld();
        FixtureGround.keep(context, p.add(-5, -1, -5), p.add(5, 3, 5));
        for (BlockPos at : BlockPos.iterate(p.add(-5, -1, -5), p.add(5, 3, 5))) {
            int x = at.getX() - p.getX(), y = at.getY() - p.getY(), z = at.getZ() - p.getZ();
            boolean shell = Math.abs(x) == 5 || Math.abs(z) == 5 || y == 3;
            world.setBlockState(at, (y == -1 ? Blocks.STONE : shell ? Blocks.OBSIDIAN : Blocks.AIR).getDefaultState());
        }
        for (int x : new int[] {-4, 4}) world.setBlockState(p.add(x, 0, 4), Blocks.TORCH.getDefaultState());
    }
}
