package websocket.commands;

import chess.ChessGame;

public class LeaveGameCommand extends UserGameCommand{
    private final ChessGame.TeamColor playerColor;

    public LeaveGameCommand(String authToken, Integer gameID, ChessGame.TeamColor playerColor) {
        super(CommandType.LEAVE, authToken, gameID);
        this.playerColor = playerColor;
    }
    public ChessGame.TeamColor getPlayerColor() {
        return playerColor;
    }
}
