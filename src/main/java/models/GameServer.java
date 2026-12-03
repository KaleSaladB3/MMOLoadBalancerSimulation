package models;

import java.util.ArrayList;
import java.util.List;

public class GameServer {
    private int ServerID;
    private int maxMatchCapacity;
    private List<Match> activeMatches;

    public GameServer(int Id, int capacity) {
        this.ServerID = Id;
        this.maxMatchCapacity = capacity;
        activeMatches = new ArrayList<>();
    }

    public int getServerID() {
        return ServerID;
    }

    public int getMaxMatchCapacity() {
        return maxMatchCapacity;
    }

    public void setMaxMatchCapacity(int maxMatchCapacity) {
        this.maxMatchCapacity = maxMatchCapacity;
    }

    public int getCurrentLoad() {
        return activeMatches.size();
    }

    public void setActiveMatches(List<Match> activeMatches) {
        this.activeMatches = activeMatches;
    }


    public boolean hasCapacity(){
        if(activeMatches.size() < maxMatchCapacity){
            return true;
        }
        else {return false;}
    }


    public void addMatch(Match match){
        if (hasCapacity()){
            activeMatches.add(match);
        }
    }

    public void removeMatch(Match match){
        activeMatches.remove(match);
    }

    public int getServerId() {
    return ServerID;
    }

    public int getMaxCapacity() {
    return  maxMatchCapacity;
    }
}
