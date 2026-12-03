package loadbalancer;

import models.GameServer;
import models.Match;
import servers.ServerPool;

import java.util.List;

public class LoadBalancer {
    private ServerPool serverPool;

    public LoadBalancer(ServerPool serverPool) {
        this.serverPool = serverPool;
    }

    public GameServer leastLoadedServer() {

        if (!serverPool.hasAvailableCapacity()) {
            return null;
        } else {
            List<GameServer> availableServers = serverPool.AvailableServers();
            GameServer smallest = availableServers.get(0);

            for (int i = 1; i < availableServers.size(); i++) {

                if (smallest.getCurrentLoad() > availableServers.get(i).getCurrentLoad()) {
                    smallest = availableServers.get(i);
                }
            }
            return smallest;
        }
    }


    public void dispatchMatch(Match match, GameServer server) {
        if (server != null && server.hasCapacity()) {
            match.startMatch();
            server.addMatch(match);
        }
    }

}
