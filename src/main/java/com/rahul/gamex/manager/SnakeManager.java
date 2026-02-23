package com.rahul.gamex.manager;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import com.rahul.gamex.game.SnakeGame;
import com.rahul.gamex.model.PlayerInfo;

public class SnakeManager {

    private static final ConcurrentHashMap<String, SnakeGame> games = new ConcurrentHashMap<>();

    // ── Create ────────────────────────────────────────────────────────────────
    public static SnakeGame createGame(String playerId1, String playerId2, int bet) {
        return createGame(playerId1, playerId2, bet, "");
    }

    // ── NEW: Create with lobbyId so game can send players back after ──────────
    public static SnakeGame createGame(String playerId1, String playerId2, int bet, String lobbyId) {
        String gameId = "GAME_snake_" + UUID.randomUUID();
        SnakeGame game = new SnakeGame(playerId1, playerId2, bet, gameId);
        game.setLobbyId(lobbyId);
        games.put(gameId, game);

        // mark both players inGame
        LobbyManager.getOnlinePlayer(playerId1).joinGame(gameId);
        LobbyManager.getOnlinePlayer(playerId2).joinGame(gameId);

        return game;
    }

    // ── Get ───────────────────────────────────────────────────────────────────
    public static SnakeGame getGame(String gameId) {
        return games.get(gameId);
    }

    public static boolean gameExists(String gameId) {
        return games.containsKey(gameId);
    }

    // ── Info ──────────────────────────────────────────────────────────────────
    public static String checkStatus(String gameId) {
        SnakeGame game = getGame(gameId);
        if (game == null) return "notFound";
        return game.checkGameStatus();
    }

    public static boolean isPlayerTurn(String gameId, String playerId) {
        SnakeGame game = getGame(gameId);
        if (game == null) return false;
        return game.getTurnForId(playerId);
    }

    public static String getOpponentId(String gameId, String playerId) {
        SnakeGame game = getGame(gameId);
        if (game == null) return null;
        return game.getOpponentId(playerId);
    }

    // ── End ───────────────────────────────────────────────────────────────────
    public static void endGame(String gameId) {
        SnakeGame game = getGame(gameId);
        if (game == null) return;

        // free both players back to lobby
        PlayerInfo p1 = LobbyManager.getOnlinePlayer(game.getPlayer1Id());
        PlayerInfo p2 = LobbyManager.getOnlinePlayer(game.getPlayer2Id());
        if (p1 != null) p1.leaveGame();
        if (p2 != null) p2.leaveGame();

        games.remove(gameId);
    }
}
