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

    /**
     * The first stand once more, with a hand-over's step offered to it once and never run (STAGED). Nothing of a hand-over is under way: no teammate, no piece promised.
     * e40c22's 101 Kindred stood so 57 times, its last hand-over some 80,000 ticks before: what it is taken by is the step last offered, cleared only as such a step ends.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "noStepStaleHandOver", tickLimit = WITHIN + 600)
    public void withAHandOverOnceOfferedAndNeverRunItGoesOnToo(TestContext context) {
        play(context, "kindred-8675309", new BlockPos(44, 21, 3), "stale-hand-over", WITHIN, replay -> replay.addProperty("offeredHandOver", true), null);
    }

    /** Guards, on Kindred's ground: the same stand with one thing more, for which it stays. Judged over {@value #GUARD} ticks. */
    static final int GUARD = 700;

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "noStepMob", tickLimit = GUARD + 600)
    public void aHostileNearHoldsIt(TestContext context) {
        guard(context, "MOB", replay -> { }, (world, feet, campaign) -> {
            // STAGED: a zombie that cannot move, in a pocket of its own in the rock four off.
            for (int up = 0; up <= 1; up++) world.setBlockState(feet.add(4, up, 0), Blocks.AIR.getDefaultState());
            var zombie = net.minecraft.entity.EntityType.ZOMBIE.create(world);
            zombie.refreshPositionAndAngles(feet.getX() + 4.5, feet.getY(), feet.getZ() + 0.5, 0, 0);
            zombie.setAiDisabled(true);
            zombie.setPersistent();
            world.spawnEntity(zombie);
        });
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "noStepHealing", tickLimit = GUARD + 600)
    public void hurtAndFedItHealsFirst(TestContext context) {
        guard(context, "HEALING", replay -> {
            replay.addProperty("health", 2);
            replay.addProperty("food", 18);
            replay.addProperty("saturation", 0);
            replay.addProperty("untilWell", true);
            replay.getAsJsonArray("inventory").add(JsonParser.parseString("{\"slot\": 20, \"stack\": {\"id\": \"minecraft:bread\", \"count\": 8}}"));
        }, (world, feet, campaign) -> { });
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "noStepFurnace", tickLimit = GUARD + 600)
    public void itsFurnaceBurningHoldsIt(TestContext context) {
        guard(context, "FURNACE", replay -> { }, (world, feet, campaign) -> {
            // STAGED: a furnace of its own beside it, cobblestone in it over a block of coal.
            BlockPos at = feet.add(1, 0, 0);
            world.setBlockState(at, Blocks.FURNACE.getDefaultState());
            var furnace = (net.minecraft.block.entity.FurnaceBlockEntity) world.getBlockEntity(at);
            furnace.setStack(0, new net.minecraft.item.ItemStack(net.minecraft.item.Items.COBBLESTONE, 64));
            furnace.setStack(1, new net.minecraft.item.ItemStack(net.minecraft.item.Items.COAL_BLOCK, 1));
            campaign.placedWorkstation(at);
            campaign.knowledge().remember(WorldKnowledge.Kind.FURNACE, at);
        });
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "noStepEdge", tickLimit = GUARD + 600)
    public void aDropBesideItHoldsIt(TestContext context) {
        guard(context, "EDGE", replay -> { }, (world, feet, campaign) -> {
            for (int down = 0; down <= 10; down++) world.setBlockState(feet.add(0, -down, 1), Blocks.AIR.getDefaultState());
        });
    }

    /** The watchdog's clock, set to {@value #CLOCK} here, runs on through an early move and the new ground stood on in it. */
    static final int CLOCK = 600;

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "noStepClock", tickLimit = CLOCK * 3 + 600)
    public void anEarlyMoveDoesNotPutTheWatchdogOff(TestContext context) {
        play(context, "kindred-8675309", new BlockPos(44, 21, 3), "clock", CLOCK * 3, replay -> replay.addProperty("clock", CLOCK), null);
    }

    interface Staging { void lay(net.minecraft.server.world.ServerWorld world, BlockPos feet, PortalRunCampaign campaign); }

    private static void guard(TestContext context, String purpose, java.util.function.Consumer<JsonObject> state, Staging staging) {
        play(context, "kindred-8675309", new BlockPos(44, 21, 3), purpose.toLowerCase(java.util.Locale.ROOT), GUARD, replay -> {
            replay.addProperty("hold", purpose);
            state.accept(replay);
        }, staging);
    }

    /** The capture {@code id} played; {@code home} from the captured box's corner. */
    private static void stand(TestContext context, String id, BlockPos home) { play(context, id, home, "stand", WITHIN, replay -> { }, null); }

    static void play(TestContext context, String id, BlockPos home, String scene, int within, java.util.function.Consumer<JsonObject> state, Staging staging) {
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
        state.accept(replay);
        BlockPos corner = context.getAbsolutePos(BlockPos.ORIGIN.up()).add(INSET).toImmutable();
        lay(context, id, corner);
        ReplayGameTests.ON_RESTORE.put(replay.get("player").getAsString(), (campaign, dropped) -> {
            campaign.homeForTest(corner.add(home));
            var at = replay.getAsJsonArray("at");
            BlockPos stood = corner.add((int) Math.floor(at.get(0).getAsDouble()), (int) Math.floor(at.get(1).getAsDouble()), (int) Math.floor(at.get(2).getAsDouble()));
            for (BlockPos own : new BlockPos[] {stood, stood.up()}) if (!context.getWorld().getBlockState(own).getCollisionShape(context.getWorld(), own).isEmpty()) {
                throw new IllegalStateException("NOT TESTED: the player's own cell is not open: " + own.toShortString() + " " + context.getWorld().getBlockState(own));
            }
            if (staging != null) staging.lay(context.getWorld(), corner.add((int) Math.floor(at.get(0).getAsDouble()), (int) Math.floor(at.get(1).getAsDouble()),
                    (int) Math.floor(at.get(2).getAsDouble())), campaign);
        });
        ReplayGameTests.play(context, replay, "nostep-" + id + "-" + scene, 1, within, INSET);
    }

    /** The capture's ground at {@code corner}, stone all round and over it. */
    private static void lay(TestContext context, String id, BlockPos corner) {
        var world = context.getWorld();
        BlockPos from = context.getAbsolutePos(BlockPos.ORIGIN.up());
        for (BlockPos p : BlockPos.iterate(from, from.add(79, INSET.getY() + 16 + OVER, 79))) world.setBlockState(p, Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        var template = new StructureTemplate();
        int kept;
        try (var in = NativeNoStepGameTests.class.getResourceAsStream("/data/kindred_gametest/gametest/structure/nostep/" + id + ".snbt")) {
            var nbt = NbtHelper.fromNbtProviderString(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            kept = nbt.getList("blocks", net.minecraft.nbt.NbtElement.COMPOUND_TYPE).size();
            template.readNbt(world.createCommandRegistryWrapper(RegistryKeys.BLOCK), nbt);
        } catch (java.io.IOException | com.mojang.brigadier.exceptions.CommandSyntaxException unreadable) {
            throw new IllegalStateException(id, unreadable);
        }
        // A capture leaves its air out: the box is emptied before it is placed. Left as the stone round it, every open cell was
        // rock, the player's own two with them (the counts before 2026-12-23 15:30 UTC).
        var size = template.getSize();
        for (BlockPos p : BlockPos.iterate(corner, corner.add(size.getX() - 1, size.getY() - 1, size.getZ() - 1))) world.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
        template.place(world, corner, corner, new StructurePlacementData(), world.getRandom(), Block.NOTIFY_LISTENERS);
        int open = 0;
        for (BlockPos p : BlockPos.iterate(corner, corner.add(size.getX() - 1, size.getY() - 1, size.getZ() - 1))) if (world.getBlockState(p).isAir()) open++;
        int left = size.getX() * size.getY() * size.getZ() - kept;
        KindredMod.LOGGER.info("No step ground {}: {} open cells in its box, {} left out of its capture", id, open, left);
        // The caves and tunnels round it as the capture shows them; the pocket itself, walled in, has no open neighbour to ask for.
        if (kept == 0 || open != left) throw new IllegalStateException("NOT TESTED: " + open + " open cells in " + id + "'s box, " + left + " left out of its capture");
    }
}
