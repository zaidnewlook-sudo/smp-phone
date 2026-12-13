# SMP Phone (Fabric 1.21.11)

An original phone mod: craft a phone, right-click it, and use the apps.

## Apps
- **Home**: clock, date, your balance, your coordinates, players online
- **Notes**: five lines of notes that are saved on the server
- **Messages**: text any player who has joined the world, online or offline
- **Pay**: send money to other players (everyone starts with $100)

Recipe: iron ingots around the edge and bottom, a glass pane at the top middle, redstone in the center.
It is also in the creative Tools tab.

Data is saved in `smpphone.json` inside the world folder.

## Build it
1. Install Java 21 (JDK).
2. Open a terminal in this folder.
3. Run `./gradlew build` (Windows: `gradlew.bat build`).
4. Your mod is `build/libs/smp-phone-1.0.0.jar` (not the `-sources` one).

## Install
Put the jar and Fabric API (for 1.21.11) in the `mods` folder. For a server, install it on the server **and** on every player's client.

## If the build complains
- A version not found: open https://fabricmc.net/develop/ , pick 1.21.11, and copy the numbers into `gradle.properties`.
- A compile error: Minecraft changes method names between versions, so send the error to Claude and it can be fixed quickly.
