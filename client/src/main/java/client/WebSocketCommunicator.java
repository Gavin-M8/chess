package client;

import com.google.gson.Gson;
import jakarta.websocket.*;
import websocket.commands.UserGameCommand;
import websocket.messages.*;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.concurrent.CountDownLatch;

@ClientEndpoint
public class WebSocketCommunicator {

    private ServerMessageObserver observer;
    private Session session;

    public WebSocketCommunicator(ServerMessageObserver observer) throws URISyntaxException, DeploymentException, IOException {
        try {
            this.observer = observer;
            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            this.session = container.connectToServer(this, new URI("ws://localhost:8080/ws"));
        } catch (Exception e) {
            System.out.println("WebSocket Error: " + e.getMessage());
        }
    }

    @OnOpen
    public void onOpen(Session session) {
        this.session = session;
    }

    public void send(UserGameCommand command) {
        try {
            String json = new Gson().toJson(command);
            if (this.session != null && this.session.isOpen()) {
                this.session.getBasicRemote().sendText(json);
            }
            else {
                System.out.println("WebSocket Error: session is null or not open");
            }
        } catch (Exception e) {
            System.out.println("WebSocket Error: " + e.getMessage());
        }

    }

    @OnMessage
    public void onMessage(String json) {
        ServerMessage message = new Gson().fromJson(json, ServerMessage.class);
        switch (message.getServerMessageType()) {
            case LOAD_GAME -> message = new Gson().fromJson(json, LoadGameMessage.class);
            case ERROR -> message = new Gson().fromJson(json, ErrorMessage.class);
            case NOTIFICATION -> message = new Gson().fromJson(json, NotificationMessage.class);
        }
        observer.notify(message);
    }

    public void stop() {
        try {
            if (this.session != null && this.session.isOpen()) {
                this.session.close();
            }
        } catch (Exception e) {
            System.out.println("WebSocket Error: " + e.getMessage());
        }
    }
}
