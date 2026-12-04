package model;

import chess.ChessGame;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class GameData {
    public ChessGame game;
    private String gameName;
    private Integer gameID;
    private String whiteUsername;
    private String blackUsername;

    public GameData(int gameID, String whiteUsername, String blackUsername, String gameName) {
        this.game = new ChessGame();
        this.gameName = gameName;
        this.gameID = gameID;
        this.whiteUsername = whiteUsername;
        this.blackUsername = blackUsername;
    }

    public int getGameID() {return gameID;}

    public String getBlackUsername() {return blackUsername;}

    public String getWhiteUsername() {return whiteUsername;}

    public void setWhiteUsername(String whiteUsername) {
        this.whiteUsername = whiteUsername;
    }

    public void setBlackUsername(String blackUsername) {
        this.blackUsername = blackUsername;
    }

    public ChessGame getChessGame() {
        return game;
    }

    public void setGame(ChessGame newGame) {
        this.game = newGame;
    }

    public Map<String, Object> getGame() {
        Map<String, Object> map = new HashMap<>();
                map.put("gameID", gameID);
                map.put("whiteUsername", whiteUsername);
                map.put("blackUsername", blackUsername);
                map.put("gameName", gameName);
        return map;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        GameData gameData = (GameData) o;
        return Objects.equals(gameID, gameData.gameID) &&
                Objects.equals(game, gameData.game) &&
                Objects.equals(gameName, gameData.gameName) &&
                Objects.equals(whiteUsername, gameData.whiteUsername) &&
                Objects.equals(blackUsername, gameData.blackUsername);
    }

    @Override
    public int hashCode() {
        return Objects.hash(game, gameName, gameID, whiteUsername, blackUsername);
    }

    @Override
    public String toString() {
        return "GameData{" +
                "game=" + game +
                ", gameName='" + gameName + '\'' +
                ", gameID=" + gameID +
                ", whiteUsername='" + whiteUsername + '\'' +
                ", blackUsername='" + blackUsername + '\'' +
                '}';
    }
}
