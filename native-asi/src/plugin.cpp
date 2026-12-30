#include "natives.h"
#include <array>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <string>
#include <vector>

namespace {
HMODULE g_module = nullptr;
int g_page = 0;
int g_catalogPage = 0;
volatile LONG g_openMenuRequested = 0;
constexpr std::array<uint32_t, 4> kTrackerParts{0x8BC8BE8D, 0xBCD8A25F, 0x3A402C7E, 0x6CFDDD3E};
struct CarEntry { uint64_t key{}; std::string name; };
std::vector<CarEntry> g_cars;

Vehicle currentVehicle() {
    const Ped player = PLAYER::PLAYER_PED_ID();
    if (!player.valid() || !PED::IS_PED_IN_ANY_VEHICLE(player, FALSE, FALSE, FALSE)) return {};
    return PED::GET_VEHICLE_PED_IS_USING(player, FALSE);
}
void showCurrentVehicleStatus(int, int, int, void*) {
    const Vehicle vehicle = currentVehicle();
    if (!vehicle.valid()) { showNotification("World Real Cars: get into a vehicle first."); return; }
    uint32_t parts[256]{};
    const int count = getVehicleParts(vehicle, parts, 256);
    if (count < 0) { showNotification("World Real Cars: vehicle parts unavailable on this game build."); return; }
    int found = 0;
    for (int i = 0; i < count && i < 256; ++i)
        for (const uint32_t id : kTrackerParts) if (parts[i] == id) ++found;
    char message[160]{};
    std::snprintf(message, sizeof(message), "World Real Cars: scanned %d parts; known tracker IDs: %d.", count, found);
    showNotification(message);
}
void removeKnownTrackers(int, int, int, void*) {
    const Vehicle vehicle = currentVehicle();
    if (!vehicle.valid()) { showNotification("World Real Cars: get into a vehicle first."); return; }
    uint32_t parts[256]{};
    const int count = getVehicleParts(vehicle, parts, 256);
    if (count < 0) { showNotification("World Real Cars: cannot read parts on this game build."); return; }
    int removed = 0;
    for (int i = 0; i < count && i < 256; ++i)
        for (const uint32_t id : kTrackerParts)
            if (parts[i] == id && removeVehiclePart(vehicle, id)) ++removed;
    char message[160]{};
    std::snprintf(message, sizeof(message), "World Real Cars: removal requests accepted: %d. Recheck with the in-game scanner.", removed);
    showNotification(message);
}
std::string jsonStringField(const std::string& object, const char* field) {
    const std::string needle = std::string("\"") + field + "\":";
    const size_t at = object.find(needle);
    if (at == std::string::npos) return {};
    const size_t pos = object.find('"', at + needle.size());
    if (pos == std::string::npos) return {};
    const size_t end = object.find('"', pos + 1);
    if (end == std::string::npos) return {};
    return object.substr(pos + 1, end - pos - 1);
}
uint64_t parseHexKey(const std::string& key) {
    if (key.empty() || key.size() > 16) return 0;
    char* end = nullptr;
    const auto value = std::strtoull(key.c_str(), &end, 16);
    return (end && *end == '\0') ? static_cast<uint64_t>(value) : 0;
}
void spawnCar(int, int, int, void* context) {
    const auto* car = static_cast<const CarEntry*>(context);
    if (!car || car->key == 0) return;
    const Ped player = PLAYER::PLAYER_PED_ID();
    if (!player.valid()) { showNotification("World Real Cars: player is not available."); return; }
    const Vector3 pos = ENTITY::GET_ENTITY_COORDS(player, TRUE);
    const Vector3 forward = ENTITY::GET_ENTITY_FORWARD_VECTOR(player);
    const Vector3 spawnAt{pos.x + forward.x * 4.0f, pos.y + forward.y * 4.0f, pos.z + 0.5f};
    Vehicle spawned{};
    if (spawnVehicle(car->key, spawnAt, ENTITY::GET_ENTITY_HEADING(player), &spawned) && spawned.valid()) {
        char message[192]{};
        std::snprintf(message, sizeof(message), "World Real Cars: spawned %s.", car->name.c_str());
        showNotification(message);
    } else showNotification("World Real Cars: spawn failed; check the vehicle model and ViceHook.log.");
}
void loadAddonCars(int, int, int, void*) {
    if (g_catalogPage > 0) { menuPageOpen(g_catalogPage); return; }
    char buffer[1024 * 1024]{};
    const int length = catalogGet("addon-vehicle", buffer, static_cast<int>(sizeof(buffer)));
    if (length <= 0 || length >= static_cast<int>(sizeof(buffer))) {
        char error[256]{};
        catalogGetError(error, sizeof(error));
        showNotification(length == 0 ? "World Real Cars: catalogue is loading; try again in a few seconds."
                                     : (error[0] ? error : "World Real Cars: add-on catalogue unavailable."));
        return;
    }
    g_cars.clear();
    const std::string json(buffer, static_cast<size_t>(length));
    size_t cursor = 0;
    while ((cursor = json.find('{', cursor)) != std::string::npos) {
        const size_t end = json.find('}', cursor);
        if (end == std::string::npos) break;
        const std::string object = json.substr(cursor, end - cursor + 1);
        const std::string key = jsonStringField(object, "key");
        std::string name = jsonStringField(object, "name");
        if (name.empty()) name = jsonStringField(object, "id");
        const uint64_t parsed = parseHexKey(key);
        if (parsed && !name.empty()) g_cars.push_back({parsed, name});
        cursor = end + 1;
    }
    if (g_cars.empty()) { showNotification("World Real Cars: no registered add-on vehicles found."); return; }
    g_catalogPage = menuPageAdd(g_module, "Installed add-on cars");
    for (auto& car : g_cars) {
        VhMenuItem item{sizeof(VhMenuItem)};
        item.kind = VH_ITEM_ACTION;
        item.label = car.name.c_str();
        item.callback = spawnCar;
        item.ctx = &car;
        menuItemAdd(g_catalogPage, &item);
    }
    menuPageOpen(g_catalogPage);
    char message[128]{};
    std::snprintf(message, sizeof(message), "World Real Cars: found %zu add-on vehicles.", g_cars.size());
    showNotification(message);
}
void hotkeyHandler(DWORD key, WORD, BYTE, BOOL, BOOL, BOOL wasDownBefore, BOOL isUpNow) {
    if (key == VK_F12 && !wasDownBefore && !isUpNow && g_page > 0) {
        menuPageOpen(g_page);
    }
}
void onKeyboard(DWORD key, WORD, BYTE, BOOL, BOOL, BOOL wasDownBefore, BOOL isUpNow) {
    if (key == 0x7B && !wasDownBefore && !isUpNow) InterlockedExchange(&g_openMenuRequested, 1); // VK_F12
}
void addInfoItem(int page, const char* label) {
    VhMenuItem item{sizeof(VhMenuItem)};
    item.kind = VH_ITEM_INFO;
    item.label = label;
    menuItemAdd(page, &item);
}
} // namespace

static void scriptMain() {
    g_page = menuPageAdd(g_module, "World Real Cars");
    if (g_page <= 0) { showNotification("World Real Cars: could not create ViceMenu page."); for (;;) WAIT(1000); }
    VhMenuItem scan{sizeof(VhMenuItem)};
    scan.kind = VH_ITEM_ACTION; scan.label = "Check tracker on current car"; scan.callback = showCurrentVehicleStatus;
    menuItemAdd(g_page, &scan);
    VhMenuItem remove{sizeof(VhMenuItem)};
    remove.kind = VH_ITEM_ACTION; remove.label = "Remove known tracker parts"; remove.callback = removeKnownTrackers;
    menuItemAdd(g_page, &remove);
    VhMenuItem catalogue{sizeof(VhMenuItem)};
    catalogue.kind = VH_ITEM_ACTION; catalogue.label = "Load installed real-brand/add-on cars"; catalogue.callback = loadAddonCars;
    menuItemAdd(g_page, &catalogue);
    addInfoItem(g_page, "Press F12 to open this menu.");
    addInfoItem(g_page, "Catalogue lists add-on vehicle models registered by the game.");
    addInfoItem(g_page, "Tracker scan/removal covers four known part IDs.");
    keyboardHandlerRegister(hotkeyHandler);\n    showNotification("World Real Cars ASI loaded. Press F12 to open.");
    for (;;) WAIT(0);
}
BOOL APIENTRY DllMain(HMODULE module, DWORD reason, LPVOID) {
    if (reason == DLL_PROCESS_ATTACH) { g_module = module; DisableThreadLibraryCalls(module); scriptRegister(module, scriptMain); }
    else if (reason == DLL_PROCESS_DETACH) { keyboardHandlerUnregister(hotkeyHandler); scriptUnregister(module); }
    return TRUE;
}
