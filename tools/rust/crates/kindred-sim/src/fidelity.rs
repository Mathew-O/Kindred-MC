//! Versioned native telemetry parse, alignment, and comparison against Java sim traces.
//! Native Minecraft remains authoritative. Missing traces are unavailable, never inferred.

use crate::engine::{parse_trace_file, TraceState};
use serde::{Deserialize, Serialize};
use serde_json::Value;
use std::fs;
use std::path::{Path, PathBuf};

pub const NATIVE_TELEMETRY_SCHEMA: &str = "kindred.native.telemetry";
pub const NATIVE_TELEMETRY_VERSION: u32 = 1;

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct NativeHeader {
    pub schema: String,
    pub version: u32,
    pub scene: String,
    pub run: u32,
    #[serde(default)]
    pub observed: bool,
    #[serde(default)]
    pub source: Option<String>,
    #[serde(default)]
    pub kind: Option<String>,
    #[serde(default)]
    pub difficulty: Option<String>,
    #[serde(default)]
    pub capture_cause: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct NativeSample {
    pub t: i64,
    pub health: f32,
    pub food: i32,
    pub saturation: f32,
    pub air: i32,
    pub fire: i32,
    pub x: f64,
    pub y: f64,
    pub z: f64,
    #[serde(default)]
    pub on_ground: bool,
    #[serde(default)]
    pub in_water: bool,
    #[serde(default)]
    pub submerged: bool,
    #[serde(default)]
    pub dead: bool,
    #[serde(default)]
    pub hurt_time: i32,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct NativeEnd {
    pub verdict: String,
    pub alive: bool,
    #[serde(default)]
    pub cause: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct NativeTrace {
    pub header: NativeHeader,
    pub samples: Vec<NativeSample>,
    pub hurts: Vec<NativeHurt>,
    pub end: Option<NativeEnd>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct NativeHurt {
    pub t: i64,
    pub health: f32,
    pub delta: f32,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct FieldDelta {
    pub field: String,
    pub native: String,
    pub sim: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Divergence {
    pub scene: String,
    pub native_t: i64,
    pub sim_tick: Option<i64>,
    pub fields: Vec<FieldDelta>,
    pub evidence: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct SceneComparison {
    pub scene: String,
    pub native_present: bool,
    pub sim_present: bool,
    pub aligned_samples: usize,
    pub first_divergence: Option<Divergence>,
    pub native_end: Option<NativeEnd>,
    pub sim_alive: Option<bool>,
    pub note: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct FidelityReport {
    pub schema: String,
    pub version: u32,
    pub compared: usize,
    pub native_missing: usize,
    pub sim_missing: usize,
    pub diverged: usize,
    pub agreed: usize,
    pub scenes: Vec<SceneComparison>,
    pub note: String,
}

pub fn parse_native_jsonl(text: &str) -> Result<NativeTrace, String> {
    let mut header = None;
    let mut samples = Vec::new();
    let mut hurts = Vec::new();
    let mut end = None;
    for (lineno, raw) in text.lines().enumerate() {
        let line = raw.trim();
        if line.is_empty() {
            continue;
        }
        let value: Value = serde_json::from_str(line)
            .map_err(|e| format!("native telemetry line {}: {e}", lineno + 1))?;
        if value.get("schema").and_then(|v| v.as_str()) == Some(NATIVE_TELEMETRY_SCHEMA) {
            let parsed: NativeHeader = serde_json::from_value(value)
                .map_err(|e| format!("native telemetry header line {}: {e}", lineno + 1))?;
            if parsed.version == 0 || parsed.version > NATIVE_TELEMETRY_VERSION {
                return Err(format!(
                    "unsupported native telemetry version {} (supports 1..={NATIVE_TELEMETRY_VERSION})",
                    parsed.version
                ));
            }
            header = Some(parsed);
            continue;
        }
        if value.get("end").and_then(|v| v.as_bool()) == Some(true) {
            end = Some(NativeEnd {
                verdict: value
                    .get("verdict")
                    .and_then(|v| v.as_str())
                    .unwrap_or("unknown")
                    .to_string(),
                alive: value.get("alive").and_then(|v| v.as_bool()).unwrap_or(false),
                cause: value
                    .get("cause")
                    .and_then(|v| v.as_str())
                    .map(|s| s.to_string()),
            });
            continue;
        }
        if value.get("event").and_then(|v| v.as_str()) == Some("hurt") {
            hurts.push(NativeHurt {
                t: value.get("t").and_then(|v| v.as_i64()).unwrap_or(0),
                health: value.get("health").and_then(|v| v.as_f64()).unwrap_or(0.0) as f32,
                delta: value.get("delta").and_then(|v| v.as_f64()).unwrap_or(0.0) as f32,
            });
            continue;
        }
        if value.get("t").is_some() && value.get("health").is_some() {
            let sample: NativeSample = serde_json::from_value(value)
                .map_err(|e| format!("native telemetry sample line {}: {e}", lineno + 1))?;
            samples.push(sample);
        }
    }
    let header = header.ok_or_else(|| "native telemetry missing schema header".to_string())?;
    if !header.observed {
        return Err("native telemetry header is not marked observed".into());
    }
    Ok(NativeTrace {
        header,
        samples,
        hurts,
        end,
    })
}

fn native_at_or_before(samples: &[NativeSample], native_t: i64) -> Option<&NativeSample> {
    samples.iter().rev().find(|s| s.t <= native_t)
}

fn compare_sample(
    native: &NativeSample,
    sim: &TraceState,
    native0: &NativeSample,
    sim0: &TraceState,
) -> Vec<FieldDelta> {
    let mut fields = Vec::new();
    if (native.health - sim.health).abs() > 0.05 {
        fields.push(FieldDelta {
            field: "health".into(),
            native: format!("{:.3}", native.health),
            sim: format!("{:.3}", sim.health),
        });
    }
    if native.food != sim.food {
        fields.push(FieldDelta {
            field: "food".into(),
            native: native.food.to_string(),
            sim: sim.food.to_string(),
        });
    }
    if native.air != sim.air {
        fields.push(FieldDelta {
            field: "air".into(),
            native: native.air.to_string(),
            sim: sim.air.to_string(),
        });
    }
    // Native fire ticks of 0 or -20 mean not burning. Sim uses 0.
    let native_burning = native.fire > 0;
    let sim_burning = sim.burning > 0;
    if native_burning != sim_burning {
        fields.push(FieldDelta {
            field: "burning".into(),
            native: native.fire.to_string(),
            sim: sim.burning.to_string(),
        });
    } else if native_burning && native.fire != sim.burning {
        fields.push(FieldDelta {
            field: "fire".into(),
            native: native.fire.to_string(),
            sim: sim.burning.to_string(),
        });
    }
    // Native traces are scene-local. Java sim traces add CORNER=48 and a scene Y origin,
    // so compare displacement from each trace's first sample rather than absolute cells.
    let ndx = native.x.floor() as i32 - native0.x.floor() as i32;
    let ndy = native.y.floor() as i32 - native0.y.floor() as i32;
    let ndz = native.z.floor() as i32 - native0.z.floor() as i32;
    let sdx = sim.x - sim0.x;
    let sdy = sim.y - sim0.y;
    let sdz = sim.z - sim0.z;
    if ndx != sdx || ndy != sdy || ndz != sdz {
        fields.push(FieldDelta {
            field: "cellDelta".into(),
            native: format!("{ndx} {ndy} {ndz}"),
            sim: format!("{sdx} {sdy} {sdz}"),
        });
    }
    fields
}

pub fn compare_scene(scene: &str, native: Option<&NativeTrace>, sim_trace: Option<&str>) -> SceneComparison {
    match (native, sim_trace) {
        (None, None) => SceneComparison {
            scene: scene.into(),
            native_present: false,
            sim_present: false,
            aligned_samples: 0,
            first_divergence: None,
            native_end: None,
            sim_alive: None,
            note: "Neither native telemetry nor a Java sim trace is present. Historical captures have start state only; recapture is required.".into(),
        },
        (None, Some(_)) => SceneComparison {
            scene: scene.into(),
            native_present: false,
            sim_present: true,
            aligned_samples: 0,
            first_divergence: None,
            native_end: None,
            sim_alive: None,
            note: "Native telemetry is missing. Do not infer a native tick trace from the historical baseline.".into(),
        },
        (Some(native), None) => SceneComparison {
            scene: scene.into(),
            native_present: true,
            sim_present: false,
            aligned_samples: 0,
            first_divergence: None,
            native_end: native.end.clone(),
            sim_alive: None,
            note: "Java sim trace is missing. Native observations are recorded; comparison is unavailable.".into(),
        },
        (Some(native), Some(text)) => {
            let parsed = match parse_trace_file(text) {
                Ok(p) => p,
                Err(e) => {
                    return SceneComparison {
                        scene: scene.into(),
                        native_present: true,
                        sim_present: true,
                        aligned_samples: 0,
                        first_divergence: None,
                        native_end: native.end.clone(),
                        sim_alive: None,
                        note: format!("Java sim trace could not be parsed: {e}"),
                    };
                }
            };
            if parsed.states.is_empty() {
                return SceneComparison {
                    scene: scene.into(),
                    native_present: true,
                    sim_present: true,
                    aligned_samples: 0,
                    first_divergence: None,
                    native_end: native.end.clone(),
                    sim_alive: parsed.summary.as_ref().map(|s| s.deaths == 0),
                    note: "Java sim trace has no st checkpoints.".into(),
                };
            }
            // Java sim traces emit `st` every 5 ticks. Native capture is per tick.
            // Compare at sim checkpoints so a one-tick air step is not reported as
            // a divergence against a stale sim sample.
            let origin = parsed.states[0].tick;
            let native0 = native.samples.first();
            let sim0 = parsed.states.first();
            let mut aligned = 0usize;
            let mut first = None;
            for sim in &parsed.states {
                let rel = sim.tick - origin;
                if let (Some(sample), Some(n0), Some(s0)) =
                    (native_at_or_before(&native.samples, rel), native0, sim0)
                {
                    aligned += 1;
                    let fields = compare_sample(sample, sim, n0, s0);
                    if !fields.is_empty() && first.is_none() {
                        first = Some(Divergence {
                            scene: scene.into(),
                            native_t: sample.t,
                            sim_tick: Some(sim.tick),
                            fields,
                            evidence: "observed".into(),
                        });
                    }
                }
            }
            let native_alive = native.end.as_ref().map(|e| e.alive);
            let sim_alive = parsed.summary.as_ref().map(|s| s.deaths == 0);
            if first.is_none() {
                if let (Some(na), Some(sa)) = (native_alive, sim_alive) {
                    if na != sa {
                        first = Some(Divergence {
                            scene: scene.into(),
                            native_t: native.samples.last().map(|s| s.t).unwrap_or(0),
                            sim_tick: parsed.states.last().map(|s| s.tick),
                            fields: vec![FieldDelta {
                                field: "alive".into(),
                                native: na.to_string(),
                                sim: sa.to_string(),
                            }],
                            evidence: "observed".into(),
                        });
                    }
                }
            }
            SceneComparison {
                scene: scene.into(),
                native_present: true,
                sim_present: true,
                aligned_samples: aligned,
                first_divergence: first,
                native_end: native.end.clone(),
                sim_alive,
                note: "Aligned Java sim st checkpoints to native samples at the same relative tick. Causes beyond the first observed field delta remain inferred until separately measured.".into(),
            }
        }
    }
}

pub fn load_native_dir(dir: &Path) -> Result<Vec<(String, NativeTrace)>, String> {
    let mut out = Vec::new();
    if !dir.is_dir() {
        return Err(format!("native telemetry directory missing: {}", dir.display()));
    }
    let mut scenes: Vec<PathBuf> = fs::read_dir(dir)
        .map_err(|e| e.to_string())?
        .filter_map(|e| e.ok())
        .map(|e| e.path())
        .filter(|p| p.is_dir())
        .collect();
    scenes.sort();
    for scene_dir in scenes {
        let scene = scene_dir
            .file_name()
            .and_then(|s| s.to_str())
            .unwrap_or("")
            .to_string();
        let mut runs: Vec<PathBuf> = fs::read_dir(&scene_dir)
            .map_err(|e| e.to_string())?
            .filter_map(|e| e.ok())
            .map(|e| e.path())
            .filter(|p| p.extension().and_then(|s| s.to_str()) == Some("jsonl"))
            .collect();
        runs.sort();
        if let Some(first) = runs.first() {
            let text = fs::read_to_string(first).map_err(|e| e.to_string())?;
            out.push((scene, parse_native_jsonl(&text)?));
        }
    }
    Ok(out)
}

pub fn compare_dirs(native_dir: &Path, sim_dir: &Path) -> Result<FidelityReport, String> {
    let natives = if native_dir.is_dir() {
        load_native_dir(native_dir)?
    } else {
        Vec::new()
    };
    let mut scenes = Vec::new();
    let mut names: Vec<String> = natives.iter().map(|(n, _)| n.clone()).collect();
    if sim_dir.is_dir() {
        for entry in fs::read_dir(sim_dir).map_err(|e| e.to_string())? {
            let path = entry.map_err(|e| e.to_string())?.path();
            if path.extension().and_then(|s| s.to_str()) == Some("trace") {
                if let Some(stem) = path.file_stem().and_then(|s| s.to_str()) {
                    names.push(stem.to_string());
                }
            }
        }
    }
    names.sort();
    names.dedup();
    for name in names {
        let native = natives.iter().find(|(n, _)| n == &name).map(|(_, t)| t);
        let sim_path = sim_dir.join(format!("{name}.trace"));
        let sim_text = fs::read_to_string(&sim_path).ok();
        scenes.push(compare_scene(&name, native, sim_text.as_deref()));
    }
    let native_missing = scenes.iter().filter(|s| !s.native_present).count();
    let sim_missing = scenes.iter().filter(|s| !s.sim_present).count();
    let diverged = scenes
        .iter()
        .filter(|s| s.first_divergence.is_some())
        .count();
    let agreed = scenes
        .iter()
        .filter(|s| s.native_present && s.sim_present && s.first_divergence.is_none() && s.aligned_samples > 0)
        .count();
    Ok(FidelityReport {
        schema: "kindred.fidelity.report".into(),
        version: 1,
        compared: scenes.len(),
        native_missing,
        sim_missing,
        diverged,
        agreed,
        scenes,
        note: "Native Minecraft remains authoritative. Missing native telemetry is unavailable, not a pass. Observed divergences are tick-aligned field deltas; inferred causes are labeled separately in diagnose --deep.".into(),
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    const NATIVE: &str = r#"{"schema":"kindred.native.telemetry","version":1,"scene":"demo","run":1,"observed":true,"source":"corpus-replay"}
{"t":0,"health":18.0,"food":20,"saturation":4.2,"air":300,"fire":0,"x":1.2,"y":8.0,"z":3.4,"onGround":true,"inWater":false,"submerged":false,"dead":false,"hurtTime":0}
{"t":20,"health":18.0,"food":20,"saturation":4.2,"air":280,"fire":0,"x":1.2,"y":7.0,"z":3.4,"onGround":false,"inWater":true,"submerged":true,"dead":false,"hurtTime":0}
{"end":true,"verdict":"fail","alive":false,"cause":"drowned"}
"#;

    const SIM: &str = "# kindred-trace 2
st 100 18.000000 20 4.200000 0.000000 300 0 49 56 51
st 120 18.000000 20 4.200000 0.000000 300 0 49 56 51
end 1 0.000000 20 4.200000 0.000000 0 0 120 20 0.0 0 0 fail 1 7 3
";

    #[test]
    fn parses_observed_native_trace() {
        let trace = parse_native_jsonl(NATIVE).unwrap();
        assert_eq!(trace.header.scene, "demo");
        assert_eq!(trace.samples.len(), 2);
        assert_eq!(trace.end.as_ref().unwrap().cause.as_deref(), Some("drowned"));
    }

    #[test]
    fn refuses_unobserved_header() {
        let text = NATIVE.replace("\"observed\":true", "\"observed\":false");
        assert!(parse_native_jsonl(&text).unwrap_err().contains("observed"));
    }

    #[test]
    fn finds_air_divergence_at_later_tick() {
        let native = parse_native_jsonl(NATIVE).unwrap();
        let cmp = compare_scene("demo", Some(&native), Some(SIM));
        let div = cmp.first_divergence.expect("air should diverge");
        assert_eq!(div.native_t, 20);
        assert!(div.fields.iter().any(|f| f.field == "air" || f.field == "cellDelta"));
        assert_eq!(div.evidence, "observed");
    }

    #[test]
    fn missing_native_is_unavailable_not_inferred() {
        let cmp = compare_scene("demo", None, Some(SIM));
        assert!(!cmp.native_present);
        assert!(cmp.note.contains("missing"));
        assert!(cmp.first_divergence.is_none());
    }

    #[test]
    fn ignores_native_ticks_between_sim_checkpoints() {
        let native = r#"{"schema":"kindred.native.telemetry","version":1,"scene":"demo","run":1,"observed":true}
{"t":0,"health":18.0,"food":20,"saturation":4.2,"air":130,"fire":0,"x":16.5,"y":8.1,"z":16.4,"onGround":true,"inWater":false,"submerged":false,"dead":false,"hurtTime":0}
{"t":1,"health":18.0,"food":20,"saturation":4.2,"air":129,"fire":0,"x":16.5,"y":8.05,"z":16.4,"onGround":false,"inWater":true,"submerged":false,"dead":false,"hurtTime":0}
{"t":5,"health":18.0,"food":20,"saturation":4.2,"air":125,"fire":0,"x":16.5,"y":8.05,"z":16.4,"onGround":false,"inWater":true,"submerged":true,"dead":false,"hurtTime":0}
{"end":true,"verdict":"fail","alive":false,"cause":"drowned"}
"#;
        let sim = "# kindred-trace 2
st 100 18.000000 20 4.200000 0.000000 130 0 64 61 64
st 105 18.000000 20 4.200000 0.000000 125 0 64 61 64
end 1 0.000000 20 4.200000 0.000000 0 0 105 5 0.0 0 0 fail 1 7 3
";
        let parsed = parse_native_jsonl(native).unwrap();
        let cmp = compare_scene("demo", Some(&parsed), Some(sim));
        assert!(
            cmp.first_divergence.is_none(),
            "checkpoint air should agree: {:?}",
            cmp.first_divergence
        );
        assert_eq!(cmp.aligned_samples, 2);
    }

    #[test]
    fn reports_remaining_fire_ticks_when_both_burning() {
        let native = r#"{"schema":"kindred.native.telemetry","version":1,"scene":"demo","run":1,"observed":true}
{"t":0,"health":20.0,"food":20,"saturation":1.8,"air":300,"fire":-20,"x":16.7,"y":8.0,"z":16.6,"onGround":false,"inWater":false,"submerged":false,"dead":false,"hurtTime":0}
{"t":5,"health":20.0,"food":20,"saturation":1.8,"air":300,"fire":300,"x":16.7,"y":8.1,"z":16.6,"onGround":false,"inWater":false,"submerged":false,"dead":false,"hurtTime":0}
{"end":true,"verdict":"pass","alive":true}
"#;
        let sim = "# kindred-trace 2
st 100 20.000000 20 1.800000 0.000000 300 0 64 8 64
st 105 16.960000 20 1.800000 0.112000 300 295 64 8 64
end 1 0.000000 20 1.800000 0.000000 0 0 105 5 0.0 0 0 fail 64 8 64
";
        let parsed = parse_native_jsonl(native).unwrap();
        let cmp = compare_scene("demo", Some(&parsed), Some(sim));
        let div = cmp.first_divergence.expect("health and fire should diverge");
        assert_eq!(div.native_t, 5);
        assert!(div.fields.iter().any(|f| f.field == "health"));
        assert!(div.fields.iter().any(|f| f.field == "fire"));
    }
}
