# World Real Cars — native ASI

Native x64 ViceHook plugin, built as a real C++ .asi.

## First native build
- ViceMenu page: Plugins > World Real Cars (open ViceMenu with F4).
- Scan the current vehicle for four known tracker part IDs.
- Request removal of those known part IDs from the current vehicle.
- Read registered add-on vehicle models from ViceHook's addon-vehicle catalogue and offer spawn actions.

The catalogue depends on vehicle models already registered by the installed game/mod environment. This plugin does not bundle third-party models.

## Build
GitHub Actions workflow: .github/workflows/build-asi.yml. It checks out a pinned revision of the official ViceHook plugin template for its SDK, then builds with Visual Studio 2022 / CMake for x64. Output: WorldRealCars.asi.

## Install
1. Confirm ViceHook is installed and ViceHook.dll is present.
2. Copy WorldRealCars.asi directly into the same mods folder as ViceHook.dll.
3. Start the game, or press Insert to reload plugins.
4. Open ViceMenu with F4, then Plugins > World Real Cars.

Do not put the .asi in the Lua scripts directory.

## Compatibility
Requires a ViceHook build exporting the used catalogue, vehicle-spawn and vehicle-parts functions. Successful compilation does not prove compatibility with the user's exact GTA 6 VODKA 1.1.3 setup; test in-game. A successful removeVehiclePart call is only a removal request, not proof the game's tracker system is fully disabled; recheck with the in-game scanner.
