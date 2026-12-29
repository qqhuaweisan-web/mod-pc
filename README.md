# World Real Cars Overhaul

A ViceHook Lua mod for GTA 6 VODKA Continued. It discovers installed add-on vehicle models whose model names or displayed names contain a recognized real-world manufacturer name, groups them by region and manufacturer, and provides an in-game spawn menu.

## Important scope

This release is an **installed add-on catalogue and spawn menu**, not a pack of newly authored 3D cars. It does not contain vehicle meshes, textures, badges, sounds, or handling data. A real BMW, Toyota, BYD, Ferrari, and so on appears only if a compatible add-on with that actual vehicle is already installed. The mod does not disguise a fictional stock GTA vehicle as a real brand.

Brand detection uses whole-word matching against model and displayed names. It is a name-based catalogue, not independent verification of a model's manufacturer; third-party add-on names can be inaccurate.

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

## Current functionality (0.1.2)

- Reads the installed vehicle list through the documented `vh.vehicles()` API.
- Includes only models marked as add-ons and having a valid model key.
- Groups supported manufacturers by region, then lists installed models under each manufacturer.
- Supports manufacturer names and common aliases for Chinese, Japanese, Korean, American, British and European makes.
- Spawns through `vh.spawn_vehicle()` and tags spawned entities as owned by this mod.
- Reports when no matching add-on assets are installed; it never substitutes a stock vehicle.

## Not included yet

- New 3D vehicle assets, manufacturer emblems, textures, sounds, and handling data.
- Automatic replacement of fictional in-game logos or brand names.
- A guarantee of compatibility with the exact VODKA Continued 1.1.3 runtime. The published ViceHook compatibility notes list the game build it supports; this project still needs an in-game test on the user's exact installation.

## Build and tests

GitHub Actions checks Lua syntax, runs an offline smoke test for manufacturer grouping, whole-word matching, add-on filtering and spawn arguments, then creates a distributable ZIP. The ZIP contains this Lua mod and its package manifest; it does not bundle ViceHook or third-party vehicle assets.
