package config;

public class SimulationConfig {
    private double arrivalRate;
    private double surgeMultiplier;
    private double meanPatience;
    private double meanMatchDuration;
    private int matchSize;
    private int serverCount;
    private int serverCapacity;
    private double simulationDuration;
    private long randomSeed;

    public SimulationConfig(double arrivalRate, double surgeMultiplier, double meanPatience, double meanMatchDuration, int matchSize, int serverCount, int serverCapacity, double simulationDuration
    ) {
        this(arrivalRate, surgeMultiplier, meanPatience, meanMatchDuration, matchSize, serverCount, serverCapacity, simulationDuration, 123456789L);
    }

    public SimulationConfig(double arrivalRate, double surgeMultiplier, double meanPatience, double meanMatchDuration, int matchSize, int serverCount, int serverCapacity, double simulationDuration, long randomSeed
    ) {
        if (!Double.isFinite(arrivalRate) || arrivalRate <= 0) {
            throw new IllegalArgumentException("Arrival rate must be finite and non-negative.");
        }
        if (!Double.isFinite(surgeMultiplier) || surgeMultiplier <= 0) {
            throw new IllegalArgumentException("Surge multiplier must be finite and greater than zero.");
        }
        if (!Double.isFinite(meanPatience) || meanPatience <= 0) {
            throw new IllegalArgumentException("Mean patience must be finite and greater than zero.");
        }
        if (!Double.isFinite(meanMatchDuration) || meanMatchDuration <= 0) {
            throw new IllegalArgumentException("Mean match duration must be finite and greater than zero.");
        }
        if (matchSize <= 0) {
            throw new IllegalArgumentException("Match size must be greater than zero.");
        }
        if (serverCount <= 0) {
            throw new IllegalArgumentException("Server count must be greater than zero.");
        }
        if (serverCapacity <= 0) {
            throw new IllegalArgumentException("Server capacity must be greater than zero.");
        }
        if (!Double.isFinite(simulationDuration) || simulationDuration <= 0) {
            throw new IllegalArgumentException("Simulation duration must be finite and greater than zero.");
        }

        this.arrivalRate = arrivalRate;
        this.surgeMultiplier = surgeMultiplier;
        this.meanPatience = meanPatience;
        this.meanMatchDuration = meanMatchDuration;
        this.matchSize = matchSize;
        this.serverCount = serverCount;
        this.serverCapacity = serverCapacity;
        this.simulationDuration = simulationDuration;
        this.randomSeed = randomSeed;
    }

    public SimulationConfig withSeed(long newSeed) {
        return new SimulationConfig(
                arrivalRate, surgeMultiplier, meanPatience, meanMatchDuration, matchSize, serverCount, serverCapacity, simulationDuration, newSeed
        );
    }

    public double getArrivalRate() {
        return arrivalRate;
    }

    public double getSurgeMultiplier() {
        return surgeMultiplier;
    }

    public double getMeanPatience() {
        return meanPatience;
    }

    public double getMeanMatchDuration() {
        return meanMatchDuration;
    }

    public int getMatchSize() {
        return matchSize;
    }

    public int getServerCount() {
        return serverCount;
    }

    public int getServerCapacity() {
        return serverCapacity;
    }

    public double getSimulationDuration() {
        return simulationDuration;
    }

    public long getRandomSeed() {
        return randomSeed;
    }

    public double getEffectiveArrivalRate() {
        return arrivalRate * surgeMultiplier;
    }

}
