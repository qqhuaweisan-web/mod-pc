using System.Diagnostics;
using System.Net;
using System.Security.Cryptography;
using System.Text.Json;
using Microsoft.AspNetCore.Http.Json;

var builder = WebApplication.CreateBuilder(args);
builder.WebHost.UseUrls("http://127.0.0.1:47821");
builder.Services.ConfigureHttpJsonOptions(options =>
{
    options.SerializerOptions.PropertyNamingPolicy = JsonNamingPolicy.CamelCase;
});

var app = builder.Build();
var state = new VmController();
var token = Convert.ToHexString(RandomNumberGenerator.GetBytes(32));
var tokenDirectory = Path.Combine(
    Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
    "PCBuilder");
Directory.CreateDirectory(tokenDirectory);
var tokenPath = Path.Combine(tokenDirectory, "companion.token");
await File.WriteAllTextAsync(tokenPath, token);

app.Use(async (context, next) =>
{
    var host = context.Request.Host.Host;
    if (host is not ("127.0.0.1" or "localhost"))
    {
        context.Response.StatusCode = StatusCodes.Status403Forbidden;
        return;
    }

    if (!CryptographicOperations.FixedTimeEquals(
            System.Text.Encoding.UTF8.GetBytes(context.Request.Headers["X-PCBuilder-Token"].ToString()),
            System.Text.Encoding.UTF8.GetBytes(token)))
    {
        context.Response.StatusCode = StatusCodes.Status401Unauthorized;
        return;
    }

    await next();
});

app.MapGet("/api/v1/status", () => Results.Ok(state.GetStatus()));

app.MapPost("/api/v1/vm/start", async (StartVmRequest request) =>
{
    try
    {
        var result = await state.StartAsync(request);
        return Results.Ok(result);
    }
    catch (ArgumentException ex)
    {
        return Results.BadRequest(new { error = ex.Message });
    }
    catch (InvalidOperationException ex)
    {
        return Results.Conflict(new { error = ex.Message });
    }
    catch (Exception ex)
    {
        app.Logger.LogError(ex, "Failed to start virtual machine");
        return Results.Problem("Не удалось запустить виртуальную машину. Проверьте QEMU и параметры запуска.");
    }
});

app.MapPost("/api/v1/vm/stop", async () =>
{
    await state.StopAsync();
    return Results.Ok(state.GetStatus());
});

app.MapGet("/api/v1/info", () => Results.Ok(new
{
    name = "PC Builder Companion",
    version = "0.1.0",
    api = "v1",
    vncHost = "127.0.0.1",
    vncPort = 5901
}));

app.Logger.LogInformation("PC Builder Companion listening on http://127.0.0.1:47821");
app.Logger.LogInformation("Pairing token file: {TokenPath}", tokenPath);
app.Logger.LogInformation("The companion remains a visible Windows process. Press Ctrl+C to exit.");
await app.RunAsync();

record StartVmRequest(string IsoPath, string DiskPath, int RamMb = 4096, int CpuCount = 2, int DiskSizeGb = 64);

sealed class VmController
{
    private Process? process;
    private readonly SemaphoreSlim gate = new(1, 1);

    public object GetStatus() => new
    {
        running = process is { HasExited: false },
        processId = process is { HasExited: false } ? process.Id : (int?)null,
        vncHost = "127.0.0.1",
        vncPort = 5901
    };

    public async Task<object> StartAsync(StartVmRequest request)
    {
        await gate.WaitAsync();
        try
        {
            if (process is { HasExited: false })
                throw new InvalidOperationException("Виртуальная машина уже запущена.");

            if (string.IsNullOrWhiteSpace(request.IsoPath) || !File.Exists(request.IsoPath))
                throw new ArgumentException("ISO-файл не найден.");
            if (request.RamMb is < 1024 or > 131072)
                throw new ArgumentException("ОЗУ должно быть от 1024 до 131072 МБ.");
            if (request.CpuCount is < 1 or > 64)
                throw new ArgumentException("Количество ядер должно быть от 1 до 64.");
            if (request.DiskSizeGb is < 8 or > 2048)
                throw new ArgumentException("Размер диска должен быть от 8 до 2048 ГБ.");
            if (string.IsNullOrWhiteSpace(request.DiskPath))
                throw new ArgumentException("Укажите путь к виртуальному диску.");

            var qemu = FindExecutable("qemu-system-x86_64.exe", "qemu-system-x86_64");
            var qemuImg = FindExecutable("qemu-img.exe", "qemu-img");
            var diskPath = Path.GetFullPath(request.DiskPath);
            var isoPath = Path.GetFullPath(request.IsoPath);
            Directory.CreateDirectory(Path.GetDirectoryName(diskPath)!);

            if (!File.Exists(diskPath))
            {
                await RunToolAsync(qemuImg, new[]
                {
                    "create", "-f", "qcow2", diskPath, $"{request.DiskSizeGb}G"
                });
            }

            var start = new ProcessStartInfo(qemu)
            {
                UseShellExecute = false,
                CreateNoWindow = false
            };
            foreach (var arg in new[]
            {
                "-machine", "q35",
                "-m", request.RamMb.ToString(),
                "-smp", request.CpuCount.ToString(),
                "-cpu", "max",
                "-drive", $"file={diskPath},if=virtio,format=qcow2",
                "-cdrom", isoPath,
                "-boot", "order=d",
                "-vnc", "127.0.0.1:1",
                "-device", "virtio-vga",
                "-netdev", "user,id=net0",
                "-device", "virtio-net-pci,netdev=net0"
            })
                start.ArgumentList.Add(arg);

            process = Process.Start(start) ?? throw new InvalidOperationException("QEMU не запустился.");
            process.EnableRaisingEvents = true;
            return GetStatus();
        }
        finally
        {
            gate.Release();
        }
    }

    public async Task StopAsync()
    {
        await gate.WaitAsync();
        try
        {
            if (process is { HasExited: false })
            {
                process.CloseMainWindow();
                if (!process.WaitForExit(5000))
                    process.Kill(entireProcessTree: true);
                await process.WaitForExitAsync();
            }
            process?.Dispose();
            process = null;
        }
        finally
        {
            gate.Release();
        }
    }

    private static string FindExecutable(params string[] names)
    {
        var pathEntries = (Environment.GetEnvironmentVariable("PATH") ?? "")
            .Split(Path.PathSeparator, StringSplitOptions.RemoveEmptyEntries);
        foreach (var directory in pathEntries)
            foreach (var name in names)
            {
                var candidate = Path.Combine(directory, name);
                if (File.Exists(candidate))
                    return candidate;
            }

        throw new InvalidOperationException(
            "Не найден QEMU. Установите QEMU для Windows и добавьте его папку bin в PATH.");
    }

    private static async Task RunToolAsync(string executable, IEnumerable<string> arguments)
    {
        var start = new ProcessStartInfo(executable) { UseShellExecute = false };
        foreach (var arg in arguments)
            start.ArgumentList.Add(arg);
        using var tool = Process.Start(start) ?? throw new InvalidOperationException("Не удалось запустить qemu-img.");
        await tool.WaitForExitAsync();
        if (tool.ExitCode != 0)
            throw new InvalidOperationException("qemu-img завершился с ошибкой.");
    }
}
