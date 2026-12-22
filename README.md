# AmethystFinder

Client-side Fabric mod for Minecraft Java 1.21.11.

## Features

### Amethyst Finder
- Shows only the **Amethyst Finder** HUD label in the top-left corner.
- Scans a 128×128 block area (8×8 chunks) around the player's current chunk.
- Checks Y=-64 through Y=-40 for fully-grown amethyst clusters.
- Draws a pink surface circle for each scanned chunk with at least one cluster.
- Removes a marker when its remaining detected clusters are mined.
- Hides a chunk's surface marker for the rest of the current world session after the player digs below Y=-1 in that marked chunk.
- Scans only chunks already loaded by the client. It does not request unloaded chunks.

### Block ESP
- Press **O** to open the Block ESP menu.
- Lists every registered block, sorted by registry ID, with individual ON/OFF controls.
- Select a block and enter a custom hex colour (RRGGBB or AARRGGBB).
- Settings are saved in config/amethystfinder-block-esp.properties.
- Scans client-loaded chunks incrementally and refreshes them periodically.
- Highlights are limited by render distance and a per-frame cap to avoid overwhelming the renderer.

## Installation

1. Install Fabric Loader for Minecraft 1.21.11 and Java 21.
2. Download the AmethystFinder artifact from a successful Build workflow in GitHub Actions.
3. Put the mod JAR in your Minecraft mods folder.
4. Launch Minecraft with the matching Fabric profile.

## Controls

| Key | Action |
|---|---|
| O | Open Block ESP |

## Notes

- This is a client-side helper. It only examines data for chunks that the client has already loaded.
- Use highlighting features only in single-player worlds or multiplayer servers where the server owner permits them. Do not use this mod to bypass server rules or anti-cheat.
- The project is built automatically with Java 21 and Gradle through GitHub Actions.
- CI build success confirms compilation and JAR creation; it does not replace in-game testing on Minecraft 1.21.11.

## Build locally

~~~bash
gradle build
~~~
