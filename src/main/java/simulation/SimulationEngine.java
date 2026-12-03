package simulation;

import config.SimulationConfig;
import loadbalancer.LoadBalancer;
import metrics.SimulationMetrics;
import models.GameServer;
import models.Match;
import models.Player;
import queue.MatchmakingQueue;
import servers.ServerPool;

import java.util.List;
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
            recordSystemState(currentTime);
        }

        recordSystemState(config.getSimulationDuration());
    }

    public SimulationMetrics getMetrics() {
        return simulationMetrics;
    }

    public void processNextEvent(SimulationEvent event) {
        switch (event.getEventType()) {
            case PLAYER_ARRIVAL:
                Player player = new Player(nextPlayerId++, generatePatienceTime(), currentTime);
                matchmakingQueue.addPlayer(player);
                simulationMetrics.recordArrival();
                scheduleEvent(SimulationEvent.playerAbandon(currentTime + player.getPatience(), player));
                evaluateQueue();
                scheduleEvent(SimulationEvent.playerArrival(currentTime + generateArrivalTime()));
                break;
            case PLAYER_ABANDON:
                Player abandoningPlayer = event.getPlayer();
                if (abandoningPlayer.getPlayerStatus() == Player.Status.IN_QUEUE) {
                    abandoningPlayer.setPlayerStatus(Player.Status.ABANDONED);
                    matchmakingQueue.removePlayer(abandoningPlayer);
                    simulationMetrics.recordAbandonment(abandoningPlayer);
                    evaluateQueue();
                }
                break;
            case MATCH_COMPLETE:
                Match completedMatch = event.getMatch();
                completedMatch.getServer().removeMatch(completedMatch);
                evaluateQueue();
                break;
        }
    }

    public void scheduleEvent(SimulationEvent event) {
        Objects.requireNonNull(event, "event");
        if (event.getTimestamp() <= config.getSimulationDuration()) {
            futureEventList.add(event);
        }
    }

    public void evaluateQueue() {
        while (matchmakingQueue.hasFullBatch() && serverPool.hasAvailableCapacity()) {
            GameServer server = loadBalancer.leastLoadedServer();
            List<Player> players = matchmakingQueue.dequeueMatchGroup();
            Match match = new Match(nextMatchId++, currentTime, players, server);
            match.setMatchEndTime(generateMatchDuration());
            loadBalancer.dispatchMatch(match, server);
            simulationMetrics.recordMatch(match);
            scheduleEvent(SimulationEvent.matchComplete(match.getMatchEndTime(), match));
        }
    }

    public double getCurrentTime() {
        return currentTime;
    }

    public int getCurrentQueueLength() {
        return matchmakingQueue.getQueueLength();
    }

    public double getCurrentUtilization() {
        int totalLoad = 0;
        for (GameServer server : serverPool.getServers()) {
            totalLoad += server.getCurrentLoad();
        }
        return totalLoad / (double) (config.getServerCount() * config.getServerCapacity());
    }

    public List<GameServer> getServers() {
        return serverPool.getServers();
    }

    public boolean stepTo(double targetTime) {
        double clampedTarget = Math.min(targetTime, config.getSimulationDuration());

        while (!futureEventList.isEmpty()
                && futureEventList.peek().getTimestamp() <= clampedTarget) {
            SimulationEvent event = futureEventList.poll();
            currentTime = event.getTimestamp();
            processNextEvent(event);
            recordSystemState(currentTime);
        }

        currentTime = clampedTarget;
        recordSystemState(currentTime);
        return currentTime < config.getSimulationDuration();
    }

    private void recordSystemState(double time) {
        int totalLoad = 0;
        for (GameServer server : serverPool.getServers()) {
            totalLoad += server.getCurrentLoad();
        }

        double utilization = totalLoad
                / (double) (config.getServerCount() * config.getServerCapacity());
        simulationMetrics.recordQueueLength(time, matchmakingQueue.getQueueLength());
        simulationMetrics.recordUtilization(time, utilization);
    }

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
