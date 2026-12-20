package dev.kindred.fabric;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * In plain terms: an AI player in the End knows the exit portal is open only once it has seen it, not by reading the
 * blocks at the island's middle from wherever it stands.
 *
 * Technical, STAGED (F-22c135h): in the End, the ground round the middle kept and put back. At the middle, a bedrock
 * pillar with the exit portal's blocks round it, four below its top. UNSEEN: the player shut in an obsidian box forty
 * off the middle; asked with the portal's blocks there (A) and with them taken away (B); asserted, the same answer in
 * both, and the middle out of its sight. On main the blocks were read wherever it stood: A open, B not. SEEN: the player
 * on a block five off the middle, over the portal's ring, a sight line to it; asserted, the portal open, where it is.
 * BAR: the dragon's death as it is shown to it, the End fight's own health bar (no dragon is staged: the fight spawns and
 * owns its dragon, whose bar it updates only for the dragon it made). In the End forty off the middle, the bar's state
 * set and asked on one tick: among the bar's players with the bar at nothing, the death shown; among them with the bar
 * full, not; at nothing but not among its players, not. The bar's players and health are put back.
 */
public final class NativeExitPortalSightGameTests implements FabricGameTest {
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "exitUnseen", tickLimit = 500)
    public void shutInFarFromTheMiddleOfTheEndItsExitPortalIsTheSame(TestContext context) {
        run(context, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "exitSeen", tickLimit = 500)
    public void inSightOfTheMiddleOfTheEndItSeesTheExitPortalOpen(TestContext context) {
        run(context, true);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "exitBar", tickLimit = 500)
    public void theDragonsDeathIsKnownFromTheBarShownToIt(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 300);
        List<String> answers = new ArrayList<>();
        Vec3d[] home = new Vec3d[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Looker"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var end = context.getWorld().getServer().getWorld(World.END);
                    context.assertTrue(end != null && end.getEnderDragonFight() != null, "The End and its dragon fight");
                    BlockPos feet = new BlockPos(40, 80, 0);
                    FixtureGround.keep(context, end, feet.add(-2, -1, -2), feet.add(2, 3, 2));
                    box(end, feet.add(-2, -1, -2), feet.add(2, 3, 2), Blocks.OBSIDIAN.getDefaultState());
                    box(end, feet.add(-1, 0, -1), feet.add(1, 2, 1), Blocks.AIR.getDefaultState());
                    var player = f.player();
                    home[0] = player.getPos();
                    player.teleport(end, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().getWorld().getRegistryKey() == World.END, "In the End"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var bar = ((dev.kindred.fabric.mixin.DragonFightBarAccessor) player.getServerWorld().getEnderDragonFight()).kindred$bossBar();
                    float percent = bar.getPercent();
                    boolean among = bar.getPlayers().contains(player);
                    bar.addPlayer(player);
                    bar.setPercent(0);
                    answers.add(String.valueOf(EndFightLeg.deathShown(player)));
                    bar.setPercent(1);
                    answers.add(String.valueOf(EndFightLeg.deathShown(player)));
                    bar.removePlayer(player);
                    bar.setPercent(0);
                    answers.add(String.valueOf(EndFightLeg.deathShown(player)));
                    bar.setPercent(percent);
                    if (among) bar.addPlayer(player);
                    KindredMod.LOGGER.info("Exit portal fixture BAR: shown at nothing {}, full {}, not among its players {}", answers.get(0), answers.get(1), answers.get(2));
                    player.teleport(context.getWorld(), home[0].x, home[0].y, home[0].z, 0, 0);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(answers.equals(List.of("true", "false", "false")),
                        "BAR: the death shown only to a player among the bar's players with the bar at nothing: " + answers))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static void box(ServerWorld world, BlockPos a, BlockPos b, BlockState state) {
        for (BlockPos cell : BlockPos.iterate(a, b)) world.setBlockState(cell, state);
    }

    private static void ring(ServerWorld end, BlockState state) {
        for (BlockPos at : BlockPos.iterate(-1, 70, -1, 1, 70, 1)) if (at.getX() != 0 || at.getZ() != 0) end.setBlockState(at, state);
    }

    private static void run(TestContext context, boolean inSight) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 300);
        List<String> answers = new ArrayList<>();
        Vec3d[] home = new Vec3d[1];
        String name = inSight ? "SEEN" : "UNSEEN";
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Looker"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var end = context.getWorld().getServer().getWorld(World.END);
                    context.assertTrue(end != null, "The End");
                    BlockPos feet = inSight ? new BlockPos(5, 75, 0) : new BlockPos(40, 80, 0);
                    FixtureGround.keep(context, end, new BlockPos(-3, 60, -3), new BlockPos(3, 80, 3));
                    FixtureGround.keep(context, end, feet.add(-2, -1, -2), feet.add(2, 3, 2));
                    box(end, new BlockPos(-3, 60, -3), new BlockPos(3, 80, 3), Blocks.AIR.getDefaultState());
                    box(end, new BlockPos(0, 60, 0), new BlockPos(0, 74, 0), Blocks.BEDROCK.getDefaultState());
                    ring(end, Blocks.END_PORTAL.getDefaultState());
                    if (inSight) {
                        box(end, feet.add(-2, 0, -2), feet.add(2, 3, 2), Blocks.AIR.getDefaultState());
                        end.setBlockState(feet.down(), Blocks.OBSIDIAN.getDefaultState());
                    } else {
                        box(end, feet.add(-2, -1, -2), feet.add(2, 3, 2), Blocks.OBSIDIAN.getDefaultState());
                        box(end, feet.add(-1, 0, -1), feet.add(1, 2, 1), Blocks.AIR.getDefaultState());
                    }
                    var player = f.player();
                    home[0] = player.getPos();
                    player.teleport(end, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 90, 30);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().getWorld().getRegistryKey() == World.END, "In the End"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var end = player.getServerWorld();
                    var leg = f.runtime.campaignForTest(f.id).endFightForTest();
                    answers.add(leg.exitPortalForTest(player).map(BlockPos::toShortString).orElse("none"));
                    if (!inSight) {
                        ring(end, Blocks.AIR.getDefaultState());
                        answers.add(leg.exitPortalForTest(player).map(BlockPos::toShortString).orElse("none"));
                        answers.add(String.valueOf(WorldKnowledge.looks(player, 64).ground(0, 0).isPresent()));
                    }
                    KindredMod.LOGGER.info("Exit portal fixture {}: {}", name, answers);
                    player.teleport(context.getWorld(), home[0].x, home[0].y, home[0].z, 0, 0);
                    f.runtime.stop();
                })
                .createAndAdd(() -> {
                    if (inSight) {
                        context.assertTrue(!answers.get(0).equals("none") && answers.get(0).contains("70"), "SEEN: the exit portal seen open: " + answers.get(0));
                    } else {
                        context.assertTrue(answers.get(2).equals("false"), "UNSEEN: the middle out of its sight");
                        context.assertTrue(answers.get(0).equals(answers.get(1)),
                                "UNSEEN: the same answer in two worlds alike where it can see: A " + answers.get(0) + ", B " + answers.get(1));
                    }
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
