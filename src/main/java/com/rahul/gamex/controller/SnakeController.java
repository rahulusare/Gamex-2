package com.rahul.gamex.controller;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;
import com.rahul.gamex.game.SnakeGame;
import com.rahul.gamex.manager.LobbyManager;
import com.rahul.gamex.manager.SnakeManager;
import com.rahul.gamex.model.PlayerInfo;
import com.rahul.gamex.service.PlayerService;
import com.rahul.gamex.util.Json;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
public class SnakeController {

    @Autowired
    private SimpMessagingTemplate messaging;

    @Autowired
    private PlayerService playerService;

    // ── Join Game ─────────────────────────────────────────────────────────────
    @MessageMapping("/snake/join")
    public void join(@Payload String payload) {
        JsonNode json   = Json.parse(payload);
        String gameId   = json.path("gameId").asText();
        String playerId = json.path("playerId").asText();

        SnakeGame game = SnakeManager.getGame(gameId);
        if (game == null) {
            sendError(playerId, "Game not found!");
            return;
        }

        game.playerJoined();

        ObjectNode gameData = Json.create()
                .put("type",     "gameJoined")
                .put("gameId",   gameId)
                .put("playerId", playerId);

        messaging.convertAndSend("/queue/" + playerId, gameData);

        game.waitForPlayersAndStart(() -> {
            try {
                startCountdown(game);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        });
    }

    // ── Countdown ─────────────────────────────────────────────────────────────
    private void startCountdown(SnakeGame game) throws InterruptedException {
        for (int i = 3; i > 0; i--) {
            ObjectNode countdown = Json.create()
                    .put("type",  "countdown")
                    .put("value", i);

            for (String pid : game.getPlayerIds()) {
                messaging.convertAndSend("/queue/" + pid, countdown);
            }
            Thread.sleep(1000);
        }

        ObjectNode start = Json.create().put("type", "gameStart");
        for (String pid : game.getPlayerIds()) {
            messaging.convertAndSend("/queue/" + pid, start);
        }
    }

    // ── Score Update ──────────────────────────────────────────────────────────
    @MessageMapping("/snake/score")
    public void score(@Payload String payload) {
        JsonNode json   = Json.parse(payload);
        String gameId   = json.path("gameId").asText();
        String playerId = json.path("playerId").asText();
        int score       = json.path("score").asInt();

        SnakeGame game = SnakeManager.getGame(gameId);
        if (game == null || game.isGameOver()) return;

        game.updateScore(playerId, score);

        // ── NEW: if this player is the surviving one and a target score exists,
        //   check if they've beaten the dead player's score ────────────────────
        if (game.hasSurvivorTarget(playerId) && score > game.getSurvivorTargetScore()) {
            // survivor beat the dead player's score — end the game now
            endGame(game, playerId, "score_beat");
            return;
        }

        // broadcast score to opponent (if still alive)
        String opponentId = game.getOpponentId(playerId);
        if (opponentId == null) return;

        ObjectNode scoreUpdate = Json.create()
                .put("type",     "scoreUpdate")
                .put("playerId", playerId)
                .put("score",    score);

        messaging.convertAndSend("/queue/" + opponentId, scoreUpdate);
    }

    // ── Player Dead ───────────────────────────────────────────────────────────
    @MessageMapping("/snake/dead")
    public void dead(@Payload String payload) {
        JsonNode json   = Json.parse(payload);
        String gameId   = json.path("gameId").asText();
        String playerId = json.path("playerId").asText();

        SnakeGame game = SnakeManager.getGame(gameId);
        if (game == null || game.isGameOver()) return;

        game.playerDead(playerId);

        String survivorId   = game.getOpponentId(playerId);
        int deadScore        = game.getScore(playerId);
        int survivorScore    = game.getScore(survivorId);

        if (deadScore > survivorScore) {
            // ── Survivor must beat the dead player's score to win ─────────────
            game.setSurvivorTarget(survivorId, deadScore);

            // Tell dead player to wait — game still going
            ObjectNode waitMsg = Json.create()
                    .put("type",        "waitForSurvivor")
                    .put("targetScore", deadScore)
                    .put("yourScore",   deadScore);

            messaging.convertAndSend("/queue/" + playerId, waitMsg);

            // Tell survivor: keep playing, beat this score to win
            ObjectNode keepGoingMsg = Json.create()
                    .put("type",        "keepPlaying")
                    .put("targetScore", deadScore)
                    .put("message",     "Opponent died with " + deadScore + "! Beat their score to win!");

            messaging.convertAndSend("/queue/" + survivorId, keepGoingMsg);

        } else {
            // ── Dead player's score was not higher — end immediately ──────────
            endGame(game, survivorId, "opponent_dead");
        }
    }

    // ── Survivor Also Died (without beating target) ── NEW message mapping ────
    @MessageMapping("/snake/survivorDead")
    public void survivorDead(@Payload String payload) {
        JsonNode json   = Json.parse(payload);
        String gameId   = json.path("gameId").asText();
        String playerId = json.path("playerId").asText(); // the survivor who also died

        SnakeGame game = SnakeManager.getGame(gameId);
        if (game == null || game.isGameOver()) return;

        // survivor died without beating target — dead player wins by score
        String originalDeadId = game.getOpponentId(playerId);
        endGame(game, originalDeadId, "survivor_failed");
    }

    // ── Centralised Game-Over ─────────────────────────────────────────────────
    private void endGame(SnakeGame game, String winnerId, String reason) {
        if (game.isGameOver()) return;
        game.markGameOver();

        String loserId = game.getOpponentId(winnerId);

        PlayerInfo winner = LobbyManager.getOnlinePlayer(winnerId);
        PlayerInfo loser  = LobbyManager.getOnlinePlayer(loserId);

        String winnerName = winner != null ? winner.getPlayername() : winnerId;
        String loserName  = loser  != null ? loser.getPlayername()  : loserId;

        int bet         = game.getBet();
        int winnerScore = game.getScore(winnerId);
        int loserScore  = game.getScore(loserId);

        if (bet > 0) {
            playerService.updateCoins(winnerId, +bet);
            playerService.updateCoins(loserId,  -bet);
        }

        String lobbyId = game.getLobbyId(); // ── NEW: stored on game

        ObjectNode gameOverMsg = Json.create()
                .put("type",        "gameOver")
                .put("winner",      winnerName)
                .put("deadPlayer",  loserName)
                .put("winnerScore", winnerScore)
                .put("loserScore",  loserScore)
                .put("bet",         bet)
                .put("lobbyId",     lobbyId);   // ── send lobbyId back for "Return to Lobby"

        messaging.convertAndSend("/queue/" + winnerId, gameOverMsg);
        messaging.convertAndSend("/queue/" + loserId,  gameOverMsg);

        SnakeManager.endGame(game.getGameId());
        broadcastPlayers();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void sendError(String playerId, String message) {
        ObjectNode err = Json.create()
                .put("type",    "error")
                .put("message", message);
        messaging.convertAndSend("/queue/" + playerId, err);
    }

    private void broadcastPlayers() {
        var listNode = Json.mapper.createArrayNode();

        LobbyManager.getAllOnlinePlayers().forEach(p ->
            listNode.add(Json.create()
                    .put("playername", p.getPlayername())
                    .put("playerId",   p.getPlayerId())
                    .put("inGame",     p.isInGame()))
        );

        ObjectNode msg = Json.create().put("type", "users");
        msg.set("list", listNode);

        messaging.convertAndSend("/topic/users", msg);
    }
}
