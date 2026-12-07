package service;

import chess.*;

import java.util.ArrayList;
import java.util.Map;

import dataaccess.DataAccess;
import dataaccess.DataAccessException;
import model.GameData;

public class GameService {

    private DataAccess da;

    public GameService(DataAccess da) {
        this.da = da;
    }

    public ArrayList<Object> listGames(String authToken) {
        ArrayList<Object> results = new ArrayList<>();
        try {
            if (!da.isAuthorized(authToken)) {
                results.addFirst(false);
                results.addLast("Error: not authorized");
            }
            else if (da.isAuthorized(authToken) && !da.gamesEmpty()) {
                results.addFirst(true);
                results.addLast(da.getGamesList());
            }
            else {
                ArrayList<Map<String, Object>> list = new ArrayList<>();
                results.addFirst(true);
                results.addLast(list);
            }
            return results;
        } catch (DataAccessException e) {
            results.addFirst(false);
            results.addLast("Error: data access error");
            return results;
        }
    }

    public ArrayList<Object> createGame(String authToken, String gameName) {
        ArrayList<Object> results = new ArrayList<>();
        try {
            if (!da.isAuthorized(authToken)) {
                results.add(0, false);
                results.add(1, "Error: Unauthorized");
                results.add(2, null);
            } else if (da.isAuthorized(authToken) && gameName != null) {
                Integer gameID = da.createGame(gameName);
                results.add(0, true);
                results.add(1, "Success");
                results.add(2, gameID);
            } else {
                results.add(0, true);
                results.add(1, "Error: no game name");
                results.addLast(null);
            }
            return results;
        } catch (DataAccessException e) {
            results.add(0, false);
            results.add(1, "Error: data access exception");
            results.add(2, null);
            return results;
        }
    }

    public ArrayList<Object> joinGame(ChessGame.TeamColor playerColor, Integer gameID, String authToken) {
        ArrayList<Object> results = new ArrayList<>();
        try {
            if (playerColor == null || gameID == null) {
                results.addFirst(false);
                results.addLast("Error: Bad request");
            } else if (!da.isAuthorized(authToken)) {
                results.addFirst(false);
                results.addLast("Error: Unauthorized");
            } else if (da.colorTaken(playerColor, gameID)) {
                results.addFirst(false);
                results.addLast("Error: Already taken");
            } else {
                da.joinGame(playerColor, gameID, authToken);
                results.addFirst(true);
                results.addLast(null);
            }

            return results;
        } catch (DataAccessException e) {
            results.addFirst(false);
            results.addLast("Error: data access error");
            return results;
        }
    }

    public Map<String, Object> getGameMap(Integer gameID) {
        try {
            return da.getGame(gameID).getGame();
        } catch (DataAccessException e) {
            return null;
        }
    }

    public ChessGame getGame(Integer gameID) {
        try {
            return da.getGame(gameID).getChessGame();
        } catch (DataAccessException e) {
            return null;
        }
    }

    public ChessGame makeMove(String authToken, Integer gameID, ChessMove move) {
        try {
            GameData gameData = da.getGame(gameID);

            ChessGame game = gameData.getChessGame();
            ChessBoard board = game.getBoard();
            ChessPosition start = move.getStartPosition();
            ChessPiece piece = board.getPiece(start);
            String username = da.getUsername(authToken);
            String whiteUsername = gameData.getWhiteUsername();
            String blackUsername = gameData.getBlackUsername();

            if (piece == null) {
                return null;
            }

            ChessGame.TeamColor moveColor = piece.getTeamColor();
            ChessGame.TeamColor teamTurn = game.getTeamTurn();

            boolean notWhiteTriesMove = (moveColor == ChessGame.TeamColor.WHITE  && !username.equals(whiteUsername));
            boolean notBlackTriesMove = (moveColor == ChessGame.TeamColor.BLACK && !username.equals(blackUsername));

            if (!moveColor.equals(teamTurn)) {
                return null;
            } else if (game.isGameOver) {
                return null;
            } else if (notWhiteTriesMove || notBlackTriesMove) {
                return null;
            } else {
                try {
                    game.makeMove(move);
                    return game;
                } catch (InvalidMoveException e) {
                    return null;
                }
            }

        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
            return null;
        }

    }

    public void updateGame(Integer gameID, String whiteUsername, String blackUsername, ChessGame game) {
        try {
            GameData gameData  = da.getGame(gameID);
            gameData.setWhiteUsername(whiteUsername);
            gameData.setBlackUsername(blackUsername);
            gameData.setGame(game);
            da.updateGame(gameID, gameData);
        } catch (DataAccessException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    public void setGameStatusOver(Integer gameID) {
        try {
            GameData gameData  = da.getGame(gameID);
            ChessGame game = gameData.getChessGame();
            game.isGameOver = true;
            gameData.game = game;
            da.updateGame(gameID, gameData);
        } catch (DataAccessException e) {
            System.out.println("Error: " + e.getMessage());
        }


    }


}
