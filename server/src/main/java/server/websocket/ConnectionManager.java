package server.websocket;

import org.eclipse.jetty.websocket.api.Session;

import java.util.HashSet;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionManager {

    private Map<Integer, HashSet<Connection>> gamePools;

    public ConnectionManager() {
        this.gamePools = new ConcurrentHashMap<>();
    }

    public void add(String authToken, Integer gameID, Session session) {
        Connection connection = new Connection(authToken, session);
        HashSet<Connection> gamePool = gamePools.computeIfAbsent(gameID, k -> new HashSet<>());
        gamePool.add(connection);
    }
}
