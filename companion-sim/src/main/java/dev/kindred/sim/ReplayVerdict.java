package dev.kindred.sim;

/**
 * Pure, version-aware replay verdict evaluator mirroring {@code ReplayGameTests.Out} (F-27a, F-27a21, F-27a22)
 * without any Minecraft dependency. Distinguishes authoritative verdicts from {@link Verdict#UNAVAILABLE}
 * whenever the simulator lacks an observable required by the scene's pass rule (such as {@code goalProgressTick}).
 */
public final class ReplayVerdict {
    private ReplayVerdict() { }

    public enum Verdict {
        RUNNING,
        GAINED,
        OUT,
        ALIVE,
        FAILED,
        UNAVAILABLE
    }

    /** Exact mirror of {@code ReplayGameTests.Out}. */
    public static final class Out {
        public static final double ROUND = 8.0;
        private final double fx, fy, fz;
        private long since = -1;
        private long noStep = 0;
        private double maxDist = 0;

        public Out(double x, double y, double z) {
            this.fx = x;
            this.fy = y;
            this.fz = z;
        }

        /** Called once per simulated tick with player feet position and {@code withoutStep} state. */
        public void tick(double x, double y, double z, long tick, boolean withoutStep) {
            double dx = x - fx, dy = y - fy, dz = z - fz;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist > maxDist) maxDist = dist;
            if (dist <= ROUND) {
                since = -1;
                noStep = 0;
                return;
            }
            if (since < 0) since = tick;
            else if (withoutStep) noStep++;
        }

        public long since() { return since; }

        public long ticks(long tick) { return since < 0 ? 0 : tick - since; }

        public long noStep() { return noStep; }

        public double maxDistance() { return maxDist; }

        /** F-27a21 rule: out at the budget's end for at least half the budget, excluding ticks with no step. */
        public boolean passes(long tick, long budget) {
            return since >= 0 && ticks(tick) - noStep >= budget / 2;
        }

        /**
         * F-27a22 verdict. If {@code gainObservable} is false and {@code !passes(tick, budget)} at the budget end,
         * returns {@link Verdict#UNAVAILABLE} instead of falsely guessing {@link Verdict#FAILED}.
         */
        public Verdict verdict(long tick, long played, boolean gained, boolean gainObservable, long budget) {
            if (played <= budget && gained) return Verdict.GAINED;
            if (played < budget) return Verdict.RUNNING;
            if (passes(tick, budget)) return Verdict.OUT;
            return gainObservable ? Verdict.FAILED : Verdict.UNAVAILABLE;
        }
    }

    /**
     * Evaluate a finished replay strictly according to its original corpus {@code kind}.
     * <ul>
     *   <li>{@code death} / {@code respawn}: alive at end of budget ({@code deaths == 0}).</li>
     *   <li>{@code spell}: passes at a gain before any death and within its time ({@code gained}); dead, fails; else {@link Out#verdict}
     *       by F-27a21's and F-27a22's rules: {@code UNAVAILABLE} only where {@code gainObservable} is false and it is not out.</li>
     *   <li>{@code stuck}: legacy rule ({@code out.maxDistance() > 8.0 || completedSteps > 0}).</li>
     *   <li>anything else (e.g. {@code noStep} or unknown): {@link Verdict#UNAVAILABLE}.</li>
     * </ul>
     */
    public static Verdict evaluate(
            String kind,
            int deaths,
            long endTick,
            long played,
            long budget,
            Out out,
            boolean gained,
            boolean gainObservable,
            int completedSteps) {
        // The game ends a stuck spell's replay at its first gain: what comes after, a death too, is not in it. {@code gained} is one before any death and in time.
        if ("spell".equals(kind) && gained) return Verdict.GAINED;
        if (deaths > 0) return Verdict.FAILED;
        return switch (kind) {
            case "death", "respawn" -> Verdict.ALIVE;
            case "spell" -> out.verdict(endTick, played, gained, gainObservable, budget);
            case "stuck" -> (out.maxDistance() > Out.ROUND || completedSteps > 0) ? Verdict.OUT : Verdict.FAILED;
            default -> Verdict.UNAVAILABLE;
        };
    }

    public static String baselineRuleVersion(String baselineSha) {
        if ("9dfe82cf".equals(baselineSha) || "8eed834e".equals(baselineSha)) {
            return "pre_f27a21_f27a22";
        }
        if ("a7ef2cc3d".equals(baselineSha)) return "f27a21_f27a22";
        return "unknown";
    }
}
