#!/usr/bin/env python3
"""Relabel the starts of a choice record (F-26e1, rule v2) from its events alone, and count disagreements.

Written from the rule in docs/evidence/choice-record-0102.md, not from the Java that writes the record.
Takes files of JSON lines: shards, or game logs holding them after a prefix. Exit 1 if any label differs,
or if there is no start at all.
"""
import json
import sys

KINDS = {
    "campaign_candidate": "goal:step", "build_candidates": "project:build", "ranch_candidates": "project:ranch",
    "seed_candidates": "project:seeds", "stable_candidates": "project:stable", "grow_candidates": "project:plot",
    "field_candidates": "project:field", "light_candidates": "project:light", "replant_candidates": "project:replant",
    "patch_mine_candidates": "project:mine", "store_candidates": "project:store", "trade_candidates": "project:trade",
    "brew_candidates": "project:brew", "enchant_candidates": "project:enchant", "equip_candidate": "chore:equip",
    "gold_candidate": "chore:gold", "life_candidates": "need:life", "night_candidates": "need:night",
    "want_food": "want:food", "want_night": "want:night", "want_defence": "want:defence", "want_past": "want:past",
}
ORIGINS = {"assigned": "assigned", "default_routine": "default", "ranked_first": "unknown",
           "composed": "self_selected", "unknown": "unknown"}


RULE = "v2"


def label(event):
    """The source rule v2 gives a start."""
    choice = event["privileged"]["choice"]
    kind = KINDS.get(choice.get("offered_by"), "project:other")
    if kind == "project:other":
        return "unknown"
    if kind == "goal:step":
        return {"assigned": "assigned", "default": "default_routine"}.get(choice.get("goal_from"), "unknown")
    if choice.get("asked") is None:
        return "unknown"
    if choice["asked"]:
        return "assigned"
    return "ranked_first" if len({c["action"] for c in event["candidates"]}) >= 2 else "default_routine"


def starts(lines):
    for line in lines:
        at = line.find('{"type":"event"')
        if at < 0:
            continue
        event = json.loads(line[at:])
        if event["kind"] == "decision" and (event.get("privileged") or {}).get("choice"):
            yield event


def main(paths):
    total, wrong = 0, 0
    other = {}
    for path in paths:
        with open(path, encoding="utf-8", errors="replace") as handle:
            for event in starts(handle):
                rule = event["privileged"]["choice"].get("label_rule")
                if rule != RULE:  # Judged by its own rule alone; counted apart, by name.
                    other[str(rule)] = other.get(str(rule), 0) + 1
                    continue
                total += 1
                said = event["privileged"]["choice"]["source"]
                expected = label(event)
                goal_origin = event.get("goalOrigin")
                if said != expected or (event.get("goal") and goal_origin != ORIGINS[said]):
                    wrong += 1
                    print(f"{path}: sequence {event['sequence']}: says {said}/{goal_origin}, the rule gives {expected}")
    apart = "".join(f", {count} of rule {rule} not judged" for rule, count in sorted(other.items()))
    print(f"{total} starts, {wrong} differ{apart}")
    return 0 if total and not wrong else 1


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
