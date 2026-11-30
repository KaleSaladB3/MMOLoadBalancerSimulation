# MMO Load Balancer Simulation

A JavaFX starter dashboard for exploring how player load might be distributed across
regional MMO game servers. The current demo generates random player-count changes;
it does not connect to a game or implement a production load-balancing algorithm.

## Requirements

- JDK 17 or newer
- Maven 3.8 or newer

## Run the dashboard

```sh
mvn clean javafx:run
```

The dashboard displays simulated player counts and utilization for three regional
servers. Load values update once per second, and heavily loaded servers are highlighted.

## Build

```sh
mvn clean package
```