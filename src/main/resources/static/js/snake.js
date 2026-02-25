let stompClient = null;
let myScore     = 0;
let oppScore    = 0;
let gameRunning = false;
let animFrameId = null;

const COLS = 30, ROWS = 25, CELL = 20;

const canvas = document.getElementById("game");
const ctx    = canvas.getContext("2d");

// ── Snake state
let snake   = [];
let dir     = { x: 1, y: 0 };
let nextDir = { x: 1, y: 0 };
let food    = { x: 10, y: 10 };

// ── Survivor / lobby state ────────────────────────────────────────────────────
let survivorMode  = false;
let waitingForEnd = false;
let targetScore   = -1;

// ── lobbyId is injected by Thymeleaf in snake.html ───────────────────────────
let returnLobbyId = lobbyId || sessionStorage.getItem("lobbyId") || localStorage.getItem("lobbyId") || "";
console.log("Snake page loaded. returnLobbyId:", returnLobbyId);

// ── Connect WebSocket ─────────────────────────────────────────────────────────
function connectWebSocket() {
    const socket = new SockJS('/lobby');
    stompClient  = Stomp.over(socket);
    stompClient.debug = null;

    stompClient.connect({}, () => {
        console.log("✅ Snake WS connected");

        stompClient.subscribe('/queue/' + playerId, (msg) => {
            handleMessage(JSON.parse(msg.body));
        });

        stompClient.send("/app/snake/join", {}, JSON.stringify({
            gameId:   gameId,
            playerId: playerId
        }));

        initSnakeOverlays();
    });
}

// ── Handle Messages ───────────────────────────────────────────────────────────
function handleMessage(data) {
    switch (data.type) {

        case "gameJoined":
            console.log("Joined game:", data.gameId);
            break;

        case "countdown":
            const cd = document.getElementById("countdown");
            cd.textContent = data.value;
            cd.style.color = "#ffd200";
            break;

        case "gameStart":
            document.getElementById("countdown").textContent = "GO!";
            setTimeout(() => {
                document.getElementById("countdown").textContent = "";
            }, 600);
            startGame();
            break;

        case "scoreUpdate":
            oppScore = data.score;
            document.getElementById("opponentScore").textContent = oppScore;
            break;

        case "gameOver":
            showGameOver(data);
            break;

        case "keepPlaying":
            targetScore  = data.targetScore;
            survivorMode = true;
            document.getElementById("bannerTarget").textContent = targetScore;
            document.getElementById("keepPlayingBanner").style.display = "block";
            break;

        case "waitForSurvivor":
            waitingForEnd = true;
            stopGame();
            document.getElementById("waitingTargetScore").textContent = data.targetScore;
            document.getElementById("waitingOverlay").classList.add("visible");
            break;

        case "error":
            console.error("Error:", data.message);
            break;
    }
}

// ── Game Init ─────────────────────────────────────────────────────────────────
function startGame() {
    gameRunning = true;
    snake = [
        { x: 15, y: 12 },
        { x: 14, y: 12 },
        { x: 13, y: 12 }
    ];
    dir     = { x: 1, y: 0 };
    nextDir = { x: 1, y: 0 };
    myScore = 0;
    document.getElementById("myScore").textContent = 0;
    spawnFood();
    lastTime = 0;
    gameLoop();
}

function stopGame() {
    gameRunning = false;
    if (animFrameId) {
        cancelAnimationFrame(animFrameId);
        animFrameId = null;
    }
}

// ── Game Loop ─────────────────────────────────────────────────────────────────
let lastTime = 0;
const SPEED  = 150;

function gameLoop(timestamp = 0) {
    if (!gameRunning) return;
    animFrameId = requestAnimationFrame(gameLoop);
    if (timestamp - lastTime < SPEED) return;
    lastTime = timestamp;
    update();
    draw();
}

function update() {
    dir = { ...nextDir };

    const newX = snake[0].x + dir.x;
    const newY = snake[0].y + dir.y;

    // Wall collision — die
    if (newX < 0 || newX >= COLS || newY < 0 || newY >= ROWS) {
        die();
        return;
    }

    const head = { x: newX, y: newY };

    // Self collision
    if (snake.some(s => s.x === head.x && s.y === head.y)) {
        die();
        return;
    }

    snake.unshift(head);

    if (head.x === food.x && head.y === food.y) {
        myScore++;
        document.getElementById("myScore").textContent = myScore;

        stompClient.send("/app/snake/score", {}, JSON.stringify({
            gameId:   gameId,
            playerId: playerId,
            score:    myScore
        }));

        spawnFood();
    } else {
        snake.pop();
    }
}

function draw() {
    ctx.fillStyle = "#0a8f2a";
    ctx.fillRect(0, 0, canvas.width, canvas.height);

    ctx.fillStyle = "#ff4444";
    ctx.beginPath();
    ctx.arc(food.x * CELL + CELL / 2, food.y * CELL + CELL / 2, CELL / 2 - 2, 0, Math.PI * 2);
    ctx.fill();

    snake.forEach((seg, i) => {
        ctx.fillStyle = i === 0 ? "#ffffff" : "#44ee44";
        ctx.fillRect(seg.x * CELL + 1, seg.y * CELL + 1, CELL - 2, CELL - 2);
    });
}

function spawnFood() {
    do {
        food = {
            x: Math.floor(Math.random() * COLS),
            y: Math.floor(Math.random() * ROWS)
        };
    } while (snake.some(s => s.x === food.x && s.y === food.y));
}

// ── Death ─────────────────────────────────────────────────────────────────────
function die() {
    stopGame();

    if (survivorMode) {
        survivorMode = false;
        stompClient.send("/app/snake/survivorDead", {}, JSON.stringify({
            gameId:   gameId,
            playerId: playerId
        }));
    } else {
        stompClient.send("/app/snake/dead", {}, JSON.stringify({
            gameId:   gameId,
            playerId: playerId
        }));
    }
}

// ── Game Over Screen ──────────────────────────────────────────────────────────
function showGameOver(data) {
    stopGame();

    const keepBanner  = document.getElementById("keepPlayingBanner");
    const waitOverlay = document.getElementById("waitingOverlay");
    if (keepBanner)  keepBanner.style.display = "none";
    if (waitOverlay) waitOverlay.classList.remove("visible");

    document.getElementById("goTitle").textContent =
        data.winnerId === playerId ? "🏆 You Win!" : "💀 You Lose!";

    document.getElementById("goResult").textContent = `Winner: ${data.winner}`;

    document.getElementById("goScores").textContent =
        `Scores — ${data.winner}: ${data.winnerScore}  |  ${data.deadPlayer}: ${data.loserScore}`;

    if (data.bet > 0) {
        const won = data.winnerId === playerId;
        document.getElementById("goCoins").textContent =
            won ? `+${data.bet} 🪙 coins added!` : `-${data.bet} 🪙 coins deducted`;
        document.getElementById("goCoins").style.color = won ? "#43e97b" : "#f44336";
    } else {
        document.getElementById("goCoins").textContent = "Free game — no coins wagered";
        document.getElementById("goCoins").style.color = "#aaa";
    }

    if (data.lobbyId && data.lobbyId !== "") {
        returnLobbyId = data.lobbyId;
        sessionStorage.setItem("lobbyId", data.lobbyId);
        localStorage.setItem("lobbyId",   data.lobbyId);
    }

    console.log("Game over. returnLobbyId:", returnLobbyId);

    const returnBtn = document.getElementById("returnLobbyBtn");
    const homeBtn   = document.getElementById("homeBtn2");

    if (returnLobbyId && returnLobbyId !== "") {
        returnBtn.style.display = "inline-block";
        homeBtn.style.display   = "inline-block";
    } else {
        returnBtn.style.display = "none";
        homeBtn.style.display   = "inline-block";
    }

    document.getElementById("gameOverOverlay").classList.add("visible");

    survivorMode  = false;
    waitingForEnd = false;
}

// ── Return to Lobby ───────────────────────────────────────────────────────────
function returnToLobby() {
    const lid = returnLobbyId
             || sessionStorage.getItem("lobbyId")
             || localStorage.getItem("lobbyId")
             || "";

    if (!lid) {
        window.location.href = "/home/lobby?mode=snake";
    } else {
        window.location.href = `/home/lobby?mode=snake&lobbyId=${lid}`;
    }
}

// ── Inject Overlays into DOM ──────────────────────────────────────────────────
function initSnakeOverlays() {
    if (document.getElementById("gameOverOverlay")) return;

    document.body.insertAdjacentHTML("beforeend", `
        <div id="gameOverOverlay">
            <div id="gameOverBox">
                <h2 id="goTitle">Game Over</h2>
                <p id="goResult"></p>
                <p class="score-line" id="goScores"></p>
                <p class="coin-result" id="goCoins"></p>
                <button class="go-btn" id="returnLobbyBtn" onclick="returnToLobby()">🔙 Return to Lobby</button>
                <button class="go-btn" id="homeBtn2" onclick="window.location.href='/home'">🏠 Home</button>
            </div>
        </div>

        <div id="keepPlayingBanner">
            🎯 Opponent died! Beat their score of <span id="bannerTarget">0</span> to WIN!
        </div>

        <div id="waitingOverlay">
            <h2>💀 You died!</h2>
            <p>But your score was higher — your opponent must beat:</p>
            <div id="waitingTargetScore">0</div>
            <p>If they don't beat it, <strong>you win!</strong></p>
        </div>
    `);
}

// ── Controls ──────────────────────────────────────────────────────────────────
document.addEventListener("keydown", (e) => {
    if (!gameRunning) return;
    switch (e.key) {
        case "ArrowUp":    if (dir.y !== 1)  nextDir = { x:  0, y: -1 }; break;
        case "ArrowDown":  if (dir.y !== -1) nextDir = { x:  0, y:  1 }; break;
        case "ArrowLeft":  if (dir.x !== 1)  nextDir = { x: -1, y:  0 }; break;
        case "ArrowRight": if (dir.x !== -1) nextDir = { x:  1, y:  0 }; break;
        case "w": case "W": if (dir.y !== 1)  nextDir = { x:  0, y: -1 }; break;
        case "s": case "S": if (dir.y !== -1) nextDir = { x:  0, y:  1 }; break;
        case "a": case "A": if (dir.x !== 1)  nextDir = { x: -1, y:  0 }; break;
        case "d": case "D": if (dir.x !== -1) nextDir = { x:  1, y:  0 }; break;
    }
});

// ── Start ─────────────────────────────────────────────────────────────────────
connectWebSocket();