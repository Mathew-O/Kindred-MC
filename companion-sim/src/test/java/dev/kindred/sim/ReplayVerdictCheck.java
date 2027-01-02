package dev.kindred.sim;

import dev.kindred.sim.ReplayVerdict.Out;
import dev.kindred.sim.ReplayVerdict.Verdict;

/**
 * Pure boundary checks for {@link ReplayVerdict} (no JUnit or Minecraft dependency).
 * Run via: {@code java -cp <classes> dev.kindred.sim.ReplayVerdictCheck}.
 */
public final class ReplayVerdictCheck {
    private static int checks = 0;

    public static void main(String[] args) {
        distanceBoundaryAndReset();
        withoutStepSubtractionAndHalfBudget();
        gainedCutoffAndUnavailable();
        evaluateByKindAndDeaths();
        baselineEraTagging();
        System.out.println("ReplayVerdictCheck: " + checks + " checks passed");
    }

    private static void distanceBoundaryAndReset() {
        Out out = new Out(0, 64, 0);
        // Exactly at ROUND = 8.0 stays inside.
        out.tick(8.0, 64, 0, 10, false);
        eq(out.since(), -1L, "exactly 8.0 must not start out timer");
        eq(out.ticks(10), 0L, "ticks at 8.0 must be 0");

        // Stepping past 8.0 starts timer and tracks withoutStep.
        out.tick(8.01, 64, 0, 11, false);
        eq(out.since(), 11L, "past 8.0 must start timer");
        out.tick(10.0, 64, 0, 12, true);
        eq(out.noStep(), 1L, "subsequent withoutStep increments noStep");

        // Re-entering <= 8.0 resets both since and noStep.
        out.tick(5.0, 64, 0, 13, true);
        eq(out.since(), -1L, "re-entry resets since");
        eq(out.noStep(), 0L, "re-entry resets noStep");
        check(out.maxDistance() >= 10.0, "maxDistance preserves peak excursion");
    }

    private static void withoutStepSubtractionAndHalfBudget() {
        long budget = 3600;
        Out out = new Out(0, 64, 0);
        out.tick(9.0, 64, 0, 0, false);
        // 1800 ticks out, 1 tick withoutStep => net 1799 < 1800 -> fails.
        for (long t = 1; t <= 1800; t++) {
            out.tick(9.0, 64, 0, t, t == 500);
        }
        eq(out.ticks(1800), 1800L, "raw ticks out");
        eq(out.noStep(), 1L, "one noStep tick");
        check(!out.passes(1800, budget), "1799 net ticks must fail half-budget (1800)");

        // One more productive tick => net 1800 == budget / 2 -> passes.
        out.tick(9.0, 64, 0, 1801, false);
        check(out.passes(1801, budget), "1800 net ticks must pass half-budget (1800)");

        // First tick out with withoutStep=true sets since without incrementing noStep (matches ReplayGameTests).
        Out firstNoStep = new Out(0, 64, 0);
        firstNoStep.tick(9.0, 64, 0, 100, true);
        eq(firstNoStep.since(), 100L, "first out tick sets since");
        eq(firstNoStep.noStep(), 0L, "first out tick does not increment noStep");
    }

    private static void gainedCutoffAndUnavailable() {
        long budget = 3600;
        Out out = new Out(0, 64, 0);
        out.tick(2.0, 64, 0, 100, false);

        // Before budget end without gain -> RUNNING.
        eq(out.verdict(100, 100, false, true, budget), Verdict.RUNNING, "running before budget");
        eq(out.verdict(100, 100, false, false, budget), Verdict.RUNNING, "running even if gain unobservable");

        // Gain at played == budget -> GAINED (F-27a22 inclusive boundary).
        eq(out.verdict(3600, budget, true, true, budget), Verdict.GAINED, "gain at budget passes");

        // Gain after budget (played == budget + 1) does NOT count as GAINED.
        eq(out.verdict(3601, budget + 1, true, true, budget), Verdict.FAILED, "gain after budget fails when observable");
        eq(out.verdict(3601, budget + 1, true, false, budget), Verdict.UNAVAILABLE, "gain after budget unavailable when unobservable");

        // At budget end, !passes and gainObservable=false -> UNAVAILABLE; true -> FAILED.
        eq(out.verdict(3600, budget, false, false, budget), Verdict.UNAVAILABLE, "spell unobservable -> UNAVAILABLE");
        eq(out.verdict(3600, budget, false, true, budget), Verdict.FAILED, "spell observable -> FAILED");

        // At budget end, passes -> OUT even when gainObservable=false.
        Out passedOut = new Out(0, 64, 0);
        passedOut.tick(10.0, 64, 0, 0, false);
        passedOut.tick(10.0, 64, 0, 1800, false);
        eq(passedOut.verdict(1800, budget, false, false, budget), Verdict.OUT, "OUT overrides unobservable gain");
    }

    private static void evaluateByKindAndDeaths() {
        Out staying = new Out(0, 64, 0);
        staying.tick(0, 64, 0, 3600, false);

        eq(ReplayVerdict.evaluate("death", 0, 1200, 1200, 1200, staying, false, false, 0), Verdict.ALIVE, "death alive");
        eq(ReplayVerdict.evaluate("death", 1, 1200, 1200, 1200, staying, false, false, 0), Verdict.FAILED, "death died");
        eq(ReplayVerdict.evaluate("respawn", 0, 1200, 1200, 1200, staying, false, false, 0), Verdict.ALIVE, "respawn alive");
        eq(ReplayVerdict.evaluate("respawn", 1, 1200, 1200, 1200, staying, false, false, 0), Verdict.FAILED, "respawn died");

        // Death fails even a spell scene.
        Out escaped = new Out(0, 64, 0);
        escaped.tick(12, 64, 0, 0, false);
        escaped.tick(12, 64, 0, 2000, false);
        eq(ReplayVerdict.evaluate("spell", 1, 2000, 3600, 3600, escaped, false, false, 0), Verdict.FAILED, "death fails spell");
        eq(ReplayVerdict.evaluate("spell", 0, 2000, 3600, 3600, escaped, false, false, 0), Verdict.OUT, "spell out passes");
        eq(ReplayVerdict.evaluate("spell", 0, 3600, 3600, 3600, staying, false, true, 5), Verdict.FAILED, "spell neither out nor gained fails");
        eq(ReplayVerdict.evaluate("spell", 0, 3605, 3605, 3600, staying, true, true, 0), Verdict.GAINED, "a gain in time passes, its last step running over");
        eq(ReplayVerdict.evaluate("spell", 1, 3600, 3600, 3600, staying, true, true, 0), Verdict.GAINED, "a gain before a death ends the replay there");
        eq(ReplayVerdict.evaluate("death", 1, 1200, 1200, 1200, staying, true, true, 0), Verdict.FAILED, "a gain is nothing to a death's scene");
        eq(ReplayVerdict.evaluate("spell", 0, 3600, 3600, 3600, staying, false, false, 5), Verdict.UNAVAILABLE, "completed steps must NOT turn spell into pass");

        // Legacy stuck kind stays distinct.
        eq(ReplayVerdict.evaluate("stuck", 0, 3600, 3600, 3600, staying, false, false, 1), Verdict.OUT, "legacy stuck allows completedSteps");
        eq(ReplayVerdict.evaluate("stuck", 0, 3600, 3600, 3600, staying, false, false, 0), Verdict.FAILED, "legacy stuck fails with no move/step");

        // Unsupported kinds explicitly return UNAVAILABLE.
        eq(ReplayVerdict.evaluate("noStep", 0, 1200, 1200, 1200, escaped, true, true, 5), Verdict.UNAVAILABLE, "noStep unavailable");
        eq(ReplayVerdict.evaluate("unknown", 0, 1200, 1200, 1200, escaped, true, true, 5), Verdict.UNAVAILABLE, "unknown unavailable");
    }

    private static void baselineEraTagging() {
        eq(ReplayVerdict.baselineRuleVersion("9dfe82cf"), "pre_f27a21_f27a22", "9dfe82cf era");
        eq(ReplayVerdict.baselineRuleVersion("8eed834e"), "pre_f27a21_f27a22", "8eed834e era");
        eq(ReplayVerdict.baselineRuleVersion("deadbeef"), "unknown", "unknown sha era");
    }

    private static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError("FAILED: " + msg);
    }

    private static void eq(Object actual, Object expected, String msg) {
        checks++;
        if (!expected.equals(actual)) {
            throw new AssertionError("FAILED: " + msg + " (expected " + expected + ", got " + actual + ")");
        }
    }
}
