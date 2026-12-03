package simulation;

public record ScenarioResult(
        String scenarioName,
        int replications,
        double meanWaitTime,
        double stdDevWaitTime,
        double meanAbandonmentRate,
        double stdDevAbandonmentRate,
        double meanUtilization,
        double stdDevUtilization
) {
}
