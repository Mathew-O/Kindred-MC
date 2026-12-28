package dev.kindred.fabric;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Comparator;
import java.util.Locale;

/**
 * In plain terms: three real deaths by magma cubes played again, to see whether an AI player that keeps away from a cube
 * it can't beat lives longer than one that fights it.
 *
 * <p>Technical: F-25c6w3's trial, run by hand and never by the build, on the lead's terms (28 December). The kept moments
 * 505 Sol 135271 (e40c20), 404 Sol 48098 and 404 Kindred 219646 (e40c21), {@value #TICKS} ticks each, eight plays a side:
 * main, and main with the keep-away of 17705960 unchanged. The marks, before any play:
 * <ul>
 *   <li>main dead in 14 of 24 or more, else the moments don't show the deaths;</li>
 *   <li>with the rule dead in a third of main's number or fewer: built; in more than two thirds: it rests for good;</li>
 *   <li>the rule's line in the last 200 ticks in 3 of 24 or fewer.</li>
 * </ul>
 * STAGED: every kept moment is. Besides: the start is shifted 0.15 blocks and turned up to 17.5 degrees by the play's
 * number ({@code KINDRED_PLAY}, 1 to 8, the same on both sides), as two plays of one start would be one; and as a kept
 * moment doesn't carry a mob's target, the nearest big cube is set on the player every 20 ticks until the first blow of
 * either. The box is 33 across with a wall round it, so no walk away is longer than some 16 blocks.
 */
public final class NativeCubeKeepAwayTrialGameTests implements FabricGameTest {
    static final int TICKS = 3600;

    @GameTest(templateName = "kindred_gametest:f25c6w3/sol-135271", batchId = "cubeTrialA", tickLimit = TICKS + 1200)
    public void sol505(TestContext context) { play(context, "505Sol", "sol-135271"); }

    @GameTest(templateName = "kindred_gametest:f25c6w3/sol-48098", batchId = "cubeTrialB", tickLimit = TICKS + 1200)
    public void sol404(TestContext context) { play(context, "404Sol", "sol-48098"); }

    @GameTest(templateName = "kindred_gametest:f25c6w3/kindred-219646", batchId = "cubeTrialC", tickLimit = TICKS + 1200)
    public void kindred404(TestContext context) { play(context, "404Kindred", "kindred-219646"); }

    private static void play(TestContext context, String label, String file) {
        String given = System.getenv("KINDRED_PLAY");
        int n = given == null ? 1 : Integer.parseInt(given);
        JsonObject replay;
        try {
            var path = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest")
                    .flatMap(mod -> mod.findPath("data/kindred_gametest/gametest/f25c6w3/" + file + ".json")).orElseThrow();
            replay = com.google.gson.JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException(label + ": the kept moment could not be read", unreadable);
        }
        var at = replay.getAsJsonArray("at");
        var moved = new JsonArray();
        moved.add(at.get(0).getAsDouble() + 0.15 * Math.cos(n * Math.PI / 4));
        moved.add(at.get(1).getAsDouble());
        moved.add(at.get(2).getAsDouble() + 0.15 * Math.sin(n * Math.PI / 4));
        replay.add("at", moved);
        replay.addProperty("yaw", replay.get("yaw").getAsFloat() + (n - 4.5f) * 5);
        MagmaCubeEntity[] cube = {null};
        float[] whole = {0};
        long[] start = {0};
        boolean[] blow = {false};
        ReplayGameTests.play(context, replay, "f25c6w3-" + file, n, TICKS, body -> {
            var cubes = body.getServerWorld().getEntitiesByClass(MagmaCubeEntity.class, body.getBoundingBox().expand(24), c -> c.isAlive() && c.getSize() >= 4);
            cubes.sort(Comparator.comparingDouble(body::squaredDistanceTo));
            if (cubes.isEmpty()) throw new net.minecraft.test.GameTestException(label + ": NOT TESTED, no big cube in the scene");
            cube[0] = cubes.getFirst();
            whole[0] = cube[0].getHealth();
            start[0] = body.getServerWorld().getTime();
            KindredMod.LOGGER.info("CUBETRIAL {} play {} is {}: at {}, health {}, room to stand {}; its cube {} off, health {}, {} big in 24", label, n, body.getName().getString(),
                    body.getPos(), body.getHealth(), body.getServerWorld().isSpaceEmpty(body), String.format(Locale.ROOT, "%.1f", body.distanceTo(cube[0])), whole[0], cubes.size());
        }, body -> {
            long now = body.getServerWorld().getTime() - start[0];
            if (!blow[0] && (cube[0].getHealth() < whole[0] || !cube[0].isAlive()
                    || body.getRecentDamageSource() != null && body.getRecentDamageSource().getAttacker() instanceof MagmaCubeEntity)) {
                blow[0] = true;
                KindredMod.LOGGER.info("CUBETRIAL {} play {} first blow at {}: the player's health {}, the cube's {}", label, n, now, body.getHealth(), cube[0].getHealth());
            }
            if (!blow[0] && now % 20 == 0) cube[0].setTarget(body);
            if (now % 5 == 0) tell(label, n, now, body);
            if (now < TICKS - 1) return null;
            KindredMod.LOGGER.info("CUBETRIAL {} play {} alive at {}: health {}", label, n, now, body.getHealth());
            return "";
        });
    }

    /** Where it stands and the nearest cube after it: read afterwards for how a keep-away went. */
    private static void tell(String label, int n, long now, ServerPlayerEntity body) {
        var after = body.getServerWorld().getEntitiesByClass(MagmaCubeEntity.class, body.getBoundingBox().expand(32), c -> c.isAlive() && c.getTarget() == body);
        after.sort(Comparator.comparingDouble(body::squaredDistanceTo));
        var near = after.isEmpty() ? null : after.getFirst();
        KindredMod.LOGGER.info("CUBEAT {} {} {} {} hp {} cubes {} near {} size {} seen {}", label, n, now,
                String.format(Locale.ROOT, "%.1f %.1f %.1f", body.getX(), body.getY(), body.getZ()), String.format(Locale.ROOT, "%.1f", body.getHealth()), after.size(),
                near == null ? "-" : String.format(Locale.ROOT, "%.1f", body.distanceTo(near)), near == null ? 0 : near.getSize(), near != null && body.canSee(near));
    }
}
