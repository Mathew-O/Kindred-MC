# View Mode for E-40 evaluations

Choose **Analysis → View Mode** in [Evaluation Intelligence](https://mathew-o.github.io/Kindred-MC/#/view-mode). The library works with GitHub Pages alone. Live viewing additionally needs an HTTPS relay. Capture defaults to off. It never joins the game, starts a client, sends gameplay commands or changes runner allocation. This is separate from the existing private E-48 watch page. Only use it on public evaluation worlds.

## Record a run

After merge, dispatch [E-40 probe](https://github.com/Mathew-O/Kindred-MC/actions/workflows/e40-probe.yml) with a ref that includes ViewRecorder. Choose a profile, optionally set view_seeds to a comma-separated subset of the requested seeds and choose view_days (1, 7, 14 or 30). The default is seven days. Start with one seed. Leave live_view unchecked for playback alone. Older JARs ignore recording. To watch during a run, complete relay setup below, use the main workflow with ref main, a fresh build and no imported stage, and check live_view. An empty selection records all requested seeds. Matching uses the decimal seed.

| Profile | Sample every | Local terrain per player | Resample terrain every |
| --- | ---: | ---: | ---: |
| off | — | — | — |
| events | 20 ticks | None | — |
| light | 10 ticks | 12³ | 40 ticks |
| standard | 5 ticks | 18³ | 20 ticks |
| diagnostic | 2 ticks | 24³ | 8 ticks |

Each job uploads a separate e40-view-SEED-ATTEMPT artifact. The dashboard refreshes after the probe ends. The Pages publisher reads the last 30 attempts with identified builds, accepts artifacts up to 64 MB within a 160 MB input budget per build, and reuses validated cache entries by immutable artifact ID. Budget or expiry can remove sessions from Pages. Use a smaller profile or fewer seeds for longer probes. Scored history stays on dashboard-data independently. The library also imports bounded F-27 incident scenes from repository evidence and the latest run. A snapshot has one saved position and a server tick, with no evidence of preceding motion. Its tick may use a different origin from evaluation time.

### Local playback

Prepare dashboard/public/data.json using the [dashboard guide](../../dashboard/README.md). From the repository root use the normal evaluation runner with --view standard, then index the completed batch before starting Vite. Substitute an existing instrumented JAR for JAR. The local index lives in ignored dashboard/public/view. Rebuilding with publish.py replaces that directory.

```sh
python tools/eval/run.py --jar "$JAR" --name view-test --seeds 101 --view standard \
  --scenario 'starters=Kindred,Sol,Echo; goal=dragon; edits=on; ticks=1200; sprint=on; strategist=off; voice=off'
python tools/view/local.py run/eval/view-test
cd dashboard
npm ci
npm run dev
```

Use the printed session fragment or search for view-test. First person follows recorded eye position and head rotation. Follow, Orbit, Free, Team and Map use the same samples. Drag to rotate, scroll to zoom, and use 1/2/3 to select Kindred, Sol or Echo. F/T/O/M/V switch cameras. In Free, click the scene and use WASD plus Space and Shift. Esc releases focus. Use All events to include blocked actions and completed tasks. Focus jumps to the event with optional lead time. A link to tick pins the player and evaluation tick. Comparison aligns by tick and seed only. Check the scenarios in Compare before drawing conclusions.

The browser renders original block geometry, simplified materials and stylized actors. First person approximates the view on a headless server. No client video, client UI, exact lighting, animation, path plan, chat or internal reasoning is recorded. Team and map views are limited to observed surroundings in the selected dimension. Entity markers show nearby samples. The task target is displayed only for explicit coordinates. Inventory is sampled by slot without item metadata. Unloaded terrain is unknown. Discontinuities are marked and an absent sample stays absent. WebGL2 is needed for 3D. Text and timeline remain usable without it.

## Optional live relay

Use an existing host with persistent disk, a public DNS name pointing at it, Docker Compose and inbound TCP 80/443. No Minecraft port or runner tunnel is used.

1. Set VIEW_DOMAIN to the bare hostname and VIEW_MASTER to at least 32 random bytes encoded as hex. Keep it outside the checkout. Use a secret manager or a protected environment file. Never prefix the credential with VITE_.
2. Run `docker compose -f tools/view/compose.yaml up --build -d` from the checkout. Caddy obtains TLS. Only the proxy publishes ports. Verify `curl -fsS "https://$VIEW_DOMAIN/index.json"` returns a JSON list. Keep port 8787 private.
3. In repository Actions settings, set **variable VIEW_URL** to the HTTPS origin and **secret VIEW_MASTER** to the same secret. Dispatch **Evaluation dashboard** on main to rebuild Pages. The browser receives only the public URL. For local testing, run relay.py with VIEW_MASTER set and start Vite with VITE_VIEW_URL=http://127.0.0.1:8787.
4. Check a short probe. Confirm the live entry appears after the first segment, the tick advances and the session becomes a recording at the end. Relay failure leaves the independent artifact path available. To disable, remove the variable and secret, redeploy Pages, and stop the service. Rotate the secret on both sides. Stop and remove the affected session directory from the data volume before restart to revoke an issued ticket immediately.

The trusted main registration step exchanges the master secret for a random append token scoped to one run, attempt and seed. The follower removes its ticket file after reading it, stops cleanly on permanent HTTP 4xx rejections, allows a short bounded drain window for the final segment after the run exits, and retries transient failures with backoff. The game never receives the master credential. GET/HEAD are public and restricted to `/healthz`, the index, manifests and numbered segments. Only authenticated POSTs register or append, and the relay checks bearer tokens and session state before reading up to 2 MB request bodies. Token digests are stored with mode `0600` outside public routes. The relay rejects replacements and closed-session appends (`409`), enforces bounded concurrency and per-client rate limits, strips `Server` headers via Caddy, adds `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer` and `Cross-Origin-Resource-Policy: cross-origin`, cleans empty never-pushed sessions after 2 hours and stale `.tmp` files on startup, and tolerates corrupt leftover manifests. Defaults are 256 sessions, 2 GB of compressed segments and 72 hours since last accepted data. Set VIEW_MAX_BYTES and VIEW_RETENTION_HOURS to adjust. Leave headroom for manifests and temporary files. A full store refuses writes (`429`) until expiry. The relay stores no raw logs, world archives, NBT or model text.

The Compose stack runs `relay` read-only as `65534:65534` with `cap_drop: [ALL]`, `no-new-privileges`, a `/healthz` healthcheck, memory/PID limits and rotated container logs. Caddy waits for the relay healthcheck, enforces a 2 MB request body limit (`413`), gzip-encodes JSON manifests and indexes, redirects HTTP to HTTPS (`308`), and persists certificates and config in named volumes.

### Hosting options (zero mandatory spend)

- **Existing owned VM / home lab / office server** (recommended if available): run `docker compose -f tools/view/compose.yaml up --build -d` behind a DNS name pointing at TCP 80/443. Cost: incremental \$0.
- **Oracle Cloud Always Free Ampere A1 VM** (if no existing host): persistent disk, public IP, TCP 80/443 with Caddy automatic TLS. Cost: \$0 within free-tier quotas (requires owner account setup).
- **No inbound ports on an existing host**: run `relay.py` bound to `127.0.0.1:8787` behind a Cloudflare Tunnel (named tunnel on a domain you own). Cost: \$0 on the free tier.
- **Pages-only (no live relay)**: leave `VIEW_URL` and `VIEW_MASTER` unset. Completed recordings still upload as Actions artifacts and publish to GitHub Pages with zero always-on infrastructure.

The library refreshes the relay every five seconds in a visible tab with exponential error backoff to one minute. The display follows the newest completed segment. One segment spans 200 simulation ticks. Sprint mode can skip ahead at the live edge. Pause or rewind to inspect earlier frames and choose Jump to live to resume. Feed delay uses sample timestamps and local time, so clock skew matters. A delay over five seconds is labeled. A feed older than 90 seconds is disconnected. Workflow status comes from GitHub separately and never proves that a scene is live.

## Data path and recovery

Fabric reads the server thread at evaluation sample boundaries, using loaded chunks only. A bounded 64-frame queue isolates filesystem and compression work. Overflow increments a drop count. The writer commits each gzip file by atomic rename. Version 1 segments contain sequence, profile, budget, goal, completion, palette and frames. Each frame has tick, wall-clock milliseconds, cumulative drops, players, events and terrain. The first observation in each sequence is self-contained. Boxes use x + size × (z + size × y) with palette indices 0 for unknown and 1 for air. Stable boxes can use sparse index/value pairs. The relay and publisher share recording.py validation and re-encoding (gzip level 6, matching Java's default `GZIPOutputStream`). Publisher ZIP ingestion checks compression ratios and performs bounded stream reads so malformed headers cannot exhaust memory. The manifest indexes [sequence, first, last] and up to 5,000 events with reserved space for highlights. The viewer downloads on demand, caches up to five segments per stream and prefetches one ahead.

The browser renders original procedural 16×16 voxel materials, translucent water and glass, glowing emissive blocks (lava, fire, torches, portals), articulated player heads tracking recorded yaw/pitch, armor collars, held-item indicators, grounded contact shadows, distinct mob/item silhouettes, observed-world boundary wireframes, atmospheric lighting by dimension/time/rain, a fog-free tactical Map camera with north compass, a First person crosshair, and an underground Cutaway hint. Motion is interpolated between strictly valid consecutive samples only—never across gaps, dropped-frame changes, dimension changes, deaths, respawns or teleports over 16 blocks.

A partial recording can still be inspected. Check job artifact names, attempt, selected seed, JAR commit and retention if a session is missing. Retry the dashboard dispatch for transient failures. Clear the view-v1 Actions cache if corrupted. The deployment job uses the last successful site until a new build passes. A rejected or expired artifact cannot supply missing frames. Live failures can be diagnosed using `/healthz`, the public index, configured origin, TLS and remaining disk space. Avoid logging request headers.

## Verification and capacity

Run `python -m unittest discover -s tools/view/tests`, the dashboard checks (including `VITE_VIEW_URL` live-relay test), and `bash gradlew :companion-server-adapter:test :companion-server-adapter:remapJar` with Java 21. Verified Docker Compose + Caddy HTTPS end-to-end against `localhost` with Caddy's local root CA: `/healthz`, `HEAD /index.json`, HTTP→HTTPS `308`, `401` on unauthorized `/register` and `/append`, `404` on unknown session and traversal paths, `413` on >2 MB payloads, `409` after completion, `0600` auth file permissions, non-root `65534:65534` read-only container, `send.py follow` ticket deletion and live-to-complete transition.

The opt-in short local validation on the branch used seed 101 and three players for 1,200 ticks with sprint enabled. At 1bfa0d7bd both off and standard took 145 seconds including startup and shutdown at the runner's coarse resolution. Reported mean ticks were 44.01 and 42.38 ms respectively. Sampled peak heap was 667 and 1,018 MB. One pair cannot establish overhead or a speedup. The follow-up capture including task metadata at 88a05f7b6 took 201 seconds while software-rendered screenshots competed for CPU. Both recorded probes delivered seven segments through the local relay without gaps or drops. These are instrumentation checks only. Longer multi-seed overhead, GC and hosted relay capacity remain unqualified.

The latter recording used 119,712 bytes in Actions format and 161,178 bytes after public re-encoding at gzip level 3 for one simulated minute. Synthetic benchmark of a 40-frame `18³` segment measured `3,256` bytes at level 3 vs `2,430` bytes at level 6 (−25.4%, +0.2 ms CPU per segment); `recording.py` now uses level 6 to stay close to Java's default `GZIPOutputStream`. Using the measured Actions rate (~7.2 MB/world-hour) as a linear extrapolation gives about 29 / 287 / 575 / 1,149 MB per 4-hour batch for 1 / 10 / 20 / 40 worlds (earlier level-3 Pages re-encoding extrapolated to 39 / 387 / 774 / 1,547 MB; level 6 is expected closer to the Actions rate). Movement, terrain, profile and event density affect actual size. Forty is a planning example across batches. The 64 MB artifact cap comfortably covers a 4-hour `standard` world; the 160 MB Pages input budget prioritizes the newest recordings while keeping scored history independent on `dashboard-data`. Viewer egress scales with audience. No new runners, database, inference service or paid account are required. Actions storage, relay hosting, disk and traffic count against their respective quotas. Pages playback has no always-on service dependency.
