package dev.kindred.fabric;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: a player that walled itself in to get better opens its own wall once it is as well as it can get and nothing
 * has been seen or near for ten seconds, and leaves by it; not by a tunnel, and not while a mob is by, while it can still heal,
 * or into the night.
 *
 * Technical: F-25c4ft; the criteria in {@code docs/evidence/F-25c4ft.md}. STAGED: {@link NativeNoStepGameTests}' two captures, laid as
 * there, the four dirt blocks set aside round each player given as its wall (a field of the replay's memory main does not
 * read). Judged by {@link ReplayGameTests}: the first cell it leaves its pocket of two into is one of its wall's.
 */
public final class NativeOwnShelterGameTests implements FabricGameTest {
    static final int WITHIN = 1800, GUARD = 700;
    private static final BlockPos KINDRED_HOME = new BlockPos(44, 21, 3);

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "ownShelterKindred", tickLimit = WITHIN + 600)
    public void healedAsFarAsItCanItLeavesByItsOwnWall(TestContext context) {
        play(context, "kindred-8675309", KINDRED_HOME, "out", WITHIN, replay -> { }, null);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "ownShelterEcho", tickLimit = WITHIN + 600)
    public void hurtWithNothingToEatItLeavesByItsOwnWall(TestContext context) {
        play(context, "echo-707", new BlockPos(-4, 40, 104), "out", WITHIN, replay -> { }, null);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "ownShelterMob", tickLimit = GUARD + 600)
    public void aHostileWithinEightKeepsItShut(TestContext context) {
        play(context, "kindred-8675309", KINDRED_HOME, "mob", GUARD, replay -> { }, (world, feet, campaign) -> {
            // STAGED: a zombie that cannot move, in a pocket of its own in the rock four off, not seen.
            for (int up = 0; up <= 1; up++) world.setBlockState(feet.add(4, up, 0), Blocks.AIR.getDefaultState());
            var zombie = net.minecraft.entity.EntityType.ZOMBIE.create(world);
            zombie.refreshPositionAndAngles(feet.getX() + 4.5, feet.getY(), feet.getZ() + 0.5, 0, 0);
            zombie.setAiDisabled(true);
            zombie.setPersistent();
            world.spawnEntity(zombie);
        });
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "ownShelterHealing", tickLimit = GUARD + 600)
    public void hurtAndFedItStaysUntilItIsWell(TestContext context) {
        play(context, "kindred-8675309", KINDRED_HOME, "healing", GUARD, replay -> {
            replay.addProperty("health", 6);
            replay.addProperty("food", 18);
            replay.addProperty("saturation", 0);
            replay.getAsJsonArray("inventory").add(JsonParser.parseString("{\"slot\": 20, \"stack\": {\"id\": \"minecraft:bread\", \"count\": 8}}"));
        }, null);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "ownShelterNight", tickLimit = GUARD + 600)
    public void notIntoTheNightUnderTheSky(TestContext context) {
        play(context, "kindred-8675309", KINDRED_HOME, "night", GUARD, replay -> replay.addProperty("timeOfDay", 15_000), (world, feet, campaign) -> {
            // STAGED: open sky right over the block over its head.
            for (int up = 3; up <= 40; up++) world.setBlockState(feet.up(up), Blocks.AIR.getDefaultState());
        });
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "ownShelterShelter", tickLimit = GUARD + 600)
    public void itsNightsShelterStaysShutByNight(TestContext context) {
        // STAGED: well, by night, below ground with no sky, and where it stands its night's shelter.
        play(context, "kindred-8675309", KINDRED_HOME, "shelter", GUARD, replay -> {
            replay.addProperty("timeOfDay", 15_000);
            replay.addProperty("health", 20);
        }, (world, feet, campaign) -> campaign.nightShelterForTest(feet));
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "ownShelterLava", tickLimit = GUARD + 600)
    public void itDoesNotStepOutOntoLava(TestContext context) {
        // STAGED: its home to the west, so it opens that side; and under the floor outside, two down, a pool of lava in rock.
        play(context, "kindred-8675309", new BlockPos(-28, 21, 16), "lava", GUARD, replay -> { }, (world, feet, campaign) -> {
            BlockPos under = feet.add(-1, -2, 0);
            for (BlockPos p : BlockPos.iterate(under.add(-1, -1, -1), under.add(1, 1, 1))) {
                if (!p.equals(under.up()) && !p.equals(feet.down())) world.setBlockState(p, Blocks.STONE.getDefaultState());
            }
            world.setBlockState(under.up(), Blocks.AIR.getDefaultState());
            world.setBlockState(under, Blocks.LAVA.getDefaultState());
        });
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "ownShelterOther", tickLimit = GUARD + 600)
    public void aCellSetAsideForAnotherReasonStays(TestContext context) {
        // The north one, which it would open first.
        play(context, "kindred-8675309", KINDRED_HOME, "other", GUARD, replay -> { },
                (world, feet, campaign) -> campaign.setAside(feet.add(0, 1, -1), world.getServer().getTicks() + 100_000L));
    }

    private static void play(TestContext context, String id, BlockPos home, String wanted, int within, java.util.function.Consumer<JsonObject> state,
                             NativeNoStepGameTests.Staging staging) {
        NativeNoStepGameTests.play(context, id, home, "shelter-" + wanted, within, replay -> {
            var wall = new JsonArray();
            for (var aside : replay.getAsJsonObject("memory").getAsJsonArray("blocked")) wall.add(aside.getAsJsonObject().get("at"));
            replay.getAsJsonObject("memory").add("wall", wall);
            replay.addProperty("shelter", wanted);
            state.accept(replay);
        }, staging);
    }
}
