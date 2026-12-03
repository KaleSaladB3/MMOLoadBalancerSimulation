






# Implementation Guide

## Overview

The project is a Java 17 discrete-event model of player arrivals, matchmaking batches, server dispatch, and match completion. The JavaFX dashboard advances the same simulation in small simulated-time steps and visualizes its state. The console entry point runs a simulation to completion and prints its aggregate results; `ScenarioRunner` supports repeatable scenario comparisons.

## Source layout

| Location | Responsibility |
| --- | --- |
| `config/SimulationConfig.java` | Validates and stores model parameters; `withSeed` copies a configuration with a replication seed. |
| `models/Player.java` | Player identity, queue/match/abandon status, arrival time, and patience. |
| `models/Match.java` | A batch of players, its start and completion times, and assigned server. |
| `models/GameServer.java` | Active matches and per-server match capacity. |
| `servers/ServerPool.java` | The configured collection of servers and capacity queries. |
| `loadbalancer/LoadBalancer.java` | Dispatches each match to the least-loaded server that has room. |
| `queue/MatchmakingQueue.java` | FIFO player queue and fixed-size batch extraction. |
| `simulation/SimulationEvent.java`, `EventType.java` | Timestamped arrival, abandonment, and match-completion events. |
| `simulation/SimulationEngine.java` | Event scheduling, model state transitions, and stepped or full-duration execution. |
| `metrics/SimulationMetrics.java` | Counts, wait-time samples, queue history, utilization history, and aggregate calculations. |
| `simulation/ScenarioRunner.java`, `ScenarioResult.java` | Multiple seeded runs and mean/sample-standard-deviation aggregation. |
| `ui/DashboardApp.java` | JavaFX controls, playback, live visualizations, charts, and KPI labels. |
| `ui/DashboardLauncher.java` | Non-`Application` entry point used by the JavaFX Maven plugin and IDE. |
| `src/main/resources/ui/dashboard.css` | Dark dashboard theme and chart/control styling. |

## Simulation flow

1. Construct `SimulationConfig` and `SimulationEngine`. The engine creates the server pool and owns the matchmaking queue, load balancer, random generator, metrics, and future-event priority queue.
2. `initialize()` records the empty state at time zero and schedules the first player arrival.
3. Events are ordered by timestamp. Events with the same timestamp are processed in insertion order.
4. An arrival creates a player with exponentially distributed patience, records the arrival, and schedules that player's abandonment. The engine attempts to form batches and schedules the next arrival.
5. Whenever a full batch can be dispatched, the queue removes a FIFO group of `matchSize` players. The load balancer assigns it to the least-loaded available server, marks its players matched, records the match and wait times, and schedules completion.
6. An abandonment removes a player only if the player is still in the queue. A completion frees its server slot. Both transitions re-evaluate the queue.
7. `run()` processes events through the configured duration. `stepTo()` supports dashboard playback by processing events through a requested time and recording the resulting system state.

The inter-arrival, patience, and match-duration samples are exponential. The random seed is part of `SimulationConfig`, so a run can be reproduced by using the same parameters and seed. Events after the configured simulation duration are not scheduled. A match already running at the duration boundary remains active in the final utilization state.

## Metrics

- **Average wait:** mean queue wait of players who entered a match. Abandoned-player wait is not included.
- **Abandonment rate:** abandoned players divided by total arrivals.
- **Maximum wait:** largest recorded matched-player wait.
- **Queue history:** timestamped queue length samples.
- **Utilization:** active matches divided by total match slots (`serverCount × serverCapacity`). `calculateServerUtilization()` computes a time-weighted average across recorded utilization samples.

The dashboard's **Mean Utilization** KPI shows the time-weighted average up to the current simulated time. The utilization chart and live server cards show current utilization/load at each playback update.

## Dashboard behavior

`DashboardLauncher` starts `DashboardApp` through JavaFX. The left panel configures the simulation and applies presets. The fixed bottom playback bar contains the simulation clock, speed slider, Play/Pause, and Reset, so playback controls remain visible while the parameter panel scrolls.

When Play is pressed, the dashboard builds a fresh configuration and engine, initializes the engine, and uses a JavaFX `Timeline` to call `stepTo()` repeatedly. Each tick updates KPI cards, line charts, the wait-time histogram, and the canvas view of the matchmaking queue, load balancer, and server pool. Reset stops the timeline, clears the active run, and clears chart/KPI state.

## Scenario comparisons

`ScenarioRunner.runScenario(name, baseConfig, replications, baseSeed)` requires at least two replications and a non-null configuration. Each run uses `baseSeed + i`; the runner calculates the mean and sample standard deviation (`n - 1`) of average wait, abandonment rate, and time-weighted utilization. The default-package `main` class runs one default configuration to completion and prints the final dashboard-style KPIs plus arrival, match, and wait-time totals.

## Set up and run the project

### Prerequisites

- Install a JDK 17 or newer. Ensure `java` is available on your `PATH`.
- Install Apache Maven 3.8 or newer and ensure `mvn` is available on your `PATH`.
- Use an internet connection the first time you build so Maven can download the dependencies and plugins declared in `pom.xml`.

Verify the Java and Maven installations from a terminal:

```shell
java -version
mvn -version
```

### Get the project

Clone or download the repository, then open a terminal in the directory containing `pom.xml`. The commands below should be run from this project root.

In IntelliJ IDEA, choose **Open** and select the project folder or `pom.xml`. If prompted, load the Maven project. Confirm that the project SDK is set to JDK 17 or newer and wait for Maven dependency resolution to finish.

### Build and test

Compile the project and run its tests:

```shell
mvn clean test
```

The project currently contains no automated test classes, so this command verifies compilation and Maven setup.

### Launch the JavaFX dashboard

Start the dashboard with Maven:

```shell
mvn javafx:run
```

Maven downloads JavaFX Controls 17.0.14 and the appropriate platform runtime artifacts from the dependencies in `pom.xml`. A separate JavaFX SDK installation or manually configured module path is not required for this launch method.

In IntelliJ IDEA, run `ui.DashboardLauncher` as a Java application after Maven import. Do not launch `ui.DashboardApp` directly as a plain Java application: it extends JavaFX `Application`, and a regular application configuration may omit the JavaFX runtime module path.

When the dashboard opens, adjust the simulation parameters or choose a preset, then press **Play** in the fixed playback bar. Use the speed slider to control how quickly simulated time advances; **Reset** clears the current run.

### Run the console summary instead

To run a completed simulation without opening the GUI:

```shell
mvn -q compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=main
```

This prints final totals and aggregate KPIs for the default configuration.

### Troubleshooting

- **`mvn` is not recognized:** install Maven and add its `bin` directory to `PATH`, or use the Maven installation configured in the IDE.
- **Wrong Java version:** check `java -version` and the IDE project's SDK; both should use JDK 17 or newer.
- **JavaFX runtime components are missing:** launch with `mvn javafx:run` or use the `ui.DashboardLauncher` IntelliJ configuration. Avoid launching `ui.DashboardApp` directly.
- **Dependency/plugin download fails:** confirm network access and retry the Maven command from the project root.

## Current limitations

- The dashboard processes simulation steps and redraws charts on the JavaFX application thread. Very high arrival rates or long simulated durations can make the interface sluggish; move simulation work off the UI thread before targeting heavy workloads.
- The wait histogram is rebuilt from all matched-player wait samples on each playback tick, which adds work as the sample grows.
- The simulation is a simplified model: players are matched in fixed FIFO batches; servers have identical capacity; and arrival, patience, and match duration use exponential distributions.
- The project currently has no automated test classes under `src/test`.
