# ViceMP-LAN

Two-player LAN connection prototype for the offline ViceHook environment. This is an early networking foundation, not a playable multiplayer mod yet.

## Current prototype

- Performs a bounded, read-only discovery scan at startup in common Windows profile locations (`USERPROFILE`, `APPDATA`, `LOCALAPPDATA`, `PROGRAMDATA`) for likely GTA / Rockstar / VODKa save-file candidates. It reports only the candidate count; it does not read or modify candidate contents.

- Built as a x64 ASI against the official ViceHook plugin SDK.
- F6 opens the plugin's own on-screen overlay menu (ViceHook 0.10.1-compatible); use Up/Down, Enter and Backspace/Esc.
- Menu actions: start a LAN host, join the configured host, disconnect. The overlay displays these actions directly; it does not depend on the newer ViceMenu page API.
- UDP handshake on port 27890: HELLO / WELCOME and heartbeat PING / PONG.
- One host and one client are supported.
- The client measures round-trip time (RTT) internally; player/entity synchronization is not implemented yet.

## Build

GitHub Actions checks out the official ViceHook plugin template at a pinned commit and uses its SDK and simulator. The SDK is not copied into this repository.

## Configure the client

Place a file named ViceMP-LAN.ini next to ViceMP-LAN.asi:

    HostAddress=192.168.1.100

Replace the example address with the host computer's local IPv4 address. The host uses UDP port 27890. Both computers must be on the same trusted local network and allow the game/mod through the local firewall.

## Test sequence

1. Install the same supported ViceHook build on both computers, in offline story mode only.
2. On the host, open ViceMP-LAN with F6 and choose Start LAN host.
3. On the client, set HostAddress in the INI file, open F6, and choose Join configured host.
4. Check ViceHook notifications and the plugin log for connection state.

## Safety and compatibility boundaries

- ViceHook's documented support is offline story mode. This project does not bypass anti-cheat, connect to protected online services, or modify official multiplayer.
- A successful UDP handshake only proves the two PCs can exchange packets. It does not prove that the game can spawn or synchronize remote player entities.
- Character, vehicle, animation, mission, inventory, and world synchronization are future work and require verified supported game APIs and a confirmed save-file format.
- Save discovery is not save parsing: the current scanner only finds likely file candidates by path/name/extension. It does not yet identify owners, decode mission flags, load two profiles, merge world state, or write saves. Do not treat the candidate count as proof that all saves were found.
- The current menu shows connection actions; it does not yet display a live player list or ping value.

## Troubleshooting

- If the client cannot connect, check the host's LAN IPv4 address and allow inbound UDP 27890 on the trusted private network.
- Check ViceMP-LAN.log / ViceHook.log and the GitHub Actions run.
