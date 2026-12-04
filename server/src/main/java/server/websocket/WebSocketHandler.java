package server.websocket;

import chess.ChessGame;
import chess.ChessPosition;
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
import websocket.commands.LeaveGameCommand;
import websocket.commands.MakeMoveCommand;
import websocket.commands.ResignCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;

import java.util.Map;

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
            case LEAVE -> {
                LeaveGameCommand leaveGameCommand = new Gson().fromJson(json, LeaveGameCommand.class);
                leave(leaveGameCommand, ctx.session);
            }
            case RESIGN -> {
                ResignCommand resignCommand = new Gson().fromJson(json, ResignCommand.class);
                resign(resignCommand, ctx.session);
            }
        }
    }

    @Override
    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket closed");
    }


    public void leave(LeaveGameCommand command,  Session session) {
        if (command.getAuthToken() == null) {
            connections.sendMessage(session, new ErrorMessage("Error: Unauthenticated"));
            return;
        }

        String authToken = command.getAuthToken();
        Integer gameID = command.getGameID();
        ChessGame.TeamColor color = command.getPlayerColor();

        if (color == null) {
            connections.sendMessage(session, new ErrorMessage("Error: No player color"));
            return;
        }

        connections.remove(gameID, session);
        String username = us.getUsername(authToken);
        var gameMap = gs.getGameMap(gameID);
        String whiteUsername = (String) gameMap.get("whiteUsername");
        String blackUsername = (String) gameMap.get("blackUsername");
        var game = gs.getGame(gameID);

        if (color.equals(ChessGame.TeamColor.WHITE)) {
            gs.updateGame(gameID, null, blackUsername, game);
        } else if (color.equals(ChessGame.TeamColor.BLACK)){
            gs.updateGame(gameID, whiteUsername, null, game);
        }


        connections.broadcast(gameID, authToken, new NotificationMessage(username + " has left the game."));
    }

    public void connect(UserGameCommand command, Session session) {
        if (command.getAuthToken() == null) {
            connections.sendMessage(session, new ErrorMessage("Error: Unauthenticated"));
            return;
        }
        try {
            var game = gs.getGameMap(command.getGameID());
            ChessGame chessGame = gs.getGame(command.getGameID());

            String username = us.getUsername(command.getAuthToken());
            String message;

            connections.add(command.getAuthToken(), command.getGameID(), session);

            if (username.equals(game.get("whiteUsername"))) {
                message = username + " joined as White";
            } else if (username.equals(game.get("blackUsername"))) {
                message = username + " joined as Black";
            } else {
                message = username + " joined as an observer";
            }

            connections.sendMessage(session, new LoadGameMessage(chessGame));
            connections.broadcast(command.getGameID(), command.getAuthToken(), new NotificationMessage(message));
        } catch (Exception e) {
            connections.sendMessage(session, new ErrorMessage("Error: Could not connect to game"));
        }
    }

    public void makeMove(MakeMoveCommand command, Session session) {
        if (command.getAuthToken() == null) {
            connections.sendMessage(session, new ErrorMessage("Error: Unauthenticated"));
            return;
        }

        String moverUsername = us.getUsername(command.getAuthToken());

        if (moverUsername == null) {
            connections.sendMessage(session, new ErrorMessage("Error: Unauthenticated"));
            return;
        }

        var gameInfo = gs.getGameMap(command.getGameID());
        ChessGame game = gs.getGame(command.getGameID());
        String whiteUsername = (String) gameInfo.get("whiteUsername");
        String blackUsername = (String) gameInfo.get("blackUsername");
        String opponentUsername;

        if (moverUsername.equals(whiteUsername)) {
            opponentUsername = blackUsername;
        } else {
            opponentUsername = whiteUsername;
        }

        if (game.isGameOver) {
            connections.sendMessage(session, new ErrorMessage("Error: game is already over"));
            return;
        }

        ChessGame result = gs.makeMove(command.getAuthToken(), command.getGameID(), command.getMove());

        if (result == null) {
            connections.sendMessage(session, new ErrorMessage("Invalid move"));
        } else {
            gs.updateGame(command.getGameID(), whiteUsername, blackUsername, result);
            ChessGame.TeamColor nextTurnColor = result.getTeamTurn();
            String startPosString = positionToString(command.getMove().getStartPosition());
            String endPosString = positionToString(command.getMove().getEndPosition());

            if (result.isInStalemate(nextTurnColor)) {
                connections.broadcast(command.getGameID(), null, new LoadGameMessage(result));
                connections.broadcast(command.getGameID(), command.getAuthToken(), new NotificationMessage(moverUsername + " moved from " + startPosString + " to " + endPosString));
                connections.broadcast(command.getGameID(), null, new NotificationMessage("Stalemate! it's a tie"));
                gs.setGameStatusOver(command.getGameID());
            } else if (result.isInCheckmate(nextTurnColor)) {
                connections.broadcast(command.getGameID(), null, new LoadGameMessage(result));
                connections.broadcast(command.getGameID(), command.getAuthToken(), new NotificationMessage(moverUsername + " moved from " + startPosString + " to " + endPosString));
                connections.broadcast(command.getGameID(), null, new NotificationMessage("Checkmate! " + moverUsername + " wins!"));
                gs.setGameStatusOver(command.getGameID());
            } else if (result.isInCheck(nextTurnColor)) {
                connections.broadcast(command.getGameID(), null, new LoadGameMessage(result));
                connections.broadcast(command.getGameID(), command.getAuthToken(), new NotificationMessage(moverUsername + " moved from " + startPosString + " to " + endPosString));
                connections.broadcast(command.getGameID(), null, new NotificationMessage(opponentUsername + "is in check!"));
            } else {
                connections.broadcast(command.getGameID(), null, new LoadGameMessage(result));
                connections.broadcast(command.getGameID(), command.getAuthToken(), new NotificationMessage(moverUsername + " moved from " + startPosString + " to " + endPosString));
            }
        }
    }

    public void resign(ResignCommand command, Session session) {
        if (command.getAuthToken() == null) {
            connections.sendMessage(session, new ErrorMessage("Error: Unauthenticated"));
            return;
        }

        String authToken = command.getAuthToken();
        String username = us.getUsername(authToken);
        ChessGame.TeamColor color = command.getPlayerColor();

        if (color == null) {
            connections.sendMessage(session, new ErrorMessage("Error: No player color"));
            return;
        }

        Integer gameID = command.getGameID();
        var gameMap = gs.getGameMap(gameID);

        String whiteUsername = (String) gameMap.get("whiteUsername");
        String blackUsername = (String) gameMap.get("blackUsername");

        String opponentUsername;
        ChessGame game = gs.getGame(gameID);
        if (color.equals(ChessGame.TeamColor.WHITE)) {
            opponentUsername = blackUsername;
        } else {
            opponentUsername = whiteUsername;
        }

        if (game == null) {
            connections.sendMessage(session, new ErrorMessage("Error: game not valid"));
        } else if (game.isGameOver) {
            connections.sendMessage(session, new ErrorMessage("Error: cannot resign, game is already over"));
        } else {
            gs.setGameStatusOver(gameID);
            if (color.equals(ChessGame.TeamColor.WHITE)) {
                gs.updateGame(gameID, null, blackUsername, game);

            } else if (color.equals(ChessGame.TeamColor.BLACK)){
                gs.updateGame(gameID, whiteUsername, null, game);
            }
            connections.broadcast(gameID, null, new NotificationMessage(username + " resigned. " + opponentUsername + " wins!"));
            connections.remove(gameID, session);
            session.close();
        }
    }

    public String positionToString(ChessPosition position) {
        char col = (char) ('a' + position.getColumn() - 1);
        int row = position.getRow();

        return "" + col + row;
    }
}

