# Optional compute worker · design prompt for Claude

2026-12-30 · navigation and performance · proposal only

The [Rust simulation handoff](rust.md) covers offline tooling. This separate design question concerns runtime acceleration. No runtime port or performance gain is claimed.

## Resume prompt

> Inspect current main and PR #1272 for reusable code before proposing another workspace. Map Terrain, Navigator, RoutePlanner, NativeNavigator, PlayerRuntime, ActionArbiter, SkillRunner and SimRun. Measure the existing Java route cost and identify one bounded walking problem worth comparing. Include snapshot creation and transport in the cost.
>
> If runtime work is authorized, first compare a versioned, language-independent request and response over framed standard input and output with the Java-only path. Use immutable bounded observations. Run in shadow mode with no action authority. Test parity, cancellation, stale replies, timeout and worker loss. Preserve Java fallback and server-thread world access. Avoid JNI for the first comparison.
>
> Stop and document the result if end-to-end performance, correctness or tick latency worsens. Report reproducible commands and data before recommending a wider migration. Update this note with the actual branch and evidence.
