# ViceMP-LAN

Experimental two-player LAN synchronization prototype for the offline ViceHook environment. This is not a complete multiplayer mod.

## Current implementation

- x64 ASI built against the official ViceHook plugin SDK.
- F8 overlay menu with Scroll Lock as a fallback hotkey (VODKA may reserve F8); connection state, round-trip ping and remote-player status; use Up/Down, Enter and Backspace/Esc.
- Automatic IPv4 LAN discovery on UDP port 27890, broadcasting to active network-interface subnets plus the limited broadcast address.
- Host/client HELLO/WELCOME handshake, symmetric heartbeat pings, round-trip latency on both clients, handshake timeout and stale-peer cleanup.
- The host explicitly rejects a second client while its one-player slot is occupied.
- Each connected client sends its local player position, heading, health, and running/sprinting/jumping flags at approximately 20 updates per second.
- The other client receives validated, sequenced player-state packets. Both outbound and inbound state is checked for finite coordinates, bounded position/heading/health, and known action flags.
- A remote ped is spawned and its position/heading are smoothed toward the latest received state; remote health is applied and jump-start events are replayed.
- One host and one client are supported.

## F8 menu and version compatibility

The F8 diagnostics overlay is intentionally available even when ViceHook is too old or its version cannot be verified. In that case the overlay displays a compatibility warning and all LAN actions remain disabled. LAN networking and remote-ped synchronization require ViceHook 0.21.0 or newer. This avoids silently making F8 appear broken on older installations.

## LAN setup

1. Install the official ViceHook 0.37.0 build on both computers (minimum supported: 0.21.0). Use the same ViceHook version and the same ViceMP-LAN release on both PCs; avoid leaving two competing `ViceHook.dll` copies. ViceHook 0.10.1 is rejected by the plugin. Run in offline story mode only.
2. Install the mod through the launcher's **Mods** menu / configured mods directory. For VODKA, use its `mods` directory (normally `mods` beside `vodka.exe` or `%LOCALAPPDATA%\\VODKA\\mods`, depending on the launcher setup). Do not assume the mod belongs beside `ViceHook.dll`; follow the launcher's configured mod path. Keep only one copy of the plugin and check `ViceHook.log` to confirm it loaded.
3. Open the menu with **F8**. If VODKA or another mod captures F8, use **Scroll Lock** instead. On the host, choose **Start LAN host**.
4. On the joining computer, open F8 and choose **Find LAN game automatically**.
5. Allow the game/mod through Windows Defender Firewall on the **Private** network. The host must receive UDP port 27890.
6. Both computers must be on the same LAN/subnet. Router features such as AP/client isolation must be disabled.

The discovery uses IPv4 broadcast. Some routers or managed networks block broadcast traffic.

## Important limitations

- The remote character is currently a visual ped proxy driven by position and heading packets. It is not a fully network-owned player entity.
- Full animation blending, combat/shooting, inventory, weapons, vehicle occupancy and physics, world entities, mission logic, and shared mission progression are not synchronized. Only health plus running/sprinting/jumping state flags are currently carried; jump-start events are replayed, but this is not full action replication.
- No save files are scanned or modified. Native save parsing, server synchronization, and restoring saves through the game's own save/load flow are not implemented. ViceHook 0.32+ exposes local `savesBackup` / `savesRestore` APIs, but those do not transfer backups between PCs; restore is queued for the next game start. Its `save_done` event covers autosaves only, not a save made from the pause-menu save screen. A safe native-save sync trigger and LAN backup-transfer/restore flow still need implementation.
- The CI simulator verifies ASI loading, the F8 overlay, and safe refusal when the ViceHook version cannot be verified. A separate unit test checks rejection below 0.21.0 and acceptance of 0.21.0 and newer versions. A separate loopback integration test verifies subnet broadcast discovery, UDP handshake, bidirectional XYZ/heading/health/action packets, malformed-state rejection, unpaired-endpoint spoof rejection, second-client rejection, disconnect cleanup, reconnect with resumed player-state packets, and handshake timeout. Neither test substitutes for a real two-PC GTA session. Actual in-game LAN testing is still required.
- ViceHook's documented support is offline story mode only. This project does not bypass anti-cheat, connect to protected online services, or modify official multiplayer.

## Troubleshooting

- If the menu says **Host busy - one player connected**, the host already has its one client; disconnect that session before another client joins. If it says **Host not found / connection failed**, start the host first and check UDP 27890/firewall settings.
- If the host is not found, verify Windows Firewall allows inbound UDP 27890 on the host's Private network profile.
- If connected but ping remains `--`, check that UDP 27890 is allowed in both directions on both PCs.
- Confirm both PCs are on the same local subnet and that the router does not isolate wired clients.
- If the remote ped does not appear, check ViceMP-LAN.log / ViceHook.log and confirm both computers use the supported GTA/ViceHook build.
