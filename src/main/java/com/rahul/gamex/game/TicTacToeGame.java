package com.rahul.gamex.game;

import java.util.Arrays;

public class TicTacToeGame implements Game {

    private final String gameId;
    private final String player1Id;
    private final String player2Id;
    private final int bet;

    private final String player1Symbol = "X";
    private final String player2Symbol = "O";

    private String currentTurn = "X";
    private String[] board;
    private boolean gameOver = false;

    private final int boardSize = 5;
    private final int k = 4; // need k in a row to win

    // ── Constructor ───────────────────────────────────────────────────────────

    public TicTacToeGame(String player1Id, String player2Id, int bet, String gameId) {
        this.player1Id = player1Id;
        this.player2Id = player2Id;
        this.bet       = bet;
        this.gameId    = gameId;

        board = new String[boardSize * boardSize];
        Arrays.fill(board, "");
    }

    // ── Make Move ─────────────────────────────────────────────────────────────

    @Override
    public synchronized boolean makeMove(String playerId, int index) {
        if (gameOver || index < 0 || index >= board.length || !board[index].isEmpty()) {
            return false;
        }

        String symbol = getSymbolForUser(playerId);
        if (symbol == null || !symbol.equals(currentTurn)) {
            return false;
        }

        board[index] = symbol;
        currentTurn  = currentTurn.equals("X") ? "O" : "X";
        return true;
    }

    // ── Check Status ──────────────────────────────────────────────────────────

    @Override
    public synchronized String checkGameStatus() {
        int[][] directions = { { 0, 1 }, { 1, 0 }, { 1, 1 }, { 1, -1 } };

        for (int r = 0; r < boardSize; r++) {
            for (int c = 0; c < boardSize; c++) {
                String player = getCell(r, c);
                if (player.isEmpty()) continue;

                for (int[] dir : directions) {
                    int dr = dir[0], dc = dir[1];
                    int endR = r + dr * (k - 1);
                    int endC = c + dc * (k - 1);

                    if (endR < 0 || endR >= boardSize || endC < 0 || endC >= boardSize) continue;

                    boolean win = true;
                    for (int step = 1; step < k; step++) {
                        if (!getCell(r + dr * step, c + dc * step).equals(player)) {
                            win = false;
                            break;
                        }
                    }

                    if (win) {
                        gameOver = true;
                        return player; // returns "X" or "O"
                    }
                }
            }
        }

        // Draw check
        for (String cell : board) {
            if (cell.isEmpty()) return null; // still ongoing
        }

        gameOver = true;
        return "DRAW";
    }

    // ── Reset ─────────────────────────────────────────────────────────────────

    public void resetBoard() {
        Arrays.fill(board, "");
        currentTurn = "X";
        gameOver    = false;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    public String getSymbolForUser(String playerId) {
        if (playerId.equals(player1Id)) return player1Symbol;
        if (playerId.equals(player2Id)) return player2Symbol;
        return null;
    }

    public String getPlayerIdForSymbol(String symbol) {
        if ("X".equals(symbol)) return player1Id;
        if ("O".equals(symbol)) return player2Id;
        return null;
    }

    private String getCell(int r, int c) {
        return board[r * boardSize + c];
    }

    public String toBoardJson() {
        return String.join(",", board);
    }

    // ── Game Interface ────────────────────────────────────────────────────────

    @Override public String getGameId()    { return gameId; }
    @Override public String getPlayer1Id() { return player1Id; }
    @Override public String getPlayer2Id() { return player2Id; }

    @Override
    public String getOpponentId(String playerId) {
        if (playerId.equals(player1Id)) return player2Id;
        if (playerId.equals(player2Id)) return player1Id;
        return null;
    }

    @Override
    public boolean getTurnForId(String playerId) {
        return currentTurn.equals(getSymbolForUser(playerId));
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public String[] getBoard()      { return board; }
    public int getBoardSize()       { return boardSize; }
    public int getBet()             { return bet; }
    public boolean isGameOver()     { return gameOver; }
    public String getCurrentTurn()  { return currentTurn; }
}