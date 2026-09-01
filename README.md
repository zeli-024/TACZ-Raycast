# TaC:Z Raycast

TaC:Z Raycast replaces eligible TaCZ projectile travel with immediate raycast
hit detection on NeoForge 1.21.1. It keeps TaCZ's normal entity and block impact
handling, provides configurable tracer particles, and can leave explosive
projectiles on their original travel and fuse behavior.

## Requirements

- Minecraft 1.21.1
- NeoForge 21.1 or newer
- [TaCZ 1.1.8 for NeoForge 1.21.1](https://modrinth.com/mod/tacz-1.21.1)

## Installation

Install NeoForge and TaCZ, then place TaC:Z Raycast in the `mods` folder on both
the client and server.

The server configuration is generated as `tacz-raycast-server.toml`.

## Building from source

Install a Java 21 JDK, clone this repository, and run:

```bash
./gradlew build
```

The compiled mod will be written to `build/libs/`.

## Credits and permission

TaC:Z Raycast is based on
[[TaCZ] Tacz Bullet Improvement](https://www.curseforge.com/minecraft/mc-mods/tacz-bullet-improvement)
by [Posche](https://www.curseforge.com/members/posche/projects).

This fork is published with Posche's permission. All credit for the original
instant-raycast implementation goes to Posche.

![Conversation granting publication permission](https://cdn.modrinth.com/data/cached_images/5a3e5e6b9ab9cda8b8cce6a139e775baa18ed96a_0.webp)

## License

This project is source-available and All Rights Reserved. See [LICENSE](LICENSE).
