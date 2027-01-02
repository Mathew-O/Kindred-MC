package dev.kindred.sim;

import dev.kindred.core.atlas.Priors;
import dev.kindred.sim.ReplayVerdict.Verdict;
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
 * In plain terms: the failure corpus played in the simulator (F-35f), evaluated with exact original
 * corpus {@code kind} semantics ({@link ReplayVerdict}) alongside legacy survival-only metrics.
 *
 * Technical: {@code corpus <scenes folder> <out folder>}. Preserves {@code death}, {@code spell},
 * {@code respawn}, and {@code stuck} kinds verbatim. Reports {@link Verdict#UNAVAILABLE} whenever
 * the simulator lacks an observable required by {@code ReplayGameTests} (such as {@code goalProgressTick}
 * for {@code spell} scenes that neither die nor stay outside 8 blocks for half the budget).
 * Historical baseline {@code 9dfe82cf} predates F-27a21/F-27a22 and is tagged accordingly.
 */
public final class SimCorpus {
    /**
     * The ticks from a replay's start in which nothing hurts its player. The native replay makes its player a tick or two before the scene begins, and
     * the game lets nothing hurt a player for 60 ticks after it joins ({@code ServerPlayerEntity}'s joinInvulnerabilityTicks): 58 or 59 were left as
     * the scene began (docs/simulation-fidelity/join-shield.md). The replay's, not the game's at large: the player as it was recorded had no such shield.
     */
    static final int JOIN_SHIELD = 59;

    /** The shield's switch, for Java and Rust alike: {@code replay}, the default, as the native replay has it; {@code none}, as the recorded player had it. */
    static final String JOIN_SHIELD_SWITCH = "KINDRED_SIM_JOIN_SHIELD";

    static int joinShield(String choice) {
        return switch (choice == null || choice.isBlank() ? "replay" : choice.trim()) {
            case "replay" -> JOIN_SHIELD;
            case "none" -> 0;
            default -> throw new IllegalArgumentException(JOIN_SHIELD_SWITCH + " is replay or none, not " + choice);
        };
    }

    static final int CORNER = 48;

    record Played(
            String id,
            String game,
            String kind,
            String passRule,
            String baselineRuleVersion,
            int dropped,
            boolean survivalOnlyPass,
            Verdict verdict,
            double maxDistance,
            long outTicks,
            long outNoStep,
            int deaths,
            int stuck,
            String ended) { }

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

        // Legacy survival-only stats (kept strictly separate for backwards comparability).
        int survPass = 0, survDecided = 0, survAgree = 0, survFalsePass = 0, survFalseFail = 0;
        // Exact kind-aware verdict stats (excludes UNAVAILABLE from accuracy denominator).
        int vDecided = 0, vAgree = 0, vFalsePass = 0, vFalseFail = 0, vUnavailable = 0;
        int intermittent = 0, unknown = 0, totalPlayed = 0, droppedItems = 0;
        String baselineRuleVersion = "unknown";

        var lines = new ArrayList<String>();
        var bySurv = new LinkedHashMap<String, int[]>();
        var byKind = new LinkedHashMap<String, int[]>(); // [comparable, unavailable, agree, falsePass, falseFail]
        var survFalsePasses = new ArrayList<String>();
        var verdictFalsePasses = new ArrayList<String>();
        var unavailableIds = new ArrayList<String>();

        for (Played p : played) {
            if (p == null) continue;
            totalPlayed++;
            droppedItems += p.dropped();
            if (!"unknown".equals(p.baselineRuleVersion())) baselineRuleVersion = p.baselineRuleVersion();
            if (p.survivalOnlyPass()) survPass++;
            boolean counted = p.game().equals("pass") || p.game().equals("fail");
            if (p.game().equals("intermittent")) intermittent++;
            else if (!counted) unknown++;

            if (counted) {
                survDecided++;
                boolean survSame = p.game().equals("pass") == p.survivalOnlyPass();
                if (survSame) survAgree++;
                else if (p.survivalOnlyPass()) {
                    survFalsePass++;
                    survFalsePasses.add(p.id());
                } else {
                    survFalseFail++;
                }

                int[] ks = byKind.computeIfAbsent(p.kind(), k -> new int[5]);
                if (p.verdict() == Verdict.UNAVAILABLE || p.verdict() == Verdict.RUNNING) {
                    vUnavailable++;
                    ks[1]++;
                    unavailableIds.add(p.id());
                } else {
                    boolean vPass = p.verdict() == Verdict.ALIVE || p.verdict() == Verdict.OUT || p.verdict() == Verdict.GAINED;
                    boolean vSame = p.game().equals("pass") == vPass;
                    vDecided++;
                    ks[0]++;
                    if (vSame) {
                        vAgree++;
                        ks[2]++;
                    } else if (vPass) {
                        vFalsePass++;
                        ks[3]++;
                        verdictFalsePasses.add(p.id());
                    } else {
                        vFalseFail++;
                        ks[4]++;
                    }
                }
            }
            bySurv.computeIfAbsent(p.game() + " / " + (p.survivalOnlyPass() ? "sim pass" : "sim fail"), k -> new int[1])[0]++;
            boolean survSame = counted && p.game().equals("pass") == p.survivalOnlyPass();
            lines.add(String.format(Locale.ROOT,
                    "%s\tgame %s\tsim %s\tverdict %s\tkind %s\tdeaths %d\tstuck %d\tmaxDist %.1f\tout %d\tnoStep %d\t%s%s",
                    p.id(), p.game(), p.survivalOnlyPass() ? "pass" : "fail", p.verdict(), p.kind(),
                    p.deaths(), p.stuck(), p.maxDistance(), p.outTicks(), p.outNoStep(), p.ended(),
                    counted ? (survSame ? "\tagree" : "\tdiffer") : ""));
        }

        lines.add("");
        for (Map.Entry<String, int[]> e : bySurv.entrySet()) lines.add("survival-only " + e.getKey() + ": " + e.getValue()[0]);
        if (!survFalsePasses.isEmpty()) {
            lines.add("");
            lines.add("survival-only false passes: " + survFalsePasses.size());
            for (String id : survFalsePasses) lines.add("  " + id);
        }
        if (!verdictFalsePasses.isEmpty()) {
            lines.add("");
            lines.add("verdict false passes: " + verdictFalsePasses.size());
            for (String id : verdictFalsePasses) lines.add("  " + id);
        }

        String survRate = survDecided == 0 ? "unavailable" : String.format(Locale.ROOT, "%.1f%%", 100.0 * survAgree / survDecided);
        String vRate = vDecided == 0 ? "unavailable" : String.format(Locale.ROOT, "%.1f%%", 100.0 * vAgree / vDecided);
        String summary = String.format(Locale.ROOT,
                "%d scenes played (%d survival-pass, %d errored, baselineRule=%s); "
                        + "survival-only: %d/%d agree (%s; fp=%d, ff=%d; %d intermittent, %d unknown); "
                        + "kind-aware verdict: %d/%d agree (%s; fp=%d, ff=%d, unavailable=%d); dropped items: %d",
                totalPlayed, survPass, errors.get(), baselineRuleVersion,
                survAgree, survDecided, survRate, survFalsePass, survFalseFail, intermittent, unknown,
                vAgree, vDecided, vRate, vFalsePass, vFalseFail, vUnavailable, droppedItems);
        lines.add(summary);
        Files.write(out.resolve("agreement.txt"), lines, StandardCharsets.UTF_8);

        String traceProp = System.getProperty("kindred.sim.trace");
        Path traceDir = traceProp == null || traceProp.isBlank() ? null : Path.of(traceProp);
        if (traceDir != null) Files.createDirectories(traceDir);

        var json = new StringBuilder();
        json.append("{\n");
        json.append("  \"schemaVersion\": 3,\n");
        json.append("  \"baselineRuleVersion\": \"").append(esc(baselineRuleVersion)).append("\",\n");
        json.append("  \"loaded\": ").append(files.size()).append(",\n");
        json.append("  \"played\": ").append(totalPlayed).append(",\n");
        json.append("  \"errored\": ").append(errors.get()).append(",\n");
        // Legacy survival-only fields retained at top level for backwards compatibility with compare tool.
        json.append("  \"simPass\": ").append(survPass).append(",\n");
        json.append("  \"simFail\": ").append(totalPlayed - survPass).append(",\n");
        json.append("  \"comparable\": ").append(survDecided).append(",\n");
        json.append("  \"intermittent\": ").append(intermittent).append(",\n");
        json.append("  \"unknown\": ").append(unknown).append(",\n");
        json.append("  \"agree\": ").append(survAgree).append(",\n");
        json.append("  \"agreementRate\": ").append(survDecided == 0 ? "null" : String.format(Locale.ROOT, "%.6f", (double) survAgree / survDecided)).append(",\n");
        json.append("  \"falsePass\": ").append(survFalsePass).append(",\n");
        json.append("  \"falseFail\": ").append(survFalseFail).append(",\n");
        json.append("  \"droppedItems\": ").append(droppedItems).append(",\n");
        json.append("  \"verdictMetrics\": {\n");
        json.append("    \"comparable\": ").append(vDecided).append(",\n");
        json.append("    \"unavailable\": ").append(vUnavailable).append(",\n");
        json.append("    \"agree\": ").append(vAgree).append(",\n");
        json.append("    \"agreementRate\": ").append(vDecided == 0 ? "null" : String.format(Locale.ROOT, "%.6f", (double) vAgree / vDecided)).append(",\n");
        json.append("    \"falsePass\": ").append(vFalsePass).append(",\n");
        json.append("    \"falseFail\": ").append(vFalseFail).append(",\n");
        json.append("    \"falsePasses\": ").append(jsonArray(verdictFalsePasses)).append("\n");
        json.append("  },\n");
        json.append("  \"byKind\": {");
        int ki = 0;
        for (Map.Entry<String, int[]> e : byKind.entrySet()) {
            if (ki++ > 0) json.append(',');
            int[] v = e.getValue();
            json.append(String.format(Locale.ROOT,
                    "\n    \"%s\": {\"comparable\": %d, \"unavailable\": %d, \"agree\": %d, \"falsePass\": %d, \"falseFail\": %d}",
                    esc(e.getKey()), v[0], v[1], v[2], v[3], v[4]));
        }
        if (ki > 0) json.append("\n  ");
        json.append("},\n");
        json.append("  \"falsePasses\": ").append(jsonArray(survFalsePasses)).append(",\n");
        json.append("  \"unavailableScenes\": ").append(jsonArray(unavailableIds)).append(",\n");
        json.append("  \"scenes\": {");
        int si = 0;
        for (Played p : played) {
            if (p == null) continue;
            if (si++ > 0) json.append(',');
            json.append(String.format(Locale.ROOT,
                    "\n    \"%s\": {\"game\": \"%s\", \"kind\": \"%s\", \"verdict\": \"%s\", \"survivalPass\": %s, \"deaths\": %d, \"baselineRuleVersion\": \"%s\"}",
                    esc(p.id()), esc(p.game()), esc(p.kind()), p.verdict(), p.survivalOnlyPass(), p.deaths(), esc(p.baselineRuleVersion())));
        }
        if (si > 0) json.append("\n  ");
        json.append("}\n");
        json.append("}\n");
        Files.writeString(out.resolve("report.json"), json.toString(), StandardCharsets.UTF_8);

        System.out.println(summary);
    }

    private static String jsonArray(List<String> items) {
        var sb = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append('"').append(esc(items.get(i))).append('"');
        }
        return sb.append(']').toString();
    }

    private static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static Played play(Path file, Priors priors, Path out, AtomicInteger errors) {
        try {
            var fields = new LinkedHashMap<String, String>();
            var items = new LinkedHashMap<String, Integer>();
            var mobs = new ArrayList<String[]>();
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
            String kind = fields.getOrDefault("kind", "unknown");
            String passRule = fields.getOrDefault("pass_rule", "none");
            String baselineRuleVersion = fields.getOrDefault("baseline_rule_version",
                    ReplayVerdict.baselineRuleVersion(fields.getOrDefault("baseline_sha", "unknown")));
            int dropped = Integer.parseInt(fields.getOrDefault("dropped", "0"));
            String[] at = fields.get("at").split(" ");
            double sx = CORNER + Double.parseDouble(at[0]);
            double sy = oy + Double.parseDouble(at[1]);
            double sz = CORNER + Double.parseDouble(at[2]);
            int[] feet = {(int) Math.floor(sx), (int) Math.floor(sy), (int) Math.floor(sz)};
            world.tick = Long.parseLong(fields.get("time"));
            long ticks = Long.parseLong(fields.get("ticks"));
            var run = new SimRun(new SimRun.Config("corpus", id.hashCode(), ticks, SimRun.Start.FRESH, fields.get("name")), priors, world, feet, items);
            run.body(Float.parseFloat(fields.get("health")), Integer.parseInt(fields.get("food")), Float.parseFloat(fields.get("saturation")));
            run.trackOut(sx, sy, sz);
            run.joinShield(joinShield(System.getenv(JOIN_SHIELD_SWITCH)));
            if (fields.containsKey("air")) run.air(Integer.parseInt(fields.get("air")));
            run.difficulty(fields.getOrDefault("difficulty", "easy"));
            run.weather(Integer.parseInt(fields.getOrDefault("rain", "0")));
            for (String[] mob : mobs) {
                run.mob(mob[0], CORNER + Double.parseDouble(mob[1]), oy + Double.parseDouble(mob[2]), CORNER + Double.parseDouble(mob[3]), Float.parseFloat(mob[4]), Integer.parseInt(mob[5]));
            }
            String traceProp = System.getProperty("kindred.sim.trace");
            boolean tracing = traceProp != null && !traceProp.isBlank();
            Path traceFile = null;
            if (tracing) {
                Path traceDir = Path.of(traceProp);
                Files.createDirectories(traceDir);
                traceFile = traceDir.resolve(id + ".trace");
                run.enableTrace(traceFile);
            }
            var result = run.run();
            var outTracker = run.outTracker();
            // Its gain by the campaign's own counters, as SimRun reads them for its watchdog: the replay asks PortalRunCampaign.lastGain().
            Verdict verdict = ReplayVerdict.evaluate(
                    kind,
                    result.deaths(),
                    run.endTick(),
                    run.playedTicks(),
                    ticks,
                    outTracker,
                    run.gained(),
                    true,
                    run.completedSteps());
            if (tracing) {
                String summaryLine = String.format(Locale.ROOT,
                        "end %d %.6f %d %.6f %.6f %d %d %d %d %.6f %d %d %s %d %d %d%n",
                        result.deaths(), run.health(), run.food(), run.saturation(), run.exhaustion(),
                        run.airTicks(), run.burningTicks(),
                        run.endTick(), run.playedTicks(), outTracker.maxDistance(),
                        outTracker.ticks(run.endTick()), outTracker.noStep(), verdict,
                        run.at()[0], run.at()[1], run.at()[2]);
                run.closeTrace();
                Files.writeString(traceFile, run.traceText() + summaryLine, StandardCharsets.UTF_8);
            }
            Path folder = out.resolve(id);
            Files.createDirectories(folder);
            Files.writeString(folder.resolve("latest.log"), result.log(), StandardCharsets.UTF_8);
            String log = result.log();
            String last = log.isEmpty() ? "" : log.substring(log.lastIndexOf('\n', log.length() - 2) + 1).trim();
            return new Played(
                    id,
                    fields.get("outcome"),
                    kind,
                    passRule,
                    baselineRuleVersion,
                    dropped,
                    result.deaths() == 0,
                    verdict,
                    outTracker.maxDistance(),
                    outTracker.ticks(run.endTick()),
                    outTracker.noStep(),
                    result.deaths(),
                    result.stuck(),
                    last);
        } catch (IOException | RuntimeException failed) {
            errors.incrementAndGet();
            System.err.println(file + ": " + failed);
            return null;
        }
    }
}
