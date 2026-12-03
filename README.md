# MMO Load Balancer Simulation

A Java 17 discrete-event simulation of MMO player matchmaking and a pool of game servers, with a JavaFX dashboard for configuring and observing a run.

## Requirements

- JDK 17 or newer
- Maven 3.8 or newer

JavaFX Controls 17.0.14 and the JavaFX Maven plugin are declared in `pom.xml`; Maven resolves the platform-specific runtime artifacts. No separate JavaFX SDK installation is needed for the Maven launch.

## Run the dashboard

From the repository root:

```shell
mvn clean javafx:run
```

In IntelliJ IDEA, reload the Maven project and run `ui.DashboardLauncher`. Launching `ui.DashboardApp` directly as a regular Java application may fail with a missing JavaFX runtime error; use the launcher or Maven goal instead.

The dashboard lets you configure arrival rate, surge multiplier, player patience, match duration and size, server count and capacity, simulation duration, and random seed. Presets update the configuration. The playback bar stays visible below the dashboard and provides Play/Pause, Reset, simulation clock, and speed control.

The dashboard includes live queue and server visualization, queue-length and utilization charts, wait-time distribution, and summary KPI cards.

## Run a completed simulation summary

The `main` entry point runs the default configuration to completion and prints a summary of the same aggregate metrics shown in the dashboard:

```shell
mvn -q compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=main
```

The JavaFX Maven plugin targets the dashboard launcher, so the console run invokes Maven's Exec plugin explicitly. `ScenarioRunner` is also available for comparing configurations over multiple seeded replications.

## Build and tests

```shell
mvn test
```

## Project guide

See [IMPLEMENTATION.md](IMPLEMENTATION.md) for the model, implementation, event flow, metric definitions, UI data path, and known limitations.
