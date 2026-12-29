using System.Diagnostics;
using System.Net;
using System.Net.Sockets;
using System.Text;
using System.Text.RegularExpressions;

namespace ViceMPLauncher;

internal sealed class MainForm : Form
{
    private readonly TextBox gamePath = new() { Width = 430, ReadOnly = true };
    private readonly TextBox modsPath = new() { Width = 430, ReadOnly = true };
    private readonly TextBox serverIp = new() { Width = 180, PlaceholderText = "Например, 192.168.1.10" };
    private readonly Label gameStatus = StatusLabel();
    private readonly Label hookStatus = StatusLabel();
    private readonly Label modStatus = StatusLabel();
    private readonly Label serverStatus = StatusLabel();
    private readonly Button connectButton = new() { Text = "Найти сервер и подключиться", Width = 240, Height = 38, Enabled = false };
    private readonly Button hostButton = new() { Text = "Запустить игру как хост", Width = 200, Height = 38, Enabled = false };
    private string? gameExe;
    private string? modsDirectory;
    private bool checksPassed;

    public MainForm()
    {
        Text = "ViceMP Launcher";
        Width = 700;
        Height = 510;
        MinimumSize = new Size(700, 510);
        StartPosition = FormStartPosition.CenterScreen;
        BackColor = Color.FromArgb(18, 22, 32);
        ForeColor = Color.White;
        Font = new Font("Segoe UI", 9.5f);
        BuildUi();
        DetectInstall();
        RefreshChecks();
    }

    private static Label StatusLabel() => new() { AutoSize = true, ForeColor = Color.Gainsboro, Text = "Не проверено" };

    private void BuildUi()
    {
        var root = new TableLayoutPanel { Dock = DockStyle.Fill, Padding = new Padding(22), ColumnCount = 1, RowCount = 8 };
        root.RowStyles.Add(new RowStyle(SizeType.Absolute, 55));
        root.RowStyles.Add(new RowStyle(SizeType.Absolute, 62));
        root.RowStyles.Add(new RowStyle(SizeType.Absolute, 62));
        root.RowStyles.Add(new RowStyle(SizeType.Absolute, 125));
        root.RowStyles.Add(new RowStyle(SizeType.Absolute, 55));
        root.RowStyles.Add(new RowStyle(SizeType.Absolute, 58));
        root.RowStyles.Add(new RowStyle(SizeType.Percent, 100));
        root.RowStyles.Add(new RowStyle(SizeType.Absolute, 28));
        Controls.Add(root);

        var heading = new Label { Text = "ViceMP  |  LAN Launcher", Font = new Font("Segoe UI Semibold", 18), ForeColor = Color.White, Dock = DockStyle.Fill, TextAlign = ContentAlignment.MiddleLeft };
        root.Controls.Add(heading, 0, 0);
        root.Controls.Add(PathRow("Файл игры", gamePath, "Выбрать EXE", ChooseGame), 0, 1);
        root.Controls.Add(PathRow("Папка модов", modsPath, "Выбрать папку", ChooseMods), 0, 2);

        var checks = new TableLayoutPanel { Dock = DockStyle.Fill, ColumnCount = 2, RowCount = 3, Padding = new Padding(10), BackColor = Color.FromArgb(27, 33, 46) };
        checks.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 42));
        checks.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 58));
        checks.Controls.Add(CheckName("GTA 6 VODKa Continued"), 0, 0); checks.Controls.Add(gameStatus, 1, 0);
        checks.Controls.Add(CheckName("ViceHook.dll — версия 0.37.0"), 0, 1); checks.Controls.Add(hookStatus, 1, 1);
        checks.Controls.Add(CheckName("ViceMP-LAN.asi"), 0, 2); checks.Controls.Add(modStatus, 1, 2);
        root.Controls.Add(checks, 0, 3);

        var serverPanel = new FlowLayoutPanel { Dock = DockStyle.Fill, WrapContents = false, FlowDirection = FlowDirection.LeftToRight, Padding = new Padding(0, 10, 0, 0) };
        serverPanel.Controls.Add(new Label { Text = "IP сервера:", AutoSize = true, Margin = new Padding(0, 7, 8, 0) });
        serverPanel.Controls.Add(serverIp);
        serverPanel.Controls.Add(new Label { Text = "Оставь пустым для автоматического поиска", AutoSize = true, ForeColor = Color.Silver, Margin = new Padding(8, 7, 0, 0) });
        root.Controls.Add(serverPanel, 0, 4);

        var actions = new FlowLayoutPanel { Dock = DockStyle.Fill, WrapContents = false, Padding = new Padding(0, 8, 0, 0) };
        connectButton.Click += async (_, _) => await ConnectAsync();
        hostButton.Click += (_, _) => LaunchAsHost();
        actions.Controls.Add(connectButton); actions.Controls.Add(hostButton);
        root.Controls.Add(actions, 0, 5);

        var statusPanel = new Panel { Dock = DockStyle.Fill };
        serverStatus.Dock = DockStyle.Top;
        statusPanel.Controls.Add(serverStatus);
        var note = new Label { Text = "Для хоста: запусти игру этой кнопкой, затем нажми F8 → Start LAN host. Для второго игрока используй поиск или IP.", AutoSize = false, Dock = DockStyle.Bottom, Height = 42, ForeColor = Color.Silver };
        statusPanel.Controls.Add(note);
        root.Controls.Add(statusPanel, 0, 6);
        root.Controls.Add(new Label { Text = "Только локальная сеть • UDP 27890 • Оффлайн-режим", Dock = DockStyle.Fill, ForeColor = Color.Gray, TextAlign = ContentAlignment.MiddleLeft }, 0, 7);
    }

    private static Label CheckName(string text) => new() { Text = text, AutoSize = true, ForeColor = Color.White, Anchor = AnchorStyles.Left, Margin = new Padding(2, 8, 2, 8) };

    private static Control PathRow(string title, TextBox box, string buttonText, Action action)
    {
        var panel = new TableLayoutPanel { Dock = DockStyle.Fill, ColumnCount = 3, RowCount = 2, Margin = new Padding(0, 2, 0, 2) };
        panel.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute, 120));
        panel.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100));
        panel.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute, 130));
        panel.Controls.Add(new Label { Text = title, AutoSize = true, ForeColor = Color.White, Anchor = AnchorStyles.Left }, 0, 0);
        panel.SetRowSpan(box, 2); box.Dock = DockStyle.Fill; panel.Controls.Add(box, 1, 0);
        var button = new Button { Text = buttonText, Dock = DockStyle.Fill, Height = 30 };
        button.Click += (_, _) => action();
        panel.SetRowSpan(button, 2); panel.Controls.Add(button, 2, 0);
        return panel;
    }

    private void DetectInstall()
    {
        var candidates = new[]
        {
            Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "VODKA"),
            @"C:\games\vodka-continued-win64"
        };
        foreach (var dir in candidates)
        {
            if (!Directory.Exists(dir)) continue;
            var exe = new[] { "vodka-continued.exe", "vodka.exe" }.Select(n => Path.Combine(dir, n)).FirstOrDefault(File.Exists);
            if (exe != null) { gameExe = exe; gamePath.Text = exe; }
            var mods = new[] { Path.Combine(dir, "mods"), Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "VODKA", "mods") }.FirstOrDefault(Directory.Exists);
            if (mods != null && File.Exists(Path.Combine(mods, "ViceMP-LAN.asi"))) { modsDirectory = mods; modsPath.Text = mods; break; }
        }
        if (gameExe != null && modsDirectory == null)
        {
            var adjacent = Path.Combine(Path.GetDirectoryName(gameExe)!, "mods");
            if (Directory.Exists(adjacent)) { modsDirectory = adjacent; modsPath.Text = adjacent; }
        }
    }

    private void ChooseGame()
    {
        using var dialog = new OpenFileDialog { Filter = "VODKa executable (*.exe)|*.exe|All files (*.*)|*.*", Title = "Выбери исполняемый файл GTA 6 VODKa Continued" };
        if (dialog.ShowDialog(this) != DialogResult.OK) return;
        gameExe = dialog.FileName; gamePath.Text = gameExe; RefreshChecks();
    }

    private void ChooseMods()
    {
        using var dialog = new FolderBrowserDialog { Description = "Выбери папку, где установлен ViceMP-LAN.asi" };
        if (dialog.ShowDialog(this) != DialogResult.OK) return;
        modsDirectory = dialog.SelectedPath; modsPath.Text = modsDirectory; RefreshChecks();
    }

    private void RefreshChecks()
    {
        var gameOk = gameExe != null && File.Exists(gameExe) &&
            new[] { "vodka-continued.exe", "vodka.exe" }.Contains(Path.GetFileName(gameExe), StringComparer.OrdinalIgnoreCase);
        gameStatus.Text = gameOk ? "Найден" : "Не найден — выбери файл игры";
        gameStatus.ForeColor = gameOk ? Color.LightGreen : Color.Salmon;

        var hook = FindHook();
        var hookOk = hook != null && IsRequiredVersion(hook);
        hookStatus.Text = hook == null ? "Не найден" : $"Обнаружен: {FileVersionInfo.GetVersionInfo(hook).FileVersion ?? "версия неизвестна"}" + (hookOk ? " ✓" : " — требуется 0.37.0");
        hookStatus.ForeColor = hookOk ? Color.LightGreen : Color.Salmon;

        var asiOk = modsDirectory != null && File.Exists(Path.Combine(modsDirectory, "ViceMP-LAN.asi"));
        modStatus.Text = asiOk ? "Найден" : "Не найден — выбери папку модов";
        modStatus.ForeColor = asiOk ? Color.LightGreen : Color.Salmon;

        checksPassed = gameOk && hookOk && asiOk;
        connectButton.Enabled = checksPassed;
        hostButton.Enabled = checksPassed;
    }

    private string? FindHook()
    {
        var candidates = new List<string>();
        if (gameExe != null)
        {
            var dir = Path.GetDirectoryName(gameExe)!;
            candidates.Add(Path.Combine(dir, "ViceHook.dll"));
            if (modsDirectory != null) candidates.Add(Path.Combine(modsDirectory, "ViceHook.dll"));
        }
        if (modsDirectory != null) candidates.Add(Path.Combine(modsDirectory, "ViceHook.dll"));
        return candidates.FirstOrDefault(File.Exists);
    }

    private static bool IsRequiredVersion(string path)
    {
        var raw = FileVersionInfo.GetVersionInfo(path).FileVersion ?? "";
        var match = Regex.Match(raw, @"^(\d+)\.(\d+)\.(\d+)");
        return match.Success && match.Value == "0.37.0";
    }

    private async Task ConnectAsync()
    {
        if (!checksPassed || modsDirectory == null || gameExe == null) return;
        connectButton.Enabled = false;
        serverStatus.ForeColor = Color.Gold;
        try
        {
            var ip = serverIp.Text.Trim();
            if (ip.Length == 0)
            {
                serverStatus.Text = "Ищу сервер в локальной сети…";
                ip = await DiscoverHostAsync();
                if (ip.Length == 0)
                {
                    serverStatus.Text = "Сервер не найден. Запусти хост на другом ПК или введи его IP.";
                    serverStatus.ForeColor = Color.Salmon;
                    return;
                }
                serverIp.Text = ip;
            }
            if (!IPAddress.TryParse(ip, out var address) || address.AddressFamily != AddressFamily.InterNetwork)
            {
                serverStatus.Text = "Некорректный IPv4-адрес.";
                serverStatus.ForeColor = Color.Salmon;
                return;
            }
            WriteConnectionConfig(modsDirectory, "join", address.ToString());
            LaunchGame();
            serverStatus.Text = $"Адрес {address} передан ViceMP-LAN. После загрузки игры мод подключится автоматически.";
            serverStatus.ForeColor = Color.LightGreen;
        }
        catch (Exception ex)
        {
            serverStatus.Text = "Ошибка: " + ex.Message;
            serverStatus.ForeColor = Color.Salmon;
        }
        finally { connectButton.Enabled = checksPassed; }
    }

    private static Task<string> DiscoverHostAsync()
    {
        return Task.Run(() =>
        {
            using var udp = new UdpClient(AddressFamily.InterNetwork);
            udp.EnableBroadcast = true;
            udp.Client.ReceiveTimeout = 400;
            var payload = Encoding.ASCII.GetBytes("VICEMP_DISCOVER_V1");
            udp.Send(payload, payload.Length, new IPEndPoint(IPAddress.Broadcast, 27890));
            var stopAt = DateTime.UtcNow.AddSeconds(4);
            while (DateTime.UtcNow < stopAt)
            {
                try
                {
                    IPEndPoint remote = new(IPAddress.Any, 0);
                    var response = udp.Receive(ref remote);
                    if (Encoding.ASCII.GetString(response) == "VICEMP_HOST_V1")
                        return remote.Address.ToString();
                }
                catch (SocketException ex) when (ex.SocketErrorCode == SocketError.TimedOut || ex.SocketErrorCode == SocketError.WouldBlock) { }
            }
            return "";
        });
    }

    private void LaunchAsHost()
    {
        if (!checksPassed || modsDirectory == null) return;
        try
        {
            WriteConnectionConfig(modsDirectory, "manual", "");
            LaunchGame();
            serverStatus.Text = "Игра запущена. В игре нажми F8 → Start LAN host.";
            serverStatus.ForeColor = Color.LightGreen;
        }
        catch (Exception ex)
        {
            serverStatus.Text = "Ошибка запуска: " + ex.Message;
            serverStatus.ForeColor = Color.Salmon;
        }
    }

    private static void WriteConnectionConfig(string modsDir, string mode, string address)
    {
        var content = new StringBuilder()
            .AppendLine("[Connection]")
            .AppendLine("AutoConnect=" + (mode == "manual" ? "0" : "1"))
            .AppendLine("Mode=" + mode)
            .AppendLine("Address=" + address)
            .AppendLine("Port=27890")
            .ToString();
        File.WriteAllText(Path.Combine(modsDir, "ViceMP-LAN.ini"), content, new UTF8Encoding(false));
    }

    private void LaunchGame()
    {
        if (gameExe == null) throw new InvalidOperationException("Не выбран файл игры.");
        Process.Start(new ProcessStartInfo { FileName = gameExe, WorkingDirectory = Path.GetDirectoryName(gameExe)!, UseShellExecute = true });
    }
}
