<h1 align="center"><img src="assets/signal-b/Signal-readme.png" width="100%" alt="Kindred MC"></h1>

<p align="center"><strong>Autonomous AI players for Minecraft Java Edition</strong></p>

<p align="center">
  <a href="#quick-start">Quick start</a> ·
  <a href="https://mathew-o.github.io/Kindred-MC/">Evaluation dashboard</a> ·
  <a href="docs/operator-guide.md">Operator guide</a> ·
  <a href="#contribute">Contribute</a>
</p>

Give Kindred a goal like “get to the Nether,” then go work on your base. Your teammate starts with empty pockets, gathers wood, crafts tools and works toward a lit portal. Along the way, it has to eat, avoid danger and recover its gear if it dies.

Kindred runs on your Fabric server. **No API key or extra Minecraft account is required.** You can join a survival run, ask a player to build a cabin from gathered materials, or challenge it to a race. You can also play Manhunt or compete in a themed build battle.

> [!IMPORTANT]
> **Development build.** Use a disposable world. Players can get stuck or die during long runs, and a full survival playthrough to the Ender Dragon is still a project goal. Keep backups before enabling block edits.

## Quick start

1. Set up a **Minecraft Java 1.21.1** server with [JDK 21](https://adoptium.net/temurin/releases/?version=21), [Fabric Loader](https://fabricmc.net/use/server/) `0.19.5` and [Fabric API](https://modrinth.com/mod/fabric-api/versions?g=1.21.1) `0.116.17+1.21.1`.
2. [Download the source](https://github.com/Mathew-O/Kindred-MC/archive/refs/heads/main.zip), extract it and run `./gradlew build` from the project root. On Windows, run `.\gradlew.bat build`.
3. With the server stopped, copy `companion-server-adapter/build/libs/kindred-mc-0.1.0-SNAPSHOT.jar` into its `mods/` folder. Start the server and join as an operator.

### Meet your first player

Choose **Kindred**, **Sol** or **Echo**. To send Kindred on a portal run, enter these commands one at a time. The second command enables block breaking and placement **server-wide**.

```text
/aiplayer roster spawn Kindred
/aiplayer edits on
/aiplayer goal nether Kindred
```

Ask **“Kindred, what are you doing?”** in chat. To cancel the goal, use `/aiplayer goal none Kindred`. To turn off AI block edits for everyone, use `/aiplayer edits off`.

Want a visual control panel? Install the same JAR on your Fabric client and press **K** to see health, hunger, goals and progress. Full vanilla-client compatibility is still being tested.

## Follow the experiments

**Can an autonomous player experience Minecraft the way a human would?** Read the [research direction](docs/research.md) to see how we plan to study what a player chooses to do when nobody gives it a task.

[**Open the evaluation dashboard →**](https://mathew-o.github.io/Kindred-MC/)

How often does a team reach the Nether? Where does it lose time? Explore [dragon progression](https://mathew-o.github.io/Kindred-MC/#/dragon-progression), inspect [recurring failures](https://mathew-o.github.io/Kindred-MC/#/failure-analysis) or [compare runs](https://mathew-o.github.io/Kindred-MC/#/compare) on matching seeds. The dashboard refreshes after completed E-40 probes and on a six-hour schedule.

## Technical specifications

| Component | Details |
| --- | --- |
| Platform | Minecraft Java 1.21.1 · Fabric · Java 21 |
| Server | Native server-side players with vanilla inventory, hunger and tool wear |
| Player limit | 3 by default · configurable from 1 to 12 via `maxNativePlayers` in `<world>/kindred/edits.properties` |
| Decision-making | Local Java code handles survival, navigation, crafting and task selection. External model integration is optional and off by default. |
| Persistence | Minecraft saves hold physical items. SQLite stores player metadata and world events. Back up both together. |
| Build | Gradle 8.14.3 wrapper · [Build manifest](release-manifest.json) |

See the [player contract](minecraft_player_spec.md) for the rules of survival and the [architecture guide](docs/player-architecture.md) for how the modules fit together.

## Contribute

**Continuing another agent’s work?** Open [Handoffs for Claude and other agents](docs/handoffs/README.md) for saved prompts, evidence and next steps.

**Playtesters** can help by sharing a run where a player got stuck. [Open an issue](https://github.com/Mathew-O/Kindred-MC/issues/new) with the build or commit, world seed, goal, steps to reproduce and what happened. A short clip or a dashboard link helps. Remove private server details and keys from logs.

**Developers** can start with the [feature tracker](docs/feature-spec.md) and [contribution workflow](AGENTS.md). For a behavior change, include a test that reproduces the problem and explain what changed in your pull request.

<details>
<summary>Development commands and repository layout</summary>

```sh
./gradlew :companion-testkit:run                 # Local demo without Minecraft
./gradlew build                                  # Compile and run unit tests
./gradlew :companion-server-adapter:runGametest   # Native Minecraft tests
```

On Windows, replace `./gradlew` with `.\gradlew.bat`.

| Directory | What lives here |
| --- | --- |
| `companion-core/` | Decisions, goals and skills |
| `companion-server-adapter/` | Fabric integration, player bodies, commands and the K panel |
| `companion-persistence/` · `companion-scheduler/` | SQLite storage, time zones and activity limits |
| `companion-model/` · `companion-testkit/` | Optional model integrations and test helpers |
| [`dashboard/`](dashboard/README.md) · `tools/` | Dashboard, evaluation scripts and data collection |

[Documentation index](docs/README.md) · [Validation guide](docs/validation.md)

</details>
