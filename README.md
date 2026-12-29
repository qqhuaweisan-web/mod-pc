# World Real Cars Overhaul

A ViceHook Lua mod for GTA 6 VODKA Continued. It discovers installed add-on vehicle models whose model names or displayed names contain a recognized real-world manufacturer name, groups them by region and manufacturer, and provides an in-game spawn menu.

## Important scope

This release is an **installed add-on catalogue and spawn menu**, not a pack of newly authored 3D cars. It does not contain vehicle meshes, textures, badges, sounds, or handling data. A real BMW, Toyota, BYD, Ferrari, and so on appears only if a compatible add-on with that actual vehicle is already installed. The mod does not disguise a fictional stock GTA vehicle as a real brand.

Brand detection uses whole-word matching against model and displayed names. It is a name-based catalogue, not independent verification of a model's manufacturer; third-party add-on names can be inaccurate. Uppercase accented forms used by supported aliases (such as ŠKODA and CITROËN) are normalized. ViceHook's `addon` flag also depends on whether it recognizes the current game build: after a game update, new stock models can temporarily be marked as add-ons until ViceHook learns that build. On an unrecognized GTA 6 VODKA build, this can cause stock models to appear in the menu.

## Compatibility

- Target game: GTA 6 VODKA Continued 1.1.3 (**not yet runtime-verified**).
- Required: ViceHook 0.37.0 or newer, with Lua mods enabled.
- Install path: `mods/scripts/world-real-cars-overhaul/main.lua`.

## Install

1. Install ViceHook 0.37.0 and enable a Lua mod runner (ViceMenu or ViceLua).
2. Copy `scripts/world-real-cars-overhaul` from the package into the game's `mods/scripts` folder.
3. Start the game and load a save.
4. If using ViceMenu, open it with F4 and choose **Main → Lua mods → Reload Lua mods**.
5. Press **F8** to open **World Real Cars**, or open it from ViceMenu → Lua mods. Choose **Refresh installed cars** after changing your add-on vehicle collection.

**F8 note:** ViceHook's current key list reports F8 as used by VIctory and by larp/VODKA. This mod registers F8 as requested, but another installed mod may also react to the same press. If that happens, open this page from ViceMenu → Lua mods instead.

## Current functionality (0.1.6)

- Reads installed vehicles through `vh.vehicles()`; includes only add-ons with model keys.
- Groups supported manufacturers by region, then lists installed models under each manufacturer.
- Normalizes uppercase accented characters used by the Skoda and Citroën aliases.
- Spawns through `vh.spawn_vehicle()` and tags spawned entities as owned by this mod.
- Never substitutes a stock fictional vehicle for a real-brand car.
- Press **F8** to open the mod menu. The **Vehicle Tracker** page can check the car you're in and request removal of a recognized tracker part. It retries and reports the result; verify with the in-game WAiNK scanner. Make a manual save first.
- Tracker removal only targets the current vehicle and does not change alarms, locks, or the stolen flag. Only four known tracker part IDs are recognized; unknown tracker variants may not be detected.

## Vehicle asset integration

The `vehicle-packs/` directory defines a manifest format for separately licensed add-on assets. The validator checks manifest structure and types, metadata, duplicate model keys, safe relative paths, and referenced file presence. The example manifest is a template, not a real vehicle pack.

No 3D models, badges, textures, sounds, or handling files are included. The exact GTA 6 VODKA 1.1.3 asset format and loading path still need confirmation from a compatible sample pack or SDK. Validation does not prove in-game compatibility or legal rights.

## Build and tests

GitHub Actions checks Lua syntax, runs the Lua smoke test, validates vehicle-pack manifests with Python's standard library, runs validator unit tests, then creates a distributable ZIP. The ZIP contains the Lua mod, manifest schema and example template, and README; CI validation tools remain in the source repository. It does not bundle ViceHook or third-party vehicle assets.
