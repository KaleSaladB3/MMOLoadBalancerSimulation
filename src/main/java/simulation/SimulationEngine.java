package simulation;

import config.SimulationConfig;
import loadbalancer.LoadBalancer;
import metrics.SimulationMetrics;
import models.GameServer;
import queue.MatchmakingQueue;
import servers.ServerPool;

import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Random;

public class SimulationEngine {
    private double currentTime;
    private final PriorityQueue<SimulationEvent> futureEventList;
    private final SimulationConfig config;
    private final MatchmakingQueue matchmakingQueue;
    private final ServerPool serverPool;
    private final LoadBalancer loadBalancer;
    private final SimulationMetrics simulationMetrics;
    private final Random random;

    private int nextPlayerId = 1;
    private int nextMatchId = 1;

    public SimulationEngine(SimulationConfig config) {
        this.config = Objects.requireNonNull(config, "config");
        this.currentTime = 0.0;
        this.futureEventList = new PriorityQueue<>();
        this.matchmakingQueue = new MatchmakingQueue(config.getMatchSize());
        this.serverPool = new ServerPool();
        this.loadBalancer = new LoadBalancer(serverPool);
        this.simulationMetrics = new SimulationMetrics();
        this.random = new Random(config.getRandomSeed());

        for (int serverId = 1; serverId <= config.getServerCount(); serverId++) {
            serverPool.addServer(new GameServer(serverId, config.getServerCapacity()));
        }
    }

    public void initialize() {
        simulationMetrics.recordQueueLength(0.0, matchmakingQueue.getQueueLength());
        simulationMetrics.recordUtilization(0.0, 0.0);

        if (config.getEffectiveArrivalRate() > 0) {
            scheduleEvent(SimulationEvent.playerArrival(currentTime + generateArrivalTime()));
        }
    }

    public void run() {

        initialize();

        while (!futureEventList.isEmpty()
                && futureEventList.peek().getTimestamp() <= config.getSimulationDuration()) {
            SimulationEvent event = futureEventList.poll();
            currentTime = event.getTimestamp();
            processNextEvent(event);
        }


    }

    public void processNextEvent(SimulationEvent event) {
        switch (event.getEventType()) {
            case PLAYER_ARRIVAL:
                break;
            case PLAYER_ABANDON:
                break;
            case MATCH_COMPLETE:
                break;
        }
    }

    public void scheduleEvent(SimulationEvent event) {
        Objects.requireNonNull(event, "event");
        if (event.getTimestamp() <= config.getSimulationDuration()) {
            futureEventList.add(event);
        }
    }

    public void evaluateQueue(){}

    public double generateArrivalTime() {
        double meanInterArrivalTime = 1.0 / config.getEffectiveArrivalRate();
        return sampleExponential(meanInterArrivalTime);
    }

    public double generatePatienceTime() {
        return sampleExponential(config.getMeanPatience());
    }

    public double generateMatchDuration() {
        return sampleExponential(config.getMeanMatchDuration());
    }

    private double sampleExponential(double mean) {
        return -mean * Math.log(1.0 - random.nextDouble());
    }

}
