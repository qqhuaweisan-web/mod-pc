# World Real Cars Overhaul

A ViceHook Lua mod for GTA 6 VODKA Continued. It discovers installed add-on vehicle models whose model names or displayed names identify real-world manufacturers, groups them by region, and provides an in-game spawn menu.

## Important scope

This first release is a **catalogue and add-on integration layer**, not a pack of newly authored 3D cars. ViceHook's documented Lua API can discover and spawn models that are already installed, but this repository does not contain licensed vehicle meshes, textures, badges, or handling data. A real BMW, Toyota, BYD, Ferrari, etc. will appear only when a compatible vehicle add-on containing that actual model is installed. The mod will not disguise a vanilla fictional GTA car as a real brand.

## Compatibility

- Target game: GTA 6 VODKA Continued 1.1.3 (not yet runtime-verified)
- Required: ViceHook 0.37.0 or newer, with ViceMenu and Lua mods enabled
- Install path: `mods/scripts/world-real-cars-overhaul/main.lua`

## Install

1. Install ViceHook 0.37.0 and enable ViceMenu.
2. Copy the `scripts/world-real-cars-overhaul` folder into the game's `mods/scripts` folder.
3. Start the game, load a save, and open ViceMenu with F4.
4. Choose **Main → Lua mods → Reload Lua mods**.
5. Open **World Real Cars**. Use **Refresh installed cars** after adding or removing vehicle add-ons.

## In-game behaviour

- Scans ViceHook's vehicle list and considers add-on models only.
- Matches model names and displayed names against a curated manufacturer catalogue.
- Groups matches by region and exposes a spawn action for each installed model.
- Reports missing assets rather than substituting an unrelated vanilla vehicle.

## Current limitations

- Actual 3D vehicle assets, manufacturer emblems, textures, sounds and handling data must come from separately installed add-on packs.
- The Lua API documents model discovery and spawning, not arbitrary replacement of the game's built-in vehicle textures or logos.
- Runtime compatibility with the exact VODKA Continued 1.1.3 installation has not yet been confirmed on a game client.

## Build

GitHub Actions checks Lua syntax and creates a distributable ZIP. The ZIP contains the Lua script and ViceHook mod manifest; it does not bundle ViceHook itself or third-party vehicle assets.
