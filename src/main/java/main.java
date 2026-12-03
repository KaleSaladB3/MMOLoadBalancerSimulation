import config.SimulationConfig;
import simulation.SimulationEngine;

public class main {
    public static void main(String[] args)
    {
        SimulationConfig config = new SimulationConfig(0.3,1,30,60,4,20,2,1000);
        SimulationEngine simulationEngine = new SimulationEngine(config);

        simulationEngine.run();
        simulationEngine.getMetrics().generateSummary();


    }
}
