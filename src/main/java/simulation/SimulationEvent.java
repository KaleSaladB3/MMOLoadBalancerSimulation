package simulation;

import models.Match;
import models.Player;

import java.util.Objects;

public class SimulationEvent implements Comparable<SimulationEvent> {
    private final double timestamp;
    private final EventType eventType;
    private final Player player;
    private final Match match;
    private final long sequenceId;
    private static long counter;

    private SimulationEvent(double timestamp, EventType eventType, Player player, Match match) {
        if (!Double.isFinite(timestamp) || timestamp < 0) {
            throw new IllegalArgumentException("Timestamp must be finite and non-negative.");
        }
        Objects.requireNonNull(eventType, "eventType");

        this.player = player;
        this.match = match;
        this.timestamp = timestamp;
        this.eventType = eventType;
        this.sequenceId = counter++;
    }

    public static SimulationEvent playerArrival(double eventTime) {
        return new SimulationEvent(eventTime, EventType.PLAYER_ARRIVAL, null, null);
    }

    public static SimulationEvent playerAbandon(double eventTime, Player player) {
        Objects.requireNonNull(player, "player");
        return new SimulationEvent(eventTime, EventType.PLAYER_ABANDON, player, null);
    }

    public static SimulationEvent matchComplete(double eventTime, Match match) {
        Objects.requireNonNull(match, "match");
        return new SimulationEvent(eventTime, EventType.MATCH_COMPLETE, null, match);
    }

    public double getTimestamp() {
        return timestamp;
    }

    public EventType getEventType() {
        return eventType;
    }

    public Player getPlayer() {
        return player;
    }

    public Match getMatch() {
        return match;
    }

    @Override
    public int compareTo(SimulationEvent other) {
        int timestampComparison = Double.compare(this.timestamp, other.timestamp);
        if (timestampComparison == 0) {
            return Long.compare(this.sequenceId, other.sequenceId);
        }
        return timestampComparison;
    }

}
