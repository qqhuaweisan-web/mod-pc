-- Offline smoke test for World Real Cars Overhaul.
-- Run with: lua5.4 tests/smoke.lua

local pages = {}
local spawned, owned = nil, nil
local notices = {}
local opened_page
local hotkeys = {}
local frame_callback
local fake_ticks = 0
local current_vehicle = 700
local vehicle_parts = { 0x8BC8BE8D, 0x12345678 }
local vehicle_parts_full = true
local vehicle_exists = true
local remove_part_mode = "success"

local function make_page(name)
  local page = { name = name, actions = {}, links = {}, infos = {} }
  function page:action(label, callback)
    self.actions[label] = callback
    return self
  end
  function page:link(label, target)
    self.links[label] = target
    return self
  end
  function page:info(message)
    self.infos[#self.infos + 1] = message
    return self
  end
  function page:clear()
    self.actions, self.links, self.infos = {}, {}, {}
    return self
  end
  function page:open()
    opened_page = self
    return self
  end
  pages[name] = page
  return page
end

vh = {
  page = make_page,
  vehicles = function()
    return {
      { addon = true, key = 101, name = "toyota_supra_a90", shown = "Toyota Supra" },
      { addon = true, key = 102, name = "zeekr_001", shown = "Zeekr 001" },
      { addon = true, key = 103, name = "notforded", shown = "Not Forded" },
      { addon = true, key = 105, name = "mercedes_benz_e_class", shown = "Mercedes-Benz E-Class" },
      { addon = true, key = 106, name = "aston_martin_db12", shown = "Aston Martin DB12" },
      { addon = true, key = 107, name = "octavia_2025", shown = "ŠKODA OCTAVIA" },
      { addon = true, key = 108, name = "c5_aircross", shown = "CITROËN C5 AIRCROSS" },
      { addon = false, key = 104, name = "audi_r8", shown = "Audi R8" }
    }
  end,
  native = function(name)
    if name == "PLAYER::PLAYER_PED_ID" then return 1 end
    if name == "PED::GET_VEHICLE_PED_IS_USING" then return current_vehicle end
    if name == "ENTITY::DOES_ENTITY_EXIST" then return vehicle_exists end
    if name == "ENTITY::GET_OFFSET_FROM_ENTITY_IN_WORLD_COORDS" then
      return { x = 1, y = 2, z = 3 }
    end
    if name == "ENTITY::GET_ENTITY_HEADING" then return 90 end
  end,
  spawn_vehicle = function(key, position, heading)
    spawned = { key = key, position = position, heading = heading, entity = 500 }
    return 500
  end,
  entity_owner = function(entity, owner)
    owned = { entity = entity, owner = owner }
  end,
  vehicle_parts = function()
    return vehicle_parts, vehicle_parts_full
  end,
  remove_part = function(_, id)
    if remove_part_mode == "refuse" then return false end
    if remove_part_mode == "keep" then return true end
    for i, part in ipairs(vehicle_parts) do
      if part == id then
        table.remove(vehicle_parts, i)
        return true
      end
    end
    return false
  end,
  ticks = function() return fake_ticks end,
  log = function() end,
  hotkey = function(key, callback) hotkeys[key] = callback end,
  on_frame = function(callback) frame_callback = callback end,
  notify = function(message) notices[#notices + 1] = message end
}

assert(loadfile("scripts/world-real-cars-overhaul/main.lua"))()

assert(pages["Toyota"].actions["Toyota Supra"], "Toyota model should appear under manufacturer")
assert(pages["Zeekr"].actions["Zeekr 001"], "Zeekr model should appear under manufacturer")
assert(pages["Mercedes-Benz"].actions["Mercedes-Benz E-Class"], "multiword brand alias should match")
assert(pages["Aston Martin"].actions["Aston Martin DB12"], "Aston Martin alias should match")
assert(pages["Skoda"].actions["ŠKODA OCTAVIA"], "uppercase Š in Skoda should normalize")
assert(pages["Citroen"].actions["CITROËN C5 AIRCROSS"], "uppercase Ë in Citroën should normalize")
assert(not pages["Ford"].actions["Not Forded"], "substring false-positive must be rejected")
assert(not pages["Audi"].actions["Audi R8"], "stock vehicle must be excluded")
assert(pages["Japan"].links["Toyota"], "region page should link to brands with installed cars")
assert(pages["China"].links["Zeekr"], "China page should link to installed Chinese brands")

pages["Toyota"].actions["Toyota Supra"]()
assert(spawned and spawned.key == 101, "spawn should use the add-on model key")
assert(math.abs(spawned.heading - math.pi / 2) < 0.000001, "heading degrees must be converted to radians")
assert(owned and owned.entity == 500, "spawned entity should be tagged")
assert(owned.owner == "World Real Cars Overhaul", "entity owner tag should be stable")

assert(hotkeys.F8, "F8 should be registered as the menu hotkey")
hotkeys.F8()
assert(opened_page == pages["World Real Cars"], "F8 should open the main mod page")
assert(pages["World Real Cars"].links["Vehicle Tracker"] == pages["Vehicle Tracker"],
  "main page should link to vehicle tracker controls")

local tracker = pages["Vehicle Tracker"]
notices = {}
tracker.actions["Check tracker on current car"]()
assert(notices[#notices]:find("HAS") or notices[#notices]:find("known tracker"),
  "tracker check should detect a known tracker")

notices = {}
tracker.actions["Remove tracker from current car"]()
assert(#vehicle_parts == 1, "remove action should remove only the known tracker part")
assert(notices[#notices]:find("checking"), "removal should start verification")

fake_ticks = 2000
frame_callback()
assert(notices[#notices]:find("removed"), "verification should confirm tracker removal")

notices = {}
vehicle_parts_full = false
tracker.actions["Check tracker on current car"]()
assert(notices[#notices]:find("incomplete"), "partial part lists must not claim no tracker")

notices = {}
vehicle_parts_full = true
current_vehicle = nil
tracker.actions["Remove tracker from current car"]()
assert(notices[#notices]:find("get in a car"), "tracker removal should require a current vehicle")

-- GTA natives commonly use handle 0 as the no-vehicle sentinel.
current_vehicle = 0
notices = {}
tracker.actions["Check tracker on current car"]()
assert(notices[#notices]:find("get in a car"), "zero vehicle handle must be treated as no current vehicle")

-- A complete inspection with no recognized part must report a clean result.
current_vehicle = 701
vehicle_parts = { 0x12345678 }
vehicle_parts_full = true
notices = {}
tracker.actions["Check tracker on current car"]()
assert(notices[#notices]:find("no known tracker"), "complete clean inspection should report no known tracker")

-- If the game keeps the part, removal is retried a bounded number of times.
vehicle_parts = { 0xBCD8A25F }
remove_part_mode = "keep"
notices = {}
tracker.actions["Remove tracker from current car"]()
assert(notices[#notices]:find("checking"), "refused removal should still schedule verification")
fake_ticks = 4000
frame_callback()
fake_ticks = 6000
frame_callback()
fake_ticks = 8000
frame_callback()
assert(notices[#notices]:find("kept the tracker"), "failed removal should stop after the retry limit")
assert(#vehicle_parts == 1, "failed removal must not silently alter the test vehicle")
remove_part_mode = "success"

-- If the vehicle despawns during verification, the job must stop safely.
vehicle_parts = { 0x3A402C7E }
notices = {}
tracker.actions["Remove tracker from current car"]()
vehicle_exists = false
fake_ticks = 10000
frame_callback()
assert(notices[#notices]:find("no longer available"), "verification should stop if the vehicle disappears")
vehicle_exists = true

-- A second click while verification is pending must not start another job.
vehicle_parts = { 0x6CFDDD3E }
remove_part_mode = "keep"
notices = {}
tracker.actions["Remove tracker from current car"]()
tracker.actions["Remove tracker from current car"]()
assert(notices[#notices]:find("already running"), "duplicate removal requests should be blocked")
remove_part_mode = "success"
fake_ticks = 12000
frame_callback()

print("PASS: catalogue, Unicode matching, spawn, F8, tracker detection/removal, retries, disappearing vehicle and duplicate-request handling")
