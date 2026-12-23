using System.Net;
using System.Net.Http.Json;
using System.Text.Json;

namespace GPTDesktopRussia;

internal static class Program
{
    [STAThread]
    static void Main()
    {
        ApplicationConfiguration.Initialize();
        Application.Run(new ChatForm());
    }
}

public sealed class ChatForm : Form
{
    private readonly RichTextBox chat = new()
    {
        Dock = DockStyle.Fill,
        ReadOnly = true,
        BackColor = Color.White,
        Font = new Font("Segoe UI", 10)
    };

    private readonly TextBox prompt = new()
    {
        Dock = DockStyle.Fill,
        Multiline = true,
        Height = 72,
        Font = new Font("Segoe UI", 10)
    };

    private readonly Button send = new()
    {
        Text = "Отправить",
        Dock = DockStyle.Right,
        Width = 120
    };

    private readonly TextBox endpoint = new()
    {
        Text = "http://127.0.0.1:11434",
        Width = 230
    };

    private readonly HttpClient http = new() { Timeout = TimeSpan.FromMinutes(3) };

    public ChatForm()
    {
        Text = "GPT Desktop Russia — безопасный локальный чат";
        Width = 900;
        Height = 650;
        MinimumSize = new Size(650, 450);
        StartPosition = FormStartPosition.CenterScreen;

        var top = new FlowLayoutPanel
        {
            Dock = DockStyle.Top,
            Height = 42,
            Padding = new Padding(8),
            WrapContents = false
        };

        top.Controls.Add(new Label
        {
            Text = "Локальный сервер:",
            AutoSize = true,
            Padding = new Padding(0, 7, 0, 0)
        });
        top.Controls.Add(endpoint);
        top.Controls.Add(new Label
        {
            Text = "Ollama по умолчанию: 127.0.0.1:11434",
            AutoSize = true,
            Padding = new Padding(8, 7, 0, 0)
        });

        var bottom = new Panel { Dock = DockStyle.Bottom, Height = 100, Padding = new Padding(8) };
        bottom.Controls.Add(prompt);
        bottom.Controls.Add(send);

        Controls.Add(chat);
        Controls.Add(bottom);
        Controls.Add(top);

        chat.AppendText(
            "Добро пожаловать!\n\n" +
            "Это приложение обращается только к локальному адресу на этом компьютере. " +
            "Оно не содержит телеметрии, рекламы, аналитики или автозапуска.\n\n" +
            "Для работы нужен установленный и запущенный Ollama с моделью qwen2.5:3b. " +
            "Приложение само ничего не устанавливает и не скачивает.\n\n");

        send.Click += async (_, _) => await SendMessage();
        prompt.KeyDown += async (_, e) =>
        {
            if (e.KeyCode == Keys.Enter && !e.Shift)
            {
                e.SuppressKeyPress = true;
                await SendMessage();
            }
        };
    }

    private async Task SendMessage()
    {
        var message = prompt.Text.Trim();
        if (message.Length == 0) return;

        var rawEndpoint = endpoint.Text.Trim().TrimEnd('/');
        if (!Uri.TryCreate(rawEndpoint, UriKind.Absolute, out var baseUri) ||
            baseUri.Scheme != Uri.UriSchemeHttp ||
            !string.IsNullOrEmpty(baseUri.UserInfo) ||
            !string.IsNullOrEmpty(baseUri.Query) ||
            !string.IsNullOrEmpty(baseUri.Fragment) ||
            !IsAllowedLocalHost(baseUri.Host))
        {
            MessageBox.Show(
                "Разрешён только локальный адрес: localhost, 127.0.0.1 или ::1.",
                "Проверка безопасности",
                MessageBoxButtons.OK,
                MessageBoxIcon.Warning);
            return;
        }

        prompt.Clear();
        send.Enabled = false;
        chat.AppendText($"Вы: {message}\n\n");

        try
        {
            var url = new Uri(baseUri, "/api/chat");
            var payload = new
            {
                model = "qwen2.5:3b",
                stream = false,
                messages = new[] { new { role = "user", content = message } }
            };

            using var response = await http.PostAsJsonAsync(url, payload);
            response.EnsureSuccessStatusCode();

            using var doc = JsonDocument.Parse(await response.Content.ReadAsStringAsync());
            var answer = doc.RootElement.GetProperty("message").GetProperty("content").GetString()
                         ?? "(пустой ответ)";
            chat.AppendText($"ИИ: {answer}\n\n");
        }
        catch (Exception ex)
        {
            chat.AppendText(
                $"Ошибка подключения: {ex.Message}\n" +
                "Проверь, что Ollama запущен и модель qwen2.5:3b установлена.\n\n");
        }
        finally
        {
            send.Enabled = true;
            prompt.Focus();
        }
    }

    private static bool IsAllowedLocalHost(string host)
    {
        if (host.Equals("localhost", StringComparison.OrdinalIgnoreCase)) return true;
        return IPAddress.TryParse(host, out var address) && IPAddress.IsLoopback(address);
    }
}
