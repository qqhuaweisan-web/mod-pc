#include <winsock2.h>
#include <Windows.h>
#include "natives.h"
#include "network.hpp"
#include <atomic>
#include <fstream>
#include <string>

namespace {
HMODULE g_module = nullptr;
int g_menuPage = 0;
LanNetwork g_network;
std::atomic_bool g_openMenu{false};
std::string g_hostAddress = "127.0.0.1";
constexpr unsigned short kPort = 27890;

// Resolve optional menu exports at runtime. Older ViceHook builds do not export
// menuPageAdd/menuItemAdd/menuPageOpen; importing them directly prevents the ASI
// from loading before it can show a useful compatibility notification.
using MenuPageAddFn = int (*)(HMODULE, const char*);
using MenuItemAddFn = int (*)(int, const VhMenuItem*);
using MenuPageOpenFn = void (*)(int);
MenuPageAddFn pMenuPageAdd = nullptr;
MenuItemAddFn pMenuItemAdd = nullptr;
MenuPageOpenFn pMenuPageOpen = nullptr;

void resolveOptionalMenuApi() {
    HMODULE viceHook = nullptr;
    if (!GetModuleHandleExW(
            GET_MODULE_HANDLE_EX_FLAG_FROM_ADDRESS | GET_MODULE_HANDLE_EX_FLAG_UNCHANGED_REFCOUNT,
            reinterpret_cast<LPCWSTR>(&showNotification), &viceHook)) {
        return;
    }
    pMenuPageAdd = reinterpret_cast<MenuPageAddFn>(GetProcAddress(viceHook, "menuPageAdd"));
    pMenuItemAdd = reinterpret_cast<MenuItemAddFn>(GetProcAddress(viceHook, "menuItemAdd"));
    pMenuPageOpen = reinterpret_cast<MenuPageOpenFn>(GetProcAddress(viceHook, "menuPageOpen"));
}

std::wstring modulePath() {
    wchar_t path[MAX_PATH]{};
    const DWORD n = GetModuleFileNameW(g_module, path, MAX_PATH);
    if (n == 0 || n >= MAX_PATH) return {};
    return std::wstring(path, n);
}

void loadConfig() {
    auto path = modulePath();
    if (path.empty()) return;
    const auto dot = path.find_last_of(L'.');
    if (dot != std::wstring::npos) path.resize(dot);
    path += L".ini";
    std::ifstream file(path);
    std::string line;
    while (std::getline(file, line)) {
        const auto pos = line.find('=');
        if (pos == std::string::npos) continue;
        if (line.substr(0, pos) == "HostAddress") {
            const auto value = line.substr(pos + 1);
            if (!value.empty() && value.size() < 64) g_hostAddress = value;
        }
    }
}

void menuAction(int, int item, int, void*) {
    if (item == 0) {
        if (g_network.startHost()) showNotification("ViceMP-LAN: host started on UDP 27890");
        else showNotification("ViceMP-LAN: host start failed");
    } else if (item == 1) {
        if (g_network.joinHost(g_hostAddress, kPort)) showNotification("ViceMP-LAN: connecting to configured host");
        else showNotification("ViceMP-LAN: connection setup failed");
    } else if (item == 2) {
        g_network.stop();
        showNotification("ViceMP-LAN: disconnected");
    }
}

void addAction(int page, const char* label) {
    if (!pMenuItemAdd) return;
    VhMenuItem item{};
    item.size = static_cast<uint32_t>(sizeof(VhMenuItem));
    item.kind = VH_ITEM_ACTION;
    item.label = label;
    item.callback = menuAction;
    pMenuItemAdd(page, &item);
}

void keyboardHandler(DWORD key, WORD, BYTE, BOOL, BOOL, BOOL wasDownBefore, BOOL isUpNow) {
    if (key == VK_F6 && !wasDownBefore && !isUpNow) g_openMenu.store(true);
}

void scriptMain() {
    loadConfig();
    resolveOptionalMenuApi();
    if (pMenuPageAdd && pMenuItemAdd && pMenuPageOpen) {
        g_menuPage = pMenuPageAdd(g_module, "ViceMP-LAN");
        if (g_menuPage > 0) {
            addAction(g_menuPage, "Start LAN host");
            addAction(g_menuPage, "Join configured host");
            addAction(g_menuPage, "Disconnect");
        }
    } else {
        showNotification("ViceMP-LAN: this ViceHook version has no plugin menu API; update ViceHook to use F6 menu.");
        logLine("ViceMP-LAN: optional menu exports are unavailable; plugin loaded without menu.");
    }
    keyboardHandlerRegister(keyboardHandler);
    logLine("ViceMP-LAN initialized: LAN handshake prototype; player synchronization is not implemented.");
    for (;;) {
        WAIT(0);
        if (g_openMenu.exchange(false)) {
            if (g_menuPage > 0 && pMenuPageOpen) {
                pMenuPageOpen(g_menuPage);
                showNotification("ViceMP-LAN menu");
            } else {
                // Avoid repeating a compatibility toast on every F6 press.
                // The missing menu API is already reported once at startup.
                logLine("ViceMP-LAN: F6 ignored because the ViceHook menu API is unavailable.");
            }
        }
        g_network.poll();
    }
}
}

BOOL APIENTRY DllMain(HMODULE module, DWORD reason, LPVOID) {
    if (reason == DLL_PROCESS_ATTACH) {
        g_module = module;
        DisableThreadLibraryCalls(module);
        scriptRegister(module, scriptMain);
    } else if (reason == DLL_PROCESS_DETACH) {
        keyboardHandlerUnregister(keyboardHandler);
        g_network.stop();
        scriptUnregister(module);
    }
    return TRUE;
}
