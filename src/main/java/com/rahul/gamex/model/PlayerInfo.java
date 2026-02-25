package com.rahul.gamex.model;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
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


    public void joinGame(String gameId) {
        this.inGame        = true;
        this.currentGameId = gameId;
    }

    public void leaveGame() {
        this.inGame        = false;
        this.currentGameId = null;
    }

    @Override
    public String toString() { return playername; }
}