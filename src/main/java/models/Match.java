package models;

import java.util.List;

public class Match {
    private int matchId;
    private double matchStartTime;
    private double matchEndTime;
    private List<Player> players;
    private GameServer server;

    public Match(int matchId, double matchStartTime, List<Player> players, GameServer server){
        this.matchId = matchId;
        this.matchStartTime = matchStartTime;
        matchEndTime = -1;
        this.players = players;
        this.server = server;

    }


    public int getMatchId() {
        return matchId;
    }

    public double getMatchStartTime() {
        return matchStartTime;
    }

    public double setMatchEndTime(double duration) {
        matchEndTime = matchStartTime + duration;
        return matchEndTime;
    }

    public double getMatchEndTime() {
        return matchEndTime;
    }

    public List<Player> getPlayers() {
        return players;
    }

    public GameServer getServer() {
        return server;
    }

    public void startMatch(){
             Player curr;

        for (int a = 0; a < players.size(); a++){
            curr = players.get(a);

            curr.setPlayerStatus(Player.Status.MATCHED);

            players.set(a, curr);
        }
    }

}
