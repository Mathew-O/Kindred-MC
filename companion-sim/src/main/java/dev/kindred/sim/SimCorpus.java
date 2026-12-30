package dev.kindred.sim;

import dev.kindred.core.atlas.Priors;
import dev.kindred.sim.SimWorld.Block;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * In plain terms: the failure corpus played in the simulator (F-35f). Each scene a player died in on a server, its ground
 * and the player's state then, is staged in the simulator's world and played for as long as the corpus plays it; the
 * simulator's outcome (alive at the end or not) is set beside the game's, and the share where they agree is reported.
 *
 * Technical: {@code corpus <scenes folder> <out folder>}. The scenes are written by {@code tools/sim/corpus_scenes.py}
 * from the corpus on {@code main}, in the simulator's own block and item names; only those whose ground maps to blocks
 * the simulator knows are written. Each is staged in an empty {@link SimWorld}: bedrock at the bottom, the ground at its
 * own heights, its corner at 48, 48 of the square, and nothing else round it, as a GameTest's structure stands alone;
 * the hostile mobs captured with it stand where they stood, with the health they had.
 * The game's replay ({@code ReplayGameTests.play}) passes when the player is alive at the end of the scene's ticks; so
 * does the simulator's. A scene the game passed or failed on some runs and not others ("intermittent") or one without a
 * baseline label ("unknown") is played but not counted in the agreement. A zero comparable denominator reports
 * "unavailable", never 0.0%.
 */
public final class SimCorpus {
    static final int CORNER = 48;

    /** One scene: its id, the game's outcome, scene kind (death/stuck/other), dropped items, and how the simulator's run went. */
    record Played(String id, String game, String kind, int dropped, boolean simPassed, int deaths, int stuck, String ended) { }

    public static void main(String[] args) throws IOException {
        Path scenes = Path.of(args[0]), out = Path.of(args[1]);
        Files.createDirectories(out);
        var priors = Priors.standard();
        List<Path> files;
        try (var list = Files.list(scenes)) {
            files = list.filter(p -> p.getFileName().toString().endsWith(".scene")).sorted().toList();
        }
        var errors = new AtomicInteger();
        var played = files.parallelStream().map(file -> play(file, priors, out, errors)).toList();
        int agree = 0, decided = 0, simPass = 0, falsePass = 0, falseFail = 0;
        int intermittent = 0, unknown = 0, totalPlayed = 0, droppedItems = 0;
        var lines = new ArrayList<String>();
        var by = new LinkedHashMap<String, int[]>();
        var falsePasses = new ArrayList<String>();
        var byKind = new LinkedHashMap<String, int[]>(); // [decided, agree, falsePass, falseFail]
        for (Played p : played) {
            if (p == null) continue;
            totalPlayed++;
            droppedItems += p.dropped();
            if (p.simPassed()) simPass++;
            boolean counted = p.game().equals("pass") || p.game().equals("fail");
            boolean same = counted && p.game().equals("pass") == p.simPassed();
            if (p.game().equals("intermittent")) intermittent++;
            else if (!counted) unknown++;
            if (counted) {
                decided++;
                int[] ks = byKind.computeIfAbsent(p.kind(), k -> new int[4]);
                ks[0]++;
                if (same) {
                    agree++;
                    ks[1]++;
                } else if (p.simPassed()) {
                    falsePass++;
                    ks[2]++;
                    falsePasses.add(p.id());
                } else {
                    falseFail++;
                    ks[3]++;
                }
            }
            by.computeIfAbsent(p.game() + " / " + (p.simPassed() ? "sim pass" : "sim fail"), k -> new int[1])[0]++;
            lines.add(String.format(Locale.ROOT, "%s\tgame %s\tsim %s\tdeaths %d\tstuck %d\t%s%s", p.id(), p.game(), p.simPassed() ? "pass" : "fail",
                    p.deaths(), p.stuck(), p.ended(), counted ? (same ? "\tagree" : "\tdiffer") : ""));
        }
        lines.add("");
        for (Map.Entry<String, int[]> e : by.entrySet()) lines.add(e.getKey() + ": " + e.getValue()[0]);
        if (!falsePasses.isEmpty()) {
            lines.add("");
            lines.add("false passes (sim pass / game fail): " + falsePasses.size());
            for (String id : falsePasses) lines.add("  " + id);
        }
        String rate = decided == 0 ? "unavailable" : String.format(Locale.ROOT, "%.1f%%", 100.0 * agree / decided);
        String summary = String.format(Locale.ROOT,
                "%d scenes played (%d passed in the simulator, %d errored); %d with a game outcome of pass or fail "
                        + "(%d intermittent, %d unknown), %d agree: %s (false pass: %d, false fail: %d, dropped items: %d)",
                totalPlayed, simPass, errors.get(), decided, intermittent, unknown, agree, rate, falsePass, falseFail, droppedItems);
        lines.add(summary);
        Files.write(out.resolve("agreement.txt"), lines, StandardCharsets.UTF_8);

        var json = new StringBuilder();
        json.append("{\n");
        json.append("  \"schemaVersion\": 1,\n");
        json.append("  \"loaded\": ").append(files.size()).append(",\n");
        json.append("  \"played\": ").append(totalPlayed).append(",\n");
        json.append("  \"errored\": ").append(errors.get()).append(",\n");
        json.append("  \"simPass\": ").append(simPass).append(",\n");
        json.append("  \"simFail\": ").append(totalPlayed - simPass).append(",\n");
        json.append("  \"comparable\": ").append(decided).append(",\n");
        json.append("  \"intermittent\": ").append(intermittent).append(",\n");
        json.append("  \"unknown\": ").append(unknown).append(",\n");
        json.append("  \"agree\": ").append(agree).append(",\n");
        json.append("  \"agreementRate\": ").append(decided == 0 ? "null" : String.format(Locale.ROOT, "%.6f", (double) agree / decided)).append(",\n");
        json.append("  \"falsePass\": ").append(falsePass).append(",\n");
        json.append("  \"falseFail\": ").append(falseFail).append(",\n");
        json.append("  \"droppedItems\": ").append(droppedItems).append(",\n");
        json.append("  \"byKind\": {");
        int ki = 0;
        for (Map.Entry<String, int[]> e : byKind.entrySet()) {
            if (ki++ > 0) json.append(',');
            int[] v = e.getValue();
            json.append(String.format(Locale.ROOT, "\n    \"%s\": {\"comparable\": %d, \"agree\": %d, \"falsePass\": %d, \"falseFail\": %d}",
                    esc(e.getKey()), v[0], v[1], v[2], v[3]));
        }
        if (ki > 0) json.append("\n  ");
        json.append("},\n");
        json.append("  \"falsePasses\": [");
        for (int i = 0; i < falsePasses.size(); i++) {
            if (i > 0) json.append(", ");
            json.append('"').append(esc(falsePasses.get(i))).append('"');
        }
        json.append("]\n}\n");
        Files.writeString(out.resolve("report.json"), json.toString(), StandardCharsets.UTF_8);

        System.out.println(summary);
    }

    private static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static Played play(Path file, Priors priors, Path out, AtomicInteger errors) {
        try {
            var fields = new LinkedHashMap<String, String>();
            var items = new LinkedHashMap<String, Integer>();
            var mobs = new java.util.ArrayList<String[]>();
            var world = SimWorld.staged(file.getFileName().toString().hashCode());
            for (int x = 0; x < SimWorld.SIZE; x++) for (int z = 0; z < SimWorld.SIZE; z++) world.set(x, SimWorld.MIN_Y, z, Block.BEDROCK);
            int oy = 0;
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (String line : lines) {
                int space = line.indexOf(' ');
                String key = line.substring(0, space), value = line.substring(space + 1);
                if (key.equals("origin")) oy = Integer.parseInt(value.split(" ")[1]);
                if (key.equals("item")) {
                    String[] parts = value.split(" ");
                    items.merge(parts[0], Integer.parseInt(parts[1]), Integer::sum);
                } else if (key.equals("mob")) {
                    mobs.add(value.split(" "));
                } else if (key.equals("block")) {
                    String[] parts = value.split(" ");
                    world.set(CORNER + Integer.parseInt(parts[0]), oy + Integer.parseInt(parts[1]), CORNER + Integer.parseInt(parts[2]),
                            Block.valueOf(parts[3]));
                } else {
                    fields.put(key, value);
                }
            }
            String id = fields.get("id");
            String kind = fields.getOrDefault("kind", "death");
            int dropped = Integer.parseInt(fields.getOrDefault("dropped", "0"));
            String[] at = fields.get("at").split(" ");
            int[] feet = {CORNER + (int) Math.floor(Double.parseDouble(at[0])), oy + (int) Math.floor(Double.parseDouble(at[1])),
                    CORNER + (int) Math.floor(Double.parseDouble(at[2]))};
            world.tick = Long.parseLong(fields.get("time"));
            long ticks = Long.parseLong(fields.get("ticks"));
            var run = new SimRun(new SimRun.Config("corpus", id.hashCode(), ticks, SimRun.Start.FRESH, fields.get("name")), priors, world, feet, items);
            run.body(Float.parseFloat(fields.get("health")), Integer.parseInt(fields.get("food")), Float.parseFloat(fields.get("saturation")));
            if (fields.containsKey("air")) run.air(Integer.parseInt(fields.get("air")));
            for (String[] mob : mobs) {
                run.mob(mob[0], CORNER + Double.parseDouble(mob[1]), oy + Double.parseDouble(mob[2]), CORNER + Double.parseDouble(mob[3]), Float.parseFloat(mob[4]));
            }
            var result = run.run();
            Path folder = out.resolve(id);
            Files.createDirectories(folder);
            Files.writeString(folder.resolve("latest.log"), result.log(), StandardCharsets.UTF_8);
            String log = result.log();
            String last = log.isEmpty() ? "" : log.substring(log.lastIndexOf('\n', log.length() - 2) + 1).trim();
            return new Played(id, fields.get("outcome"), kind, dropped, result.deaths() == 0, result.deaths(), result.stuck(), last);
        } catch (IOException | RuntimeException failed) {
            errors.incrementAndGet();
            System.err.println(file + ": " + failed);
            return null;
        }
    }
}
