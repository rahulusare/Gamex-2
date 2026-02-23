package com.rahul.gamex.model;

public class PlayerInfo {

    private String playername;
    private String playerId;
    private int playerCoins;
    private boolean inGame = false;
    private String currentGameId = null;

    public PlayerInfo(String playername, String playerId, int playerCoins) {
        this.playername  = playername;
        this.playerId    = playerId;
        this.playerCoins = playerCoins;
    }

    // ── Convenience ───────────────────────────────────────────────────────────

    public void joinGame(String gameId) {
        this.inGame        = true;
        this.currentGameId = gameId;
    }

    public void leaveGame() {
        this.inGame        = false;
        this.currentGameId = null;
    }

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public String getPlayername() { return playername; }
    public void setPlayername(String playername) { this.playername = playername; }

    public String getPlayerId() { return playerId; }
    public void setPlayerId(String playerId) { this.playerId = playerId; }

    public int getPlayerCoins() { return playerCoins; }
    public void setPlayerCoins(int playerCoins) { this.playerCoins = playerCoins; }

    public boolean isInGame() { return inGame; }
    public void setInGame(boolean inGame) { this.inGame = inGame; }

    public String getCurrentGameId() { return currentGameId; }
    public void setCurrentGameId(String currentGameId) { this.currentGameId = currentGameId; }

    @Override
    public String toString() { return playername; }
}