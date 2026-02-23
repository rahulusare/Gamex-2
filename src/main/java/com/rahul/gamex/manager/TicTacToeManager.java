package com.rahul.gamex.manager;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.rahul.gamex.game.TicTacToeGame;

public class TicTacToeManager {

    private static final ConcurrentHashMap<String, TicTacToeGame> games = new ConcurrentHashMap<>();

    // ── Create ────────────────────────────────────────────────────────────────

    public static TicTacToeGame createGame(String playerId1, String playerId2, int bet) {
        String gameId = "GAME_ttt_" + UUID.randomUUID();
        TicTacToeGame game = new TicTacToeGame(playerId1, playerId2, bet, gameId);
        games.put(gameId, game);

        // mark both players inGame
        LobbyManager.getOnlinePlayer(playerId1).joinGame(gameId);
        LobbyManager.getOnlinePlayer(playerId2).joinGame(gameId);

        return game;
    }

    // ── Get ───────────────────────────────────────────────────────────────────

    public static TicTacToeGame getGame(String gameId) {
        return games.get(gameId);
    }

    public static boolean gameExists(String gameId) {
        return games.containsKey(gameId);
    }

    // ── Move ──────────────────────────────────────────────────────────────────

    public static boolean makeMove(String gameId, String playerId, int position) {
        TicTacToeGame game = getGame(gameId);
        if (game == null) return false;
        if (!game.getTurnForId(playerId)) return false;
        return game.makeMove(playerId, position);
    }

    // ── Info ──────────────────────────────────────────────────────────────────

    public static String checkStatus(String gameId) {
        TicTacToeGame game = getGame(gameId);
        if (game == null) return "notFound";
        return game.checkGameStatus();
    }

    public static String getSymbol(String gameId, String playerId) {
        TicTacToeGame game = getGame(gameId);
        if (game == null) return null;
        return game.getSymbolForUser(playerId);
    }

    public static boolean isPlayerTurn(String gameId, String playerId) {
        TicTacToeGame game = getGame(gameId);
        if (game == null) return false;
        return game.getTurnForId(playerId);
    }

    public static String getOpponentId(String gameId, String playerId) {
        TicTacToeGame game = getGame(gameId);
        if (game == null) return null;
        return game.getOpponentId(playerId);
    }

    public static String[] getBoardState(String gameId) {
        TicTacToeGame game = getGame(gameId);
        if (game == null) return null;
        return game.getBoard();
    }

    // ── End ───────────────────────────────────────────────────────────────────

    public static void endGame(String gameId) {
        TicTacToeGame game = getGame(gameId);
        if (game == null) return;

        // free both players back to lobby
        LobbyManager.getOnlinePlayer(game.getPlayer1Id()).leaveGame();
        LobbyManager.getOnlinePlayer(game.getPlayer2Id()).leaveGame();

        games.remove(gameId);
    }
}