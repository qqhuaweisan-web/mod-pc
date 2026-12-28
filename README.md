# ViceMP-LAN — diagnostic starter

This is **not a multiplayer implementation**. It only checks the basic ASI plugin lifecycle: the exported `ViceHookOnLoad` entry point and creation of `ViceMP-LAN.log` next to the plugin.

## Findings from the supplied ViceHook.dll

- The DLL is a PE x64 binary.
- Its strings indicate that it searches for `.asi` files next to `ViceHook.dll`.
- Its strings indicate a call to `ViceHookOnLoad` after loading a plugin.
- Its strings include a warning that ViceHook disables itself when anti-cheat is detected and is intended for offline story mode only.

## Limitations

- No official headers/SDK or exact API signatures have been supplied.
- Safe supported methods for reading/changing player and vehicle state are unknown.
- A supported way to synchronize the world between two clients has not been established.
- This starter contains no networking, player spawning, vehicle control, or anti-cheat bypass.

## Build on Windows

Install Visual Studio 2022 Build Tools with **Desktop development with C++**, CMake, and the Windows SDK.

```powershell
cmake -S . -B build -A x64
cmake --build build --config Release
```

Output: `build\\Release\\ViceMP-LAN.asi`.

## Test

Only in the supported offline story mode, and subject to the game's modding rules, place the `.asi` next to `ViceHook.dll` and launch the game normally. If loaded, the plugin should create `ViceMP-LAN.log` with a load message.

Do not use this test to bypass anti-cheat or connect to protected online services.
