package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import dev.kindred.persistence.StoredNativePlayer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.UUID;

/**
 * A portal a teammate lit, told as a heading (F-25c4dy): a player with no portal of its own begun walks to it, and takes
 * it up as the team's only once it sees it lit, rather than make a second. In E-40's e40c10 on 101 Sol mined obsidian
 * and lit a second portal 12 minutes after Echo lit one about 180 blocks off and died in the Nether: the run's division
 * adopts a teammate's portal only within 48 blocks.
 */
public final class NativeToldPortalGameTests implements FabricGameTest {
    /** Ticks for the lighter's portal; and for the walker's outcome after its goal starts. */
    private static final int LIGHT = 2400, BUDGET = 3000;
    private static final String WALK = "Portal: walk to the portal Lighter";

    private enum Case { TOLD, BROKEN, FAR, HALF_BUILT }

    private static ServerPlayerEntity player(NativePaidSkillsGameTests.Fixture f, UUID nativeId) {
        return f.source.getServer().getPlayerManager().getPlayer(nativeId);
    }

    private static String progress(NativePaidSkillsGameTests.Fixture f, UUID id) {
        return f.runtime.panelBots(Actor.console()).stream().filter(b -> b.id().equals(id)).findFirst().map(PlayerRuntime.PanelBot::goalProgress).orElse("");
    }

    /**
     * Open ground along x from {@code o}, {@code length} long and 13 wide: andesite three deep under grass-free air six
     * high, a clear 14 by 14 at the far end for the lighter's frame. Andesite, not stone: no cave floor to read, no ore.
     */
    private static void ground(TestContext context, BlockPos o, int length) {
        var world = context.getWorld();
        FixtureGround.keep(context, o.add(-6, -4, -10), o.add(length + 10, 7, 10));
        for (BlockPos c : BlockPos.iterate(o.add(-6, -4, -10), o.add(length + 10, -1, 10))) world.setBlockState(c, Blocks.ANDESITE.getDefaultState());
        for (BlockPos c : BlockPos.iterate(o.add(-6, 0, -10), o.add(length + 10, 7, 10))) world.setBlockState(c, Blocks.AIR.getDefaultState());
    }

    /** The cast's kit (no diamond pickaxe), with {@code obsidian} obsidian; the lighter's ten build its frame at once. */
    private static void kit(ServerPlayerEntity who, int obsidian) {
        var inventory = who.getInventory();
        inventory.clear();
        inventory.setStack(0, new ItemStack(Items.IRON_PICKAXE));
        inventory.setStack(1, new ItemStack(Items.STONE_SWORD));
        inventory.setStack(2, new ItemStack(Items.IRON_CHESTPLATE));
        inventory.setStack(3, new ItemStack(Items.BREAD, 8));
        inventory.setStack(4, new ItemStack(Items.COBBLESTONE, 64));
        inventory.setStack(5, new ItemStack(Items.STICK, 4));
        inventory.setStack(6, new ItemStack(Items.FLINT_AND_STEEL));
        inventory.setStack(7, new ItemStack(Items.WATER_BUCKET));
        inventory.setStack(8, new ItemStack(Items.BUCKET));
        if (obsidian > 0) inventory.setStack(9, new ItemStack(Items.OBSIDIAN, obsidian));
        who.setHealth(20);
        who.getHungerManager().setFoodLevel(20);
    }

    /**
     * In plain terms: one AI player lights a Nether portal; a teammate 100 blocks off, about to make its own and with no
     * frame of its own begun, is told of it, walks there, sees it lit and takes it as the team's portal, and makes none.
     *
     * Technical: F-25c4dy. STAGED: the ground above; Lighter with the kit and ten obsidian at the far end, Walker with the
     * kit and no obsidian 100 blocks west (beyond the run's division, 48, within the reach, 256); day held. Lighter's goal
     * runs first, to its own lit portal, and the fixture then ends it; then Walker's. Fails if Walker places, mines or casts obsidian of its own, if it
     * never walks to the told portal, or if within {@value #BUDGET} ticks it is not done with the team's portal. On main
     * Walker is never told and goes on to its own cast: it fails.
     */
    @GameTest(templateName = FixtureGround.WIDE, batchId = "toldPortal", tickLimit = LIGHT + BUDGET + 1200)
    public void toldOfAPortalATeammateLitAPlayerWithNoneBegunWalksThereAndTakesItUp(TestContext context) {
        scene(context, Case.TOLD);
    }

    /**
     * As above, with Lighter's portal put out by the fixture 100 ticks into Walker's goal (Lighter's goal ended, two frame
     * blocks under it taken away): Walker never takes it up, sets it aside if it walked there, and goes on to a portal of
     * its own. A guard: on main as on the branch.
     */
    @GameTest(templateName = FixtureGround.WIDE, batchId = "toldPortalBroken", tickLimit = LIGHT + BUDGET + 1200)
    public void toldOfAPortalThatIsOutWhenItGetsThereItNeverTakesItUpAndMakesItsOwn(TestContext context) {
        scene(context, Case.BROKEN);
    }

    /** As the first, with Walker 420 blocks off, its portal well past the reach: it makes its own as before, never walking there. A guard. */
    @GameTest(templateName = FixtureGround.WIDE, batchId = "toldPortalFar", tickLimit = LIGHT + BUDGET + 1200)
    public void aPortalLitPastTheReachIsNotWalkedToItsOwnIsMadeAsBefore(TestContext context) {
        scene(context, Case.FAR);
    }

    /**
     * As the first, with Walker given ten obsidian and its goal started with Lighter's, so a frame of its own is under way
     * when Lighter's is lit: it goes on with its own and lights it, never walking to Lighter's. A guard.
     */
    @GameTest(templateName = FixtureGround.WIDE, batchId = "toldPortalHalfBuilt", tickLimit = LIGHT + BUDGET + 1200)
    public void withAFrameOfItsOwnUnderWayItKeepsToItNotATeammatesPortal(TestContext context) {
        scene(context, Case.HALF_BUILT);
    }

    private static void scene(TestContext context, Case kase) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, LIGHT + BUDGET + 1100);
        // Far: the lighter's frame goes up some way toward the walker, so 420 apart leaves it well past the reach (256).
        int apart = kase == Case.FAR ? 420 : 100;
        BlockPos o = context.getAbsolutePos(new BlockPos(8, 12, 60));
        String[] names = {"Walker", "Lighter"};
        UUID[] ids = new UUID[2], players = new UUID[2];
        int[] lit = {0}, watched = {0};
        boolean[] walked = {false}, broken = {false}, ownAfter = {false};
        int[] ownObsidian = {0};
        StringBuilder seen = new StringBuilder();
        String[] failed = {null};
        var limit = new KeptLimit();
        var runner = context.createTimedTaskRunner().createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"));
        for (int n = 0; n < names.length; n++) {
            String name = names[n];
            int count = n + 1;
            runner = runner.createAndAdd(() -> f.runtime.createNative(f.source, name))
                    .createAndAdd(() -> context.assertTrue(f.runtime.nativeStatuses(Actor.console()).size() == count, name + " allocated"));
        }
        runner.createAndAdd(() -> {
                    var statuses = f.runtime.nativeStatuses(Actor.console());
                    context.assertTrue(statuses.size() == 2 && statuses.stream().allMatch(s -> s.phase() == StoredNativePlayer.Phase.ESTABLISHED && s.connected()),
                            "Both established");
                    for (var status : statuses) {
                        int i = java.util.Arrays.asList(names).indexOf(player(f, status.nativeId()).getName().getString());
                        ids[i] = status.id();
                        players[i] = status.nativeId();
                    }
                })
                .createAndAdd(() -> {
                    ground(context, o, apart);
                    context.getWorld().setTimeOfDay(6000);
                    var walker = player(f, players[0]);
                    var lighter = player(f, players[1]);
                    kit(walker, kase == Case.HALF_BUILT ? 10 : 0);
                    kit(lighter, 10);
                    walker.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    walker.setVelocity(Vec3d.ZERO);
                    lighter.refreshPositionAndAngles(o.getX() + apart + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    lighter.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> {
                    for (UUID p : players) context.assertTrue(player(f, p).isOnGround(), player(f, p).getName().getString() + " standing");
                })
                .createAndAdd(() -> {
                    f.runtime.observeRun(new RunObserver() {
                        @Override
                        public void ended(String p, String skill, String state, String label) {
                            if (label == null || !"Walker".equals(p) || !"COMPLETED".equals(state)) return;
                            // Obsidian of its own: a frame placed, obsidian mined or cast, or lava fetched for a cast.
                            if (label.startsWith("Portal: place obsidian") || label.contains("obsidian") || label.startsWith("Cast:")) ownObsidian[0]++;
                        }
                    });
                    context.assertTrue(f.runtime.startGoal(f.source, ids[1], SurvivalGoal.NETHER_PORTAL) == 1, "Lighter's goal accepted");
                    if (kase == Case.HALF_BUILT) context.assertTrue(f.runtime.startGoal(f.source, ids[0], SurvivalGoal.NETHER_PORTAL) == 1, "Walker's goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var lighter = player(f, players[1]);
                    boolean on = f.runtime.campaignForTest(ids[1]).litPortal(lighter).isPresent();
                    context.assertTrue(++lit[0] <= LIGHT || on, "Lighter's portal not lit in " + LIGHT + " ticks: " + progress(f, ids[1]));
                    context.assertTrue(on, "Not yet");
                    if (kase != Case.HALF_BUILT) {
                        ownObsidian[0] = 0;
                        context.assertTrue(f.runtime.startGoal(f.source, ids[0], SurvivalGoal.NETHER_PORTAL) == 1, "Walker's goal accepted");
                    }
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var walker = player(f, players[0]);
                    context.assertTrue(walker != null && walker.isAlive(), "Walker died: " + seen);
                    String doing = progress(f, ids[0]);
                    walked[0] |= doing.contains(WALK);
                    if (seen.length() < 1600 && !seen.toString().endsWith(doing + "; ")) seen.append(doing).append("; ");
                    var campaign = f.runtime.campaignForTest(ids[0]);
                    ++watched[0];
                    if (kase == Case.BROKEN && watched[0] == 100 && !broken[0]) {
                        // Staging, not the runtime: 100 ticks into Walker's goal, long before a walk of 100 blocks could
                        // bring it there, Lighter's goal ended (so it never mends its frame) and its frame broken under the
                        // portal, which goes out. By time, not by Walker's walk, so main is staged the same.
                        context.assertTrue(f.runtime.startGoal(f.source, ids[1], SurvivalGoal.NONE) == 1, "Lighter's goal ended");
                        var site = f.runtime.campaignForTest(ids[1]).portalSite().orElseThrow();
                        context.getWorld().breakBlock(site.at(1, 0), false);
                        context.getWorld().breakBlock(site.at(2, 0), false);
                        broken[0] = true;
                    }
                    // Its own portal under way: its own cast's hunt for lava, or a frame site of its own.
                    boolean own = campaign.portalBegun() || ownObsidian[0] > 0
                            || doing.contains("Cast the portal frame") && doing.contains("lava") && !doing.contains(WALK);
                    if (broken[0] && own) ownAfter[0] = true;
                    if (kase == Case.TOLD && ownObsidian[0] > 0 && failed[0] == null) failed[0] = "Walker made obsidian of its own (" + ownObsidian[0] + " steps): " + seen;
                    if ((kase == Case.FAR || kase == Case.HALF_BUILT) && walked[0] && failed[0] == null) failed[0] = "Walker walked to Lighter's portal: " + seen;
                    if (kase != Case.TOLD && campaign.portalAdopted() && failed[0] == null) failed[0] = "Walker took up Lighter's portal: " + seen;
                    if (failed[0] != null) throw new GameTestException(failed[0]);
                    boolean done = switch (kase) {
                        // Done with the team's portal: taken up as its own, and lit where it stands (its campaign's own check),
                        // not a progress line, which the goal's last line overwrites.
                        case TOLD -> campaign.portalAdopted() && campaign.litPortal(walker).isPresent();
                        // Its own portal under way again: a site of its own chosen, or its own cast's steps begun.
                        case BROKEN -> ownAfter[0] && !campaign.portalAdopted()
                                && (!walked[0] || campaign.lastEvents(32).stream().anyMatch(e -> e.contains("set aside the portal Lighter told of")));
                        case FAR -> own && watched[0] > 200;
                        case HALF_BUILT -> campaign.portalBegun() && campaign.litPortal(walker).isPresent();
                    };
                    limit.holds(context, watched[0] <= BUDGET || done, kase + " not done in " + BUDGET + " ticks: walked " + walked[0] + ", adopted " + campaign.portalAdopted()
                            + ", begun " + campaign.portalBegun() + ", own obsidian steps " + ownObsidian[0] + ": " + seen);
                    context.assertTrue(done, "Not yet");
                })
                .createAndAdd(() -> {
                    if (kase == Case.TOLD) context.assertTrue(walked[0], "Its portal not from the walk to the told one: " + seen);
                    KindredMod.LOGGER.info("Told portal ({}): walked {}, broken {}, own obsidian steps {}, after {} ticks; {}", kase, walked[0], broken[0], ownObsidian[0], watched[0], seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
