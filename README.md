# AmethystFinder

A Fabric **client-side** mod project for **Minecraft 1.21.11**.

## Planned modules

- **Amethyst Finder** — identify amethyst geodes from chunk/world information legitimately available to the client.
- **Block Highlighter** — configurable highlighting for selected block types, for private worlds or multiplayer servers where the server owner explicitly permits it.
- **Settings** — independent module toggles and configurable display options.

The mod will not bypass server protections, anti-cheat, or server-side visibility rules. It will not reveal blocks in chunks the client has not received from the server.

## Requirements

- Java 21
- Gradle 8.14+
- Minecraft 1.21.11
- Fabric Loader 0.18.1+
- Fabric API 0.141.1+1.21.11

## Build

Run this in the repository root:

```bash
gradle build
```

The remapped mod JAR will be created in `build/libs/`.

## Current status

The repository has a working initial project structure:
- Gradle settings and build configuration
- Fabric mod metadata
- Client entrypoint
- Git ignore rules
- GitHub Actions build workflow

**Not implemented yet:** amethyst scanning, block highlighting, settings screen, and automated tests.
