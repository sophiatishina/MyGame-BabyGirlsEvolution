# ITI0301-2026

## BabyGirlsEvolution

### Game description:

The game is focused on developing your character. You start as the weakest character, and throughout the game, by shooting and killing opponents or bots and earning a certain number of points for each kill, you level up and strengthen your character. When playing with other players, the winner is the one who reaches the final level first.

The game now includes a title screen, lobby, mode selection, room-based progression, inventory, store system, chat, pause menu, settings overlay and updated HUD. The player starts in the street area, can move to the garderobe and then to the main hall, where enemies become the main challenge. During the game, the player can buy items in the lobby store, keep them in the inventory and use them in gameplay.

### Keybinds:

- W, A, S, D - moving
- Mouse cursor - aiming
- Left mouse button - shooting
- Enter - open/send chat
- Esc - pause game / close overlays
- Left mouse button on inventory slot - use item

### How to Play:

1. Start the game and join the lobby.
2. Open the store if needed and buy items for your inventory.
3. Choose a game mode:
   - WITH BOTS
   - MULTY
4. Enter the club and move through the rooms:
   - Street
   - Garderobe
   - Main Hall
5. Engage in combat with AI enemies and other players.
6. Use inventory items during the game when needed.
7. Player who reaches the maximum level first wins.

### Installation and Starting the Game:

- Clone this repository [https://gitlab.cs.taltech.ee/krvild/iti0301-2026.git]
- Make sure you are using Java 21 / JDK 21

    Server:
    - Make sure the server directory is a module
    - Go to iti0301-2026 -> server -> src -> main -> java -> ee.taltech.examplegame.server -> ServerLauncher
    - Run this file

    Client:
    - Go to iti0301-2026 -> lwjgl3 -> src -> main -> java -> ee.taltech.examplegame.lwjgl3 -> Lwjgl3Launcher
    - Run this file

### Technologies Used:
1. Java 21
2. LibGDX
3. Kryonet
4. LWJGL3
5. Gson
6. Lombok

### Features:

| Feature | Description |
|---------|-------------|
| Multiplayer support | Several players per game |
| AI enemies | Bots attack players, can kill player and player can kill them |
| Killing / Death | A system that manages character death, enemy kills and win / lose states |
| Collisions | A collision system with objects, walls, room geometry and obstacles to prevent the character from moving through them |
| Room system | The player moves between Street, Garderobe and Main Hall through door triggers |
| Character evolution | The player evolves visually and gains speed after reaching score thresholds |
| Lobby system | Separate lobby screen with play flow before entering the match |
| Mode selection | Support for WITH BOTS mode and shared multiplayer mode |
| Store | The lobby includes a shop where the player can buy items |
| Inventory | The player has an inventory with up to 4 item slots visible in lobby and in game |
| Usable items | Items such as Vodka, Vitamins and Gun can be used from the inventory during gameplay |
| HUD | The game shows HP, score, enemies left and current room status |
| Pause / Settings | Pause menu and settings overlay with music, SFX and master volume sliders |
| Chat | In-game room chat between players and enemy bot replies / taunts |
| Bot chat integration | If configured, the server can generate enemy chat replies using the OpenAI API |

### Authors:
- Kristina Vilde
- Sofia Tisina
- Anastassia Salamatova

### Connecting the Client to TalTech Server:
The game can be run either locally or via the TalTech server. The server is containerized using Docker. A GitLab CI/CD pipeline automatically builds and deploys new versions of the server when changes are pushed to the main branch. The server runs in a Docker container and listens on ports 8080 (TCP) and 8081 (UDP).

How to run the game:
1. Run locally:

   Set the server IP to localhost in Constants:
   - SERVER_IP = "localhost";

   Then run both:
   - server module
   - client module

2. Run locally using Docker:

   Install Docker on your machine (if not installed)

   Make sure Docker is running

   Set the server IP to localhost in Constants:
   - SERVER_IP = "localhost"

   Open a terminal in the root folder of the project and run:
   - docker compose up -d

   After that, run the client - it will connect to the server running in Docker.

3. Run via TalTech server

   Set the server IP in Constants:
   - SERVER_IP = "193.40.157.245"

   Then run only the client - it will connect to the remote server.

### Additional Notes:

- Inventory size is limited to 4 items.
- Current store / inventory items in the project are Vodka, Knife, Gun and Vitamins.
- Info overlay with controls is available from the UI.
- Enemy chat works with fallback taunts even without API configuration.
- To enable AI-generated enemy replies on the server, set `OPENAI_API_KEY`.
