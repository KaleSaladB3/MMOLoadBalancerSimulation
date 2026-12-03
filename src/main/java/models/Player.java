package models;

public class Player {

    private int playerId;

    public enum Status {IN_QUEUE, MATCHED, ABANDONED}

    ;
    private Status playerStatus;
    private double patience;
    private double arrivalTime;

    public Player(int playerId, double patience, double arrivalTime) {
        this.playerId = playerId;
        this.patience = patience;
        this.arrivalTime = arrivalTime;
        setPlayerStatus(Status.IN_QUEUE);
    }

    public Status getPlayerStatus() {
        return playerStatus;
    }

    public void setPlayerStatus(Status status) {
        this.playerStatus = status;
    }

    public double getArrivalTime() {
        return arrivalTime;
    }

    public double getPatience() {
        return patience;
    }

    public int getPlayerId() {
        return playerId;
    }

    public double getWaitTime(double currentTime) {
        return currentTime - arrivalTime;
    }
}
