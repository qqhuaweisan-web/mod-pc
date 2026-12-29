# Lucia Nightlife

A separate single-player ViceHook ASI prototype for VODKA Continued.

## First version

- 0 opens/closes the in-game menu.
- 1 starts the stage dance; 2 stops it; 3 closes the menu.
- Top-row number keys and numeric keypad are both supported.
- Up/Down selects an item; Enter activates it; Backspace/Esc closes the menu.
- Start stage dance plays a stock female bar-front dance clip on the currently controlled player character.
- Keys 4-9 are reserved for future actions.
- The player must be on foot. Use it while controlling Lucia.
- The mod does not edit save files or game archives and does not connect to ViceMP-LAN.

## Important limits

This first build is a dance-animation prototype, not a full nightclub career system. It does not add a new venue, custom clothing, NPC relationship logic, dates, or new story missions. The selected animation is a stock game clip; its availability and appearance must be confirmed in the user's exact game build.

## Build and install

Built for Windows x64 against the official ViceHook C++ SDK. The CI artifact contains Lucia-Nightlife.asi. Place it in the VODKA mods folder next to the other ViceHook plugins. Keep the existing ViceHook installation; do not replace ViceHook.dll.
