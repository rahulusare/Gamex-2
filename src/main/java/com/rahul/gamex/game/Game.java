package com.rahul.gamex.game;

public interface Game {
    String getGameId();
    String getPlayer1Id();
    String getPlayer2Id();
    String getOpponentId(String playerId);
    boolean getTurnForId(String playerId);
    String checkGameStatus();
	boolean makeMove(String playerId, int index);
}