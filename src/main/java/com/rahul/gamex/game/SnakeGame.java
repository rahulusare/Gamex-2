package com.rahul.gamex.game;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class SnakeGame {

    private final String gameId;
    private final String player1Id;
    private final String player2Id;
    private final int    bet;
    private String lobbyId = ""; // ── NEW: lobby this game came from

    // scores
    private final AtomicInteger score1 = new AtomicInteger(0);
    private final AtomicInteger score2 = new AtomicInteger(0);

    // game state
    private final AtomicBoolean gameOver    = new AtomicBoolean(false);
    private final AtomicBoolean p1Dead      = new AtomicBoolean(false);
    private final AtomicBoolean p2Dead      = new AtomicBoolean(false);
    private final AtomicInteger joinedCount = new AtomicInteger(0);
    private Runnable startCallback;
    private final AtomicBoolean started = new AtomicBoolean(false);

    // ── NEW: survivor target tracking ────────────────────────────────────────
    private volatile String  survivorId          = null;  // player who must keep playing
    private volatile int     survivorTargetScore = -1;    // score they must beat

    // ── Constructor ───────────────────────────────────────────────────────────
    public SnakeGame(String player1Id, String player2Id, int bet, String gameId) {
        this.player1Id = player1Id;
        this.player2Id = player2Id;
        this.bet       = bet;
        this.gameId    = gameId;
    }

    // ── Lobby linkage ─────────────────────────────────────────────────────────
    public void setLobbyId(String lobbyId) { this.lobbyId = lobbyId; }
    public String getLobbyId()              { return lobbyId; }

    // ── Player join / start ───────────────────────────────────────────────────
    public void playerJoined() { joinedCount.incrementAndGet(); }

    public void waitForPlayersAndStart(Runnable callback) {
        this.startCallback = callback;
        tryStart();
    }

    private void tryStart() {
        if (joinedCount.get() >= 2 && started.compareAndSet(false, true)) {
            new Thread(startCallback).start();
        }
    }

    // ── Score ─────────────────────────────────────────────────────────────────
    public void updateScore(String playerId, int score) {
        if (player1Id.equals(playerId)) score1.set(score);
        else if (player2Id.equals(playerId)) score2.set(score);
    }

    public int getScore(String playerId) {
        if (player1Id.equals(playerId)) return score1.get();
        if (player2Id.equals(playerId)) return score2.get();
        return 0;
    }

    // ── Death ─────────────────────────────────────────────────────────────────
    public void playerDead(String playerId) {
        if (player1Id.equals(playerId)) p1Dead.set(true);
        else if (player2Id.equals(playerId)) p2Dead.set(true);
    }

    // ── Survivor target ── NEW ────────────────────────────────────────────────
    /**
     * Called when one player dies but had a higher score.
     * The survivor must beat targetScore to win.
     */
    public void setSurvivorTarget(String survivorPlayerId, int targetScore) {
        this.survivorId          = survivorPlayerId;
        this.survivorTargetScore = targetScore;
    }

    /** True if this player is the designated survivor who still needs to beat a score */
    public boolean hasSurvivorTarget(String playerId) {
        return playerId.equals(survivorId) && survivorTargetScore >= 0;
    }

    public int getSurvivorTargetScore() { return survivorTargetScore; }

    // ── Game over ─────────────────────────────────────────────────────────────
    public boolean isGameOver()  { return gameOver.get(); }
    public void markGameOver()   { gameOver.set(true); }

    // ── Turn ──────────────────────────────────────────────────────────────────
    public boolean getTurnForId(String playerId) {
        return player1Id.equals(playerId);
    }

    // ── Opponent ──────────────────────────────────────────────────────────────
    public String getOpponentId(String playerId) {
        if (player1Id.equals(playerId)) return player2Id;
        if (player2Id.equals(playerId)) return player1Id;
        return null;
    }

    // ── Status ────────────────────────────────────────────────────────────────
    public String checkGameStatus() {
        if (gameOver.get())  return "over";
        if (p1Dead.get() && p2Dead.get()) return "over";
        return "active";
    }

    // ── Getters ───────────────────────────────────────────────────────────────
    public String   getGameId()    { return gameId; }
    public String   getPlayer1Id() { return player1Id; }
    public String   getPlayer2Id() { return player2Id; }
    public int      getBet()       { return bet; }
    public String[] getPlayerIds() { return new String[]{ player1Id, player2Id }; }
}
