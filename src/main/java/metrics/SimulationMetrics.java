package metrics;

import models.Match;
import models.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class SimulationMetrics {
    public record TimePoint(double time, double value) {
    }

    private int totalArrivals;
    private int totalMatchedPlayers;
    private int totalMatches;
    private int totalAbandonment;
    private double totalWaitTime;
    private double maxWaitTime;
    private final List<TimePoint> queueHistory;
    private final List<TimePoint> utilizationHistory;
    private final List<Double> waitTimes;

    public SimulationMetrics() {
        queueHistory = new ArrayList<>();
        utilizationHistory = new ArrayList<>();
        waitTimes = new ArrayList<>();
    }

    public void recordArrival() {
        totalArrivals++;
    }

    public void recordMatch(Match match) {
        Objects.requireNonNull(match, "match");
        totalMatches++;
        totalMatchedPlayers += match.getPlayers().size();

        for (Player player : match.getPlayers()) {
            recordWaitTime(player.getWaitTime(match.getMatchStartTime()));
        }
    }

    public void recordAbandonment(Player player) {
        Objects.requireNonNull(player, "player");
        totalAbandonment++;
    }

    public void recordWaitTime(double waitTime) {
        if (!Double.isFinite(waitTime) || waitTime < 0) {
            throw new IllegalArgumentException("Wait time must be finite and non-negative.");
        }

        waitTimes.add(waitTime);
        totalWaitTime += waitTime;
        maxWaitTime = Math.max(maxWaitTime, waitTime);
    }

    public double calculateAverageWaitTime() {
        return waitTimes.isEmpty() ? 0 : totalWaitTime / waitTimes.size();
    }

    public int getTotalArrivals() {
        return totalArrivals;
    }

    public int getTotalMatches() {
        return totalMatches;
    }

    public int getTotalMatchedPlayers() {
        return totalMatchedPlayers;
    }

    public int getTotalAbandonment() {
        return totalAbandonment;
    }

    public double getMaxWaitTime() {
        return maxWaitTime;
    }

    public double calculateAbandonmentRate() {
        return totalArrivals == 0 ? 0 : (double) totalAbandonment / totalArrivals;
    }

    public void recordQueueLength(double time, int queueLength) {
        if (queueLength < 0) {
            throw new IllegalArgumentException("Queue length must be non-negative.");
        }
        recordTimePoint(queueHistory, time, queueLength);
    }

    public void recordUtilization(double time, double utilization) {
        if (!Double.isFinite(utilization) || utilization < 0 || utilization > 1) {
            throw new IllegalArgumentException("Utilization must be between zero and one.");
        }
        recordTimePoint(utilizationHistory, time, utilization);
    }

    private void recordTimePoint(List<TimePoint> history, double time, double value) {
        if (!Double.isFinite(time) || time < 0) {
            throw new IllegalArgumentException("Time must be finite and non-negative.");
        }

        if (!history.isEmpty()) {
            TimePoint previous = history.get(history.size() - 1);
            if (time < previous.time()) {
                throw new IllegalArgumentException("Metric history timestamps must be non-decreasing.");
            }
            if (time == previous.time()) {
                history.set(history.size() - 1, new TimePoint(time, value));
                return;
            }
        }
        history.add(new TimePoint(time, value));
    }

    public double calculateServerUtilization() {
        if (utilizationHistory.isEmpty()) {
            return 0;
        }
        if (utilizationHistory.size() == 1) {
            return utilizationHistory.get(0).value();
        }

        double weightedUtilization = 0;
        for (int i = 0; i < utilizationHistory.size() - 1; i++) {
            TimePoint current = utilizationHistory.get(i);
            TimePoint next = utilizationHistory.get(i + 1);
            weightedUtilization += current.value() * (next.time() - current.time());
        }

        double observedDuration = utilizationHistory.get(utilizationHistory.size() - 1).time()
                - utilizationHistory.get(0).time();
        return weightedUtilization / observedDuration;
    }

    public void generateSummary() {
        System.out.printf(
                "Simulation Summary%n"
                        + "Total arrivals: %d%n"
                        + "Matched players: %d%n"
                        + "Matches created: %d%n"
                        + "Abandonments: %d (%.2f%%)%n"
                        + "Average matched-player wait: %.2f%n"
                        + "Maximum matched-player wait: %.2f%n"
                        + "Average server utilization: %.2f%%%n",
                totalArrivals,
                totalMatchedPlayers,
                totalMatches,
                totalAbandonment,
                calculateAbandonmentRate() * 100,
                calculateAverageWaitTime(),
                maxWaitTime,
                calculateServerUtilization() * 100
        );
    }

    public List<TimePoint> getQueueHistory() {
        return Collections.unmodifiableList(queueHistory);
    }

    public List<TimePoint> getUtilizationHistory() {
        return Collections.unmodifiableList(utilizationHistory);
    }

    public List<Double> getWaitTimes() {
        return Collections.unmodifiableList(waitTimes);
    }
}