import config.SimulationConfig;
import metrics.SimulationMetrics;
import simulation.SimulationEngine;

public class main {
    public static void main(String[] args) {
        SimulationConfig config = new SimulationConfig(
                0.5, 1.0, 30.0, 60.0, 4, 3, 2, 1000.0, 12345L
        );
        SimulationEngine engine = new SimulationEngine(config);
        engine.run();

        SimulationMetrics metrics = engine.getMetrics();
        System.out.printf(
                "Simulation Results (%.0f simulated seconds)%n"
                        + "Arrivals:                 %d%n"
                        + "Matches created:          %d%n"
                        + "Players matched:          %d%n"
                        + "Average wait:             %.2f s%n"
                        + "Maximum wait:             %.2f s%n"
                        + "Abandonments:             %d (%.2f%%)%n"
                        + "Mean server utilization:  %.2f%%%n",
                config.getSimulationDuration(),
                metrics.getTotalArrivals(),
                metrics.getTotalMatches(),
                metrics.getTotalMatchedPlayers(),
                metrics.calculateAverageWaitTime(),
                metrics.getMaxWaitTime(),
                metrics.getTotalAbandonment(),
                metrics.calculateAbandonmentRate() * 100,
                metrics.calculateServerUtilization() * 100
        );
    }
}
