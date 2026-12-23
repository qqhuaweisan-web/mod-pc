# PC Builder

Minecraft Java 1.21.1 mod for NeoForge (Java 21).

## Direction

This project is a **Minecraft PC-building mod**, not a PC-building simulator.
The goal is to let players collect individual parts, install compatible components
into a PC case, connect peripherals, power on the computer, and use its in-game
functions.

## Planned catalog

- Core PC parts: cases, motherboards, Intel/AMD CPUs, NVIDIA/AMD GPUs, RAM,
  SSD/HDD storage, power supplies, air/liquid cooling and case fans.
- Displays: basic, gaming and high-refresh-rate monitors.
- Input devices: keyboards and mice, with different tiers and styles.
- Later expansion: speakers, headsets, microphones, webcams, controllers and cables.

The initial catalog data lives in `src/main/resources/data/modpc/pc_catalog.json`.
It is a starting catalogue, not a claim that every real-world product model is
already implemented.

## Gameplay milestones

1. Register the part and peripheral items.
2. Add a PC case menu with dedicated slots for each component category.
3. Validate socket, memory generation, form factor, power and storage interfaces.
4. Persist installed parts when the block is saved/reloaded.
5. Add a power-on state and in-game computer screen/apps.
6. Expand the catalogue through data files rather than hard-coding every model.

Storage capacities (including 1 MB, 1 TB, 4 TB and larger) are in-game item
properties; they do not represent actual computer storage or change the player's
real device.

## Build

Use Java 21 and run `./gradlew build`. GitHub Actions builds the mod JAR.
