# Changelog

## 1.0.0

- Ported the instant-hit raycast system to NeoForge 1.21.1.
- Fixed the NeoForge configuration implementation.
- Prevented raycasting when a bullet has no usable starting velocity.
- Added a safe fallback when TaCZ has not initialized the bullet start position.
- Preserved TaCZ entity and block impact handling for addon compatibility.
- Added optional damage scaling for raycast bullets.
- Allowed explosive projectiles to retain normal travel and fuse behavior.
- Added configurable client-side tracer particles.
