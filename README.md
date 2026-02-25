# 🎮 GameX-2 — The Ultimate Multiplayer Gaming Platform

> **GameX-2** is a real-time multiplayer gaming platform where players can challenge each other in classic games, bet coins, and compete against friends — all in one sleek, dark-themed web app.

---

## 📸 Screenshots

### 🔐 Login Page
![Login](screenshots/login.png)

### 🏠 Home Dashboard
![Home](screenshots/home.png)

### 🎲 Games & Community
![Games](screenshots/games.png)

### 🟢 Lobby — Waiting for Players
![Waiting Room](screenshots/waiting.png)

### 👥 Lobby — Player Joined
![Player Joined](screenshots/lobby.png)

### 🐍 Snake Game — Live Match
![Snake Game](screenshots/snake.png)

### 🏆 You Win!
![You Win](screenshots/win.png)

### 💀 You Lose!
![You Lose](screenshots/lose.png)

---

## ✨ Features

- 🔐 **Player Authentication** — Secure login & registration with unique player names and passwords
- 🎲 **Multiple Games** — Tic Tac Toe, Indian Ludo, Snake (more coming soon!)
- ⚡ **Real-Time Multiplayer** — Live gameplay powered by WebSockets (STOMP protocol)
- 📨 **Player Invite System** — See who's online and send/receive game invites in real time
- 🪙 **Coin Betting System** — Choose your bet (Free / 10 / 20 / 50 / 100 coins) before each match
- 🏆 **Win & Lose Rewards** — Coins are added on victory and deducted on defeat
- 👥 **Online Players Panel** — Live list of currently online players with Invite & Kick options
- 💬 **Community Discussions** — Built-in discussion board for the GameX community
- 👤 **Player Profile** — Track your coins, stats, and game history
- 🚀 **Game Lobby System** — Host or join a lobby, set bets, and start when both players are ready

---

## 🛠️ Tech Stack

### Backend
| Technology | Purpose |
|------------|---------|
| Java | Core programming language |
| Spring Boot | REST API & application framework |
| WebSocket + STOMP | Real-time bidirectional communication |
| MySQL | Persistent data storage (players, coins, game history) |
| Spring Security / Session | Player authentication & session management |

### Frontend
| Technology | Purpose |
|------------|---------|
| HTML5 | Page structure |
| CSS3 | Styling & dark theme UI |
| JavaScript (Vanilla) | Game logic, DOM manipulation, WebSocket client |

---

## 🎮 Games Available

| Game | Status | Mode |
|------|--------|------|
| 🟥 Tic Tac Toe | ✅ Available | 1v1 Multiplayer |
| 🎲 Indian Ludo | ✅ Available | Multiplayer |
| 🐍 Snake | ✅ Available | 1v1 Multiplayer |
| ❓ Coming Soon | 🔜 In Progress | — |

---

## 🗂️ Project Structure

```
GameX-2/
├── src/
│   ├── main/
│   │   ├── java/com/rahul/gamex/
│   │   │   ├── GameX2Application.java          # Spring Boot entry point
│   │   │   │
│   │   │   ├── config/
│   │   │   │   ├── WebSocketConfig.java         # WebSocket & STOMP configuration
│   │   │   │   └── WebSocketEventListener.java  # Connect/disconnect event handling
│   │   │   │
│   │   │   ├── controller/
│   │   │   │   ├── AuthController.java          # Login & registration endpoints
│   │   │   │   ├── HomeController.java          # Home page routing
│   │   │   │   ├── LobbyController.java         # Lobby WebSocket controller
│   │   │   │   └── SnakeController.java         # Snake game WebSocket controller
│   │   │   │
│   │   │   ├── dto/                             # Data Transfer Objects
│   │   │   │
│   │   │   ├── entity/
│   │   │   │   └── Player.java                  # Player JPA entity (MySQL)
│   │   │   │
│   │   │   ├── game/
│   │   │   │   ├── Game.java                    # Base game class
│   │   │   │   ├── SnakeGame.java               # Snake game logic
│   │   │   │   └── TicTacToeGame.java           # Tic Tac Toe game logic
│   │   │   │
│   │   │   ├── manager/
│   │   │   │   ├── LobbyManager.java            # Lobby state management
│   │   │   │   ├── LudoManager.java             # Ludo game manager
│   │   │   │   ├── SnakeManager.java            # Snake game manager
│   │   │   │   └── TicTacToeManager.java        # Tic Tac Toe manager
│   │   │   │
│   │   │   ├── model/
│   │   │   │   └── PlayerInfo.java              # Player session/runtime model
│   │   │   │
│   │   │   ├── repository/
│   │   │   │   └── PlayerRepository.java        # JPA repository for Player
│   │   │   │
│   │   │   ├── service/
│   │   │   │   └── PlayerService.java           # Player business logic
│   │   │   │
│   │   │   └── util/
│   │   │       └── Json.java                    # JSON utility helper
│   │   │
│   │   └── resources/
│   │       ├── static/
│   │       │   ├── css/
│   │       │   │   ├── auth.css                 # Login/Register styles
│   │       │   │   ├── home.css                 # Home page styles
│   │       │   │   ├── lobbystyle.css           # Lobby styles
│   │       │   │   └── snake.css                # Snake game styles
│   │       │   └── js/
│   │       │       ├── lobbyscript.js           # Lobby WebSocket & UI logic
│   │       │       └── snake.js                 # Snake game logic
│   │       ├── templates/
│   │       │   ├── login.html                   # Login page
│   │       │   ├── register.html                # Registration page
│   │       │   ├── home.html                    # Home dashboard
│   │       │   ├── lobby.html                   # Game lobby
│   │       │   └── snake.html                   # Snake game page
│   │       └── application.properties           # DB & server configuration
│   │
│   └── test/java/                               # Unit tests
│
├── pom.xml                                      # Maven dependencies
└── mvnw / mvnw.cmd                              # Maven wrapper
```

---

## ⚙️ Getting Started

### Prerequisites
- Java 17+
- Maven
- MySQL Server
- A modern web browser

### 1. Clone the Repository
```bash
git clone https://github.com/your-username/GameX-2.git
cd GameX-2
```

### 2. Configure the Database
Create a MySQL database and update `application.properties`:
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/gamex2
spring.datasource.username=your_username
spring.datasource.password=your_password
spring.jpa.hibernate.ddl-auto=update
```

### 3. Run the Backend
```bash
cd backend
mvn spring-boot:run
```

### 4. Open the Frontend
Open `frontend/index.html` in your browser, or serve it using a local server:
```bash
# Using Python
python -m http.server 5500
```

### 5. Play!
- Register a new account or log in
- Head to **Games** and pick a game
- Invite an online player and start a match 🎮

---

## 🪙 Coin System

| Event | Coins |
|-------|-------|
| Win a match | + Bet amount |
| Lose a match | - Bet amount |
| Free match | No change |

---

## 🔮 Upcoming Features

- [ ] More games (Chess, Carrom, etc.)
- [ ] Global Leaderboard
- [ ] Friend List
- [ ] In-game Chat
- [ ] Mobile-responsive UI

---

## 🤝 Contributing

Contributions are welcome! Feel free to open an issue or submit a pull request.

1. Fork the repository
2. Create your feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

---

## 📄 License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.

---

## 👨‍💻 Author

**RahulRajput** — GameX-2 Developer

> *"Level up your game. Challenge the world."* 🎮
