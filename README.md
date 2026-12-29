# World Real Cars Overhaul

A ViceHook Lua mod for GTA 6 VODKA Continued. It discovers installed add-on vehicle models whose model names or displayed names contain a recognized real-world manufacturer name, groups them by region, and provides an in-game spawn menu.

## Important scope

This release is an **installed add-on catalogue and spawn menu**, not a pack of newly authored 3D cars. It does not contain vehicle meshes, textures, badges, sounds, or handling data. A real BMW, Toyota, BYD, Ferrari, and so on appears only if a compatible add-on with that actual vehicle is already installed. The mod does not disguise a fictional stock GTA vehicle as a real brand.

Brand detection uses whole-word matching against the model and displayed names to reduce accidental matches. It is still a name-based catalogue, not an independent verification of the vehicle's manufacturer.

## Compatibility

- Target game: GTA 6 VODKA Continued 1.1.3 (**not yet runtime-verified**).
- Required: ViceHook 0.37.0 or newer, with Lua mods enabled.
- Install path: `mods/scripts/world-real-cars-overhaul/main.lua`.

## Install

1. Install ViceHook 0.37.0 and enable a Lua mod runner (ViceMenu or ViceLua).
2. Copy `scripts/world-real-cars-overhaul` from the package into the game's `mods/scripts` folder.
3. Start the game and load a save.
4. If using ViceMenu, open it with F4 and choose **Main → Lua mods → Reload Lua mods**.
5. Open **World Real Cars**. Choose **Refresh installed cars** after changing your add-on vehicle collection.

## Current functionality

- Reads the installed vehicle list through the documented `vh.vehicles()` API.
- Includes only models marked as add-ons and having a valid model key.
- Groups name matches by region and provides one spawn action per matching installed model.
- Spawns through `vh.spawn_vehicle()` and tags spawned entities as owned by this mod.
- Reports when no matching add-on assets are installed; it never substitutes a stock vehicle.

## Not included yet

- New 3D vehicle assets, manufacturer emblems, textures, sounds, and handling data.
- Automatic replacement of fictional in-game logos or brand names.
- A guarantee of compatibility with the exact VODKA Continued 1.1.3 runtime. The published ViceHook compatibility notes list the game build it supports; this project still needs an in-game test on the user's exact installation.

## Build and tests

GitHub Actions checks Lua syntax, runs a stand-in test for menu discovery and spawning, and creates a distributable ZIP. The ZIP contains this Lua mod and its package manifest; it does not bundle ViceHook or third-party vehicle assets.
