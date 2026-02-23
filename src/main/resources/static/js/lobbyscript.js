let stompClient = null;
let currentInvite = null;
let lobbyId = "";
let playerCount = 1;
let isOwner = false;

// ── Read lobbyId from URL if returning from game ───────────────────────────
const urlParams = new URLSearchParams(window.location.search);
const returnLobby = urlParams.get("lobbyId") || "";

console.log("playerId:", playerId, "returnLobby:", returnLobby);

const MAX_PLAYERS = { ttt: 2, snake: 2, ludo: 4 };
const maxPlayers = MAX_PLAYERS[mode] || 2;

// ── Connect ────────────────────────────────────────────────────────────────────
function connectWebSocket() {
	const socket = new SockJS('/lobby');
	stompClient = Stomp.over(socket);
	stompClient.debug = null;

	stompClient.connect({}, () => {
		console.log("✅ Connected to Lobby");

		stompClient.subscribe('/queue/' + playerId, (msg) => {
			handleMessage(JSON.parse(msg.body));
		});

		stompClient.subscribe('/topic/users', (msg) => {
			handleMessage(JSON.parse(msg.body));
		});

		stompClient.send("/app/join", {}, JSON.stringify({
			playerId: playerId,
			playername: playername,
			lobbyId: returnLobby
		}));

		document.getElementById("modeBadge").textContent = getModeLabel(mode);
		document.getElementById("maxPlayers").textContent = maxPlayers;
	});

	stompClient.onclose = () => {
		console.warn("⚠️ Disconnected. Reconnecting...");
		setTimeout(connectWebSocket, 2000);
	};
}

// ── Handle Messages ────────────────────────────────────────────────────────────
function handleMessage(data) {
	switch (data.type) {

		case "myData":
			lobbyId = data.lobbyId || "";
			isOwner = data.isOwner || false;
			// clear and rebuild
			document.getElementById("playerInfo").innerHTML = "";
			playerCount = 1;
			applyOwnerUI();
			createPlayerCard(data.playername, data.playerCoins, true, playerId, false);
			showEmptySlots();
			break;

		case "lobbyRole":
			// ── FIX KICK: role confirmed — update isOwner and refresh kick buttons
			lobbyId = data.lobbyId;
			isOwner = data.isOwner;
			applyOwnerUI();
			refreshKickButtons();
			break;

		case "playerJoined":
			playerCount++;
			updatePlayerCount();
			removeEmptyCards();
			// isOwnerOfJoiner tells us if the card we're creating is the owner
			createPlayerCard(
				data.playername,
				data.playerCoins,
				false,
				data.playerId,
				data.isOwnerOfJoiner || false
			);
			showEmptySlots();
			showSuccess(data.playername + " joined the lobby!");
			document.getElementById("prestatus").textContent = "Player joined!";
			break;

		case "playerLeft":
			playerCount--;
			updatePlayerCount();
			removeOneGuestCard(data.playerId);
			showEmptySlots();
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
				localStorage.setItem("lobbyId", data.lobbyId);
			}
			setTimeout(() => {
				window.location.href = "/home/game?gameId=" + data.gameId + "&mode=" + mode + "&lobbyId=" + data.lobbyId;
			}, 500);
			break;

		case "kicked":
			showError("You were removed from the lobby.");
			setTimeout(() => { window.location.href = "/home"; }, 2000);
			break;

		case "decline":
			showError(data.fromName + " declined your invite.");
			break;

		case "error":
			showError(data.message);
			break;
	}
}

// ── Apply UI based on owner/guest ─────────────────────────────────────────────
function applyOwnerUI() {
	document.getElementById("betBox").style.display = isOwner ? "" : "none";
	document.getElementById("startBtn").style.display = isOwner ? "" : "none";
	document.getElementById("guestStatus").style.display = isOwner ? "none" : "";
}

// ── Refresh kick buttons after role confirmed ─────────────────────────────────
function refreshKickButtons() {
	document.querySelectorAll(".playerCard").forEach(card => {
		const pid = card.dataset.pid;
		if (!pid || pid === playerId) return;

		// remove existing kick btn
		const existing = card.querySelector(".kickBtn");
		if (existing) existing.remove();

		// add if owner
		if (isOwner) {
			const btn = document.createElement("button");
			btn.className = "kickBtn";
			btn.textContent = "❌ Kick";
			btn.onclick = () => kickPlayer(pid);
			card.appendChild(btn);
		}
	});
}

// ── User List ──────────────────────────────────────────────────────────────────
function updateUserList(list) {
	const usersEl = document.getElementById("users");
	usersEl.innerHTML = "";

	const others = list.filter(u => u.playerId !== playerId);
	document.getElementById("onlineCount").textContent = others.length + " online";

	others.forEach(u => {
		const li = document.createElement("li");
		li.textContent = u.playername + " ";

		if (u.inGame) {
			const tag = document.createElement("span");
			tag.textContent = "In Game";
			tag.className = "inGameTag";
			li.appendChild(tag);
		} else {
			const btn = document.createElement("button");
			btn.textContent = "Invite";
			btn.className = "inviteBtn";
			btn.addEventListener("click", () => invite(u.playerId));
			li.appendChild(btn);
		}

		usersEl.appendChild(li);
	});
}

// ── Toggle Users Panel ─────────────────────────────────────────────────────────
function toggleUsers() {
	const panel = document.getElementById("usersPanel");
	const btn = document.getElementById("onlineBtn");
	if (panel.style.left === "0px") {
		panel.style.left = "-270px";
		btn.innerHTML = ">";
	} else {
		panel.style.left = "0px";
		btn.innerHTML = "<";
	}
}

// ── Player Cards ───────────────────────────────────────────────────────────────
// isOwnerCard = true means the player being added is the lobby owner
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

	// add kick button if I am owner and this is NOT my card
	if (isOwner && !isMe && pid) {
		const btn = document.createElement("button");
		btn.className = "kickBtn";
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
				cards[i].remove();
				break;
			}
		}
	}
}

function showEmptySlots() {
	const container = document.getElementById("playerInfo");
	const current = container.querySelectorAll(".playerCard").length;
	const empty = maxPlayers - current;
	for (let i = 0; i < empty; i++) {
		const slot = document.createElement("div");
		slot.className = "emptyCard";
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

// ── Kick ──────────────────────────────────────────────────────────────────────
function kickPlayer(targetId) {
	if (!isOwner) return;
	stompClient.send("/app/kick", {}, JSON.stringify({
		from: playerId,
		target: targetId,
		lobbyId: lobbyId
	}));
}

// ── Invite ─────────────────────────────────────────────────────────────────────
function invite(toPlayerId) {
    if (playerCount >= maxPlayers) { showError("Lobby is full!"); return; }
    
    // generate lobbyId now if we don't have one yet
    if (!lobbyId) {
        lobbyId = "lobby_" + Date.now() + "_" + Math.random().toString(36).substr(2, 9);
    }
    
    stompClient.send("/app/invite", {}, JSON.stringify({
        type:    "invite",
        to:      toPlayerId,
        from:    playerId,
        lobbyId: lobbyId,
        mode:    mode
    }));
}

// ── Invite Popup ───────────────────────────────────────────────────────────────
function showInvitePopup(data) {
	const panel = document.getElementById("invitePanel");
	document.getElementById("inviteText").textContent =
		`${data.fromName} invited you to play ${getModeLabel(data.mode)}!`;

	panel.style.display = "block";
	setTimeout(() => { panel.style.right = "20px"; }, 50);

	document.getElementById("acceptInviteBtn").onclick = () => {
		if (data.mode !== mode) {
			showError("Invite is for " + getModeLabel(data.mode) + " but you are in " + getModeLabel(mode));
			hideInvitePanel();
			return;
		}
		stompClient.send("/app/accept", {}, JSON.stringify({
			from: playerId,
			to: data.fromId,
			mode: data.mode,
			lobbyId: data.lobbyId
		}));
		lobbyId = data.lobbyId;
		hideInvitePanel();
	};

	document.getElementById("declineInviteBtn").onclick = () => {
		stompClient.send("/app/decline", {}, JSON.stringify({
			from: playerId,
			to: data.fromId
		}));
		hideInvitePanel();
	};

	setTimeout(hideInvitePanel, 15000);
}

function hideInvitePanel() {
	const panel = document.getElementById("invitePanel");
	panel.style.right = "-320px";
	setTimeout(() => { panel.style.display = "none"; }, 500);
}

// ── Ready ──────────────────────────────────────────────────────────────────────
function markReady() {
	const btn = document.getElementById("readyBtn");
	const isReady = btn.getAttribute("data-ready") !== "true";

	stompClient.send("/app/ready", {}, JSON.stringify({
		playerId: playerId,
		lobbyId: lobbyId,
		ready: isReady
	}));

	btn.setAttribute("data-ready", isReady);
	btn.textContent = isReady ? "✅ Ready" : "Ready";
	updateReadyBadge(playerId, isReady);
}

// ── Start Game ─────────────────────────────────────────────────────────────────
function startGame() {
	if (!isOwner) return;
	const bet = document.querySelector('input[name="bet"]:checked');
	if (!bet) { showError("Please select a bet!"); return; }
	if (playerCount < 2) { showError("Need at least 2 players to start!"); return; }

	stompClient.send("/app/startGame", {}, JSON.stringify({
		lobbyId: lobbyId,
		mode: mode,
		bet: bet.value
	}));
}

// ── Notifications ──────────────────────────────────────────────────────────────
function showError(message) { showNotification(message, "error-box"); }
function showSuccess(message) { showNotification(message, "success-box"); }

function showNotification(message, className) {
	const container = document.getElementById("notification-container");
	const box = document.createElement("div");
	box.className = className;
	box.textContent = message;
	container.appendChild(box);
	setTimeout(() => {
		box.classList.add("hide");
		setTimeout(() => container.removeChild(box), 500);
	}, 4000);
}

// ── Helpers ────────────────────────────────────────────────────────────────────
function getModeLabel(m) {
	return { ttt: "Tic Tac Toe", snake: "Snake", ludo: "Ludo" }[m] || m;
}

document.getElementById("homeBtn").onclick = () => { window.location.href = "/home"; };

// ── Init ───────────────────────────────────────────────────────────────────────
connectWebSocket();
