package queue;

import models.Player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Queue;

public class MatchmakingQueue {
    private final Queue<Player> players;
    private final int matchSize;

    public MatchmakingQueue(int matchSize) {
        if (matchSize <= 0) {
            throw new IllegalArgumentException("Match size must be greater than zero.");
        }

        this.players = new ArrayDeque<>();
        this.matchSize = matchSize;
    }

    public void addPlayer(Player player) {
        players.add(Objects.requireNonNull(player, "player"));
    }

    public void removePlayer(Player player) {
        players.remove(Objects.requireNonNull(player, "player"));
    }

    public boolean hasFullBatch() {
        return players.size() >= matchSize;
    }

    public List<Player> dequeueMatchGroup() {

        if (hasFullBatch()) {
            List<Player> offToGame = new ArrayList<>();
            int x = 0;

            while (x < matchSize) {
                offToGame.add(players.poll());
                x++;
            }
            return offToGame;
        } else {
            throw new IllegalStateException("not enough players.");
        }
    }

    public int getQueueLength() {
        return players.size();
    }

}
