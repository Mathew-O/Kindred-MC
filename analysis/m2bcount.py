"""m2acount.py <latest.log>...: F-35i2a's counts per run: claims and holders, faction walks by outcome and by where asked
(the counter's body y and sky), refused share, distinct refused targets."""
import sys, re, collections, json, os
tot = collections.Counter(); hold = 0
for p in sys.argv[1:]:
    claims = collections.Counter(); w = collections.Counter(); col = collections.Counter(); ys = collections.defaultdict(list); targets = set()
    for l in open(p, errors="replace"):
        m = re.search(r"\]: (\w+) faction: Claimed ", l)
        if m: claims[m.group(1)] += 1; continue
        m = re.search(r"\]: (\w+) native_goto (BLOCKED|COMPLETED|CANCELLED)(.*)\[from factionCandidates[^\]]*\]( \(asked at y (-?\d+), (at|below) the surface(; column top: (at|below))?\))?", l)
        if m:
            how = m.group(2); where = m.group(6) or "?"; col[(how, m.group(8) or "?")] += 1
            w[(how, where)] += 1
            if m.group(5): ys[(how, where)].append(int(m.group(5)))
            t = re.search(r"toward (-?\d+, -?\d+, -?\d+)|Route to (-?\d+, -?\d+, -?\d+)", m.group(3))
            if how == "BLOCKED" and t: targets.add(t.group(1) or t.group(2))
    a = json.load(open(os.path.join(os.path.dirname(p), "eval-result.json")))["factions"]["counts"]
    blocked = sum(v for (h, _), v in w.items() if h == "BLOCKED"); done = sum(v for (h, _), v in w.items() if h == "COMPLETED")
    below = sum(v for (_, wh), v in w.items() if wh == "below")
    run = p.split("/m2b/")[1].split("/")[0]
    print(f"{run}: claims {sum(claims.values())} (audit {a['claims']}), holders {len(claims)} {dict(claims)}; walks refused {blocked}/{blocked+done} "
          f"({100*blocked/max(1,blocked+done):.0f}%); asked below the surface {below} (refused {w[('BLOCKED','below')]}, completed {w[('COMPLETED','below')]}); "
          f"at the surface refused {w[('BLOCKED','at')]}, completed {w[('COMPLETED','at')]}; distinct refused targets {len(targets)}; deaths {a['deaths']}; "
          f"by column top: below {col[('BLOCKED','below')]+col[('COMPLETED','below')]} (refused {col[('BLOCKED','below')]}); "
          f"median y below {sorted(ys[('BLOCKED','below')])[len(ys[('BLOCKED','below')])//2] if ys[('BLOCKED','below')] else '-'}")
    tot.update({"claims": sum(claims.values()), "holders": len(claims), "blocked": blocked, "walks": blocked + done, "below": below,
                "belowBlocked": w[('BLOCKED','below')], "atBlocked": w[('BLOCKED','at')], "targets": len(targets), "deaths": a["deaths"], "colBelow": col[('BLOCKED','below')]+col[('COMPLETED','below')], "colBelowBlocked": col[('BLOCKED','below')]})
print("pooled:", dict(tot), f"refused {100*tot['blocked']/max(1,tot['walks']):.0f}%")
