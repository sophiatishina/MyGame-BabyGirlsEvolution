# ITI0301-2026
## BabyGirlsEvolution
### Game description:

The game is focused on developing your character. You start as the weakest character, and throughout the game, by shooting and killing opponents or bots and earning a certain number of points for each kill, you level up and strengthen your character. When playing with other players, the winner is the one who reaches the final level first.

### Keybinds:

- W, A, S, D - moving
- Mouse cursor - aiming
- Left mouse button - shooting

### How to Play:
1. Start the game and join the lobby.
2. Enter the club where you will find your enemies.
3. Engage in combat with AI enemies and other players.
4. Player who reaches the maximum level first wins.

### Installation and Starting the Game:

- Clone this repository [https://gitlab.cs.taltech.ee/krvild/iti0301-2026.git]

    Server:
    - Make sure the server directory is a module
    - Go to iti0301-2026 -> server -> src -> main -> java -> ee.taltech.examplegame.server -> ServerLauncher
    - Run this file

    Client:
    - Go to iti0301-2026 -> lwjgl3 -> src -> main -> java -> ee.taltech.examplegame.lwjgl3 -> Lwjgl3Launcher
    - Run this file


### Technologies Used:
1. java
2. LibGDX
3. Kryonet

### Features:

| Feature                 | Description                                                                                             |
|-------------------------|---------------------------------------------------------------------------------------------------------|
| Multiplayer support     | Several players per game                                                                                |
| AI enemies              | Bots attack players, can kill player and player can kill them                                           |
| Killing / Death         | A system that manages character death and enemy kills                                                   |
| Collisions              | A collision system with objects, walls, and obstacles to prevent the character from moving through them |


### Authors:
- Kristina Vilde
- Sofia Tisina
- Anastasia Salamatova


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
