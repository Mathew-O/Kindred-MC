"""Prepare-latch census over e40c11 consoles (read-only). Usage: python3 -I census.py DATADIR OUTDIR"""
import json, re, sys, bisect, csv
from collections import Counter, defaultdict
from pathlib import Path

DATA, OUT = Path(sys.argv[1]), Path(sys.argv[2])
SEEDS = ['101', '202', '20261030', '303', '31102026', '404']
PLAYERS = ['Kindred', 'Sol', 'Echo']
RUN = 288000
LINE = re.compile(r'^\[(\d\d):(\d\d):(\d\d)\] \[([^\]]*)\]: (.*)$')
ANIMALS = r'(cow|pig|sheep|chicken|rabbit|mooshroom|goat|hoglin)'
POS_SIGHT = re.compile(r'\b(Approach|Hunt) ' + ANIMALS + r'\b')
REMEMBERED = re.compile(r'(To where it last saw game|back to where it saw game)')
NEG_SIGHT = re.compile(r'(no game in sight|none found)')
FOODFLOOR = re.compile(r'food floor: (\d+) of (\d+) edible')
FOODHOLDS = re.compile(r'food floor: holds (\d+) edible')
HUNGER = re.compile(r'(?:health ([\d.]+), )?food (\d+), saturation ([\d.]+)')
DIEDH = re.compile(r'died at .*hunger (\d+)')


def load(seed):
    rows = []
    day = 0; prev = -1
    with open(OUT / f'c{seed}.txt', errors='replace') as f:
        for i, raw in enumerate(f):
            m = LINE.match(raw.rstrip('\n'))
            if not m: continue
            s = int(m[1]) * 3600 + int(m[2]) * 60 + int(m[3])
            if prev >= 0 and s + day < prev - 3600: day += 86400
            s += day; prev = s
            msg = m[5]
            who = msg.split(' ', 1)[0]
            if msg.startswith('WAITING '): who = msg.split(' ')[1]
            rows.append((s, msg, who if who in PLAYERS else None, raw[1:9]))
    return rows


def tickmap(rows):
    xs, ys = [], []
    for k, (s, msg, who, w) in enumerate(rows):
        m = re.match(r'Evaluation run: thinking at tick (\d+)', msg)
        if m: xs.append(k); ys.append(int(m[1]))
    # interpolate by wall seconds between anchor lines; row index monotone
    secs = [rows[k][0] for k in xs]
    def at(k):
        s = rows[k][0]
        j = bisect.bisect_right(xs, k)
        if j == 0: return max(0, ys[0] - (secs[0] - s) * 57)
        if j >= len(xs): return min(RUN, ys[-1])
        a, b = j - 1, j
        if secs[b] == secs[a]: return ys[a]
        return int(ys[a] + (ys[b] - ys[a]) * (s - secs[a]) / (secs[b] - secs[a]))
    return at


def progress_of(msg):
    m = re.match(r'\w+ goal at -?\d+ -?\d+ -?\d+: (.*)$', msg)
    return m[1] if m else None


def head(p):
    p = re.sub(r' \(tried elsewhere \d+ times?\)', '', p)
    p = re.sub(r'-?\d+(, -?\d+){2}', '#', p)
    return p.split(' - ')[0][:70]


def main():
    out_rows, summary = [], []
    allspells = []
    for seed in SEEDS:
        res = json.load(open(DATA / f'e40c11-97a9e8f-{seed}-eval-result.json'))
        rows = load(seed)
        at = tickmap(rows)
        ticks = [at(k) for k in range(len(rows))]
        per = {p: [] for p in PLAYERS}
        still = {p: [] for p in PLAYERS}
        for k, (s, msg, who, w) in enumerate(rows):
            if who and ' leg made no headway: waiting for a feasible step (Prepare)' in msg:
                best = re.search(r'best (-?[\d.]+) off', msg)[1]
                # exact tick from eval stuck list, nearest to the interpolated tick
                cand = [x['tick'] for x in res['players'][who]['stuck']]
                near = min(cand, key=lambda t: abs(t - ticks[k])) if cand else None
                exact = near if near is not None and abs(near - ticks[k]) <= 2500 else None
                steps = None
                for j in range(k + 1, min(k + 40, len(rows))):
                    if rows[j][1].startswith(who + ' sets aside nothing: no headway while waiting for a feasible step (Prepare); its steps: '):
                        steps = rows[j][1].split('its steps: ', 1)[1].replace(' (F-25c6k3)', '')
                        break
                per[who].append(dict(k=k, start=exact if exact else ticks[k], exact=exact is not None, interp=ticks[k], best=best,
                                     steps=steps, wall=w, line=msg))
            if who and ' leg still without headway ' in msg and '(Prepare)' in msg:
                m = re.search(r'without headway (\d+) ticks .* (\d+) ticks latched in all', msg)
                still[who].append(dict(k=k, tick=ticks[k], worked=int(m[1]), total=int(m[2]), wall=w))
        for p in PLAYERS:
            sp = per[p]
            F = res['players'][p].get('legLatchedTicks', 0)
            # attach still lines to the spell they follow
            for st in still[p]:
                owner = max((i for i, x in enumerate(sp) if x['k'] < st['k']), default=None)
                sp[owner]['still'] = st
            # stage-change / goal-change bound and death within
            for i, x in enumerate(sp):
                nxt = sp[i + 1]['start'] - 3601 if i + 1 < len(sp) else RUN
                kend = sp[i + 1]['k'] if i + 1 < len(sp) else len(rows)
                stagechg = None
                for j in range(x['k'] + 1, kend):
                    s, msg, who, w = rows[j]
                    if who != p: continue
                    pr = progress_of(msg)
                    if pr is None: continue
                    if not pr.startswith('End: Prepare'):
                        stagechg = (j, ticks[j], pr, w); break
                x['hi_end'] = nxt
                x['end_by'] = ('next spell at tick %d (headway before it, unlogged); end <= %d' % (sp[i + 1]['start'], nxt)) if i + 1 < len(sp) else 'run end (tick 288000)'
                x['stagechg'] = stagechg
                if stagechg and stagechg[1] < x['hi_end']:
                    x['hi_end'] = stagechg[1]
                    x['end_by'] = 'stage/goal left Prepare at ~tick %d [%s] "%s"' % (stagechg[1], stagechg[3], stagechg[2][:120])
                x['wall_max'] = max(0, x['hi_end'] - x['start'])
                x['deaths'] = [d for d in res['players'][p]['deaths'] if x['start'] <= d['tick'] <= x['hi_end']]
            # latched per spell: solve with prefix sums known at still lines and total F
            n = len(sp)
            lo = [3601 if 'still' in x else 0 for x in sp]
            hi = [x['wall_max'] + 200 for x in sp]  # 200 ticks slack: eval and campaign tick counters differ by ~160
            known = {0: 0}
            for i, x in enumerate(sp):
                if 'still' in x: known[i] = x['still']['total'] - x['still']['worked']
            known[n] = F
            keys = sorted(known)
            for a, b in zip(keys, keys[1:]):
                T = known[b] - known[a]
                idx = list(range(a, b))
                for i in idx:
                    ol = sum(lo[j] for j in idx if j != i); oh = sum(hi[j] for j in idx if j != i)
                    sp[i]['L_lo'] = max(lo[i], T - oh)
                    sp[i]['L_hi'] = min(hi[i], T - ol)
                    if len(idx) == 1: sp[i]['L_lo'] = sp[i]['L_hi'] = T
                    sp[i]['block'] = (a, b, T)
                    if 'still' in sp[i] and i + 1 <= b and b != n:
                        pass
            # a spell with a still line: latched at that line = worked; the prefix fixes earlier spells
            summary.append(dict(seed=seed, player=p, F=F, spells=sp, still=still[p]))
            for x in sp:
                allspells.append((seed, p, x, rows, ticks))
    # per-spell evidence columns
    for seed, p, x, rows, ticks in allspells:
        k0 = x['k']; t0 = x['start']; t1 = x['hi_end']
        kk = [k for k in range(len(rows)) if True]
        # rows range by tick
        lo_k = k0
        hi_k = next((k for k in range(k0, len(rows)) if ticks[k] > t1), len(rows))
        # food at start: nearest food-floor line within 1200 ticks of the start (either side), else the nearest before
        food = None; hunger = None; near = None
        for k in range(max(0, k0 - 3000), min(len(rows), k0 + 3000)):
            s_, msg, who, w = rows[k]
            if who != p or abs(ticks[k] - t0) > 1200: continue
            m = FOODFLOOR.search(msg) or FOODHOLDS.search(msg)
            if m and (near is None or abs(ticks[k] - t0) < abs(near[1] - t0)):
                near = (msg[msg.index('food floor'):].replace(' (F-25c4ea)', ''), ticks[k], w)
        for k in range(k0, -1, -1):
            s_, msg, who, w = rows[k]
            if who != p: continue
            if food is None and near is None:
                m = FOODFLOOR.search(msg) or FOODHOLDS.search(msg)
                if m: food = (msg[msg.index('food floor'):].replace(' (F-25c4ea)', ''), ticks[k], w)
            if hunger is None:
                m = HUNGER.search(msg)
                md = DIEDH.search(msg)
                if m: hunger = ('food %s, saturation %s' % (m[2], m[3]) + (', health %s' % m[1] if m[1] else ''), ticks[k], w, msg[:70])
                elif md: hunger = ('hunger %s (death line)' % md[1], ticks[k], w, msg[:70])
            if (food or near) and hunger: break
        x['food_near'] = near or food
        x['food_near_age'] = (t0 - (near or food)[1]) if (near or food) else None
        # food during (counts seen) and the food floor's reasons in the window
        fd = Counter(); reasons = Counter(); r0 = Counter()
        for k in range(k0, hi_k):
            s_, msg, who, w = rows[k]
            if who == p:
                m = FOODFLOOR.search(msg)
                if m:
                    fd[int(m[1])] += 1
                    rr = re.search(r'edible, (not offered \((?:[^()]|\([^)]*\))*\)|before [^;]*; .*?)(?: \(F-25c4ea\))?$', msg)
                    key = re.sub(r'-?\d+(, -?\d+){2}', '#', rr[1]) if rr else msg
                    key = re.sub(r'(To where it last saw game at #|Approach|Hunt) ?.*', r'\1...', key)
                    reasons[key] += 1
                    if ticks[k] - t0 <= 1200: r0[key] += 1
        x['floor_reasons'] = dict(reasons.most_common()); x['floor_reasons_start'] = dict(r0.most_common())
        # animal sight
        st_pos = []; st_neg = []
        for k in range(max(0, k0 - 400), min(len(rows), k0 + 400)):
            s, msg, who, w = rows[k]
            if who != p or abs(ticks[k] - t0) > 1200: continue
            if POS_SIGHT.search(msg) or REMEMBERED.search(msg): st_pos.append('[%s] %s' % (w, msg[:140]))
            if NEG_SIGHT.search(msg): st_neg.append('[%s] %s' % (w, msg[:140]))
        dur_pos = Counter(); dur_first = None; dur_neg = Counter()
        for k in range(k0, hi_k):
            s, msg, who, w = rows[k]
            if who != p: continue
            m = POS_SIGHT.search(msg)
            if m and ('COMPLETED' in msg or 'goal at' in msg or 'food floor' in msg or 'native_' in msg):
                dur_pos[m[0]] += 1
                if dur_first is None: dur_first = '[%s ~t%d] %s' % (w, ticks[k], msg[:150])
            elif REMEMBERED.search(msg):
                dur_pos['(remembered) ' + REMEMBERED.search(msg)[0]] += 1
                if dur_first is None: dur_first = '[%s ~t%d] %s' % (w, ticks[k], msg[:150])
            if NEG_SIGHT.search(msg): dur_neg[NEG_SIGHT.search(msg)[0]] += 1
        x['food_start'] = x['food_near']; x['hunger_start'] = hunger; x['food_during'] = dict(sorted(fd.items()))
        x['sight_start'] = st_pos; x['sight_start_neg'] = st_neg; x['sight_during'] = dict(dur_pos); x['sight_first'] = dur_first; x['sight_neg'] = dict(dur_neg)
        # craft makings
        mk = Counter(); mats = Counter(); makings_first = None
        for k in range(max(0, k0 - 1500), hi_k):
            s, msg, who, w = rows[k]
            if who != p: continue
            if k < k0 and abs(ticks[k] - t0) > 1200: continue
            if 'makings' in msg or 'cannot make' in msg or 'sets no table down' in msg or 'Craft ' in msg and 'COMPLETED' in msg:
                key = re.sub(r'-?\d+(, -?\d+){2}', '#', msg.split(' ', 1)[1])[:110]
                mk[key] += 1
                if makings_first is None and k >= k0: makings_first = '[%s] %s' % (w, msg[:140])
            m = re.search(r'picked up (\d+) minecraft:(\w*(log|planks|stick|crafting_table|cobblestone|cobbled_deepslate|blackstone))\b', msg)
            if m and k >= k0: mats[m[2]] += int(m[1])
        x['makings'] = dict(mk); x['mats'] = dict(mats)
        wl = []
        for k in range(k0, hi_k):
            s_, msg, who, w = rows[k]
            if who == p and msg.startswith('WAITING ') and "the End trip's: " in msg:
                wl.append((w, ticks[k], msg.split("the End trip's: ", 1)[1].rsplit('; the portal', 1)[0]))
        x['waiting_lines'] = wl
        # time in the goal state 'End: Prepare: waiting for a feasible step' (until its next goal line), within the window
        wt = 0; last = None; cur = None
        for k in range(k0, hi_k):
            s_, msg, who, w = rows[k]
            if who != p: continue
            pr = progress_of(msg)
            if pr is None: continue
            if cur is not None: wt += ticks[k] - cur; cur = None
            if pr.startswith('End: Prepare: waiting for a feasible step'): cur = ticks[k]; last = (w, ticks[k])
        if cur is not None: wt += min(t1, RUN) - cur
        x['waitstate_ticks'] = wt; x['waitstate_last'] = last
        # others
        oth = {}
        for q in PLAYERS:
            if q == p: continue
            c = Counter(); n = 0
            for k in range(k0, hi_k):
                s, msg, who, w = rows[k]
                if who != q: continue
                pr = progress_of(msg)
                if pr: c[head(pr)] += 1; n += 1
            # overlapping latched spells
            olap = [y for (sd, pp, y, _, _) in allspells if sd == seed and pp == q and y['start'] < t1 and y['hi_end'] > t0]
            oth[q] = (c.most_common(3), n, [(y['start'], y['hi_end']) for y in olap])
        x['others'] = oth

    # write CSV
    def fmt_steps(st):
        return st or '(no sets-aside line)'
    with open(OUT / 'spells.csv', 'w', newline='') as f:
        wr = csv.writer(f)
        wr.writerow(['seed', 'player', 'spell_no', 'start_tick', 'start_tick_source', 'end_tick', 'end_tick_note', 'minutes',
                     'minutes_note', 'steps', 'end_how', 'food_at_start', 'hunger_at_start', 'animal_in_sight_start',
                     'animal_seen_during', 'craft_makings', 'others', 'start_line'])
        for seed, p, x, rows, ticks in allspells:
            i = [y for (sd, pp, y, _, _) in allspells if sd == seed and pp == p].index(x) + 1
            Llo, Lhi = x['L_lo'], x['L_hi']
            mins = '%.1f' % (Llo / 1200) if Llo == Lhi else '%.1f-%.1f' % (Llo / 1200, Lhi / 1200)
            mnote = ('latched ticks %d' % Llo if Llo == Lhi else 'latched ticks in [%d, %d]' % (Llo, Lhi)) + \
                    '; block of spells %d..%d holds %d latched ticks (from "latched in all"/legLatchedTicks)' % (x['block'][0] + 1, x['block'][1], x['block'][2]) + \
                    '; wall window <= %d ticks (%.1f min)' % (x['wall_max'], x['wall_max'] / 1200)
            endt = '%d..%d' % (min(x['start'] + Llo, x['hi_end']), x['hi_end'])
            endnote = 'latch end is not logged: at least start+latched-lower-bound, at most %s' % x['end_by'] + \
                      ('; last "End: Prepare: waiting for a feasible step" goal line in window [%s] ~tick %d; time in that goal state in window ~%d ticks' % (x['waitstate_last'][0], x['waitstate_last'][1], x['waitstate_ticks']) if x['waitstate_last'] else '; no "waiting for a feasible step" goal line in window')
            fs = x['food_start']
            food = ('%s (at ~tick %d [%s]; %s)' % (fs[0], fs[1], fs[2], 'within 1200 ticks of the start' if abs(x['food_near_age']) <= 1200 else
                    'STALE: %.1f game min before the start, no nearer food line' % (x['food_near_age'] / 1200)) if fs else 'none logged') + \
                   ('; food-floor lines in window by held count %s' % x['food_during'] if x['food_during'] else '; no food-floor line in window')
            hs = x['hunger_start']
            hung = ('%s (at ~tick %d [%s], %.1f game min before the start, from "%s...")' % (hs[0], hs[1], hs[2], (t0 - hs[1]) / 1200, hs[3]) if hs else 'none logged')
            if x['steps'] and 'HUNT (Out of food' in x['steps']:
                hung += '; the planner gave HUNT "Out of food" at the start, which it gives only with 0 edible held and food level <= 14 (or hurt and < 18)'
            sstart = ('; '.join(x['sight_start'][:2]) if x['sight_start'] else 'none logged') + \
                     (' | food floor at start (first 1200 ticks): %s' % x['floor_reasons_start'] if x['floor_reasons_start'] else '')
            sdur = ('%s; first: %s (latched part ends no earlier than ~tick %d)' % (x['sight_during'], x['sight_first'], x['start'] + x['L_lo']) if x['sight_during'] else 'none logged') + \
                   (' | food-floor statuses in window: %s' % x['floor_reasons'] if x['floor_reasons'] else ' | no food-floor line in window')
            craft = 'n/a (no CRAFT step)' if not (x['steps'] and 'CRAFT' in x['steps']) else \
                ('makings lines: %s; materials picked up during: %s' % (x['makings'] or 'none logged', x['mats'] or 'none'))
            others = '; '.join('%s: %s%s' % (q, ', '.join('%s x%d' % kv for kv in v[0]) or 'no goal lines',
                                                 (' | latched spell overlapping %s' % v[2]) if v[2] else '') for q, v in x['others'].items())
            wr.writerow([seed, p, i, x['start'], 'eval stuck tick' if x['exact'] else 'interpolated', endt, endnote, mins, mnote,
                         fmt_steps(x['steps']) + (' || WAITING lines in window: ' + ' / '.join('[%s] %s' % (a, c) for a, b, c in x['waiting_lines']) if x['waiting_lines'] else ''), x['end_by'] + ('; deaths in window: %s' % [(d['tick'], d['cause']) for d in x['deaths']] if x['deaths'] else ''),
                         food, hung, sstart, sdur, craft, others, '[%s] %s' % (x['wall'], x['line'])])
    json.dump([dict(seed=s, player=p, **{k: v for k, v in x.items() if k not in ('others',)}, others={q: v for q, v in x['others'].items()})
               for s, p, x, _, _ in allspells], open(OUT / 'spells.json', 'w'), indent=1, default=str)
    for sm in summary:
        print(sm['seed'], sm['player'], 'F', sm['F'], 'spells', len(sm['spells']), 'still', [(s['wall'], s['total']) for s in sm['still']])


main()
