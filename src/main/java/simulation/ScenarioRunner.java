package simulation;

import config.SimulationConfig;
import metrics.SimulationMetrics;

import java.util.Objects;

public class ScenarioRunner {
    public ScenarioResult runScenario(String name, SimulationConfig baseConfig, int replications, long baseSeed) {
        Objects.requireNonNull(baseConfig, "baseConfig");
        if (replications < 2) {
            throw new IllegalArgumentException("At least two replications are required.");
        }

        double[] waitTimes = new double[replications];
        double[] abandonmentRates = new double[replications];
        double[] utilizations = new double[replications];

        for (int i = 0; i < replications; i++) {
            SimulationConfig runConfig = baseConfig.withSeed(baseSeed + i);
            SimulationEngine engine = new SimulationEngine(runConfig);
            engine.run();

            SimulationMetrics metrics = engine.getMetrics();
            waitTimes[i] = metrics.calculateAverageWaitTime();
            abandonmentRates[i] = metrics.calculateAbandonmentRate();
            utilizations[i] = metrics.calculateServerUtilization();
        }

        double meanWaitTime = mean(waitTimes);
        double meanAbandonmentRate = mean(abandonmentRates);
        double meanUtilization = mean(utilizations);

        return new ScenarioResult(
                name,
                replications,
                meanWaitTime,
                stdDev(waitTimes, meanWaitTime),
                meanAbandonmentRate,
                stdDev(abandonmentRates, meanAbandonmentRate),
                meanUtilization,
                stdDev(utilizations, meanUtilization)
        );
    }

    private double mean(double[] values) {
        double sum = 0.0;
        for (double value : values) {
            sum += value;
        }
        return sum / values.length;
    }

    private double stdDev(double[] values, double mean) {
        double squaredDifferences = 0.0;
        for (double value : values) {
            double difference = value - mean;
            squaredDifferences += difference * difference;
        }
        return Math.sqrt(squaredDifferences / (values.length - 1));
    }
}
