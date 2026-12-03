import config.SimulationConfig;
import simulation.ScenarioResult;
import simulation.ScenarioRunner;

import java.util.List;

public class main {
    public static void main(String[] args) {
        SimulationConfig baseline = new SimulationConfig(0.3, 1.0, 30, 60, 4, 20, 2, 1000);
        List<ScenarioResult> results = List.of(
                new ScenarioRunner().runScenario("Baseline", baseline, 10, baseline.getRandomSeed()),
                new ScenarioRunner().runScenario(
                        "Traffic Surge",
                        new SimulationConfig(0.3, 2.5, 30, 60, 4, 20, 2, 1000),
                        10,
                        baseline.getRandomSeed()
                ),
                new ScenarioRunner().runScenario(
                        "Scaled Servers",
                        new SimulationConfig(0.3, 1.0, 30, 60, 4, 30, 2, 1000),
                        10,
                        baseline.getRandomSeed()
                ),
                new ScenarioRunner().runScenario(
                        "Impatient Players",
                        new SimulationConfig(0.3, 1.0, 10, 60, 4, 20, 2, 1000),
                        10,
                        baseline.getRandomSeed()
                )
        );

        System.out.printf(
                "%-22s %5s %12s %12s %14s %14s %12s %12s%n",
                "Scenario", "Runs", "Wait Mean", "Wait StdDev",
                "Abandon Mean", "Abandon StdDev", "Util Mean", "Util StdDev"
        );
        for (ScenarioResult result : results) {
            System.out.printf(
                    "%-22s %5d %12.3f %12.3f %13.2f%% %13.2f%% %11.2f%% %11.2f%%%n",
                    result.scenarioName(),
                    result.replications(),
                    result.meanWaitTime(),
                    result.stdDevWaitTime(),
                    result.meanAbandonmentRate() * 100,
                    result.stdDevAbandonmentRate() * 100,
                    result.meanUtilization() * 100,
                    result.stdDevUtilization() * 100
            );
        }
    }
}
