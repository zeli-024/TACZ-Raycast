# Changelog

## 2.0b

- Rewritten for TaCZ 1.2.0
- Modes: Direct Hitscan, Ballistic Hitscan (follows bullet drop) and Off
- Bullet spread, attachments, pierce, headshots and ammo effects work as in TaCZ
- Fixed pierce hitting one more target than the gun allows
- Explosive rounds keep their normal flight by default, with a setting to make them instant
- New tracers that fly the bullet's real path from the muzzle; suppressors hide them, flash hiders dim them
- Tracer color, opacity and length settings
- LambDynamicLights muzzle flash where each shot leaves the gun
- Lag compensation for players and mobs
- Compatible with TaCZ Tweaks
- Settings in the mod list's config screen, applied without restarting
- 1.0.0 settings are carried over
- Optional diagnostic logging, per channel

## 1.0.0

- Ported the instant-hit raycast system to NeoForge 1.21.1.
- Fixed the NeoForge configuration implementation.
- Prevented raycasting when a bullet has no usable starting velocity.
- Added a safe fallback when TaCZ has not initialized the bullet start position.
- Preserved TaCZ entity and block impact handling for addon compatibility.
- Added optional damage scaling for raycast bullets.
- Allowed explosive projectiles to retain normal travel and fuse behavior.
- Added configurable client-side tracer particles.
