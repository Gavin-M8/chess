package server.websocket;

import org.eclipse.jetty.websocket.api.Session;

public class Connection {

    private final String authToken;
    private final Session session;

    public Connection(String authToken, Session session) {
        this.authToken = authToken;
        this.session = session;
    }

    public void send(String message) {
        try {
            session.getRemote().sendString(message);
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    public Session getSession() {
        return session;
    }

    public String getAuthToken() {
        return authToken;
    }
}
