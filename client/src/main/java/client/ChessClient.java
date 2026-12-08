package client;

import chess.*;
import model.ResponseObject.*;
import ui.EscapeSequences;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.*;

import java.util.*;

public class ChessClient implements ServerMessageObserver {

    private final ServerFacade server;
    public UserState userState = UserState.LOGGED_OUT;
    private String authToken;
    private HashMap<Integer, String> gamesList;
    private HashMap<Integer, String> secretGamesList;
    private int gameNumber;
    private ChessGame currentGame;
    private Integer currentGameID;
    private ChessGame.TeamColor currentColor;

    public ChessClient(String serverURL) {
        this.server = new ServerFacade(serverURL, this);
        this.gamesList = new HashMap<>();
        this.secretGamesList = new HashMap<>();
        this.gameNumber = 1;
    }

    @Override
    public void notify(ServerMessage message) {
        switch (message.getServerMessageType()) {
            case LOAD_GAME -> {
                LoadGameMessage loadGameMessage = (LoadGameMessage) message;
                currentGame = loadGameMessage.getGame();
                System.out.println("\n" + redrawBoard(null) + EscapeSequences.RESET_ALL);
            }
            case NOTIFICATION -> {
                NotificationMessage notificationMessage = (NotificationMessage) message;
                System.out.println(notificationMessage.getMessage());
            }
            case ERROR -> {
                ErrorMessage errorMessage = (ErrorMessage) message;
                System.out.println(EscapeSequences.SET_TEXT_BOLD + EscapeSequences.SET_TEXT_COLOR_RED + errorMessage.getMessage() + EscapeSequences.RESET_ALL);
            }
        }
    }

    public void makeMove(String authToken, String[] params) {
        ChessBoard board = currentGame.getBoard();
        Scanner scanner = new Scanner(System.in);
        
        if (params.length != 2) {
            System.out.println("move requires two parameters: <startPosition> <endPosition>");
        } else if (moveSyntaxValid(params)) {
            ChessPosition startPos = stringToPosition(params[0]);
            ChessPosition endPos = stringToPosition(params[1]);
            ChessPiece.PieceType promotionPiece = null;
            if  (canPromote(board, startPos, endPos)) {
                System.out.print("Promote to (Q, R, B, N): ");
                String choice = scanner.nextLine().toUpperCase();
                try {
                    promotionPiece = parsePromotionPiece(choice);
                } catch (InvalidMoveException e) {
                    System.out.println(e.getMessage());
                }
            }
            ChessMove move = new ChessMove(startPos, endPos, promotionPiece);
            server.makeMove(new MakeMoveCommand(authToken, currentGameID, move));
        } else {
            System.out.println("Error: Invalid move syntax, must be of the form: `move a2 a3`");
        }
    }

    public boolean moveSyntaxValid(String[] params) {
        String startPos = params[0];
        String endPos = params[1];
        return ((startPos.matches("^[a-h][1-8]$")) && (endPos.matches("^[a-h][1-8]$")));
    }
    
    public boolean canPromote(ChessBoard board, ChessPosition startPosition, ChessPosition endPosition) {
        if (board.getPiece(startPosition) == null) return false;
        if (board.getPiece(startPosition).getPieceType() == ChessPiece.PieceType.PAWN) {
            if (isPromotionRow(board.getPiece(startPosition).getTeamColor(), endPosition.getRow())) {
                return true;
            }
        }
        return false;
    }
    
    public boolean isPromotionRow(ChessGame.TeamColor playerColor, int endRow) {
        if (playerColor == ChessGame.TeamColor.WHITE && endRow == 8) {
            return true;
        } else return playerColor == ChessGame.TeamColor.BLACK && endRow == 1;
    }
    
    public ChessPiece.PieceType parsePromotionPiece(String input) throws InvalidMoveException{
        return switch (input) {
            case "Q" -> ChessPiece.PieceType.QUEEN;
            case "R" -> ChessPiece.PieceType.ROOK;
            case "B" -> ChessPiece.PieceType.BISHOP;
            case "N" -> ChessPiece.PieceType.KNIGHT;
            default -> throw new InvalidMoveException("Error: invalid promotion piece");
        };
    }

    public ChessPosition stringToPosition(String positionString) {
        char colChar = positionString.charAt(0);
        char rowChar = positionString.charAt(1);

        int row = 0;
        switch (rowChar) {
            case '1' -> row = 1;
            case '2' -> row = 2;
            case '3' -> row = 3;
            case '4' -> row = 4;
            case '5' -> row = 5;
            case '6' -> row = 6;
            case '7' -> row = 7;
            case '8' -> row = 8;
        }

        int col = 0;
        switch (colChar) {
            case 'a' -> col = 1;
            case 'b' -> col = 2;
            case 'c' -> col = 3;
            case 'd' -> col = 4;
            case 'e' -> col = 5;
            case 'f' -> col = 6;
            case 'g' -> col = 7;
            case 'h' -> col = 8;
        }

        return new ChessPosition(row, col);
    }

    public String highlightMoves() {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Which piece's moves would you like to highlight? (ex: `e2`): ");
        String input = scanner.nextLine();
        if (!input.matches("^[a-h][1-8]$")) {
            return "Error: invalid position";
        } else {
            ChessPosition position = stringToPosition(input);
            Collection<ChessMove> moves = currentGame.validMoves(position);
            return redrawBoard(moves);
        }
    }

    public void leave() {
        server.ensureWebSocket();
        server.leave(new UserGameCommand(UserGameCommand.CommandType.LEAVE, authToken, currentGameID));
        userState = UserState.LOGGED_IN;
    }

    public void resign() {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Are you sure you want to resign? (yes/no): ");
        String input = scanner.nextLine().toLowerCase(Locale.ROOT);
        if (input.equals("yes")) {
            server.ensureWebSocket();
            server.resign(new UserGameCommand(UserGameCommand.CommandType.RESIGN, authToken, currentGameID));
        }
        userState = UserState.LOGGED_IN;
    }

    public void connect(UserGameCommand command) {
        server.ensureWebSocket();
        server.connect(command);
    }

    public String redrawBoard(Collection<ChessMove> moves) {
        ChessBoard board = currentGame.getBoard();
        String renderedBoard;
        if (currentColor == ChessGame.TeamColor.WHITE) {
            renderedBoard = RenderBoard.renderBoard(board, RenderBoard.RenderPerspective.WHITE, moves);
        } else if (currentColor == ChessGame.TeamColor.BLACK){
            renderedBoard = RenderBoard.renderBoard(board, RenderBoard.RenderPerspective.BLACK, moves);
        } else {
            renderedBoard = RenderBoard.renderBoard(board, RenderBoard.RenderPerspective.WHITE, moves);
        }
        return renderedBoard;
    }

    public String eval(CommandObject command) {
        CommandObject.Command cmd = command.getCommand();
        String message = command.getMessage();
        String[] params;
        if (message != null) {
            params = message.toLowerCase().split("\\s+");
        } else {
            params = null;
        }

        return switch (cmd) {
            case QUIT -> "quit";
            case REGISTER -> register(params);
            case LOGIN -> login(params);
            case LOGOUT -> logout(authToken);
            case CREATE_GAME -> createGame(authToken, params);
            case LIST_GAMES -> listGames(authToken);
            case PLAY_GAME -> playGame(authToken, params);
            case OBSERVE_GAME -> observeGame(authToken, params);
            case ADMIN_CLEAR -> clear();
            case MAKE_MOVE -> {
                makeMove(authToken, params);
                yield "";
            }
            case LEAVE -> {
                leave();
                yield "";
            }
            case RESIGN -> {
                resign();
                yield "";
            }
            case REDRAW -> redrawBoard(null);
            case HIGHLIGHT -> highlightMoves();
            default -> help();
        };
    }

    public String help() {
        if (userState == UserState.LOGGED_IN) {
            return
                    """
                    Commands:
                    
                    `help`                                      print a list of commands
                    `quit`                                      exit the chess program
                    `logout`                                    logout the current user
                    `create <gameName>`                         create a new chess game
                    `play <gameNumber> <playerColor>`           join a chess game as a player
                    `observe <gameNumber>`                      join a chess game as an observer
                    """;
        } else if (userState == UserState.LOGGED_OUT){
            return """
                    Commands:
                    
                    `help`                                      print a list of commands
                    `quit`                                      exit the chess program
                    `register <username> <password> <email>`    register as a new user
                    `login <username> <password>`               login as a returning user
                    """;
        } else {
            return """
                    Commands:
                    
                    `help`                                      print a list of commands
                    `quit`                                      exit the chess program
                    `move <startPosition> <endPosition>`        move a chess piece
                    `leave`                                     leave the game
                    `resign`                                    forfeit the game
                    `redraw`                                    redraw the chess board
                    `highlight <position>`                      highlight the available moves for a piece
                    """;
        }

    }

    public String login(String[] params) {
        try {
            if ( params == null || params.length != 2) {
                return "login requires two parameters: <username> <password>";
            } else {
                String username = params[0];
                String password = params[1];

                LoginResponse response = server.login(username, password);
                authToken = response.authToken();
                userState = UserState.LOGGED_IN;

                return String.format("Successfully logged in as %s", username);
            }
        } catch (Throwable e) {
            return String.format("%s", e.getMessage());
        }
    }

    public String register(String[] params) {
        try {
            if ( params == null || params.length != 3) {
                return "register requires three parameters: <username> <password> <email>";
            } else {
                String username = params[0];
                String password = params[1];
                String email = params[2];

                RegisterResponse response = server.register(username, password, email);
                authToken = response.authToken();
                userState = UserState.LOGGED_IN;

                return String.format("Successfully registered %s", username);
            }
        } catch (Throwable e) {
            return String.format("%s", e.getMessage());
        }
    }

    public String logout(String authToken) {
        try {
            if (authToken == null || userState != UserState.LOGGED_IN) {
                return "Cannot logout, user not logged in";
            } else {
                userState = UserState.LOGGED_OUT;
                server.logout(authToken);
                return "Successfully logged out";
            }
        } catch (Throwable e) {
            return String.format("%s", e.getMessage());
        }
    }

    public String createGame(String authToken, String[] params) {
        try {
            if (authToken == null || userState != UserState.LOGGED_IN) {
                return "Cannot create game, user not logged in";
            }
            else if (params == null || params.length != 1 || params[0].matches("\\s*")) {
                return "create_game requires one parameter: <gameName>";
            }
            else {
                String gameName = params[0];
                CreateGameResponse response = server.createGame(authToken, gameName);
                secretGamesList.put(response.gameID(), gameName);
                gamesList.put(gameNumber, gameName);
                String result = String.format("Created game: %s  %s", gameNumber, gameName);
                gameNumber += 1;
                return result;
            }
        } catch (Throwable e) {
            return String.format("%s", e.getMessage());
        }
    }

    public String listGames(String authToken) {
        String formattedGamesList = EscapeSequences.SET_TEXT_UNDERLINE +  "#  Name      white      black" + EscapeSequences.RESET_TEXT_UNDERLINE;
        try {
            if (authToken == null || userState == UserState.LOGGED_OUT) {
                return "Cannot list games, user not logged in";
            }
            else {
                ListGamesResponse response = server.listGames(authToken);
                for (Map<String, Object> game : response.games()) {
                    Object rawId = game.get("gameID");
                    int gameID = ((Number) rawId).intValue();
                    String gameName = (String) game.get("gameName");

                    String whiteUsername;
                    String blackUsername;
                    if (game.get("whiteUsername") == null) {whiteUsername = "(none)";}
                    else {whiteUsername = (String) game.get("whiteUsername");}

                    if (game.get("blackUsername") == null) {blackUsername = "(none)";}
                    else {blackUsername = (String) game.get("blackUsername");}
                    if (!gamesList.containsValue(gameName)) {
                        secretGamesList.put(gameID, gameName);
                        gamesList.put(gameNumber, gameName);


                        formattedGamesList += String.format("\n%s  %s   %s   %s", gameNumber, gameName, whiteUsername, blackUsername);
                        gameNumber += 1;
                    } else {
                        formattedGamesList += String.format("\n%s  %s   %s   %s", getGameNumber(gameName), gameName, whiteUsername, blackUsername);
                    }
                }
                if (gamesList.isEmpty()) {
                    formattedGamesList += "\n( no games, type `create <gameName>` to make one! ) ";
                }

                return formattedGamesList;
            }
        } catch (Throwable e) {
            return String.format("%s", e.getMessage());
        }
    }

    public String playGame(String authToken, String[] params) {
        try {
            if (authToken == null || userState == UserState.LOGGED_OUT) {
                return "Cannot play game, user not logged in";
            }
            else if (params == null || params.length != 2) {
                return "play requires two parameters: <gameNumber> <playerColor>";
            }
            else {
                String playerColor = params[1];
                ChessGame.TeamColor color;
                if (playerColor.equals("white")) {
                    color = ChessGame.TeamColor.WHITE;
                } else if (playerColor.equals("black")) {
                    color = ChessGame.TeamColor.BLACK;
                }
                else {
                    return "Invalid playerColor: must be `white` or `black`";
                }
                int gameNumberInput;
                try {
                    gameNumberInput = Integer.parseInt(params[0]);
                } catch (NumberFormatException e) {
                    return "Invalid gameNumber: please input a number";
                }
                listGames(authToken);
                if (!gamesList.containsKey(gameNumberInput)) {
                    return "Invalid gameNumber: game does not exist";
                }
                try {
                    server.joinGame(authToken, color, getGameID(gameNumberInput));
                    currentGameID = getGameID(gameNumberInput);
                } catch (ResponseException e) {
                    return e.getMessage();
                }

                currentColor = color;

                userState = UserState.IN_GAME;
                connect(new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, currentGameID));

                return String.format("Joined game %s as %s", gameNumberInput, playerColor);
            }
        } catch (Throwable e) {
            return e.getMessage();
        }
    }

    public String observeGame(String authToken, String[] params) {
        try {
            if (authToken == null || userState == UserState.LOGGED_OUT) {
                return "Cannot observe game, user not logged in";
            }
            else if (params == null || params.length != 1) {
                return "observe_game requires one parameters: <gameNumber>";
            }
            else {
                int gameNumber;
                try {
                    gameNumber = Integer.parseInt(params[0]);
                } catch (NumberFormatException e) {
                    return "Invalid gameNumber";
                }
                if (!gamesList.containsKey(gameNumber)) {
                    return "Invalid gameNumber: game does not exist";
                }
                currentGameID = getGameID(gameNumber);
                userState = UserState.IN_GAME;
                connect(new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, currentGameID));

                return "Observing game " + gameNumber;
            }
        } catch (Throwable e) {
            return String.format("%s", e.getMessage());
        }
    }

    public String clear() {
        try {
            server.clear();
            gameNumber = 1;
            authToken = null;
            userState = UserState.LOGGED_OUT;
            return "Successfully cleared database";
        } catch (Throwable e) {
            return e.getMessage();
        }
    }

    private int getGameNumber(String gameName) {
        for (int gameNumber : gamesList.keySet()) {
            if (gamesList.get(gameNumber).equals(gameName)) {
                return gameNumber;
            }
        }
        return 0;
    }

    private int getGameID(int gameNumber) {
        String gameName = gamesList.get(gameNumber);

        for (int gameID : secretGamesList.keySet()) {
            if (secretGamesList.get(gameID).equals(gameName)) {
                return gameID;
            }
        }
        return 0;
    }
}
