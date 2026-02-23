package com.rahul.gamex.config;

import com.rahul.gamex.manager.LobbyManager;
import com.rahul.gamex.model.PlayerInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import tools.jackson.databind.node.ObjectNode;
import com.rahul.gamex.util.Json;

@Component
public class WebSocketEventListener {

    @Autowired
    private SimpMessagingTemplate messaging;

    // ── Session → playerId mapping (stored at /join time) ─────────────────────
    // We store this in LobbyManager so we can look up playerId on disconnect
    @EventListener
    public void handleDisconnect(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();

        // Look up which player this session belongs to
        String playerId = LobbyManager.getPlayerIdBySession(sessionId);
        if (playerId == null) return;

        System.out.println("🔌 Player disconnected: " + playerId);

        // Remove from online players
        LobbyManager.removeOnlinePlayer(playerId);

        // Remove session mapping
        LobbyManager.removeSession(sessionId);

        // Broadcast updated player list to everyone
        broadcastPlayers();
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
