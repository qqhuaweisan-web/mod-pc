# GameVision — Minecraft 26.3 Forge

A client-side **local training visualizer** for Minecraft Java 26.3 / Forge 66.1.14.

## Included in this first prototype

- INSERT opens the GameVision settings screen.
- Dark, compact menu styled after ImGui.
- ESP-style bounding boxes are drawn **only** around Armor Stands whose custom name is exactly `GV Training Dummy`.
- Adjustable maximum distance for those training dummies.
- Toggle for a future training FOV-ring visual.

## Explicit scope

This prototype does not inspect game memory, read hidden player information, highlight real players, automate combat, or bypass server rules / anti-cheat. The visualizer is limited to clearly named training Armor Stands in a local test world.

## Build

Requirements:
- JDK 25
- Gradle 9.3 or newer

From this directory:

```bash
gradle build
```

The mod JAR is written to `build/libs/`.

## Install

Copy the built `gamevision-0.1.0.jar` into the `mods` folder of a Minecraft 26.3 Forge installation.

Forge 26.3 currently uses the 66.1.x line; this project is pinned to 66.1.14.
