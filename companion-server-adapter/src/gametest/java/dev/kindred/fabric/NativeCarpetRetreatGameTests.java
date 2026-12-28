package dev.kindred.fabric;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.function.BiConsumer;

/**
 * In plain terms: an AI player whose own cell is open over lava, held up by a carpet in the cell beside it, steps off to
 * the free cell beside it instead of standing there for good; and one that is offered a side whose block is too high to
 * step onto takes the next free side instead.
 *
 * Technical: F-25c4ia. e40c20's 404 Echo stood 102 minutes at 100.21, -53.94, -91.11, its own cell open over lava,
 * on the moss carpet of the cell beside it: the hazard line called south free, and the retreat to it was refused every
 * tick, "Retreat needs a clear, supported, loaded non-hazardous goal", for {@code Retreat.safeGoal} read the ground at the
 * start's height less 0.05, on a carpet the free cell's own air. KEPT plays its own moment; CARPET stages it; SOUL
 * stages a side the retreat would push against, soul sand 0.875 up from a flat floor, asked first.
 */
public final class NativeCarpetRetreatGameTests implements FabricGameTest {
    /** How long it has to step off, the lead's bar: no step off within this on main. */
    static final int WATCH = 600;
    static final String KEPT = "data/kindred_gametest/gametest/f25c4ia/echo-51080.json";

    /**
     * KEPT: Echo-51080, 404 Echo's own moment from e40c20 (run 52268017819), its vitals as kept. Passes when it stands on
     * the ground off the cell it was caught in within {@value #WATCH} ticks, never less healthy than it began; fails if
     * it is hurt or the ticks run out. On main it stands.
     */
    @GameTest(templateName = "kindred_gametest:f25c4ia/echo-51080", batchId = "carpetRetreatKept", tickLimit = WATCH + 700)
    public void itsOwnMomentItStepsOffTheCarpetsEdgeUnhurt(TestContext context) {
        JsonObject replay;
        try {
            var file = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest").flatMap(mod -> mod.findPath(KEPT)).orElseThrow();
            replay = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException("The kept moment could not be read", unreadable);
        }
        BlockPos[] caught = {null};
        float[] began = {0};
        ReplayGameTests.play(context, replay, "f25c4ia-echo-51080", 1, WATCH, body -> {
            caught[0] = body.getBlockPos();
            began[0] = body.getHealth();
            KindredMod.LOGGER.info("F-25c4ia fixture kept: {} at {} ({}), health {}", body.getName().getString(), body.getPos(), caught[0].toShortString(), began[0]);
        }, body -> {
            if (body.getHealth() < began[0] - 0.01f) return "hurt: health " + body.getHealth() + " from " + began[0];
            if (body.isOnGround() && !body.isInLava() && !body.getBlockPos().equals(caught[0])) {
                KindredMod.LOGGER.info("F-25c4ia fixture kept: {} off at {}, health {}", body.getName().getString(), body.getBlockPos().toShortString(), body.getHealth());
                return "";
            }
            return null;
        });
    }

    /**
     * CARPET: as 404's, in a closed netherrack room. Its own cell's floor is lava, and so are north's and east's; west is a
     * moss block with a moss carpet on it, which holds the player up by the edge of its box (its middle a quarter in from
     * the west side of its own cell, on the carpet's top); south is a netherrack floor with air over it. Passes when it
     * stands on south's floor within {@value #WATCH} ticks, never hurt.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "carpetRetreat", tickLimit = 1300 + WATCH)
    public void onACarpetsEdgeOverLavaItStepsToTheFreeSideUnhurt(TestContext context) {
        run(context, "Carpeted", (nether, feet) -> {
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) nether.setBlockState(feet.add(dx, -1, dz), Blocks.LAVA.getDefaultState());
            nether.setBlockState(feet.add(-1, -1, 0), Blocks.MOSS_BLOCK.getDefaultState());
            nether.setBlockState(feet.add(-1, 0, 0), Blocks.MOSS_CARPET.getDefaultState());
            nether.setBlockState(feet.add(0, -1, 1), Blocks.NETHERRACK.getDefaultState());
        }, 0.25, 0.0625, 0.5, new BlockPos(0, 0, 1));
    }

    /**
     * SOUL: on magma, its floor a full block. North, the side the retreat asks first, holds soul sand, its top 0.875 over
     * the player's feet, which a retreat that never jumps cannot step onto; south is a netherrack floor with air over it.
     * Passes when it stands on south's floor within {@value #WATCH} ticks, its health 18 or more (the magma's first touch).
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "carpetRetreatSoul", tickLimit = 1300 + WATCH)
    public void aSideTooHighToStepOntoIsPassedForTheNextFreeOne(TestContext context) {
        run(context, "Soulside", (nether, feet) -> {
            nether.setBlockState(feet.down(), Blocks.MAGMA_BLOCK.getDefaultState());
            nether.setBlockState(feet.add(0, 0, -1), Blocks.SOUL_SAND.getDefaultState());
            for (int dx = -1; dx <= 1; dx += 2) for (int dz = -1; dz <= 1; dz++) nether.setBlockState(feet.add(dx, -1, dz), Blocks.LAVA.getDefaultState());
        }, 0.5, 0, 0.5, new BlockPos(0, 0, 1));
    }

    private static void run(TestContext context, String name, BiConsumer<ServerWorld, BlockPos> ground, double ox, double oy, double oz, BlockPos free) {
        var s = NativeHazardEdgeGameTests.stage(context, name, ground, ox, oy, oz);
        BlockPos to = s.feet().add(free);
        boolean magma = name.equals("Soulside");
        int[] watched = {0};
        float[] low = {20};
        s.runner()
                .createAndAdd(() -> {
                    var player = s.f().player();
                    low[0] = Math.min(low[0], player.getHealth());
                    boolean off = player.getBlockPos().equals(to) && player.isOnGround();
                    context.assertTrue(off || ++watched[0] >= WATCH, "Watching for " + to.toShortString() + ": " + watched[0] + " ticks; " + s.lines());
                })
                .createAndAdd(() -> {
                    var player = s.f().player();
                    context.assertTrue(player.getBlockPos().equals(to) && player.isOnGround(), "Off to the free side within " + WATCH
                            + " ticks, not standing at " + player.getBlockPos().toShortString() + " (" + player.getY() + "): " + s.lines());
                    context.assertTrue(magma ? low[0] >= 18 : low[0] >= 20, "Unhurt: its lowest health " + low[0]);
                    context.assertTrue(!player.isInLava(), "Not in the lava");
                    KindredMod.LOGGER.info("F-25c4ia fixture {}: off at {} after {} ticks, lowest health {}", name, player.getBlockPos().toShortString(), watched[0], low[0]);
                });
        NativeHazardEdgeGameTests.finish(context, s);
    }
}
