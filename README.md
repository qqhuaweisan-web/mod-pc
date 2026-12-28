# ViceMP-LAN

Two-player LAN connection prototype for the offline ViceHook environment. This is an early networking foundation, not a playable multiplayer mod yet.

## Current prototype

- Built as a x64 ASI against the official ViceHook plugin SDK.
- F6 opens the plugin's on-screen overlay menu; use Up/Down, Enter and Backspace/Esc.
- **Find LAN game automatically** sends UDP broadcast discovery packets on port 27890. A ViceMP-LAN host on the same local network replies, and the client automatically performs the HELLO/WELCOME handshake.
- **Start LAN host** listens on UDP port 27890 and answers LAN discovery requests.
- Host/client heartbeat uses PING/PONG with timeout handling.
- One host and one client are supported. The menu displays the current network state.

## LAN setup

1. Install the same supported ViceHook build and this ASI on both computers, in offline story mode only.
2. On the host, open F6 and choose **Start LAN host**.
3. On the joining computer, open F6 and choose **Find LAN game automatically**. No IP address or INI editing is required.
4. Allow the game/mod through Windows Defender Firewall on the **Private** network. The host must be able to receive UDP on port 27890.
5. Both computers must be on the same LAN/subnet. Router features such as AP/client isolation must be disabled.

The discovery uses IPv4 broadcast. Some routers or managed networks block broadcast traffic; in that case automatic discovery will not find the host even when both PCs have internet access.

## Important limitations

- A successful UDP handshake proves only that the two PCs can exchange packets. It does not prove that the game can spawn or synchronize remote player entities.
- Character, vehicle, animation, mission, inventory, and world synchronization are not implemented.
- Native GTA save parsing, saving to a server, and restoring saves are not implemented.
- ViceHook's documented support is offline story mode only. This project does not bypass anti-cheat, connect to protected online services, or modify official multiplayer.

## Troubleshooting

- If the host is not found, verify Windows Firewall allows inbound UDP 27890 on the host's Private network profile.
- Confirm both PCs are on the same local subnet and that the router does not isolate wired clients.
- Check ViceMP-LAN.log / ViceHook.log and the GitHub Actions run.
