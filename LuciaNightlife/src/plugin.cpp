#include "natives.h"
#include <Windows.h>
#include <atomic>
#include <cstddef>
#include <cstdint>
namespace {
struct alignas(16) ClipParams {
    uint64_t header;
    Hash dict, clip;
    float field10, field14, rate, field1C, field20, weight;
    int32_t duration;
    uint8_t unused[0x38 - 0x2C];
    uint64_t flags[3];
    float field50;
    uint8_t tail[0x90 - 0x54];
};
static_assert(sizeof(ClipParams) == 0x90 && offsetof(ClipParams, duration) == 0x28);
constexpr Hash kDanceDict = 0x06CD074C;
constexpr Hash kDanceClip = 0x44E21C90;
std::atomic_bool g_open{false}, g_startRequested{false}, g_stopRequested{false};
std::atomic_int g_selected{0}, g_action{-1};
const char* g_status = "Ready";
void onKey(DWORD key, WORD, BYTE, BOOL, BOOL, BOOL held, BOOL up) {
    if (held || up) return;
    if (key == '0' || key == VK_NUMPAD0) { g_open.store(!g_open.load()); return; }
    if (key == '1' || key == VK_NUMPAD1) { g_startRequested.store(true); return; }
    if (key == '2' || key == VK_NUMPAD2) { g_stopRequested.store(true); return; }
    if (key == '3' || key == VK_NUMPAD3) { g_open.store(false); return; }
    if (!g_open.load()) return;
    if (key == VK_UP) g_selected.store((g_selected.load() + 2) % 3);
    else if (key == VK_DOWN) g_selected.store((g_selected.load() + 1) % 3);
    else if (key == VK_RETURN) g_action.store(g_selected.load());
    else if (key == VK_BACK || key == VK_ESCAPE) g_open.store(false);
}
void drawMenu() {
    drawRect(.035f, .25f, .34f, .255f, 0x080D16E8);
    drawRect(.035f, .25f, .34f, .045f, 0xC2185BF0);
    drawText("Lucia Nightlife", .05f, .258f, .026f, 0xFFFFFFFF, 0);
    const char* labels[] = {"Start stage dance", "Stop performance", "Close menu"};
    for (int i = 0; i < 3; ++i) {
        const float y = .315f + static_cast<float>(i) * .052f;
        if (i == g_selected.load()) drawRect(.045f, y - .004f, .32f, .043f, 0xFFFFFF40);
        drawText(labels[i], .06f, y, .021f, 0xFFFFFFFF, 0);
    }
    drawText(g_status, .05f, .475f, .015f, 0xC8D0DDFF, 0);
    drawText("0: menu  1: start  2: stop  3: close  4-9: reserved", .045f, .495f, .012f, 0xC8D0DDFF, 0);
}
bool loadDanceDictionary() {
    const int dict = static_cast<int>(kDanceDict);
    STREAMING::REQUEST_ANIM_DICT(dict);
    for (int i = 0; i < 30 && !STREAMING::HAS_ANIM_DICT_LOADED(dict); ++i) WAIT(100);
    return STREAMING::HAS_ANIM_DICT_LOADED(dict);
}
void startDance() {
    const Ped ped = PLAYER::PLAYER_PED_ID();
    if (!ped.valid() || !PED::IS_PED_ON_FOOT(ped)) {
        g_status = "Get Lucia on foot before starting.";
        showNotification("Lucia Nightlife: get out of the vehicle first");
        return;
    }
    if (!loadDanceDictionary()) {
        g_status = "Dance animation could not be loaded.";
        showNotification("Lucia Nightlife: animation dictionary unavailable");
        return;
    }
    ClipParams params{};
    params.dict = kDanceDict;
    params.clip = kDanceClip;
    params.field14 = 1.0f;
    params.rate = 1.0f;
    params.field20 = 0.125f;
    params.weight = 0.125f;
    params.flags[1] = 1;
    params.flags[2] = 0x8000;
    params.field50 = -1.0f;
    params.duration = -1;
    TASK::PLAY_ENTITY_SCRIPTED_ANIM(ped, reinterpret_cast<Any>(&params));
    bool started = false;
    for (int i = 0; i < 30; ++i) {
        WAIT(0);
        if (PLAYER::PLAYER_PED_ID() != ped) break;
        if (ENTITY::IS_ENTITY_PLAYING_ANIM(ped, static_cast<int>(kDanceDict), static_cast<int>(kDanceClip), 3)) {
            started = true;
            break;
        }
    }
    STREAMING::REMOVE_ANIM_DICT(static_cast<int>(kDanceDict));
    g_status = started ? "Stage dance started." : "Animation request sent; playback not confirmed.";
    showNotification(started ? "Lucia Nightlife: performance started" : "Lucia Nightlife: animation was not confirmed");
}
void stopDance() {
    const Ped ped = PLAYER::PLAYER_PED_ID();
    if (!ped.valid()) return;
    TASK::STOP_ANIM_TASK(ped, static_cast<int>(kDanceDict), static_cast<int>(kDanceClip), 4.0f);
    g_status = "Stop requested.";
    showNotification("Lucia Nightlife: performance stopped");
}
void scriptMain() {
    logLine("Lucia Nightlife: loaded. 0 menu, 1 start dance, 2 stop, 3 close. Single-player only.");
    logLine("Lucia Nightlife: stock female bar-front dance clip; no game files or saves are modified.");
    for (;;) {
        blockGameKey('0'); blockGameKey('1'); blockGameKey('2'); blockGameKey('3');
        blockGameKey(VK_NUMPAD0); blockGameKey(VK_NUMPAD1); blockGameKey(VK_NUMPAD2); blockGameKey(VK_NUMPAD3);
        if (g_open.load()) {
            blockGameKey('0'); blockGameKey(VK_NUMPAD0); blockGameKey(VK_UP); blockGameKey(VK_DOWN);
            blockGameKey(VK_RETURN); blockGameKey(VK_BACK); blockGameKey(VK_ESCAPE);
            drawMenu();
        }
        if (g_startRequested.exchange(false)) startDance();
        if (g_stopRequested.exchange(false)) stopDance();
        const int action = g_action.exchange(-1);
        if (action == 0) startDance();
        else if (action == 1) stopDance();
        else if (action == 2) g_open.store(false);
        WAIT(0);
    }
}
}
BOOL APIENTRY DllMain(HMODULE module, DWORD reason, LPVOID) {
    if (reason == DLL_PROCESS_ATTACH) {
        DisableThreadLibraryCalls(module);
        keyboardHandlerRegister(onKey);
        scriptRegister(module, scriptMain);
    } else if (reason == DLL_PROCESS_DETACH) {
        keyboardHandlerUnregister(onKey);
        scriptUnregister(module);
    }
    return TRUE;
}
