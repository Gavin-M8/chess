package server.websocket;

import chess.ChessGame;
import com.google.gson.Gson;
import io.javalin.websocket.WsCloseContext;
import io.javalin.websocket.WsCloseHandler;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsConnectHandler;
import io.javalin.websocket.WsMessageContext;
import io.javalin.websocket.WsMessageHandler;
import org.eclipse.jetty.websocket.api.Session;
import service.GameService;
import service.UserService;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private final ConnectionManager connections = new ConnectionManager();

    private UserService us;
    private GameService gs;

    public WebSocketHandler(UserService us, GameService gs) {
        this.us = us;
        this.gs = gs;
    }

    @Override
    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected");
        ctx.enableAutomaticPings();
    }

    @Override
    public void handleMessage(WsMessageContext ctx) {
        String json = ctx.message();
        UserGameCommand command = new Gson().fromJson(json, UserGameCommand.class);

        switch (command.getCommandType()) {
            case CONNECT -> connect(command, ctx.session);
            case MAKE_MOVE -> {
                MakeMoveCommand moveCommand = new Gson().fromJson(json, MakeMoveCommand.class);
                makeMove(moveCommand, ctx.session);
            }
            case LEAVE -> leave(command.getAuthToken(), command.getGameID(), ctx.session);
            case RESIGN -> resign();
        }
        ctx.send(ctx.message());
    }

    @Override
    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket closed");
    }


    public void leave(String authToken, Integer gameID, Session session) {
        connections.remove(gameID, session);
        String username = us.getUsername(authToken);
        connections.broadcast(gameID, authToken, new NotificationMessage(username + " has left the game."));
        session.close();
    }

    public void connect(UserGameCommand command, Session session) {


    }

    public void makeMove(MakeMoveCommand command, Session session) {
        String moverUsername = us.getUsername(command.getAuthToken());
        var gameInfo = gs.getGameMap(command.getGameID());
        String whiteUsername = (String) gameInfo.get("whiteUsername");
        String blackUsername = (String) gameInfo.get("blackUsername");
        String opponentUsername;

        if (moverUsername.equals(whiteUsername)) {
            opponentUsername = blackUsername;
        } else {
            opponentUsername = whiteUsername;
        }

        ChessGame result = gs.makeMove(command.getAuthToken(), command.getGameID(), command.getMove());
        if (result == null) {
            connections.sendMessage(session, new ErrorMessage("Invalid move"));
        } else {
            // account for normal moves, check, checkmate, and stalemate
            connections.broadcast(command.getGameID(), command.getAuthToken(), new LoadGameMessage(result));
            connections.broadcast(command.getGameID(), command.getAuthToken(), new NotificationMessage(""));
        }
    }

    public void resign() {

    }
}

