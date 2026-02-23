package com.rahul.gamex.manager;

import com.rahul.gamex.model.PlayerInfo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class LobbyManager {

    // playerId → PlayerInfo
    private static final ConcurrentHashMap<String, PlayerInfo> onlinePlayers = new ConcurrentHashMap<>();

    // lobbyId → Lobby
    private static final ConcurrentHashMap<String, Lobby> lobbies = new ConcurrentHashMap<>();

    // ── NEW: sessionId → playerId (for disconnect detection) ─────────────────
    private static final ConcurrentHashMap<String, String> sessionToPlayer = new ConcurrentHashMap<>();

    private static class Lobby {
        String mode;
        String ownerId;
        List<String> playerIds = new ArrayList<>();
        ConcurrentHashMap<String, Boolean> readyMap = new ConcurrentHashMap<>();

        Lobby(String mode, String ownerId) {
            this.mode    = mode;
            this.ownerId = ownerId;
        }

        int getMaxPlayers() {
            return switch (mode) {
                case "ludo" -> 4;
                default     -> 2;
            };
        }

        boolean isFull() { return playerIds.size() >= getMaxPlayers(); }

        void addPlayer(String playerId) {
            if (!isFull() && !playerIds.contains(playerId)) {
                playerIds.add(playerId);
                readyMap.put(playerId, false);
            }
        }

        void removePlayer(String playerId) {
            playerIds.remove(playerId);
            readyMap.remove(playerId);
        }

        void setReady(String playerId, boolean ready) {
            if (readyMap.containsKey(playerId)) readyMap.put(playerId, ready);
        }

        boolean areAllReady() {
            if (playerIds.size() < 2) return false;
            return readyMap.values().stream().allMatch(r -> r);
        }

        String[] getPlayerIds() { return playerIds.toArray(new String[0]); }
        int getPlayerCount()    { return playerIds.size(); }
        boolean isOwner(String playerId) { return ownerId.equals(playerId); }
    }

    // ── Session tracking ──────────────────────────────────────────────────────
    public static void registerSession(String sessionId, String playerId) {
        sessionToPlayer.put(sessionId, playerId);
    }

    public static String getPlayerIdBySession(String sessionId) {
        return sessionToPlayer.get(sessionId);
    }

    public static void removeSession(String sessionId) {
        sessionToPlayer.remove(sessionId);
    }

    // ── Online Players ────────────────────────────────────────────────────────
    public static void addOnlinePlayer(PlayerInfo player) {
        onlinePlayers.put(player.getPlayerId(), player);
    }

    public static PlayerInfo getOnlinePlayer(String playerId) {
        return onlinePlayers.get(playerId);
    }

    // ── Remove player and kick from any lobby they were in ────────────────────
    public static void removeOnlinePlayer(String playerId) {
        onlinePlayers.remove(playerId);
        lobbies.forEach((lobbyId, lobby) -> {
            if (lobby.playerIds.contains(playerId)) {
                lobby.removePlayer(playerId);
            }
        });
    }

    public static Collection<PlayerInfo> getAllOnlinePlayers() {
        return onlinePlayers.values();
    }

    // ── Lobbies ───────────────────────────────────────────────────────────────
    public static void createLobby(String lobbyId, String inviterId, String mode) {
        Lobby lobby = new Lobby(mode, inviterId);
        lobby.addPlayer(inviterId);
        lobbies.put(lobbyId, lobby);
    }

    public static boolean joinLobby(String lobbyId, String playerId) {
        Lobby lobby = lobbies.get(lobbyId);
        if (lobby == null || lobby.isFull()) return false;
        lobby.addPlayer(playerId);
        return true;
    }

    public static boolean kickPlayer(String lobbyId, String requesterId, String targetId) {
        Lobby lobby = lobbies.get(lobbyId);
        if (lobby == null) return false;
        if (!lobby.isOwner(requesterId)) return false;
        if (requesterId.equals(targetId)) return false;
        lobby.removePlayer(targetId);
        return true;
    }

    public static boolean lobbyExists(String lobbyId) { return lobbies.containsKey(lobbyId); }
    public static void removeLobby(String lobbyId)    { lobbies.remove(lobbyId); }

    public static void resetLobbyAfterGame(String lobbyId) {
        Lobby lobby = lobbies.get(lobbyId);
        if (lobby == null) return;
        for (String pid : lobby.playerIds) lobby.readyMap.put(pid, false);
    }

    public static boolean isLobbyFull(String lobbyId) {
        Lobby lobby = lobbies.get(lobbyId);
        return lobby != null && lobby.isFull();
    }

    public static int getPlayerCount(String lobbyId) {
        Lobby lobby = lobbies.get(lobbyId);
        return lobby != null ? lobby.getPlayerCount() : 0;
    }

    public static int getMaxPlayers(String lobbyId) {
        Lobby lobby = lobbies.get(lobbyId);
        return lobby != null ? lobby.getMaxPlayers() : 2;
    }

    public static String getMode(String lobbyId) {
        Lobby lobby = lobbies.get(lobbyId);
        return lobby != null ? lobby.mode : null;
    }

    public static String getOwnerId(String lobbyId) {
        Lobby lobby = lobbies.get(lobbyId);
        return lobby != null ? lobby.ownerId : null;
    }

    public static boolean isOwner(String lobbyId, String playerId) {
        Lobby lobby = lobbies.get(lobbyId);
        return lobby != null && lobby.isOwner(playerId);
    }

    public static void setReady(String playerId, boolean ready, String lobbyId) {
        Lobby lobby = lobbies.get(lobbyId);
        if (lobby != null) lobby.setReady(playerId, ready);
    }

    public static boolean areAllReady(String lobbyId) {
        Lobby lobby = lobbies.get(lobbyId);
        return lobby != null && lobby.areAllReady();
    }

    public static String[] getPlayerIds(String lobbyId) {
        Lobby lobby = lobbies.get(lobbyId);
        return lobby != null ? lobby.getPlayerIds() : null;
    }
}
