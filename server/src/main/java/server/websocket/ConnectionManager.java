package server.websocket;

import com.google.gson.Gson;
import org.eclipse.jetty.websocket.api.Session;
import websocket.messages.ServerMessage;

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
        gamePools.computeIfAbsent(gameID, k -> new HashSet<>());
        gamePools.get(gameID).add(connection);
    }

    public void remove(Integer gameID, Session session) {
        var gamePool = gamePools.get(gameID);
        if (gamePool != null) {
            gamePool.removeIf(connection -> connection.getSession().equals(session));
            if (gamePool.isEmpty()) {
                gamePools.remove(gameID);
            }
        }
    }

    public void broadcast(Integer gameID, String excludeToken, ServerMessage message) {
        var gamePool = gamePools.get(gameID);
        if (gamePool == null) {
            return;
        }
        for (var connection : gamePool) {
            if (connection.getSession().isOpen()) {
                if (!connection.getAuthToken().equals(excludeToken)) {
                    connection.send(new Gson().toJson(message));
                }
            }
        }
    }

    public void sendMessage(Session session, ServerMessage message) {
        try {
            if (session.isOpen()) {
                String json = new Gson().toJson(message);
                session.getRemote().sendString(json);
            } else {
                System.out.println("WebSocket Error: session is not open!");
            }
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

}
