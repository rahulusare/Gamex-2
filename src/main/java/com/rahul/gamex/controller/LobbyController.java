package com.rahul.gamex.controller;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;
import com.rahul.gamex.manager.LobbyManager;
import com.rahul.gamex.manager.TicTacToeManager;
import com.rahul.gamex.manager.LudoManager;
import com.rahul.gamex.manager.SnakeManager;
import com.rahul.gamex.model.PlayerInfo;
import com.rahul.gamex.service.PlayerService;
import com.rahul.gamex.util.Json;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
public class LobbyController {

    @Autowired
    private SimpMessagingTemplate messaging;

    @Autowired
    private PlayerService playerService;

    // ── Join ──────────────────────────────────────────────────────────────────
    @MessageMapping("/join")
    public void join(@Payload String payload, SimpMessageHeaderAccessor headerAccessor) {
        JsonNode json   = Json.parse(payload);
        String playerId = json.path("playerId").asText();
        String lobbyId  = json.path("lobbyId").asText("");

        System.out.println("JOIN CALLED for: " + playerId + " lobbyId: " + lobbyId);

        // ── Register session for disconnect detection ──────────────────────────
        String sessionId = headerAccessor.getSessionId();
        LobbyManager.registerSession(sessionId, playerId);

        PlayerInfo player = playerService.getPlayerInfo(playerId);
        if (player == null) return;

        LobbyManager.addOnlinePlayer(player);

        // ── Return-to-lobby: rejoin existing lobby ────────────────────────────
        if (!lobbyId.isEmpty() && LobbyManager.lobbyExists(lobbyId)) {
            LobbyManager.joinLobby(lobbyId, playerId);

            boolean ownerFlag = LobbyManager.isOwner(lobbyId, playerId);

            ObjectNode myData = Json.create()
                    .put("type",        "myData")
                    .put("playerId",    player.getPlayerId())
                    .put("playername",  player.getPlayername())
                    .put("playerCoins", player.getPlayerCoins())
                    .put("lobbyId",     lobbyId)
                    .put("isOwner",     ownerFlag);

            messaging.convertAndSend("/queue/" + playerId, myData);

            // notify others in lobby
            String[] lobbyPlayers = LobbyManager.getPlayerIds(lobbyId);
            int playerCount = LobbyManager.getPlayerCount(lobbyId);
            int maxPlayers  = LobbyManager.getMaxPlayers(lobbyId);

            for (String pid : lobbyPlayers) {
                if (!pid.equals(playerId)) {
                    ObjectNode joined = Json.create()
                            .put("type",        "playerJoined")
                            .put("playername",  player.getPlayername())
                            .put("playerCoins", player.getPlayerCoins())
                            .put("playerId",    playerId)
                            .put("playerCount", playerCount)
                            .put("maxPlayers",  maxPlayers)
                            .put("isOwner",     ownerFlag); // owner flag of joining player
                    messaging.convertAndSend("/queue/" + pid, joined);
                }
            }

            // send snapshot of existing members to rejoining player
            sendLobbySnapshot(lobbyId, playerId);
            broadcastPlayers();
            return;
        }

        // ── Normal fresh join ─────────────────────────────────────────────────
        ObjectNode myData = Json.create()
                .put("type",        "myData")
                .put("playerId",    player.getPlayerId())
                .put("playername",  player.getPlayername())
                .put("playerCoins", player.getPlayerCoins())
                .put("lobbyId",     "")
                .put("isOwner",     false);

        messaging.convertAndSend("/queue/" + playerId, myData);
        broadcastPlayers();
    }

    // ── Invite ────────────────────────────────────────────────────────────────
    @MessageMapping("/invite")
    public void invite(@Payload String payload) {
        JsonNode json  = Json.parse(payload);
        String toId    = json.path("to").asText();
        String fromId  = json.path("from").asText();
        String lobbyId = json.path("lobbyId").asText();
        String mode    = json.path("mode").asText();

        PlayerInfo from = LobbyManager.getOnlinePlayer(fromId);
        if (from == null) return;

        if (from.isInGame()) { sendError(fromId, "You are already in a game!"); return; }

        PlayerInfo to = LobbyManager.getOnlinePlayer(toId);
        if (to == null)      { sendError(fromId, "Player is not online!"); return; }
        if (to.isInGame())   { sendError(fromId, to.getPlayername() + " is already in a game!"); return; }

        ObjectNode msg = Json.create()
                .put("type",     "invite")
                .put("fromName", from.getPlayername())
                .put("fromId",   fromId)
                .put("mode",     mode)
                .put("lobbyId",  lobbyId);

        messaging.convertAndSend("/queue/" + toId, msg);
    }

    // ── Accept ────────────────────────────────────────────────────────────────
    @MessageMapping("/accept")
    public void accept(@Payload String payload) {
        JsonNode json     = Json.parse(payload);
        String accepterId = json.path("from").asText();
        String inviterId  = json.path("to").asText();
        String mode       = json.path("mode").asText();
        String lobbyId    = json.path("lobbyId").asText();

        PlayerInfo inviter  = LobbyManager.getOnlinePlayer(inviterId);
        PlayerInfo accepter = LobbyManager.getOnlinePlayer(accepterId);
        if (inviter == null || accepter == null) return;

        if (!LobbyManager.lobbyExists(lobbyId)) {
            LobbyManager.createLobby(lobbyId, inviterId, mode);
        }

        if (LobbyManager.isLobbyFull(lobbyId)) {
            sendError(accepterId, "Lobby is full!");
            return;
        }

        LobbyManager.joinLobby(lobbyId, accepterId);

        int playerCount = LobbyManager.getPlayerCount(lobbyId);
        int maxPlayers  = LobbyManager.getMaxPlayers(lobbyId);

        // ── Tell inviter: accepter joined (inviter IS owner) ──────────────────
        // Also send lobbyRole so inviter knows their lobbyId and owner status
        ObjectNode inviterRole = Json.create()
                .put("type",    "lobbyRole")
                .put("lobbyId", lobbyId)
                .put("isOwner", true);

        ObjectNode toInviter = Json.create()
                .put("type",        "playerJoined")
                .put("playername",  accepter.getPlayername())
                .put("playerCoins", accepter.getPlayerCoins())
                .put("playerId",    accepterId)
                .put("playerCount", playerCount)
                .put("maxPlayers",  maxPlayers)
                .put("isOwnerOfJoiner", false); // the joining player is NOT owner

        // ── Tell accepter: inviter info + their own role ──────────────────────
        ObjectNode accepterRole = Json.create()
                .put("type",    "lobbyRole")
                .put("lobbyId", lobbyId)
                .put("isOwner", false);

        ObjectNode toAccepter = Json.create()
                .put("type",        "playerJoined")
                .put("playername",  inviter.getPlayername())
                .put("playerCoins", inviter.getPlayerCoins())
                .put("playerId",    inviterId)
                .put("playerCount", playerCount)
                .put("maxPlayers",  maxPlayers)
                .put("isOwnerOfJoiner", true); // the player shown IS owner

        messaging.convertAndSend("/queue/" + inviterId,  inviterRole);
        messaging.convertAndSend("/queue/" + inviterId,  toInviter);
        messaging.convertAndSend("/queue/" + accepterId, accepterRole);
        messaging.convertAndSend("/queue/" + accepterId, toAccepter);
    }

    // ── Decline ───────────────────────────────────────────────────────────────
    @MessageMapping("/decline")
    public void decline(@Payload String payload) {
        JsonNode json    = Json.parse(payload);
        String fromId    = json.path("from").asText();
        String inviterId = json.path("to").asText();

        PlayerInfo decliner = LobbyManager.getOnlinePlayer(fromId);
        if (decliner == null) return;

        ObjectNode msg = Json.create()
                .put("type",     "decline")
                .put("fromName", decliner.getPlayername());

        messaging.convertAndSend("/queue/" + inviterId, msg);
    }

    // ── Ready ─────────────────────────────────────────────────────────────────
    @MessageMapping("/ready")
    public void ready(@Payload String payload) {
        JsonNode json   = Json.parse(payload);
        String playerId = json.path("playerId").asText();
        String lobbyId  = json.path("lobbyId").asText();
        boolean ready   = json.path("ready").asBoolean();

        if (!LobbyManager.lobbyExists(lobbyId)) {
            sendError(playerId, "Lobby not found!");
            return;
        }

        LobbyManager.setReady(playerId, ready, lobbyId);

        String[] lobbyPlayers = LobbyManager.getPlayerIds(lobbyId);
        ObjectNode readyMsg = Json.create()
                .put("type",     "playerReady")
                .put("playerId", playerId)
                .put("ready",    ready);

        for (String pid : lobbyPlayers) {
            messaging.convertAndSend("/queue/" + pid, readyMsg);
        }
    }

    // ── Kick ─────────────────────────────────────────────────────────────────
    @MessageMapping("/kick")
    public void kick(@Payload String payload) {
        JsonNode json      = Json.parse(payload);
        String requesterId = json.path("from").asText();
        String targetId    = json.path("target").asText();
        String lobbyId     = json.path("lobbyId").asText();

        boolean kicked = LobbyManager.kickPlayer(lobbyId, requesterId, targetId);
        if (!kicked) {
            sendError(requesterId, "Could not kick player.");
            return;
        }

        ObjectNode kickedMsg = Json.create()
                .put("type",    "kicked")
                .put("message", "You were removed from the lobby.");

        messaging.convertAndSend("/queue/" + targetId, kickedMsg);

        int playerCount   = LobbyManager.getPlayerCount(lobbyId);
        int maxPlayers    = LobbyManager.getMaxPlayers(lobbyId);
        String[] lobbyPlayers = LobbyManager.getPlayerIds(lobbyId);

        ObjectNode updateMsg = Json.create()
                .put("type",        "playerLeft")
                .put("playerId",    targetId)
                .put("playerCount", playerCount)
                .put("maxPlayers",  maxPlayers);

        for (String pid : lobbyPlayers) {
            messaging.convertAndSend("/queue/" + pid, updateMsg);
        }
    }

    // ── Start Game ────────────────────────────────────────────────────────────
    @MessageMapping("/startGame")
    public void startGame(@Payload String payload) {
        JsonNode json  = Json.parse(payload);
        String lobbyId = json.path("lobbyId").asText();
        String mode    = json.path("mode").asText();
        int bet        = json.path("bet").asInt();

        String[] playerIds = LobbyManager.getPlayerIds(lobbyId);
        if (playerIds == null) return;

        if (playerIds.length < 2) {
            sendError(playerIds[0], "Need at least 2 players to start!");
            return;
        }

        if (!LobbyManager.areAllReady(lobbyId)) {
            sendError(playerIds[0], "Not all players are ready!");
            return;
        }

        String gameId = switch (mode) {
            case "ttt"   -> TicTacToeManager.createGame(playerIds[0], playerIds[1], bet).getGameId();
            case "snake" -> SnakeManager.createGame(playerIds[0], playerIds[1], bet, lobbyId).getGameId();
            case "iLudo" -> LudoManager.createGame(playerIds, bet).getGameId();
            default      -> null;
        };

        if (gameId == null) return;
        
        // all players isReady reset to false
        LobbyManager.resetLobbyAfterGame(lobbyId);
System.out.println("Lobby Id in lc: " + lobbyId);
        ObjectNode gameStart = Json.create()
                .put("type",    "gameCreated")
                .put("gameId",  gameId)
                .put("mode",    mode)
                .put("lobbyId", lobbyId);

        for (String pid : playerIds) {
            messaging.convertAndSend("/queue/" + pid, gameStart);
        }

        broadcastPlayers();
    }

    // ── Broadcast Players ─────────────────────────────────────────────────────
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

    // ── Send snapshot of lobby members to a rejoining player ─────────────────
    private void sendLobbySnapshot(String lobbyId, String requestingPlayerId) {
        String[] lobbyPlayers = LobbyManager.getPlayerIds(lobbyId);
        int playerCount = LobbyManager.getPlayerCount(lobbyId);
        int maxPlayers  = LobbyManager.getMaxPlayers(lobbyId);

        for (String pid : lobbyPlayers) {
            if (pid.equals(requestingPlayerId)) continue;
            PlayerInfo p = LobbyManager.getOnlinePlayer(pid);
            if (p == null) continue;
            boolean pidIsOwner = LobbyManager.isOwner(lobbyId, pid);
            ObjectNode snap = Json.create()
                    .put("type",           "playerJoined")
                    .put("playername",     p.getPlayername())
                    .put("playerCoins",    p.getPlayerCoins())
                    .put("playerId",       pid)
                    .put("playerCount",    playerCount)
                    .put("maxPlayers",     maxPlayers)
                    .put("isOwnerOfJoiner", pidIsOwner);
            messaging.convertAndSend("/queue/" + requestingPlayerId, snap);
        }
    }

    // ── Helper ────────────────────────────────────────────────────────────────
    private void sendError(String playerId, String message) {
        ObjectNode err = Json.create()
                .put("type",    "error")
                .put("message", message);
        messaging.convertAndSend("/queue/" + playerId, err);
    }
}
