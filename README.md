# AmethystFinder

Client-side Fabric mod for Minecraft Java 1.21.11.

## Main menu

Press O to open the two-column AmethystFinder toolkit. It includes Amethyst Finder, Block ESP, Sound Finder, World Inspector, Gear Monitor, PvP Toolkit, Spectator Watch, and Help.

If Mod Menu is installed, AmethystFinder appears in its mod list and its config button opens the central menu. Windows may display a valid .jar as a compressed folder; keep the JAR itself in the mods folder and do not extract it.

## Amethyst Finder

- Shows only the Amethyst Finder HUD label in the top-left corner.
- Scans an 8×8 chunk area (128×128 blocks) around the player's current chunk.
- Checks Y=-64 through Y=-40 for fully-grown amethyst clusters.
- Draws pink surface circles for chunks containing at least one detected cluster.
- Hides a marked chunk's surface marker for the rest of the current world session after the player digs below Y=-1 in that chunk.
- Scans only chunks already loaded by the client.

## Block ESP and Sound Finder

- Block ESP searches registered block types, allows per-block toggles and colours, and scans client-loaded chunks.
- Sound Finder selects registered sound events and marks spatial sounds played to your client with short-lived cyan rings.
- Sound Finder cannot detect silent containers, muted events, sounds outside client audio range, or unloaded chunks.

## World Inspector and Gear Monitor

- World Inspector shows dimension, coordinates, chunk, facing, biome, and light levels.
- Gear Monitor shows durability for held items and armour.

## PvP Toolkit

- Read-only health, absorption, armour points, hunger, active-effect count, and attack cooldown information.
- Shows target name, health and distance only while a player is under your crosshair.
- Optional Combat HUD displays health, armour, cooldown and visible target health.
- No automatic attacks, aim assistance, macros, or combat automation.

## Spectator Watch

- Checks only spectator player entities already present in the client's tracked player list.
- Lists detected names and distances within 64 blocks.
- Cannot identify server-hidden, untracked, out-of-range, or otherwise unsent players. It does not request chunks, inspect packets, or bypass server visibility rules.
- This is a limited client-visible check, not a guarantee that no spectator is nearby.

## Installation

1. Install Fabric Loader for Minecraft 1.21.11 and Java 21.
2. Install Fabric API for Minecraft 1.21.11.
3. Optionally install Mod Menu 17.0.1 for the Mods list/config button.
4. Put the AmethystFinder JAR directly in the Minecraft mods folder. Do not extract it.
5. Launch the Fabric 1.21.11 profile and press O in a world.

## Multiplayer

Use highlighting and location features only on servers where permitted. The project does not bypass anti-cheat or server rules.

## Build

gradle build

CI additionally checks that the produced JAR is a valid archive and contains the expected mod ID and Minecraft version.
