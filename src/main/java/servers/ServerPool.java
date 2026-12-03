package servers;

import models.GameServer;

import java.util.ArrayList;
import java.util.List;

public class ServerPool {
    private List<GameServer> Servers;

    public ServerPool() {
        Servers = new ArrayList<>();
    }


    public void addServer(GameServer server) {
        Servers.add(server);
    }

    public List<GameServer> getServers() {
        return Servers;
    }

    public boolean hasAvailableCapacity() {
        boolean hasCapacity = false;
        GameServer curr;
        for (GameServer server : Servers) {
            curr = server;

            if (curr.hasCapacity()) {
                hasCapacity = true;
                break;
            }
        }
        return hasCapacity;
    }

    public List<GameServer> AvailableServers() {
        List<GameServer> available = new ArrayList<>();
        GameServer curr;


        for (GameServer server : Servers) {
            curr = server;

            if (curr.hasCapacity()) {
                available.add(curr);
            }
        }
        return available;
    }
}
