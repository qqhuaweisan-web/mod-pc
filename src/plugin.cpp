#define WIN32_LEAN_AND_MEAN
#include <Windows.h>
#include <string>
#include <cstdio>

namespace {
void WritePluginLog(const wchar_t* message) noexcept {
    HMODULE module = nullptr;
    if (!GetModuleHandleExW(
            GET_MODULE_HANDLE_EX_FLAG_FROM_ADDRESS |
                GET_MODULE_HANDLE_EX_FLAG_UNCHANGED_REFCOUNT,
            reinterpret_cast<LPCWSTR>(&WritePluginLog), &module)) {
        OutputDebugStringW(L"[ViceMP-LAN] Could not identify plugin module.\n");
        return;
    }

    wchar_t path[MAX_PATH]{};
    const DWORD length = GetModuleFileNameW(module, path, MAX_PATH);
    if (length == 0 || length >= MAX_PATH) {
        OutputDebugStringW(L"[ViceMP-LAN] Could not resolve plugin path.\n");
        return;
    }

    std::wstring logPath(path, length);
    const auto dot = logPath.find_last_of(L'.');
    if (dot != std::wstring::npos) logPath.resize(dot);
    logPath += L".log";

    HANDLE file = CreateFileW(logPath.c_str(), FILE_APPEND_DATA,
        FILE_SHARE_READ | FILE_SHARE_WRITE, nullptr, OPEN_ALWAYS,
        FILE_ATTRIBUTE_NORMAL, nullptr);
    if (file == INVALID_HANDLE_VALUE) {
        OutputDebugStringW(L"[ViceMP-LAN] Could not open plugin log.\n");
        return;
    }

    SYSTEMTIME now{};
    GetLocalTime(&now);
    wchar_t line[512]{};
    const int count = swprintf_s(line, L"[%04u-%02u-%02u %02u:%02u:%02u] %s\r\n",
        now.wYear, now.wMonth, now.wDay, now.wHour, now.wMinute, now.wSecond,
        message);
    if (count > 0) {
        DWORD written = 0;
        WriteFile(file, line, static_cast<DWORD>(count * sizeof(wchar_t)),
            &written, nullptr);
    }
    CloseHandle(file);
    OutputDebugStringW(message);
    OutputDebugStringW(L"\n");
}
}

extern "C" __declspec(dllexport) void ViceHookOnLoad() {
    WritePluginLog(L"ViceMP-LAN ASI loaded. Diagnostic-only starter; networking is not enabled.");
}
