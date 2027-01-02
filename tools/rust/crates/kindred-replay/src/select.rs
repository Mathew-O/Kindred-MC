use serde::{Deserialize, Serialize};

/// Advisory change-aware validation plan (Phase 4).
/// Never replaces required full CI checks or qualifies Minecraft gameplay.
#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct ValidationPlan {
    pub schema_version: u32,
    pub advisory_only: bool,
    pub changed_files: Vec<String>,
    pub reasons: Vec<String>,
    pub tier1_fast: Vec<String>,
    pub tier2_accelerated: Vec<String>,
    pub tier3_native: Vec<String>,
    pub broadened: bool,
}

pub fn select_checks(changed_files: &[String]) -> ValidationPlan {
    let mut reasons = Vec::new();
    let mut tier1 = Vec::new();
    let mut tier2 = Vec::new();
    let mut tier3 = Vec::new();
    let mut broadened = false;

    let mut touches_core = false;
    let mut touches_sim = false;
    let mut touches_adapter = false;
    let mut touches_corpus = false;
    let mut touches_eval = false;
    let mut touches_dashboard = false;
    let mut touches_view = false;
    let mut touches_rust = false;
    let mut touches_docs_only = !changed_files.is_empty();
    let mut touches_unknown = false;

    for raw in changed_files {
        let p = raw.replace('\\', "/");
        if p.starts_with("docs/") || p.ends_with(".md") {
            continue;
        }
        touches_docs_only = false;
        if p.starts_with("companion-core/") {
            touches_core = true;
        } else if p.starts_with("companion-sim/") || p.starts_with("tools/sim/") {
            touches_sim = true;
        } else if p.starts_with("companion-server-adapter/") {
            touches_adapter = true;
        } else if p.starts_with("tools/corpus/") {
            touches_corpus = true;
        } else if p.starts_with("tools/eval/") {
            touches_eval = true;
        } else if p.starts_with("dashboard/") || p.starts_with("tools/dashboard/") {
            touches_dashboard = true;
        } else if p.starts_with("tools/view/") {
            touches_view = true;
        } else if p.starts_with("tools/rust/") {
            touches_rust = true;
        } else {
            touches_unknown = true;
        }
    }

    if changed_files.is_empty() || touches_unknown {
        broadened = true;
        reasons
            .push("ambiguous, build-wide, or empty diff: broadened to cover core/sim/tools".into());
    }
    if touches_docs_only {
        reasons.push(
            "docs-only change: check links/IDs/consistency without claiming runtime tests".into(),
        );
        tier1.push("python3 -m unittest discover -s tools/eval -k 'test_.*'".into());
    }
    if touches_core {
        reasons.push(
            "companion-core modified: affects planner/decisions shared by sim and live server"
                .into(),
        );
        tier1.push("./gradlew :companion-core:test".into());
        tier2.push("kindred replay --all --out run/sim/corpus".into());
        tier3.push("./gradlew :companion-server-adapter:runGametest".into());
    }
    if touches_sim {
        reasons.push(
            "companion-sim or tools/sim modified: check converter parity and corpus replay".into(),
        );
        tier1.push("python3 -m unittest discover -s tools/sim -v".into());
        tier2.push("kindred replay --all --out run/sim/corpus".into());
        tier3.push("tools/corpus/gate.sh".into());
    }
    if touches_adapter {
        reasons.push(
            "companion-server-adapter modified: native body/world behavior requires GameTests"
                .into(),
        );
        tier1.push("./gradlew :companion-server-adapter:test".into());
        tier2.push("kindred corpus validate".into());
        tier3.push("./gradlew :companion-server-adapter:runGametest".into());
    }
    if touches_corpus {
        reasons.push("tools/corpus modified: check baseline/pairing/gate unit tests".into());
        tier1.push("python3 -m unittest discover -s tools/corpus".into());
        tier2.push("kindred corpus validate".into());
        tier3.push("tools/corpus/gate.sh".into());
    }
    if touches_eval {
        reasons.push("tools/eval modified: check scoring and comparison unit tests".into());
        tier1.push("python3 -m unittest discover -s tools/eval".into());
        tier3.push("gh workflow run e40-probe.yml -f view=standard".into());
    }
    if touches_view {
        reasons.push("tools/view modified: check relay/recording/publisher security tests".into());
        tier1.push("python3 -m unittest discover -s tools/view/tests -v".into());
    }
    if touches_dashboard {
        reasons
            .push("dashboard or tools/dashboard modified: check build and Playwright tests".into());
        tier1.push("python3 -m unittest discover -s tools/dashboard/tests".into());
        tier1.push("cd dashboard && npm run build && npm test".into());
    }
    if touches_rust {
        reasons.push("tools/rust modified: check cargo fmt, clippy, and workspace tests".into());
        tier1.push(
            "cd tools/rust && cargo test && cargo clippy --all-targets -- -D warnings".into(),
        );
        tier2.push("kindred benchmark".into());
    }
    if broadened {
        for cmd in [
            "python3 -m unittest discover -s tools/sim -v",
            "python3 -m unittest discover -s tools/eval",
            "cd tools/rust && cargo test",
        ] {
            if !tier1.iter().any(|c| c == cmd) {
                tier1.push(cmd.into());
            }
        }
        let t2 = "kindred replay --all --out run/sim/corpus";
        if !tier2.iter().any(|c| c == t2) {
            tier2.push(t2.into());
        }
        let t3 = "./gradlew build :companion-server-adapter:runGametest";
        if !tier3.iter().any(|c| c == t3) {
            tier3.push(t3.into());
        }
    }

    ValidationPlan {
        schema_version: 1,
        advisory_only: true,
        changed_files: changed_files.to_vec(),
        reasons,
        tier1_fast: tier1,
        tier2_accelerated: tier2,
        tier3_native: tier3,
        broadened,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn docs_only_stays_lightweight() {
        let plan = select_checks(&["docs/rust-acceleration/HANDOFF.md".into()]);
        assert!(!plan.broadened);
        assert!(plan.advisory_only);
        assert!(plan.tier3_native.is_empty());
    }

    #[test]
    fn core_change_includes_all_three_tiers() {
        let plan =
            select_checks(&["companion-core/src/main/java/dev/kindred/core/Sight.java".into()]);
        assert!(!plan.broadened);
        assert!(plan
            .tier1_fast
            .iter()
            .any(|c| c.contains(":companion-core:test")));
        assert!(plan
            .tier2_accelerated
            .iter()
            .any(|c| c.contains("kindred replay")));
        assert!(plan.tier3_native.iter().any(|c| c.contains("runGametest")));
    }

    #[test]
    fn ambiguous_or_empty_diff_broadens() {
        let plan = select_checks(&[]);
        assert!(plan.broadened);
        assert!(!plan.tier1_fast.is_empty());
        assert!(!plan.tier2_accelerated.is_empty());
        assert!(!plan.tier3_native.is_empty());
    }
}
