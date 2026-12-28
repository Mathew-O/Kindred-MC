package dev.kindred.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.kindred.core.Actor;
import dev.kindred.core.tactics.CombatRuleset;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.Vec3d;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * In plain terms: a GameTest: it runs inside a real Minecraft test world and checks that a fight's record is
 * written after the fight and reads back correctly.
 *
 * Technical: A fight's record read back (E-41a). The player fights a zombie with its sword; when the fight
 * ends, its record is written off the server thread, and read here from the file. It must name the ruleset,
 * keep the frames in tick order, hold the hits the player saw land as confirmed events, and show the zombie's
 * health as the player believed it, falling from its kind's twenty. The blow that killed it is written once, in
 * the last frame, and a blaze taken away in mid-fight is not written as killed, though its fight ends in the same
 * words (F-25c4fj).
 */
public final class NativeEncounterGameTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "encounterRecord", tickLimit = 600)
    public void aFightIsRecordedAndReadBack(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context);
        net.minecraft.entity.mob.ZombieEntity[] zombie = new net.minecraft.entity.mob.ZombieEntity[1];
        Path[] file = new Path[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Recorded"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.getInventory().setStack(0, new ItemStack(Items.IRON_SWORD));
                    player.getInventory().selectedSlot = 0;
                    // Three and a half blocks off, out of a strike's reach; a helmet, so the sun does not finish it first.
                    zombie[0] = FixtureGround.hostile(context, EntityType.ZOMBIE, new Vec3d(3.5, 2.0, 7.0));
                    zombie[0].equipStack(net.minecraft.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    context.assertTrue(f.runtime.nativeFight(f.source, f.id, zombie[0].getUuid(), 0) == 1, "Fight requested");
                })
                .createAndAdd(() -> context.assertTrue(!zombie[0].isAlive(), "The zombie fought and killed"))
                .createAndAdd(() -> {
                    Path directory = EncounterLog.directory(context.getWorld().getServer(), f.player().getUuid());
                    context.assertTrue(Files.isDirectory(directory), "The record's folder written");
                    try (var listing = Files.list(directory)) {
                        file[0] = listing.filter(p -> p.getFileName().toString().endsWith(".jsonl")).findFirst().orElse(null);
                    } catch (java.io.IOException failure) {
                        throw new RuntimeException(failure);
                    }
                    context.assertTrue(file[0] != null, "The record written");
                    whole(context, file[0]);
                })
                .createAndAdd(() -> {
                    List<String> lines = whole(context, file[0]);
                    JsonObject header = JsonParser.parseString(lines.getFirst()).getAsJsonObject();
                    context.assertTrue(CombatRuleset.ID.equals(header.get("ruleset").getAsString()), "The ruleset named: " + header);
                    context.assertTrue(header.get("frames").getAsInt() == lines.size() - 1 && lines.size() > 5, "Every frame a line: " + header);
                    context.assertTrue(header.get("outcome").getAsString().contains("defeated"), "How it ended: " + header);
                    long lastTick = Long.MIN_VALUE;
                    int landed = 0;
                    double lastBelief = Double.MAX_VALUE, firstBelief = -1;
                    var decisions = new java.util.LinkedHashSet<String>();
                    var killedIn = new ArrayList<String>();
                    for (String line : lines.subList(1, lines.size())) {
                        JsonObject frame = JsonParser.parseString(line).getAsJsonObject();
                        long tick = frame.get("tick").getAsLong();
                        context.assertTrue(tick > lastTick, "Frames in tick order");
                        lastTick = tick;
                        decisions.add(frame.get("decision").getAsString());
                        for (var event : frame.getAsJsonArray("events")) if (event.getAsString().startsWith("hit-landed")) landed++;
                        for (var event : frame.getAsJsonArray("events")) if (event.getAsString().startsWith("killed target=")) killedIn.add(line);
                        var seen = frame.getAsJsonArray("seen");
                        context.assertTrue(seen.size() == 1, "The zombie in every frame");
                        double belief = seen.get(0).getAsJsonObject().get("believedHealth").getAsDouble();
                        if (firstBelief < 0) firstBelief = belief;
                        context.assertTrue(belief <= lastBelief + 1e-9, "The belief only falls: " + belief + " after " + lastBelief);
                        lastBelief = belief;
                    }
                    KindredMod.LOGGER.info("Recorded: {} frames, {} hits seen to land, believed health {} to {}, decisions {}",
                            lines.size() - 1, landed, firstBelief, lastBelief, decisions);
                    context.assertTrue(firstBelief == 20, "Believed whole at first: " + firstBelief);
                    context.assertTrue(killedIn.equals(List.of(lines.getLast())), "The blow that killed it, once and in the last frame: " + killedIn);
                    context.assertTrue(landed >= 3 && lastBelief < 20, "The hits it saw land: " + landed + ", believed " + lastBelief);
                    context.assertTrue(decisions.contains("close in") && decisions.stream().anyMatch(d -> d.startsWith("strike")), "What it chose: " + decisions);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** STAGED: a blaze hung four blocks up, under the test ground's roof, is taken away in mid-fight. Its record says where it was, and no kill. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "encounterGone", tickLimit = 600)
    public void aFoeThatIsOnlyGoneIsNotWrittenAsKilled(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context);
        net.minecraft.entity.mob.BlazeEntity[] blaze = new net.minecraft.entity.mob.BlazeEntity[1];
        long[] begun = {0};
        List<String> lines = new ArrayList<>();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Unkilled"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    f.player().getInventory().setStack(0, new ItemStack(Items.IRON_SWORD));
                    f.player().getInventory().selectedSlot = 0;
                    blaze[0] = FixtureGround.hostile(context, EntityType.BLAZE, new Vec3d(3.5, 6.1, 7.0));
                    blaze[0].setAiDisabled(true);
                    blaze[0].setNoGravity(true);
                    context.assertTrue(f.runtime.nativeFight(f.source, f.id, blaze[0].getUuid(), 0) == 1, "Fight requested");
                    begun[0] = context.getWorld().getTime();
                })
                .createAndAdd(() -> context.assertTrue(context.getWorld().getTime() - begun[0] >= 30, "The fight under way"))
                .createAndAdd(() -> blaze[0].discard())
                .createAndAdd(() -> {
                    Path directory = EncounterLog.directory(context.getWorld().getServer(), f.player().getUuid());
                    context.assertTrue(Files.isDirectory(directory), "The record's folder written");
                    try (var listing = Files.list(directory)) {
                        var file = listing.filter(p -> p.getFileName().toString().endsWith(".jsonl")).findFirst().orElse(null);
                        context.assertTrue(file != null, "The record written");
                        lines.clear();
                        lines.addAll(whole(context, file));
                    } catch (java.io.IOException failure) {
                        throw new RuntimeException(failure);
                    }
                    context.assertTrue(lines.size() > 5, "The record whole");
                })
                .createAndAdd(() -> {
                    JsonObject header = JsonParser.parseString(lines.getFirst()).getAsJsonObject();
                    context.assertTrue(header.get("outcome").getAsString().equals("The target was defeated or is gone"), "How it ended: " + header);
                    int placed = 0;
                    for (String line : lines.subList(1, lines.size())) {
                        context.assertTrue(!line.contains("killed target="), "Not written as killed: " + line);
                        JsonObject frame = JsonParser.parseString(line).getAsJsonObject(), self = frame.getAsJsonObject("self");
                        context.assertTrue(self.get("fireTicks").getAsInt() == 0, "Not on fire: " + line);
                        JsonObject seen = frame.getAsJsonArray("seen").get(0).getAsJsonObject();
                        if (!seen.get("visible").getAsBoolean()) {
                            context.assertTrue(seen.get("dy").isJsonNull(), "No place for a foe out of sight: " + line);
                            continue;
                        }
                        placed++;
                        context.assertTrue(Math.abs(self.get("x").getAsDouble() + seen.get("dx").getAsDouble() - blaze[0].getX()) < 0.01
                                && Math.abs(self.get("y").getAsDouble() + seen.get("dy").getAsDouble() - blaze[0].getY()) < 0.01
                                && Math.abs(self.get("z").getAsDouble() + seen.get("dz").getAsDouble() - blaze[0].getZ()) < 0.01, "Where it was: " + line);
                    }
                    context.assertTrue(placed > 5, "Seen in " + placed + " frames");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * The lines of a fight's record, once it is all there. It is written off the server's thread, in pieces, so a file read as it grows can end
     * in the middle of a frame (F-22c260): whole once its last line has its end and there are as many frames as its header says.
     */
    private static List<String> whole(TestContext context, Path file) {
        String text;
        try {
            text = new String(Files.readAllBytes(file), java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException failure) {
            throw new RuntimeException(failure);
        }
        context.assertTrue(text.endsWith("\n"), "The record's last line whole");
        List<String> lines = text.lines().toList();
        int frames = JsonParser.parseString(lines.getFirst()).getAsJsonObject().get("frames").getAsInt();
        context.assertTrue(frames == lines.size() - 1, "The record whole: " + (lines.size() - 1) + " of " + frames + " frames");
        return lines;
    }
}
