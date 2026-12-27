package dev.kindred.fabric;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTestBatch;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameRules;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * In plain terms: each batch of tests finds the server's difficulty, game rules and weather as the first one did,
 * whatever a test before it left, and a line says which batch left something.
 *
 * Technical: F-22c205. All three are the whole server's, and a test that set EASY and ended had every test after it in its
 * shard played on EASY (a crystal's blast took 5.58 where 9.17 was reckoned, #1027). Batches run one after another, so
 * what stands is read against what the first batch began with at the first step of each batch: by then what the last
 * batch's tests put back themselves, as they end or at that server tick's end, has been put back, and is not told. What a
 * batch sets for itself before it begins ({@code @BeforeBatch}) is its own and stays. The time of day is left alone.
 */
public final class ServerState {
    private static Difficulty difficulty;
    private static GameRules rules;
    private static boolean raining, thundering;
    /** The rules this batch is to begin with: the first's, and what its own {@code @BeforeBatch} set. */
    private static GameRules expected;
    private static String last = "", now = "";
    private static ServerWorld world;
    private static boolean pending;

    private ServerState() { }

    /** A batch is about to begin, before anything of its own is run or placed. */
    public static void nextBatch(ServerWorld in, GameTestBatch batch) {
        if (difficulty == null) {
            difficulty = in.getServer().getSaveProperties().getDifficulty();
            rules = in.getGameRules().copy();
            raining = in.getLevelProperties().isRaining();
            thundering = in.getLevelProperties().isThundering();
        }
        world = in;
        expected = rules;
        last = now;
        now = batch.id() + " (" + batch.states().stream().limit(4).map(net.minecraft.test.GameTestState::getTemplatePath).collect(Collectors.joining(", "))
                + (batch.states().size() > 4 ? " and " + (batch.states().size() - 4) + " more" : "") + ")";
        pending = true;
    }

    /**
     * What a batch sets for itself as it begins, run on the rules the first batch began with: so it reads those as the ones to
     * put back, and what it sets is told from what was left. What was left stays till the first step, to be told there.
     */
    public static void beforeBatch(ServerWorld in, Consumer<ServerWorld> own) {
        var live = in.getGameRules();
        var left = live.copy();
        var leftOver = differing(left, rules);
        copy(rules, live, leftOver, in);
        own.accept(in);
        expected = live.copy();
        var set = differing(expected, rules);
        leftOver.removeAll(set);
        copy(left, live, leftOver, in);
    }

    /** The first step of a batch: what is not as it should be is put back, and said. */
    static void firstStep() {
        if (!pending) return;
        pending = false;
        var server = world.getServer();
        List<String> left = new ArrayList<>();
        var is = server.getSaveProperties().getDifficulty();
        if (is != difficulty) {
            left.add("difficulty " + is.getName() + ", was " + difficulty.getName());
            server.setDifficulty(difficulty, true);
        }
        var live = world.getGameRules();
        var differing = differing(live, expected);
        for (var key : differing) left.add(key.getName() + " " + live.get(key) + ", was " + expected.get(key));
        copy(expected, live, differing, world);
        var properties = world.getLevelProperties();
        if (properties.isRaining() != raining || properties.isThundering() != thundering) {
            left.add("weather " + weather(properties.isRaining(), properties.isThundering()) + ", was " + weather(raining, thundering));
            world.setWeather(raining ? 0 : 12_000, raining ? 12_000 : 0, raining, thundering);
            world.setRainGradient(raining ? 1 : 0); // Now, not over the next hundred ticks.
            world.setThunderGradient(thundering ? 1 : 0);
        }
        if (!left.isEmpty()) KindredMod.LOGGER.info("Server state left behind and put back (F-22c205): {}; by {}, before {}", String.join("; ", left), last, now);
    }

    private static String weather(boolean rain, boolean thunder) {
        return thunder ? "thunder" : rain ? "rain" : "clear";
    }

    private static List<GameRules.Key<?>> differing(GameRules a, GameRules b) {
        List<GameRules.Key<?>> keys = new ArrayList<>();
        GameRules.accept(new GameRules.Visitor() {
            @Override public <T extends GameRules.Rule<T>> void visit(GameRules.Key<T> key, GameRules.Type<T> type) {
                if (!a.get(key).serialize().equals(b.get(key).serialize())) keys.add(key);
            }
        });
        return keys;
    }

    private static void copy(GameRules from, GameRules to, List<GameRules.Key<?>> keys, ServerWorld in) {
        if (keys.isEmpty()) return;
        GameRules.accept(new GameRules.Visitor() {
            @Override public <T extends GameRules.Rule<T>> void visit(GameRules.Key<T> key, GameRules.Type<T> type) {
                if (keys.contains(key)) to.get(key).setValue(from.get(key), in.getServer());
            }
        });
    }
}
