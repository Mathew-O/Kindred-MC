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

The trusted main registration step exchanges the master secret for a random append token scoped to one run, attempt and seed. The follower removes its ticket file after reading it and retries with backoff. The game never receives the master credential. GETs are public and restricted to the index, manifests and numbered segments. Only authenticated POSTs register or append. The relay keeps token digests outside the public routes, rejects replacements and limits request size. It is single-process and intended for small deployments. Use connection and bandwidth limits on the front proxy for larger audiences. Defaults are 256 sessions, 2 GB of compressed segments and 72 hours since last accepted data. Set VIEW_MAX_BYTES and VIEW_RETENTION_HOURS to adjust. Leave headroom for manifests and temporary files. A full store refuses writes until expiry. The relay stores no raw logs, world archives, NBT or model text.

The library refreshes the relay every five seconds in a visible tab with exponential error backoff to one minute. The display follows the newest completed segment. One segment spans 200 simulation ticks. Sprint mode can skip ahead at the live edge. Pause or rewind to inspect earlier frames and choose Jump to live to resume. Feed delay uses sample timestamps and local time, so clock skew matters. A delay over five seconds is labeled. A feed older than 90 seconds is disconnected. Workflow status comes from GitHub separately and never proves that a scene is live.

## Data path and recovery

Fabric reads the server thread at evaluation sample boundaries, using loaded chunks only. A bounded 64-frame queue isolates filesystem and compression work. Overflow increments a drop count. The writer commits each gzip file by atomic rename. Version 1 segments contain sequence, profile, budget, goal, completion, palette and frames. Each frame has tick, wall-clock milliseconds, cumulative drops, players, events and terrain. The first observation in each sequence is self-contained. Boxes use x + size × (z + size × y) with palette indices 0 for unknown and 1 for air. Stable boxes can use sparse index/value pairs. The relay and publisher share recording.py validation and re-encoding. The manifest indexes [sequence, first, last] and up to 5,000 events with reserved space for highlights. The viewer downloads on demand, caches up to five segments per stream and prefetches one ahead.

A partial recording can still be inspected. Check job artifact names, attempt, selected seed, JAR commit and retention if a session is missing. Retry the dashboard dispatch for transient failures. Clear the view-v1 Actions cache if corrupted. The deployment job uses the last successful site until a new build passes. A rejected or expired artifact cannot supply missing frames. Live failures can be diagnosed using the public index, configured origin, TLS and remaining disk space. Avoid logging request headers.

## Verification and capacity

Run `python -m unittest discover -s tools/view/tests`, the dashboard checks, and `bash gradlew :companion-server-adapter:test :companion-server-adapter:remapJar` with Java 21. Tests use isolated synthetic data and a real repository replay. The opt-in short local validation used seed 101 and three players for 1,200 ticks with sprint enabled. At 1bfa0d7bd both off and standard took 145 seconds including startup and shutdown at the runner's coarse resolution. Reported mean ticks were 44.01 and 42.38 ms respectively. Sampled peak heap was 667 and 1,018 MB. One pair cannot establish overhead or a speedup. The follow-up capture including task metadata at 88a05f7b6 took 201 seconds while software-rendered screenshots competed for CPU. Both recorded probes delivered seven segments through the local relay without gaps or drops. These are instrumentation checks only. Longer multi-seed overhead, GC and hosted relay capacity remain unqualified.

The latter recording used 119,712 bytes in Actions format and 161,178 bytes after public re-encoding for one simulated minute. A linear extrapolation gives about 9.7 MB per simulated world-hour, or 39 / 387 / 774 / 1,547 MB for 1 / 10 / 20 / 40 four-hour worlds. Movement, terrain, profile and event density affect actual size. Forty is a planning example across batches. Viewer egress also scales with audience. No new runners, database, inference service or paid account are required. Actions storage, relay hosting, disk and traffic count against their respective quotas. Pages playback has no always-on service dependency.
