package client;

import com.google.gson.Gson;
import jakarta.websocket.*;
import websocket.commands.UserGameCommand;
import websocket.messages.*;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

public class WebSocketCommunicator {

    private String url;
    private ServerMessageObserver observer;
    private Session session;

    public WebSocketCommunicator(String url, ServerMessageObserver observer) throws URISyntaxException, DeploymentException, IOException {
        try {
            this.url = url;
            this.observer = observer;
            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            this.session = container.connectToServer(this, new URI(url + "/ws"));
        } catch (Exception e) {
            System.out.println("WebSocket Error: " + e.getMessage());
        }
    }

    public void send(UserGameCommand command) {
        try {
            String json = new Gson().toJson(command);
            this.session.getBasicRemote().sendText(json);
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
}
