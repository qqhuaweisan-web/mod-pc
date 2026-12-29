# ViceMP Launcher

Windows x64 launcher for the experimental ViceMP-LAN mod.

## Build
Open this folder with the .NET 8 SDK on Windows and run:

```powershell
dotnet publish .\ViceMPLauncher.csproj -c Release -r win-x64 --self-contained true -p:PublishSingleFile=true
```

The published executable is in `bin/Release/net8.0-windows/win-x64/publish/ViceMP Launcher.exe`.

## Behavior
- Requires a VODKa executable named `vodka-continued.exe` or `vodka.exe`.
- Requires `ViceHook.dll` with file version 0.37.0 (0.37.0.0 is accepted as the same version).
- Requires `ViceMP-LAN.asi` in the selected mods folder.
- Searches for a LAN host using the mod's UDP discovery message on port 27890, or accepts an IPv4 address.
- Writes `ViceMP-LAN.ini` beside the ASI. The ASI reads this file at startup and starts LAN discovery or joins the entered host.
- Host mode starts the game without auto-joining; the host then opens F8 and selects Start LAN host.

This launcher does not download the game or ViceHook. It does not inject code or bypass anti-cheat. Use only offline story mode on a trusted LAN.
