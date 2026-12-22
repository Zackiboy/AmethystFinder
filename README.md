# AmethystFinder

Client-side Fabric mod for Minecraft Java 1.21.11.

## Main menu

Press **O** to open the AmethystFinder main menu. It links to Amethyst Finder settings, Block ESP, Sound Finder, World Inspector, Gear Durability Monitor, and the in-game help page.

If **Mod Menu** is installed, AmethystFinder also appears in its mod list and its config button opens the central menu. Fabric Loader itself does not provide a built-in mods list. For Minecraft 1.21.11, use a matching Mod Menu release (17.0.1).

**Windows note:** Windows may display a valid .jar as a "Compressed (zipped) Folder" because JAR files use ZIP archive technology. Keep the .jar itself in the mods folder; do not extract it. Confirm the full filename ends with .jar.

## Amethyst Finder

- Shows only the **Amethyst Finder** HUD label in the top-left corner.
- Scans an 8×8 chunk area (128×128 blocks) around the player's current chunk.
- Checks Y=-64 through Y=-40 for fully-grown amethyst clusters.
- Draws pink surface circles for chunks containing at least one detected cluster.
- Removes markers when the remaining detected clusters are mined.
- Hides a chunk's surface marker for the rest of the current world session after the player digs below Y=-1 in that marked chunk.
- Scans only chunks already loaded by the client. It does not request unloaded chunks.
- The menu can pause scanning and hide surface circles separately.

## Block ESP

- Search and browse registered block types.
- Toggle each block independently.
- Set a custom outline colour using RRGGBB or AARRGGBB hex.
- Settings are saved in config/amethystfinder-block-esp.properties.
- Scans client-loaded chunks incrementally and refreshes them periodically.
- Highlights are limited by render distance and a per-frame cap.

## Sound Finder

- Lists sound events registered with the running game, including sounds added by installed mods.
- Search the sound IDs and switch each sound ON/OFF.
- Presets: **Notes**, **Containers**, **Interactables**, **All**, and **None**.
- Recommended defaults include note blocks, chests, ender chests, barrels, shulker boxes, doors, trapdoors, fence gates, levers, buttons, pressure plates, lecterns, dispensers, droppers, hoppers, crafters, and bells.
- When a selected spatial sound is played to your client, a short-lived cyan ring marks its chunk at the surface when that chunk is already loaded. The Sound Finder page lists the sound's block position and chunk coordinates.
- Recent sound markers expire after 12 seconds.

**Important limitation:** Sound Finder only sees spatial sound events that Minecraft actually plays on your client. It cannot detect silent containers, muted events, sounds outside your audible range, or anything in unloaded chunks. It does not inspect network packets or server-side data.

## World Inspector

- Displays live coordinates, block position, chunk coordinates, dimension, biome, facing direction, and block/sky light levels.
- Read-only; does not alter the world.

## Gear Durability Monitor

- Shows the durability and remaining percentage of the main hand, off hand, and all four armour slots.
- Highlights items at 15% durability or lower in red.
- Read-only; does not change or repair items.

## Installation

1. Install Fabric Loader for Minecraft 1.21.11 and Java 21.
2. Install Fabric API for Minecraft 1.21.11.
3. Optionally install Mod Menu 17.0.1 for the Mods list and config button.
4. Put AmethystFinder-1.21.11.jar directly into the Minecraft mods folder. Do not extract it.
5. Launch Minecraft with the matching Fabric 1.21.11 profile.

## Controls

| Key | Action |
|---|---|
| O | Open the AmethystFinder main menu |

## Multiplayer

Use highlighting and sound-location features only on single-player worlds or multiplayer servers where the server owner permits them. This project does not bypass anti-cheat or server rules.

## Build and verification

CI uses Java 21 and Gradle. A successful CI run confirms compilation and JAR creation, but does not replace in-game testing on Minecraft 1.21.11.

~~~bash
gradle build
~~~
