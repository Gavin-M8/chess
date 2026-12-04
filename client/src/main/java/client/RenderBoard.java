package client;

import chess.*;

import ui.EscapeSequences;

import java.util.Collection;

public class RenderBoard {

    public static String renderBoard(ChessBoard board, RenderPerspective color, Collection<ChessMove> validMoves) {
        StringBuilder boardString = new StringBuilder();

        if (color == RenderPerspective.WHITE) {
            boardString.append(whiteHeader() + "\n");
            for (int row = 8; row >= 1; row--) {
                boardString.append(EscapeSequences.SET_BG_COLOR_WHITE + EscapeSequences.SET_TEXT_COLOR_BLACK);
                boardString.append(" ").append(row).append(" ");
                for (int col = 1; col <= 8; col++) {
                    String rowString = addRow(row, col, board, validMoves);
                    boardString.append(rowString);
                }
                boardString.append(EscapeSequences.SET_BG_COLOR_WHITE + EscapeSequences.SET_TEXT_COLOR_BLACK);
                boardString.append(" ").append(row).append(" ");
                boardString.append(EscapeSequences.RESET_BG_COLOR).append(EscapeSequences.RESET_TEXT_COLOR).append("\n");
            }
            boardString.append(whiteHeader());

        } else {
            boardString.append(blackHeader() + "\n");
            for (int row = 1; row <= 8; row++) {
                boardString.append(EscapeSequences.SET_BG_COLOR_WHITE + EscapeSequences.SET_TEXT_COLOR_BLACK);
                boardString.append(" ").append(row).append(" ");
                for (int col = 8; col >= 1; col--) {
                    String rowString = addRow(row, col, board, validMoves);
                    boardString.append(rowString);
                }
                boardString.append(EscapeSequences.SET_BG_COLOR_WHITE + EscapeSequences.SET_TEXT_COLOR_BLACK);
                boardString.append(" ").append(row).append(" ");
                boardString.append(EscapeSequences.RESET_BG_COLOR).append(EscapeSequences.RESET_TEXT_COLOR).append("\n");
            }
            boardString.append(blackHeader());
        }


        return boardString.toString();
    }

    private static String getPieceChar(ChessPiece piece) {
        ChessPiece.PieceType type = piece.getPieceType();
        return switch (type) {
            case QUEEN -> "Q";
            case PAWN -> "P";
            case KNIGHT -> "N";
            case ROOK -> "R";
            case KING -> "K";
            case BISHOP -> "B";
            case null -> EscapeSequences.EMPTY;

        };
    }

    public enum RenderPerspective {
        WHITE,
        BLACK,
    }

    public static boolean isHighlighted(ChessPosition position, Collection<ChessMove> moves) {
        if (moves == null) {
            return false;
        }
        for (ChessMove move : moves) {
            if (move.getEndPosition().equals(position)) {
                return true;
            }
        }
        return false;
    }

    public static String getSquareColor(boolean isWhite, boolean highlighted) {
        if (isWhite && highlighted) {
            return EscapeSequences.SET_BG_COLOR_GREEN;
        }
        else if (!isWhite && highlighted) {
            return EscapeSequences.SET_BG_COLOR_DARK_GREEN;
        } else if (isWhite) {
            return EscapeSequences.SET_BG_COLOR_LIGHT_GREY;
        }
        else {
            return EscapeSequences.SET_BG_COLOR_DARK_GREY;
        }
    }

    public static String getPieceColor(ChessGame.TeamColor color) {
        if (color == ChessGame.TeamColor.WHITE) return EscapeSequences.SET_TEXT_COLOR_WHITE;
        else return EscapeSequences.SET_TEXT_COLOR_BLUE;
    }

    public static String blackHeader() {
        return EscapeSequences.SET_BG_COLOR_WHITE + EscapeSequences.SET_TEXT_COLOR_BLACK + "    h  g  f  e  d  c  b  a    " + EscapeSequences.RESET_BG_COLOR;
    }

    public static String whiteHeader() {
        return EscapeSequences.SET_BG_COLOR_WHITE + EscapeSequences.SET_TEXT_COLOR_BLACK + "    a  b  c  d  e  f  g  h    " + EscapeSequences.RESET_BG_COLOR;
    }

    public static String addRow(int row, int col, ChessBoard board, Collection<ChessMove> moves) {
        String result = "";
        boolean isWhite = (row + col) % 2 == 1;
        ChessPosition position = new ChessPosition(row, col);
        ChessPiece piece = board.getPiece(position);
        result += getSquareColor(isWhite, isHighlighted(position, moves));

        if (piece != null) {
            result += getPieceColor(piece.getTeamColor());
            result += (" " + getPieceChar(piece) + " ");
        } else {
            result += "   ";
        }
        return result;
    }
}
