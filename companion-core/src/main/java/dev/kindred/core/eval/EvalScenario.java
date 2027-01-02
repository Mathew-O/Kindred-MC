package dev.kindred.core.eval;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * In plain terms: the game an unattended evaluation run plays, as the operator wrote it in the {@code KINDRED_EVAL}
 * setting: which of the three starters play, toward which goal, whether they may break and place blocks, for how many
 * ticks, sprinted or not, with the optional model players on or off, whether they keep their things when they die, and
 * whether they learn their own lessons from their deaths and keep an atlas of the world.
 * Anything this cannot say is not an evaluation run; a person runs it by hand.
 *
 * Technical: F-26. {@code key=value} pairs separated by {@code ;}, spaces round them ignored: {@code starters}
 * (comma-separated canonical names), {@code goal} ({@code nether}, {@code end}, {@code dragon}, {@code none}),
 * {@code edits}, {@code sprint}, {@code strategist} and {@code voice} ({@code on}/{@code off}), {@code ticks} (1 to
 * ten million), {@code keep} ({@code inventory}/{@code none}), {@code lessons}, {@code atlas}, {@code rescue} and
 * {@code advice} ({@code on}/{@code off}, on unless said; E-46, F-30, F-29: with the strategist on, {@code advice=off}
 * asks it for rescue plans alone), {@code mode} ({@code survival}, the default, or {@code factions}: M-06i),
 * {@code players} (more AI players by name, comma-separated) and {@code founders} (with {@code mode=factions}: how many of
 * the players, the first in order, are set to found a faction at once, the others to wait to be asked) and {@code sleep}
 * ({@code on}/{@code off}, on unless said; E-70a: off keeps the nights as they were before it, for a clean comparison) and
 * {@code cap} (E-40c12a: each player's daily activity cap in whole hours, 1 to 24 as the operator's command takes it, set
 * through that command's own path once the players are in the world; not given, the cap is left as it is, the product's
 * default of two hours) and {@code resume} ({@code on}/{@code off}, off unless said; E-73: the operator's own resume of each
 * player once it is in the world, which takes a new player out of idle observing and gives it no goal). An unknown key, an unknown value or a key given twice is
 * refused. A run is earned only when nothing in it is handed out or kept: the starters spawn with empty inventories,
 * edits are on under the roaming policy and nothing is kept at death; every other run is staged.
 */
public record EvalScenario(List<String> starters, Goal goal, boolean edits, long ticks, boolean sprint,
                           boolean strategist, boolean voice, Keep keep, boolean lessons, boolean atlas, boolean rescue,
                           boolean advice, Mode mode, List<String> players, int founders, boolean sleep, int capHours, boolean resume) {
    /** What the starters are set to do. */
    public enum Goal { NETHER, END, DRAGON, NONE }

    /**
     * The world the run is played in: the default survival world, or a faction world (M-06i), the starters in it as
     * players who joined it, its locked rules audited from the World Record at the end.
     */
    public enum Mode { SURVIVAL, FACTIONS }

    /** What a death keeps: the inventory (the {@code keepInventory} rule), or nothing, as in survival. */
    public enum Keep { INVENTORY, NONE }

    /** Two hours of game time at twenty ticks a second. */
    public static final long DEFAULT_TICKS = 144_000;
    public static final long MAX_TICKS = 10_000_000;
    /** A daily activity cap's range in whole hours, as the operator's command takes it; {@link #NO_CAP} is none given. */
    public static final int MIN_CAP_HOURS = 1, MAX_CAP_HOURS = 24, NO_CAP = 0;
    private static final List<String> CANONICAL = List.of("Kindred", "Sol", "Echo");
    private static final Set<String> KEYS = Set.of("starters", "goal", "edits", "ticks", "sprint", "strategist", "voice", "keep", "lessons", "atlas", "rescue", "advice", "mode", "players", "founders", "sleep", "cap", "resume");

    public EvalScenario {
        starters = List.copyOf(starters);
        players = List.copyOf(players);
        if (starters.isEmpty()) throw new IllegalArgumentException("No starters");
        if (founders < 0 || founders > starters.size() + players.size()) throw new IllegalArgumentException("founders must be 0 to the number of players: " + founders);
        if (ticks < 1 || ticks > MAX_TICKS) throw new IllegalArgumentException("ticks must be 1 to " + MAX_TICKS + ": " + ticks);
        if (capHours != NO_CAP && (capHours < MIN_CAP_HOURS || capHours > MAX_CAP_HOURS)) {
            throw new IllegalArgumentException("cap must be " + MIN_CAP_HOURS + " to " + MAX_CAP_HOURS + " hours: " + capHours);
        }
    }

    /** The scenario {@code text} describes, its missing keys at their defaults; refused if anything in it is not understood. */
    public static EvalScenario parse(String text) {
        if (text == null || text.isBlank()) throw new IllegalArgumentException("Empty scenario");
        Map<String, String> pairs = new LinkedHashMap<>();
        for (String part : text.split(";")) {
            if (part.isBlank()) continue;
            int eq = part.indexOf('=');
            if (eq <= 0) throw new IllegalArgumentException("Not a key=value pair: '" + part.trim() + "'");
            String key = part.substring(0, eq).trim().toLowerCase(Locale.ROOT);
            String value = part.substring(eq + 1).trim();
            if (!KEYS.contains(key)) throw new IllegalArgumentException("Unknown key '" + key + "'");
            if (pairs.put(key, value) != null) throw new IllegalArgumentException("Key given twice: '" + key + "'");
        }
        List<String> starters = new ArrayList<>();
        for (String name : pairs.getOrDefault("starters", String.join(",", CANONICAL)).split(",")) {
            if (name.isBlank()) continue;
            String canonical = CANONICAL.stream().filter(c -> c.equalsIgnoreCase(name.trim())).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Not a starter: '" + name.trim() + "' (Kindred, Sol or Echo)"));
            if (starters.contains(canonical)) throw new IllegalArgumentException("Starter given twice: " + canonical);
            starters.add(canonical);
        }
        Goal goal = switch (pairs.getOrDefault("goal", "nether").toLowerCase(Locale.ROOT)) {
            case "nether" -> Goal.NETHER;
            case "end" -> Goal.END;
            case "dragon" -> Goal.DRAGON;
            case "none" -> Goal.NONE;
            default -> throw new IllegalArgumentException("Unknown goal '" + pairs.get("goal") + "' (nether, end, dragon or none)");
        };
        long ticks;
        try {
            ticks = Long.parseLong(pairs.getOrDefault("ticks", String.valueOf(DEFAULT_TICKS)));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("ticks is not a number: '" + pairs.get("ticks") + "'");
        }
        Keep keep = switch (pairs.getOrDefault("keep", "none").toLowerCase(Locale.ROOT)) {
            case "inventory" -> Keep.INVENTORY;
            case "none" -> Keep.NONE;
            default -> throw new IllegalArgumentException("Unknown keep '" + pairs.get("keep") + "' (inventory or none)");
        };
        Mode mode = switch (pairs.getOrDefault("mode", "survival").toLowerCase(Locale.ROOT)) {
            case "survival" -> Mode.SURVIVAL;
            case "factions" -> Mode.FACTIONS;
            default -> throw new IllegalArgumentException("Unknown mode '" + pairs.get("mode") + "' (survival or factions)");
        };
        // More AI players beside the starters, by name (M-06i's larger faction worlds): native players like the starters,
        // with no preset of their own. A name is 3 to 16 letters, digits or _, not a starter's, and given once.
        List<String> players = new ArrayList<>();
        for (String name : pairs.getOrDefault("players", "").split(",")) {
            String n = name.trim();
            if (n.isEmpty()) continue;
            if (!n.matches("[A-Za-z0-9_]{3,16}")) throw new IllegalArgumentException("Not a player's name: '" + n + "'");
            if (CANONICAL.stream().anyMatch(c -> c.equalsIgnoreCase(n))) throw new IllegalArgumentException(n + " is a starter: name it in starters");
            if (players.stream().anyMatch(p -> p.equalsIgnoreCase(n))) throw new IllegalArgumentException("Player given twice: " + n);
            players.add(n);
        }
        int founders;
        try {
            founders = Integer.parseInt(pairs.getOrDefault("founders", "0").trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("founders is not a number: '" + pairs.get("founders") + "'");
        }
        if (founders > 0 && mode != Mode.FACTIONS) throw new IllegalArgumentException("founders is for mode=factions");
        int capHours = NO_CAP;
        if (pairs.containsKey("cap")) {
            try {
                capHours = Integer.parseInt(pairs.get("cap"));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("cap is not a number of hours: '" + pairs.get("cap") + "'");
            }
            if (capHours < MIN_CAP_HOURS || capHours > MAX_CAP_HOURS) {
                throw new IllegalArgumentException("cap must be " + MIN_CAP_HOURS + " to " + MAX_CAP_HOURS + " hours: " + capHours);
            }
        }
        return new EvalScenario(starters, goal, onOff(pairs, "edits", true), ticks, onOff(pairs, "sprint", true),
                onOff(pairs, "strategist", false), onOff(pairs, "voice", false), keep, onOff(pairs, "lessons", true), onOff(pairs, "atlas", true),
                onOff(pairs, "rescue", true), onOff(pairs, "advice", true), mode, players, founders, onOff(pairs, "sleep", true), capHours,
                onOff(pairs, "resume", false));
    }

    private static boolean onOff(Map<String, String> pairs, String key, boolean fallback) {
        String value = pairs.get(key);
        if (value == null) return fallback;
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "on" -> true;
            case "off" -> false;
            default -> throw new IllegalArgumentException(key + " must be on or off: '" + value + "'");
        };
    }

    /** Nothing handed out or kept: empty inventories, edits on, nothing kept at death. Every other run is staged. */
    public boolean earned() {
        return edits && keep == Keep.NONE;
    }

    /** The scenario in the form {@link #parse} reads, every key given, in a fixed order. */
    public String asText() {
        return "starters=" + String.join(",", starters) + "; goal=" + goal.name().toLowerCase(Locale.ROOT)
                + "; edits=" + (edits ? "on" : "off") + "; ticks=" + ticks + "; sprint=" + (sprint ? "on" : "off")
                + "; strategist=" + (strategist ? "on" : "off") + "; voice=" + (voice ? "on" : "off")
                + "; keep=" + keep.name().toLowerCase(Locale.ROOT) + "; lessons=" + (lessons ? "on" : "off") + "; atlas=" + (atlas ? "on" : "off")
                + "; rescue=" + (rescue ? "on" : "off") + "; advice=" + (advice ? "on" : "off")
                + (mode == Mode.FACTIONS ? "; mode=factions" : "")
                + (players.isEmpty() ? "" : "; players=" + String.join(",", players))
                + (founders == 0 ? "" : "; founders=" + founders)
                + (sleep ? "" : "; sleep=off")
                + (capHours == NO_CAP ? "" : "; cap=" + capHours)
                + (resume ? "; resume=on" : "");
    }

    /** Every AI player of the run, the starters first, in the order they are made. */
    public List<String> everyone() {
        var all = new ArrayList<>(starters);
        all.addAll(players);
        return List.copyOf(all);
    }

    /**
     * Whether a model is asked for the stance and the questions (advice): only with {@code strategist=on} and
     * {@code advice} on. The voice is its own switch: {@code voice=on} with {@code strategist=off} gives the voice its
     * lines and asks nothing else of a model (RUNNER 2's keyed run, 2026-11-14).
     */
    public boolean askAdvice() { return strategist && advice; }

    /** Whether a model is asked for rescue plans (F-29): only with {@code strategist=on} and {@code rescue} on. */
    public boolean askRescue() { return strategist && rescue; }

    /** Whether the scenario sets the players' daily activity cap; without it the cap is the product's default, untouched. */
    public boolean capSet() { return capHours != NO_CAP; }
}
