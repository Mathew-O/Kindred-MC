package dev.kindred.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * In plain terms: a player whose plan has nothing for it to do goes on somewhere else after ten seconds, and is soon back at
 * its plan; it does not stand for three minutes until the watchdog moves it.
 *
 * Technical: F-25c4fp; the criteria in {@code docs/evidence/F-25c4fp.md}. STAGED as every replay is: the game's own captures of
 * two of e40c14's stuck spells, 8675309 Kindred at tick 266,080 and 707 Echo at 166,520, the ground, kit, health, food and
 * memory as kept, but that what it had set aside has the {@value #STAND} ticks more it had when the stand began. The box, 33 by 33 and 17
 * high, is laid into stone 80 by 80 with {@value #OVER} blocks of it over the box and open sky over that: a move elsewhere is 24 long, and
 * alone the box would end it at the test's own walls. Home, outside the captured box, is set where their consoles have it. Judged by {@link ReplayGameTests}: having
 * stood ten seconds with no step, a step of its plan (not of the move) ends completed within {@value #WITHIN} ticks.
 */
public final class NativeNoStepGameTests implements FabricGameTest {
    static final int WITHIN = 1800;
    /** How long before its capture each stand had begun. */
    static final int STAND = 3400;
    /** Where the box stands in its plot, and how much stone lies over it. */
    private static final BlockPos INSET = new BlockPos(23, 3, 23);
    static final int OVER = 6;

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "noStepKindred", tickLimit = WITHIN + 600)
    public void withNoWayUpAndHomeRefusedItGoesOnFromElsewhere(TestContext context) { stand(context, "kindred-8675309", new BlockPos(44, 21, 3)); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "noStepEcho", tickLimit = WITHIN + 600)
    public void hurtWithNothingToEatItCannotHealSoItGoesOn(TestContext context) { stand(context, "echo-707", new BlockPos(-4, 40, 104)); }

    /** The capture {@code id} played; {@code home} from the captured box's corner. */
    private static void stand(TestContext context, String id, BlockPos home) {
        JsonObject replay;
        try (var in = NativeNoStepGameTests.class.getResourceAsStream("/data/kindred_gametest/gametest/nostep/" + id + ".json")) {
            replay = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException(id, unreadable);
        }
        replay.addProperty("kind", "noStep");
        // Captured as its stand ended, played as it began: the walls it had put up round itself, set aside to be left standing,
        // with the time they had left then. As captured they were all but out, and it was free a few hundred ticks in.
        for (var aside : replay.getAsJsonObject("memory").getAsJsonArray("blocked")) {
            var one = aside.getAsJsonObject();
            one.addProperty("left", one.get("left").getAsLong() + STAND);
        }
        BlockPos corner = context.getAbsolutePos(BlockPos.ORIGIN.up()).add(INSET).toImmutable();
        lay(context, id, corner);
        ReplayGameTests.ON_RESTORE.put(replay.get("player").getAsString(), (campaign, dropped) -> campaign.homeForTest(corner.add(home)));
        ReplayGameTests.play(context, replay, "nostep-" + id, 1, WITHIN, INSET);
    }

    /** The capture's ground at {@code corner}, stone all round and over it. */
    private static void lay(TestContext context, String id, BlockPos corner) {
        var world = context.getWorld();
        BlockPos from = context.getAbsolutePos(BlockPos.ORIGIN.up());
        for (BlockPos p : BlockPos.iterate(from, from.add(79, INSET.getY() + 16 + OVER, 79))) world.setBlockState(p, Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        var template = new StructureTemplate();
        try (var in = NativeNoStepGameTests.class.getResourceAsStream("/data/kindred_gametest/gametest/structure/nostep/" + id + ".snbt")) {
            template.readNbt(world.createCommandRegistryWrapper(RegistryKeys.BLOCK), NbtHelper.fromNbtProviderString(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
        } catch (java.io.IOException | com.mojang.brigadier.exceptions.CommandSyntaxException unreadable) {
            throw new IllegalStateException(id, unreadable);
        }
        template.place(world, corner, corner, new StructurePlacementData(), world.getRandom(), Block.NOTIFY_LISTENERS);
    }
}
