package websocket.commands;

import chess.ChessGame;

public class ResignCommand extends UserGameCommand {
    private final ChessGame.TeamColor playerColor;

    public ResignCommand(String authToken, Integer gameID, ChessGame.TeamColor playerColor) {
        super(UserGameCommand.CommandType.LEAVE, authToken, gameID);
        this.playerColor = playerColor;
    }
    public ChessGame.TeamColor getPlayerColor() {
        return playerColor;
    }
}
