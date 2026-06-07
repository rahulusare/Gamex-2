let stompClient = null;
let currentInvite = null;
let lobbyId = "";
let playerCount = 1;
let isOwner = false;
let countdownInterval = null;
const inviteCooldowns = new Map();

const urlParams  = new URLSearchParams(window.location.search);
const returnLobby = urlParams.get("lobbyId") || "";
const contextPath = '/' + window.location.pathname.split('/')[1];

const MAX_PLAYERS = { ttt: 2, snake: 2, ludo: 4 };
const maxPlayers  = MAX_PLAYERS[mode] || 2;

// ── Set mode badge immediately (no WebSocket wait) ──────────────────────────
const modeLabels = { ttt: "Tic Tac Toe", snake: "Snake", ludo: "Ludo" };
document.getElementById("modeBadge").textContent = modeLabels[mode] || mode;
document.getElementById("maxPlayers").textContent = maxPlayers;

// ── Home button ─────────────────────────────────────────────────────────────
document.getElementById("homeBtn").onclick = () => {
	console.log("HOme BUtton");
    window.location.href = "/GameX/home";
};

// ══════════════════════════════════════════════════════
//  PANEL TOGGLE  — uses ONLY classList, never style.left
// ══════════════════════════════════════════════════════
function toggleUsers() {
    const panel  = document.getElementById("usersPanel");
    const btn    = document.getElementById("onlineBtn");

    // clear any stale inline left the old JS may have written
    panel.style.removeProperty("left");

    const isOpen = panel.classList.toggle("open");
    btn.textContent = isOpen ? "‹" : "›";
}

// ══════════════════════════════════════════════════════
//  WEBSOCKET
// ══════════════════════════════════════════════════════
function connectWebSocket() {
    const socket = new SockJS(contextPath + '/lobby');
    stompClient  = Stomp.over(socket);
    stompClient.debug = null;

    stompClient.connect({}, () => {
        console.log("✅ Connected to Lobby");

        stompClient.subscribe('/queue/' + playerId, (msg) => {
            handleMessage(JSON.parse(msg.body));
        });

        stompClient.subscribe('/topic/users', (msg) => {
			console.log("users broadcast received:", data);
            handleMessage(JSON.parse(msg.body));
        });

        stompClient.send("/app/join", {}, JSON.stringify({
            playerId:   playerId,
            playername: playername,
            lobbyId:    returnLobby
        }));
    });

    stompClient.onclose = () => {
        console.warn("⚠️ Disconnected. Reconnecting...");
        setTimeout(connectWebSocket, 2000);
    };
}

// ══════════════════════════════════════════════════════
//  MESSAGE HANDLER
// ══════════════════════════════════════════════════════
function handleMessage(data) {
    switch (data.type) {

        case "myData":
            lobbyId  = data.lobbyId || "";
            isOwner  = data.isOwner || false;
            document.getElementById("playerInfo").innerHTML = "";
            playerCount = 1;
            applyOwnerUI();
            createPlayerCard(data.playername, data.playerCoins, true, playerId, false);
            showEmptySlots();
            updateLobbyIdDisplay();
            break;

        case "lobbyRole":
            lobbyId = data.lobbyId;
            isOwner = data.isOwner;
            applyOwnerUI();
            refreshKickButtons();
            updateLobbyIdDisplay();
            break;

        case "playerJoined":
            playerCount++;
            updatePlayerCount();
            removeEmptyCards();
            createPlayerCard(data.playername, data.playerCoins, false, data.playerId, data.isOwnerOfJoiner || false);
            showEmptySlots();
            showSuccess(data.playername + " joined the lobby!");
            document.getElementById("prestatus").textContent = "Player joined!";
            break;

        case "playerLeft":
            playerCount--;
            updatePlayerCount();
            removeOneGuestCard(data.playerId);
            showEmptySlots();
            showError((data.playername || "A player") + " left the lobby.");
            break;

        case "playerReady":
            updateReadyBadge(data.playerId, data.ready);
            break;

        case "users":
            updateUserList(data.list);
            break;

        case "invite":
            currentInvite = data;
            showInvitePopup(data);
            break;

        case "gameCreated":
            document.getElementById("prestatus").textContent = "Starting game...";
            if (data.lobbyId) {
                sessionStorage.setItem("lobbyId", data.lobbyId);
                localStorage.setItem("lobbyId",   data.lobbyId);
            }
            startGameCountdown(3, () => {
                window.location.href = contextPath + "/home/game?gameId=" + data.gameId + "&mode=" + mode + "&lobbyId=" + data.lobbyId;
            });
            break;

        case "kicked":
            showError("You were removed from the lobby.");
            setTimeout(() => { window.location.href = contextPath + "/home"; }, 2000);
            break;

        case "decline":
            showError(data.fromName + " declined your invite.");
            break;

        case "error":
            showError(data.message);
            break;
    }
}

// ══════════════════════════════════════════════════════
//  OWNER / GUEST UI
// ══════════════════════════════════════════════════════
function applyOwnerUI() {
    document.getElementById("betBox").style.display      = isOwner ? "" : "none";
    document.getElementById("startBtn").style.display    = isOwner ? "" : "none";
    document.getElementById("guestStatus").style.display = isOwner ? "none" : "";
}

function refreshKickButtons() {
    document.querySelectorAll(".playerCard").forEach(card => {
        const pid = card.dataset.pid;
        if (!pid || pid === playerId) return;
        const existing = card.querySelector(".kickBtn");
        if (existing) existing.remove();
        if (isOwner) {
            const btn = document.createElement("button");
            btn.className   = "kickBtn";
            btn.textContent = "❌ Kick";
            btn.onclick = () => kickPlayer(pid);
            card.appendChild(btn);
        }
    });
}

// ══════════════════════════════════════════════════════
//  USER LIST
// ══════════════════════════════════════════════════════
function updateUserList(list) {
    const usersEl     = document.getElementById("users");
    const searchInput = document.getElementById("userSearch");
    const query       = searchInput ? searchInput.value.toLowerCase() : "";

    usersEl.innerHTML = "";
    const others = list.filter(u => u.playerId !== playerId);

    updateOnlineBadge(others.length);
    document.getElementById("onlineCount").textContent = others.length + " online";

    others.forEach(u => {
        const li = document.createElement("li");
        li.dataset.name = (u.playername || "").toLowerCase();

        const nameSpan = document.createElement("span");
        nameSpan.textContent = u.playername;
        li.appendChild(nameSpan);

        if (u.inGame) {
            const tag = document.createElement("span");
            tag.textContent = "In Game";
            tag.className   = "inGameTag";
            li.appendChild(tag);
        } else {
            const btn = document.createElement("button");
            btn.textContent = "Invite";
            btn.className   = "inviteBtn";
            btn.addEventListener("click", () => inviteWithCooldown(u.playerId, u.playername, btn));
            li.appendChild(btn);
        }
        usersEl.appendChild(li);
    });

    if (query) filterUsers(query);
}

function filterUsers(query) {
    const q = query.toLowerCase().trim();
    document.querySelectorAll("#users li").forEach(li => {
        li.style.display = (li.dataset.name || "").includes(q) ? "" : "none";
    });
}

function updateOnlineBadge(count) {
    let badge = document.getElementById("onlineBadge");
    if (!badge) {
        badge = document.createElement("span");
        badge.id        = "onlineBadge";
        badge.className = "onlineBadge";
        const btn = document.getElementById("onlineBtn");
        if (btn) btn.appendChild(badge);
    }
    badge.textContent    = count;
    badge.style.display  = count > 0 ? "inline-flex" : "none";
}

// ══════════════════════════════════════════════════════
//  LOBBY ID COPY
// ══════════════════════════════════════════════════════
function updateLobbyIdDisplay() {
    if (!lobbyId) return;
    let row = document.getElementById("lobbyIdRow");
    if (!row) {
        row = document.createElement("div");
        row.id        = "lobbyIdRow";
        row.className = "lobbyIdRow";
        row.innerHTML = `
            <span class="lobbyIdLabel">LOBBY ID</span>
            <code id="lobbyIdCode" class="lobbyIdCode"></code>
            <button class="copyBtn" id="copyLobbyBtn">📋 Copy</button>
        `;
        const header = document.querySelector(".lobbyHeader");
        if (header) header.insertAdjacentElement("afterend", row);
        document.getElementById("copyLobbyBtn").addEventListener("click", copyLobbyId);
    }
    document.getElementById("lobbyIdCode").textContent = lobbyId;
}

function copyLobbyId() {
    if (!lobbyId) return;
    navigator.clipboard.writeText(lobbyId).then(() => {
        const btn = document.getElementById("copyLobbyBtn");
        btn.textContent = "✅ Copied!";
        setTimeout(() => { btn.textContent = "📋 Copy"; }, 2000);
    }).catch(() => showError("Lobby ID: " + lobbyId));
}

// ══════════════════════════════════════════════════════
//  PLAYER CARDS
// ══════════════════════════════════════════════════════
function createPlayerCard(name, coins, isMe, pid, isOwnerCard) {
    const card = document.createElement("div");
    card.className = "playerCard";
    if (pid) card.dataset.pid = pid;

    const ownerBadge = isOwnerCard ? '<span class="ownerBadge">👑 Host</span>' : "";
    card.innerHTML = `
        <h3>${isMe ? "👤 You" : "🎮 Player"} ${ownerBadge}</h3>
        <p>Name: <span>${name}</span></p>
        <p>Coins: <span>🪙 ${coins}</span></p>
        <p class="readyBadge" id="ready-${pid || 'me'}">⏸️ Not Ready</p>
    `;

    if (isOwner && !isMe && pid) {
        const btn = document.createElement("button");
        btn.className   = "kickBtn";
        btn.textContent = "❌ Kick";
        btn.onclick = () => kickPlayer(pid);
        card.appendChild(btn);
    }

    document.getElementById("playerInfo").appendChild(card);
}

function updateReadyBadge(pid, ready) {
    const badge = document.getElementById("ready-" + pid);
    if (badge) {
        badge.textContent = ready ? "✅ Ready" : "⏸️ Not Ready";
        badge.style.color = ready ? "#43e97b" : "#aaa";
    }
}

function removeOneGuestCard(pid) {
    if (pid) {
        const card = document.querySelector(`.playerCard[data-pid="${pid}"]`);
        if (card) card.remove();
    } else {
        const cards = document.querySelectorAll(".playerCard");
        for (let i = cards.length - 1; i >= 0; i--) {
            if (!cards[i].querySelector("h3")?.textContent.includes("You")) {
                cards[i].remove(); break;
            }
        }
    }
}

function showEmptySlots() {
    const container = document.getElementById("playerInfo");
    const current   = container.querySelectorAll(".playerCard").length;
    for (let i = 0; i < maxPlayers - current; i++) {
        const slot = document.createElement("div");
        slot.className   = "emptyCard";
        slot.textContent = "⏳ Waiting...";
        container.appendChild(slot);
    }
}

function removeEmptyCards() {
    document.querySelectorAll(".emptyCard").forEach(e => e.remove());
}

function updatePlayerCount() {
    document.getElementById("playerCount").textContent = playerCount + " / " + maxPlayers;
}

// ══════════════════════════════════════════════════════
//  KICK
// ══════════════════════════════════════════════════════
function kickPlayer(targetId) {
    if (!isOwner) return;
    stompClient.send("/app/kick", {}, JSON.stringify({
        from: playerId, target: targetId, lobbyId: lobbyId
    }));
}

// ══════════════════════════════════════════════════════
//  INVITE
// ══════════════════════════════════════════════════════
function inviteWithCooldown(toPlayerId, toName, btn) {
    const COOLDOWN_MS = 10000;
    const last = inviteCooldowns.get(toPlayerId) || 0;
    if (Date.now() - last < COOLDOWN_MS) {
        const secs = Math.ceil((COOLDOWN_MS - (Date.now() - last)) / 1000);
        showError("Wait " + secs + "s before re-inviting " + toName + ".");
        return;
    }
    inviteCooldowns.set(toPlayerId, Date.now());
    invite(toPlayerId);
    btn.textContent = "Sent ✓";
    btn.disabled    = true;
    setTimeout(() => { btn.textContent = "Invite"; btn.disabled = false; }, COOLDOWN_MS);
}

function invite(toPlayerId) {
    if (playerCount >= maxPlayers) { showError("Lobby is full!"); return; }
    if (!lobbyId) lobbyId = "lobby_" + Date.now() + "_" + Math.random().toString(36).substr(2, 9);
    stompClient.send("/app/invite", {}, JSON.stringify({
        type: "invite", to: toPlayerId, from: playerId, lobbyId: lobbyId, mode: mode
    }));
}

// ══════════════════════════════════════════════════════
//  INVITE POPUP
// ══════════════════════════════════════════════════════
function showInvitePopup(data) {
    const panel = document.getElementById("invitePanel");
    document.getElementById("inviteText").textContent =
        data.fromName + " invited you to play " + (modeLabels[data.mode] || data.mode) + "!";
    panel.classList.add("show");

    document.getElementById("acceptInviteBtn").onclick = () => {
        if (data.mode !== mode) {
            showError("Invite is for " + (modeLabels[data.mode] || data.mode) + " but you are in " + (modeLabels[mode] || mode));
            hideInvitePanel(); return;
        }
        stompClient.send("/app/accept", {}, JSON.stringify({
            from: playerId, to: data.fromId, mode: data.mode, lobbyId: data.lobbyId
        }));
        lobbyId = data.lobbyId;
        hideInvitePanel();
    };

    document.getElementById("declineInviteBtn").onclick = () => {
        stompClient.send("/app/decline", {}, JSON.stringify({ from: playerId, to: data.fromId }));
        hideInvitePanel();
    };

    setTimeout(hideInvitePanel, 15000);
}

function hideInvitePanel() {
    document.getElementById("invitePanel").classList.remove("show");
}

// ══════════════════════════════════════════════════════
//  READY
// ══════════════════════════════════════════════════════
function markReady() {
    const btn     = document.getElementById("readyBtn");
    const isReady = btn.getAttribute("data-ready") !== "true";
    stompClient.send("/app/ready", {}, JSON.stringify({
        playerId: playerId, lobbyId: lobbyId, ready: isReady
    }));
    btn.setAttribute("data-ready", isReady);
    btn.textContent = isReady ? "✅ Ready" : "Ready";
    updateReadyBadge(playerId, isReady);
}

// ══════════════════════════════════════════════════════
//  START GAME
// ══════════════════════════════════════════════════════
function startGame() {
    if (!isOwner) return;
    const bet = document.querySelector('input[name="bet"]:checked');
    if (!bet)             { showError("Please select a bet!"); return; }
    if (playerCount < 2) { showError("Need at least 2 players to start!"); return; }
    stompClient.send("/app/startGame", {}, JSON.stringify({
        lobbyId: lobbyId, mode: mode, bet: bet.value
    }));
}

// ══════════════════════════════════════════════════════
//  COUNTDOWN
// ══════════════════════════════════════════════════════
function startGameCountdown(seconds, callback) {
    clearInterval(countdownInterval);
    const overlay = document.createElement("div");
    overlay.id = "countdownOverlay";
    overlay.innerHTML = `
        <div class="countdownBox">
            <p class="countdownLabel">GAME STARTING IN</p>
            <p class="countdownNum" id="countdownNum">${seconds}</p>
        </div>`;
    document.body.appendChild(overlay);

    let remaining = seconds;
    countdownInterval = setInterval(() => {
        remaining--;
        const el = document.getElementById("countdownNum");
        if (el) el.textContent = remaining;
        if (remaining <= 0) {
            clearInterval(countdownInterval);
            overlay.remove();
            callback();
        }
    }, 1000);
}

// ══════════════════════════════════════════════════════
//  NOTIFICATIONS
// ══════════════════════════════════════════════════════
function showError(msg)   { showNotification(msg, "error");   }
function showSuccess(msg) { showNotification(msg, "success"); }
function showInfo(msg)    { showNotification(msg, "info");    }

function showNotification(message, type) {
    const container = document.getElementById("notification-container");
    const box = document.createElement("div");
    box.className   = "notif notif-" + type;
    const icons     = { error: "❌", success: "✅", info: "ℹ️" };
    box.textContent = (icons[type] || "ℹ️") + " " + message;
    container.appendChild(box);
    setTimeout(() => {
        box.style.opacity   = "0";
        box.style.transform = "translateX(40px)";
        setTimeout(() => box.remove(), 400);
    }, 4000);
}

// ══════════════════════════════════════════════════════
//  INJECT SEARCH BOX
// ══════════════════════════════════════════════════════
(function injectSearchBox() {
    const panel = document.getElementById("usersPanel");
    const list  = document.getElementById("users");
    if (!panel || !list) return;
    const wrapper = document.createElement("div");
    wrapper.className = "searchWrapper";
    wrapper.innerHTML = `<input id="userSearch" class="userSearch" type="text" placeholder="🔍 Search players…" autocomplete="off">`;
    panel.insertBefore(wrapper, list);
    document.getElementById("userSearch").addEventListener("input", e => filterUsers(e.target.value));
})();

// ══════════════════════════════════════════════════════
//  INIT
// ══════════════════════════════════════════════════════
connectWebSocket();