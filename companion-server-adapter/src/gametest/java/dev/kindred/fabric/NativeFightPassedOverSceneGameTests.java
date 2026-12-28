package dev.kindred.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.Vec3d;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * In plain terms: having failed three times at a fight across a ledge, a player goes on with the next thing it has to do; it does not stand there and be shot at.
 *
 * Told, not a bar, and kept out of the suite: in the game's own ground main gets away by itself in some plays, by a jump off the ledge or its walk home. The proof is
 * {@link NativeFightPassedOverGameTests}.
 *
 * Technical: F-25c6i34. The End trip's plan gave the fight it had just set aside, and the campaign dropped the whole plan for it. STAGED, by {@link ReplayGameTests}, on ground the
 * game captured: e40c16's 303 Sol, whose last fight before such a stand began at tick 166266. The capture is of its death, 1,451 ticks later; the player's place, health and food and
 * the blaze's place are set back to that fight's record, with the three meat it then ate, and nothing is set aside yet. The blaze is let be: it shoots, drifts and may be lost from sight.
 * <ul>
 *   <li><b>THE BLAZE</b>: as above.</li>
 *   <li><b>THE ENDERMAN</b>: the same, the blaze taken away and an enderman held still in its place, its AI off, the player with the rods it needs and 20 health: at the pearls' stage.</li>
 * </ul>
 * The time judged is the {@value #WATCHED} ticks after the third fight's end. Passes when the player is alive at their end and never stood more than {@value #STOOD} ticks within a
 * block of one place with its foe in plain view, no fight under way. The ticks of a meal are not counted: it eats there first, on main too, and no plan decides that. Fails also when a
 * fight is passed over before the third has ended.
 */
public final class NativeFightPassedOverSceneGameTests implements FabricGameTest {
    static final int WATCHED = 1200, STOOD = 40;
    private static final String SCENE = "f25c6i34/sol-166266";

    @GameTest(templateName = "kindred_gametest:" + SCENE, batchId = "passedOverSceneBlaze", tickLimit = 3100)
    public void aBlazeItFailedToGetAtIsPassedOverForItsNextStep(TestContext context) { run(context, "blaze", replay -> { }, body -> { }); }

    @GameTest(templateName = "kindred_gametest:" + SCENE, batchId = "passedOverSceneEnderman", tickLimit = 3100)
    public void anEndermanItFailedToGetAtIsPassedOverForItsNextStep(TestContext context) {
        run(context, "enderman", replay -> {
            replay.addProperty("health", 20);
            replay.addProperty("food", 20);
            replay.getAsJsonArray("inventory").add(JsonParser.parseString("{\"slot\": 23, \"stack\": {\"id\": \"minecraft:blaze_rod\", \"count\": 8}}"));
        }, body -> {
            var world = body.getServerWorld();
            for (var blaze : world.getEntitiesByClass(BlazeEntity.class, body.getBoundingBox().expand(40), b -> true)) {
                Vec3d at = blaze.getPos();
                blaze.discard();
                var enderman = EntityType.ENDERMAN.create(world);
                enderman.refreshPositionAndAngles(at.x, at.y, at.z, 90, 0);
                enderman.setAiDisabled(true);
                enderman.setPersistent();
                world.spawnEntity(enderman);
            }
        });
    }

    private static void run(TestContext context, String kind, Consumer<JsonObject> state, Consumer<ServerPlayerEntity> staged) {
        JsonObject replay;
        try (var in = NativeFightPassedOverSceneGameTests.class.getResourceAsStream("/data/kindred_gametest/gametest/" + SCENE + ".json")) {
            replay = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException(SCENE, unreadable);
        }
        state.accept(replay);
        List<String>[] lines = new List[1];
        Class<? extends LivingEntity> foe = kind.equals("blaze") ? BlazeEntity.class : net.minecraft.entity.mob.EndermanEntity.class;
        int[] tick = {0}, end = {-1}, stood = {0}, longest = {0}, seen = {0};
        float[] least = {20};
        Vec3d[] place = {null};
        String[] verdict = {null};
        ReplayGameTests.play(context, replay, "f25c6i34-" + kind, 1, replay.get("ticks").getAsInt(), body -> {
            lines[0] = NativeBlazeHurtGameTests.watch(context, body.getName().getString(), "F-25c6i34");
            staged.accept(body);
        }, body -> {
            if (verdict[0] != null) return verdict[0];
            tick[0]++;
            String name = body.getName().getString();
            long begun = lines[0].stream().filter(l -> l.startsWith(name + " fight starts with ")).count(), ended = lines[0].stream().filter(l -> l.startsWith(name + " fight ends ")).count();
            boolean passed = lines[0].stream().anyMatch(l -> l.startsWith("F-25c6i34: " + name + " passes over"));
            if (end[0] < 0) {
                if (passed) return verdict[0] = "A fight passed over after " + ended + " fights";
                if (ended >= 3) end[0] = tick[0];
                return null;
            }
            least[0] = Math.min(least[0], body.getHealth());
            boolean inSight = !body.getServerWorld().getEntitiesByClass(foe, body.getBoundingBox().expand(32), mob -> mob.isAlive() && ((MobEntity) mob).canSee(body)).isEmpty();
            if (inSight) seen[0]++;
            if (!inSight || begun > ended || place[0] == null || body.getPos().distanceTo(place[0]) > 1) {
                place[0] = body.getPos();
                stood[0] = 0;
            } else if (!(body.isUsingItem() && body.getActiveItem().contains(DataComponentTypes.FOOD))) {
                longest[0] = Math.max(longest[0], ++stood[0]);
            }
            if (tick[0] - end[0] < WATCHED) return null;
            String told = String.format(Locale.ROOT, "%d fights by tick %d; the longest stand %d ticks; in its sight %d of %d; least health %.1f, at the end %.1f; passed over %s", ended, end[0], longest[0], seen[0],
                    WATCHED, least[0], body.getHealth(), passed);
            verdict[0] = longest[0] > STOOD ? "Stood in its sight: " + told : "";
            KindredMod.LOGGER.info("Passed-over scene ({}): {}; {}", kind, verdict[0].isEmpty() ? "PASS" : "FAIL", told);
            return verdict[0];
        });
    }
}
