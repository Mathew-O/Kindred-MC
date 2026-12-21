package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.ActionRecord;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.command.argument.BlockArgumentParser;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * In plain terms: at its own lit portal on a snowy hillside, its stand one step down from the portal's floor, a player on the
 * End trip with all it needs walks into the portal and goes through to the Nether.
 *
 * Technical: F-25c6q1's own counted fixture, from e40c10 707 (Echo, 28 spells of its walk to the portal, best 1.7 to 2.4 off;
 * NETHER LAVA's offline dump of the kept region files, d21e944c on claude/corpus-data-e40c10-consoles-1221, x 167..179,
 * y 59..73, z 40..52, data only, here `fixtures/e40c10-707-portal-box.txt`). The portal: axis x, its interior x 172..173,
 * y 65..67, z 46; its stand on the open north side at y 64 in a layer of snow, the portal's floor one step up; a dug hollow
 * beside the stand and flowing lava at x 175..176, y 63, z 40, all as dumped. Before F-25c6q1 the walk's own goal cell, in the
 * portal, carried the portal's cost, and the walk ended short of it. STAGED, the place and the kit, not the failure: the box
 * set block for block in open, walkable ground 101 by 101 at its grass (the open hillside the walk's search spends
 * itself on), the portal adopted as its own, the player a few steps off
 * on the snow, with two stone pickaxes, a stone sword, cobblestone and bread, so that the trip's next step is "Through the
 * portal to the Nether". Passes when it is in the Nether within 2400 ticks.
 */
public final class NativePortalBoxGameTests implements FabricGameTest {
    /** The dump's corner (167, 59, 40) goes to the plot's (0, 1, 0). */
    private static final int DX = -167, DY = -58, DZ = -40;

    private static String progress(NativePaidSkillsGameTests.Fixture f) {
        var bots = f.runtime.panelBots(Actor.console());
        return bots.isEmpty() ? "stopped" : bots.getFirst().goalProgress();
    }

    /** The dump: each line "x,y,z=block state" in the world's own coordinates. */
    static Map<BlockPos, String> box() {
        var cells = new LinkedHashMap<BlockPos, String>();
        try (var in = NativePortalBoxGameTests.class.getResourceAsStream("/fixtures/e40c10-707-portal-box.txt")) {
            if (in == null) throw new IllegalStateException("fixtures/e40c10-707-portal-box.txt not on the class path");
            var reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                int eq = line.indexOf('=');
                if (line.isBlank() || line.startsWith("#") || eq < 0) continue;
                String[] xyz = line.substring(0, eq).split(",");
                cells.put(new BlockPos(Integer.parseInt(xyz[0].trim()) + DX, Integer.parseInt(xyz[1].trim()) + DY,
                        Integer.parseInt(xyz[2].trim()) + DZ), line.substring(eq + 1).trim());
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        return cells;
    }

    private static BlockState state(String spec) {
        try {
            return BlockArgumentParser.block(Registries.BLOCK.getReadOnlyWrapper(), spec, false).blockState();
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new IllegalStateException("Not a block state: " + spec, e);
        }
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalBox", tickLimit = 2400)
    public void atItsOwnPortalOnTheSnowyHillsideItWalksInAndGoesThrough(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] frame = new BlockPos[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Echo"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // Open, walkable ground round the box, 101 by 101 at its grass (the dump's y 63): more than the walk's 6,000-node
                    // search reaches below the portal cell's cost. 707's console (2bebafaf, e40c10-replays/707-echo-portal-walk):
                    // all 28 spells "No route from <a stand 1 to 2 off> toward 173, 65, 46 (expanded 6000, standing true; the goal
                    // standable true, on obsidian, at nether_portal[axis=x])". A* pops the goal at f = g + h with the cell's
                    // PORTAL_COST of 500 in g, so it first expands every stand it reaches at f under about 500: on open ground,
                    // within the walk's 96 radius, far more than 6,000. The first staging, ground 21 by 21 (about 440 stands), let
                    // the search exhaust them and reach the goal (main 10 of 10 passed, run 50876177972).
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(-44, 1, -44)), context.getAbsolutePos(new BlockPos(56, 16, 56)));
                    // The ground round the box raised to its grass: stone to y 3, dirt, grass at y 5, air over.
                    for (int x = -44; x <= 56; x++) for (int z = -44; z <= 56; z++) {
                        for (int y = 1; y <= 16; y++) {
                            var at = context.getAbsolutePos(new BlockPos(x, y, z));
                            world.setBlockState(at, y <= 3 ? Blocks.STONE.getDefaultState() : y == 4 ? Blocks.DIRT.getDefaultState()
                                    : y == 5 ? Blocks.GRASS_BLOCK.getDefaultState() : Blocks.AIR.getDefaultState());
                        }
                    }
                    // The box, block for block, its portal forced in place.
                    for (var cell : box().entrySet()) {
                        world.setBlockState(context.getAbsolutePos(cell.getKey()), state(cell.getValue()),
                                net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
                    }
                    // Its own portal: the frame's corner (171, 64, 46), along east, its stand north of it (172, 64, 45).
                    BlockPos base = frame[0] = context.getAbsolutePos(new BlockPos(171 + DX, 64 + DY, 46 + DZ));
                    f.runtime.campaignForTest(f.id).portalSiteForTest(new PortalRunCampaign.PortalSite(base, Direction.EAST, Direction.SOUTH,
                            base.east(1).north(1)));
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    // A few steps off on the snow, west of the dug hollow.
                    BlockPos stand = context.getAbsolutePos(new BlockPos(169 + DX, 64 + DY, 44 + DZ));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    // STAGED: the trip's kit, so its next step is the walk through.
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(3, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(4, new ItemStack(Items.BREAD, 32));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Its body in the world: " + progress(f));
                    context.assertTrue(player.getServerWorld().getRegistryKey() == World.NETHER,
                            "Through its own portal to the Nether: at " + player.getBlockPos().subtract(frame[0]).toShortString()
                                    + " from the frame's corner - " + progress(f));
                })
                .createAndAdd(() -> {
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    context.assertTrue(record == null || record.state() != ActionRecord.State.UNCERTAIN, "No uncertain action: " + record);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
