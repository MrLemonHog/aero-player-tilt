# Changelog
## 0.3.4

### Fixed
- Fixed compatibility with Sable 2.0.7
- Fixed the hitbox and the shadow being offset while sneaking on a tilted sublevel([Issue #8](https://github.com/MrLemonHog/aero-player-tilt/issues/8))
- Fixed sneaking not holding the player on the edge of a sublevel([Issue #9](https://github.com/MrLemonHog/aero-player-tilt/issues/9))
- Fixed the player briefly losing the sublevel in singleplayer
- Fixed the false outdated config warning

## 0.3.3

### Changed
- The mod no longer kicks you from servers without it, tilt just turns off there([Issue #5](https://github.com/MrLemonHog/aero-player-tilt/issues/5))

### Fixed
- Fixed ghost blocks when placing a block while standing on its edge([Issue #6](https://github.com/MrLemonHog/aero-player-tilt/issues/6))
- Fixed the player shadow being offset while tilted with shaders([Issue #7](https://github.com/MrLemonHog/aero-player-tilt/issues/7))

## 0.3.2

### Added
- Boats now tilt too
- Riding a tilted boat or mob tilts you with it

### Changed
- Less server load from mobs and items
- Less lag when several sublevels are nearby

### Compatibility
- added Better Climbing([Issue #4](https://github.com/MrLemonHog/aero-player-tilt/issues/4))

### Fixed
- Fixed ridden mobs (pig, horse) not moving on sublevels
- Fixed the player disappearing from the inventory screen while tilted on a sub-level. The player there is now always drawn upright

## 0.3.1

### Changed
- Smoother tilt and camera, the sharpest jerks are about 4 times softer than in 0.3.0
- No more camera jolts on spinning sub-levels

### Fixed
- Fixed being launched after magnetic boots let go of a broken or removed sub-level
- Fixed breathing underwater while tilted with the head under water
- Fixed the head going into world blocks while tilted
- Fixed slider values

## 0.3.0

### Added
- Added a public API for other mods, with [documentation](https://github.com/MrLemonHog/aero-player-tilt/blob/main/docs/API.md).
- Added the `aero_player_tilt:upright` entity type tag. Mobs and items in it are never tilted, so a data pack can turn the tilt off for them without any code.
- Added `mobList` and `itemList` to the server config. They work as a blacklist or a whitelist and take ids, tags or a whole mod (`modid:*`)

### Fixed
- Fixed the player going through world blocks with magnetic boots.
- Fixed a jerk when crossing an edge with magnetic boots while sneaking.
- Fixed the camera flipping when looking straight up or down with Real Camera([Issue #1](https://github.com/MrLemonHog/aero-player-tilt/issues/1)).
- Fixed the wrong camera position with Real Camera.

### Note for mod developers
- The API covers reading the tilt and the tilted hitbox, tilt sources, tilt settings, magnetic boots, gravity, mob tilt, events and control from the server. Everything is described in the [documentation](https://github.com/MrLemonHog/aero-player-tilt/blob/main/docs/API.md).

## 0.2.5

### Changed
- less server load from mobs on dedicated servers

### Fixed
- fixed keys set in the mod settings resetting after a game restart

## 0.2.4

### Changed
- slightly optimized the tilt of mobs and items on sublevels

### Fixed
- fixed sounds coming from the wrong side while the camera is tilted
- fixed no footstep sounds when walking up or down walls with magnetic boots, and too few on slopes with sticky tilt

## 0.2.3

### Added
- Ledge height setting for magnetic boots: how high a ledge you can still jump down from

### Changed
- smoother magnetic boots turns over edges and corners
- magnetic boots no longer hop at edges
- losing grip with magnetic boots no longer flings you away
- a stray jump press at a corner no longer makes magnetic boots let go

### Fixed
- fixed magnetic boots jitter on narrow sublevels
- fixed magnetic boots getting stuck leaning on steps
- fixed the camera snapping
- fixed shaking at the max tilt angle on spinning sublevels
- fixed the camera and player model shaking on fast-spinning sublevels

## 0.2.2

### Compatibility
- added Pehkui and Create: Pocket Sized compat: rays, sticky tilt, magnetic boots and the player model now follow the player size

### Fixed
- fixed crash with Create: Pocket Sized 0.20.0
- fixed fps dropping near shrunk sub-levels
- fixed sneaking getting stuck between blocks on scaled sub-levels
- fixed sliding off a sub-level while sneaking with magnetic boots or sticky tilt

## 0.2.1

### Compatibility
- added Physics Mod Pro compat

### Fixed
- fixed camera spinning on jump after walking corners with magnetic boots
- fixed sticky tilt staying active after lowering max tilt back to 37° or below

## 0.2.0

### Added
- Magnetic boots [Beta]: any face becomes your floor, walls and ceilings included. Jump again in the air to let go.
- Sticky tilt: stops you sliding off a tilted deck.
- Rotate Camera: turn it off to keep the camera level while your body still tilts.
- Server config: `allowMagneticBoots` and `allowStickyTilt` turn these features off for every player.

### Changed
- Max Tilt Threshold gains an infinity stop.
- Settings under a switch that is off are now hidden.
- Settings turned off by the server are locked in the menu.
- The "World rules" settings tab is now called "Experimental".
- Config file comments have been rewritten.

## 0.1.3

### Fixed
- Fixed the mod refusing to launch alongside Create: Pipes'n Physics.
- Fixed a tilted body being drawn unlit or in the wrong colour next to Contraption Lights and LambDynamicLights.
- Fixed dropped items and other entities on a tilted deck being drawn pitch black.

## 0.1.2

### Added
- A tilt limit setting has been added to the server configuration. `enforceMaxTilt` holds every player to the server's `maxTilt`.

### Changed
- The Max Tilt Threshold slider now shows what the value means in degrees.

## 0.1.1

### Added settings
"Turn with the sub-level" keeps your heading relative to the deck instead of the world.
"Carry momentum with the sub-level" makes walking on a fast-spinning one work normally again

### Changed
- A gravity setting has been added to the server configuration
- Some descriptions of settings in the menu have been updated
- Minor mod metadata updates.

### Fixed
- Fixed the lean picking up a spinning sub-level's rotation, which skewed and juddered the view
- Fixed a sub-level letting go of you between strides, so a turning deck slid out from under you
- Fixed a player on a seat being drawn floating off it in third person and for other players
