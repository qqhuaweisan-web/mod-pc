# PC Builder Companion (Windows)

The companion is the local Windows-side process that owns QEMU. It is intentionally visible in Task Manager and binds only to the loopback interface.

## Requirements

- Windows 10/11 x64
- .NET 8 Desktop/ASP.NET runtime (or publish as self-contained)
- QEMU for Windows, with `qemu-system-x86_64.exe` and `qemu-img.exe` on PATH
- Hardware virtualization enabled in firmware/Windows where supported

## Run from source

```powershell
dotnet run --project .\PCBuilder.Companion\PCBuilder.Companion.csproj
```

On startup, a random pairing token is written to:
`%LOCALAPPDATA%\PCBuilder\companion.token`

The API listens only on `127.0.0.1:47821`. Every request requires the token in the `X-PCBuilder-Token` header. Do not expose this port to a network.

## API

- `GET /api/v1/info`
- `GET /api/v1/status`
- `POST /api/v1/vm/start`
- `POST /api/v1/vm/stop`

Start request example:

```json
{
  "isoPath": "C:\\ISO\\linux.iso",
  "diskPath": "C:\\Users\\Player\\PCBuilder\\linux.qcow2",
  "ramMb": 4096,
  "cpuCount": 2,
  "diskSizeGb": 64
}
```

The VM uses user-mode networking and a VNC server bound to localhost port 5901. The first implementation provides process lifecycle and a local VNC endpoint; the Minecraft-side VNC display/input integration is a separate next milestone. Use ISO files and operating systems you are licensed to use. VM performance and guest compatibility depend on host hardware and QEMU drivers.
