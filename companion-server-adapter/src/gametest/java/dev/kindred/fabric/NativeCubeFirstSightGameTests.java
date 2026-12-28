package dev.kindred.fabric;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;

/**
 * In plain terms: an AI player at full health meets a big magma cube, as one did in a real run before it died. Does it
 * die here too?
 *
 * <p>Technical: F-25c6w's look for a stage, main alone, run by hand and never by the build, on the lead's terms (28
 * December). ECHO101 is e40c20's 101 Echo as it first had the cube 8 off, 511 ticks before its death at 239235.
 * Ten plays, {@value #TICKS} ticks each, one a server. The marks, before any play, of the dead by the cube, by what it
 * splits into, or in lava from one:
 * <ul>
 *   <li>7 or more of 10: a stage;</li>
 *   <li>3 or fewer: the cubes rest for good;</li>
 *   <li>4 to 6: the same ten on 303 Echo's place (e40c21, 122280), 7 or more there a stage, else they rest.</li>
 * </ul>
 * STAGED, all of it: the ground is built from the run's seed, 51 by 40 by 41, with a wall round it, and the player's own
 * bridge laid in it; the player stands on the bridge's end with 20 health, the food its console gives and the things its
 * kept moment has some 500 ticks on; one whole big cube stands where the fight's record first has it, set on the player
 * every 20 ticks until the first blow of either. In the game up to three more cubes were in sight during the fight; they
 * are left out. The start is shifted 0.15 blocks and turned by the play's number ({@code KINDRED_PLAY}).
 */
public final class NativeCubeFirstSightGameTests implements FabricGameTest {
    static final int TICKS = 3600;

    @GameTest(templateName = "kindred_gametest:f25c6w3/echo-101", batchId = "cubeFirstSight", tickLimit = TICKS + 1200)
    public void echo101(TestContext context) { play(context, "ECHO101", "echo-101", new double[] {-91.4, 49, -10.2}); }

    /** {@code cubeAt}: the cube's place in the game's own coordinates. */
    static void play(TestContext context, String label, String file, double[] cubeAt) {
        String given = System.getenv("KINDRED_PLAY");
        int n = given == null ? 1 : Integer.parseInt(given);
        JsonObject replay;
        try {
            var path = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest")
                    .flatMap(mod -> mod.findPath("data/kindred_gametest/gametest/f25c6w3/" + file + ".json")).orElseThrow();
            replay = com.google.gson.JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException(label + ": the stage could not be read", unreadable);
        }
        var at = replay.getAsJsonArray("at");
        var origin = replay.getAsJsonArray("origin");
        double[] away = new double[3]; // From the player's unshifted place to the cube's.
        for (int i = 0; i < 3; i++) away[i] = cubeAt[i] - origin.get(i).getAsDouble() - at.get(i).getAsDouble();
        double sx = 0.15 * Math.cos(n * Math.PI / 5), sz = 0.15 * Math.sin(n * Math.PI / 5);
        var moved = new JsonArray();
        moved.add(at.get(0).getAsDouble() + sx);
        moved.add(at.get(1).getAsDouble());
        moved.add(at.get(2).getAsDouble() + sz);
        replay.add("at", moved);
        replay.addProperty("yaw", replay.get("yaw").getAsFloat() + (n - 5.5f) * 4);
        MagmaCubeEntity[] cube = {null};
        float[] whole = {0};
        long[] start = {0};
        boolean[] blow = {false};
        ReplayGameTests.play(context, replay, "f25c6w3-" + file, n, TICKS, body -> {
            var world = body.getServerWorld();
            cube[0] = EntityType.MAGMA_CUBE.create(world);
            cube[0].setSize(4, true);
            cube[0].refreshPositionAndAngles(body.getX() - sx + away[0], body.getY() + away[1], body.getZ() - sz + away[2], 0, 0);
            cube[0].setPersistent();
            world.spawnEntity(cube[0]);
            cube[0].setTarget(body);
            whole[0] = cube[0].getHealth();
            start[0] = world.getTime();
            KindredMod.LOGGER.info("CUBETRIAL {} play {} is {}: at {}, health {}, room to stand {}; its cube {} off, health {}, room for it {}, in sight {}; food {}, armour {}", label, n,
                    body.getName().getString(), body.getPos(), body.getHealth(), world.isSpaceEmpty(body), String.format(Locale.ROOT, "%.1f", body.distanceTo(cube[0])), whole[0],
                    world.isSpaceEmpty(cube[0]), body.canSee(cube[0]), body.getHungerManager().getFoodLevel(), body.getArmor());
        }, body -> {
            long now = body.getServerWorld().getTime() - start[0];
            if (!blow[0] && (cube[0].getHealth() < whole[0] || !cube[0].isAlive()
                    || body.getRecentDamageSource() != null && body.getRecentDamageSource().getAttacker() instanceof MagmaCubeEntity)) {
                blow[0] = true;
                KindredMod.LOGGER.info("CUBETRIAL {} play {} first blow at {}: the player's health {}, the cube's {}", label, n, now, body.getHealth(), cube[0].getHealth());
            }
            if (!blow[0] && now % 20 == 0) cube[0].setTarget(body);
            if (now % 5 == 0) NativeCubeKeepAwayTrialGameTests.tell(label, n, now, body);
            if (now < TICKS - 1) return null;
            KindredMod.LOGGER.info("CUBETRIAL {} play {} alive at {}: health {}", label, n, now, body.getHealth());
            return "";
        });
    }
}
