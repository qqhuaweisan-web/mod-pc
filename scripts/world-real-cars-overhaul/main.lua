-- World Real Cars Overhaul
-- Catalogue and spawn menu for real-brand add-on vehicles installed by the player.
-- This mod does not rename stock game vehicles or pretend fictional cars are real.

local OWNER = "World Real Cars Overhaul"

local regions = {
  {
    name = "China",
    brands = {
      { name = "AITO", aliases = { "aito" } },
      { name = "Avatr", aliases = { "avatr" } },
      { name = "BYD", aliases = { "byd" } },
      { name = "Chery", aliases = { "chery" } },
      { name = "Denza", aliases = { "denza" } },
      { name = "Geely", aliases = { "geely" } },
      { name = "Hongqi", aliases = { "hongqi" } },
      { name = "Jaecoo", aliases = { "jaecoo" } },
      { name = "Leapmotor", aliases = { "leapmotor" } },
      { name = "Li Auto", aliases = { "li auto", "lixiang", "li xiang" } },
      { name = "MG", aliases = { "mg" } },
      { name = "NIO", aliases = { "nio" } },
      { name = "Omoda", aliases = { "omoda" } },
      { name = "XPeng", aliases = { "xpeng" } },
      { name = "Xiaomi", aliases = { "xiaomi" } },
      { name = "Yangwang", aliases = { "yangwang" } },
      { name = "WEY", aliases = { "wey" } },
      { name = "Zeekr", aliases = { "zeekr" } }
    }
  },
  {
    name = "Japan",
    brands = {
      { name = "Acura", aliases = { "acura" } },
      { name = "Honda", aliases = { "honda" } },
      { name = "Infiniti", aliases = { "infiniti" } },
      { name = "Lexus", aliases = { "lexus" } },
      { name = "Mazda", aliases = { "mazda" } },
      { name = "Mitsubishi", aliases = { "mitsubishi" } },
      { name = "Nissan", aliases = { "nissan" } },
      { name = "Subaru", aliases = { "subaru" } },
      { name = "Suzuki", aliases = { "suzuki" } },
      { name = "Toyota", aliases = { "toyota" } }
    }
  },
  {
    name = "South Korea",
    brands = {
      { name = "Genesis", aliases = { "genesis" } },
      { name = "Hyundai", aliases = { "hyundai" } },
      { name = "Kia", aliases = { "kia" } }
    }
  },
  {
    name = "United States",
    brands = {
      { name = "Cadillac", aliases = { "cadillac" } },
      { name = "Chevrolet", aliases = { "chevrolet", "chevy" } },
      { name = "Dodge", aliases = { "dodge" } },
      { name = "Ford", aliases = { "ford" } },
      { name = "GMC", aliases = { "gmc" } },
      { name = "Hummer", aliases = { "hummer" } },
      { name = "Jeep", aliases = { "jeep" } },
      { name = "Lincoln", aliases = { "lincoln" } },
      { name = "Lucid", aliases = { "lucid" } },
      { name = "Rivian", aliases = { "rivian" } },
      { name = "Tesla", aliases = { "tesla" } }
    }
  },
  {
    name = "United Kingdom",
    brands = {
      { name = "Aston Martin", aliases = { "aston martin", "astonmartin" } },
      { name = "Bentley", aliases = { "bentley" } },
      { name = "Jaguar", aliases = { "jaguar" } },
      { name = "Land Rover", aliases = { "land rover", "landrover" } },
      { name = "Lotus", aliases = { "lotus" } },
      { name = "McLaren", aliases = { "mclaren" } },
      { name = "Mini", aliases = { "mini" } },
      { name = "Rolls-Royce", aliases = { "rolls royce", "rollsroyce" } }
    }
  },
  {
    name = "Europe",
    brands = {
      { name = "Alfa Romeo", aliases = { "alfa romeo", "alfaromeo" } },
      { name = "Alpine", aliases = { "alpine" } },
      { name = "Audi", aliases = { "audi" } },
      { name = "BMW", aliases = { "bmw" } },
      { name = "Bugatti", aliases = { "bugatti" } },
      { name = "Cupra", aliases = { "cupra" } },
      { name = "Citroen", aliases = { "citroen", "citroën" } },
      { name = "Ferrari", aliases = { "ferrari" } },
      { name = "Fiat", aliases = { "fiat" } },
      { name = "Koenigsegg", aliases = { "koenigsegg" } },
      { name = "Lamborghini", aliases = { "lamborghini" } },
      { name = "Maserati", aliases = { "maserati" } },
      { name = "Mercedes-Benz", aliases = { "mercedes", "mercedes benz", "mercedesbenz" } },
      { name = "Opel", aliases = { "opel" } },
      { name = "Peugeot", aliases = { "peugeot" } },
      { name = "Porsche", aliases = { "porsche" } },
      { name = "Polestar", aliases = { "polestar" } },
      { name = "Renault", aliases = { "renault" } },
      { name = "SEAT", aliases = { "seat" } },
      { name = "Skoda", aliases = { "skoda", "škoda" } },
      { name = "Volvo", aliases = { "volvo" } },
      { name = "Volkswagen", aliases = { "volkswagen", "vw" } }
    }
  }
}

local root = vh.page("World Real Cars")
local region_pages = {}
local brand_pages = {}

-- Known story-mode tracker parts. IDs are unsigned 32-bit part keys.
-- Part IDs credited in THIRD_PARTY_NOTICES.md.
local TRACKER_PARTS = {
  [0x8BC8BE8D] = true,
  [0xBCD8A25F] = true,
  [0x3A402C7E] = true,
  [0x6CFDDD3E] = true
}
local tracker_page = vh.page("Vehicle Tracker")
local tracker_job = nil
local TRACKER_RETRY_MS = 2000
local TRACKER_MAX_TRIES = 3

local function current_vehicle()
  local ped = vh.native("PLAYER::PLAYER_PED_ID")
  if not ped or ped == 0 then return nil end
  local vehicle = vh.native("PED::GET_VEHICLE_PED_IS_USING", ped, false)
  if not vehicle or vehicle == 0 then return nil end
  return vehicle
end

local function find_trackers(vehicle)
  local ok, parts, full = pcall(vh.vehicle_parts, vehicle)
  if not ok or type(parts) ~= "table" then return nil, false end

  local found = {}
  for _, id in ipairs(parts) do
    if type(id) == "number" and TRACKER_PARTS[id & 0xFFFFFFFF] then
      found[#found + 1] = id
    end
  end
  return found, full == true
end

local function check_tracker()
  local vehicle = current_vehicle()
  if not vehicle then
    return vh.notify("Tracker: get in a car first")
  end

  local found, full = find_trackers(vehicle)
  if not found then
    return vh.notify("Tracker: could not read this car's parts")
  end
  if #found > 0 then
    return vh.notify("Tracker: a known tracker is installed")
  end
  if not full then
    return vh.notify("Tracker: inspection is incomplete on this game build")
  end
  vh.notify("Tracker: no known tracker found")
end

local function request_tracker_removal(vehicle, found)
  for _, id in ipairs(found) do
    vh.log(string.format("removing tracker part 0x%X", id & 0xFFFFFFFF))
    local ok, removed = pcall(vh.remove_part, vehicle, id)
    if not ok or removed == false then
      return false
    end
  end
  return true
end

local function remove_tracker()
  if tracker_job then
    return vh.notify("Tracker: removal check is already running")
  end

  local vehicle = current_vehicle()
  if not vehicle then
    return vh.notify("Tracker: get in a car first")
  end

  local found, full = find_trackers(vehicle)
  if not found then
    return vh.notify("Tracker: could not read this car's parts")
  end
  if #found == 0 then
    return vh.notify(full and "Tracker: no known tracker found"
      or "Tracker: inspection is incomplete on this game build")
  end
  if not request_tracker_removal(vehicle, found) then
    return vh.notify("Tracker: the game refused to remove a part")
  end

  tracker_job = {
    vehicle = vehicle,
    tries = 1,
    at = vh.ticks() + TRACKER_RETRY_MS
  }
  vh.notify("Tracker: removal requested; checking the car...")
end

tracker_page:action("Check tracker on current car", check_tracker)
tracker_page:action("Remove tracker from current car", remove_tracker)
tracker_page:info("Only affects the car you are currently driving. Save first.")

local function normalize(value)
  if type(value) ~= "string" then return "" end
  -- Lua's string.lower is ASCII-only; fold the uppercase accented letters we use
  -- in manufacturer aliases before lowercasing the rest of the model name.
  value = value:gsub("Ë", "e"):gsub("Ö", "o"):gsub("Ü", "u")
  value = value:gsub("Š", "s"):gsub("Č", "c"):gsub("Ž", "z")
  value = string.lower(value)
  value = value:gsub("ë", "e"):gsub("ö", "o"):gsub("ü", "u")
  value = value:gsub("š", "s"):gsub("č", "c"):gsub("ž", "z")
  value = value:gsub("[^%w]+", " ")
  return " " .. value:gsub("%s+", " "):gsub("^%s+", ""):gsub("%s+$", "") .. " "
end

local function find_brand(vehicle, region)
  local haystack = normalize(vehicle.name) .. normalize(vehicle.shown)
  for _, brand in ipairs(region.brands) do
    for _, alias in ipairs(brand.aliases) do
      if string.find(haystack, normalize(alias), 1, true) then
        return brand.name
      end
    end
  end
  return nil
end

local function spawn_vehicle(vehicle)
  local ped = vh.native("PLAYER::PLAYER_PED_ID")
  if not ped or ped == 0 then
    return vh.notify("Player character is not available")
  end

  local position = vh.native(
    "ENTITY::GET_OFFSET_FROM_ENTITY_IN_WORLD_COORDS",
    ped,
    { x = 0.0, y = 6.0, z = 0.0 }
  )
  local heading = vh.native("ENTITY::GET_ENTITY_HEADING", ped)
  if not position or type(heading) ~= "number" then
    return vh.notify("Could not read the player's position or heading")
  end

  local ok, entity = pcall(vh.spawn_vehicle, vehicle.key, position, math.rad(heading))
  if not ok or not entity then
    return vh.notify("The game refused model: " .. tostring(vehicle.name))
  end

  pcall(vh.entity_owner, entity, OWNER)
  vh.notify("Spawned " .. tostring(vehicle.shown or vehicle.name))
end

for _, region in ipairs(regions) do
  region_pages[region.name] = vh.page(region.name)
  brand_pages[region.name] = {}
  root:link(region.name, region_pages[region.name])
  for _, brand in ipairs(region.brands) do
    brand_pages[region.name][brand.name] = vh.page(brand.name)
  end
end

local function refresh()
  root:clear()
  root:info("Scanning installed add-on vehicle models...")
  for _, region in ipairs(regions) do
    region_pages[region.name]:clear()
    region_pages[region.name]:info("Choose a manufacturer")
    for _, brand in ipairs(region.brands) do
      local page = brand_pages[region.name][brand.name]
      page:clear()
      page:info("Installed " .. brand.name .. " add-on models")
    end
  end

  local ok, vehicles = pcall(vh.vehicles)
  if not ok or type(vehicles) ~= "table" then
    root:info("Could not read the installed vehicle list")
    root:action("Refresh installed cars", refresh)
    vh.notify("Could not read the installed vehicle list")
    return
  end

  local total = 0
  local counts = {}
  for _, region in ipairs(regions) do
    counts[region.name] = 0
    for _, brand in ipairs(region.brands) do
      counts[region.name .. "/" .. brand.name] = 0
    end
  end

  for _, vehicle in ipairs(vehicles) do
    if type(vehicle) == "table" and vehicle.addon == true
      and vehicle.key ~= nil and type(vehicle.name) == "string" then
      for _, region in ipairs(regions) do
        local brand_name = find_brand(vehicle, region)
        if brand_name then
          local page = brand_pages[region.name][brand_name]
          local entry = {
            key = vehicle.key,
            name = vehicle.name,
            shown = vehicle.shown
          }
          local label = tostring(entry.shown or entry.name)
          page:action(label, function() spawn_vehicle(entry) end)
          counts[region.name] = counts[region.name] + 1
          counts[region.name .. "/" .. brand_name] =
            counts[region.name .. "/" .. brand_name] + 1
          total = total + 1
          break
        end
      end
    end
  end

  for _, region in ipairs(regions) do
    local region_count = counts[region.name]
    region_pages[region.name]:info(tostring(region_count) .. " installed model(s)")
    for _, brand in ipairs(region.brands) do
      local count = counts[region.name .. "/" .. brand.name]
      local page = brand_pages[region.name][brand.name]
      page:info(count == 0 and "No matching add-on models installed"
        or (tostring(count) .. " model(s)"))
      if count > 0 then
        region_pages[region.name]:link(brand.name, page)
      end
    end
    root:link(region.name, region_pages[region.name])
  end

  root:clear()
  root:info("Real-brand add-ons found: " .. tostring(total))
  root:action("Refresh installed cars", refresh)
  root:link("Vehicle Tracker", tracker_page)
  for _, region in ipairs(regions) do
    root:link(region.name, region_pages[region.name])
  end

  if total == 0 then
    vh.notify("No matching real-brand add-ons found. Install compatible vehicle assets, then refresh.")
  else
    vh.notify("Found " .. tostring(total) .. " real-brand add-on vehicle(s)")
  end
end

root:action("Refresh installed cars", refresh)
root:link("Vehicle Tracker", tracker_page)
root:info("Only installed add-on models are listed. No stock cars are relabelled.")

vh.hotkey("F8", function()
  root:open()
end)

vh.on_frame(function()
  if not tracker_job or vh.ticks() < tracker_job.at then return end

  local exists_ok, exists = pcall(vh.native, "ENTITY::DOES_ENTITY_EXIST", tracker_job.vehicle)
  if not exists_ok or not exists then
    tracker_job = nil
    return vh.notify("Tracker: the car is no longer available")
  end

  local found, full = find_trackers(tracker_job.vehicle)
  if not found then
    tracker_job = nil
    return vh.notify("Tracker: could not confirm the result; check with WAiNK")
  end
  if #found == 0 then
    tracker_job = nil
    return vh.notify(full and "Tracker: removed. Check with WAiNK to confirm"
      or "Tracker: known part removed; inspection is incomplete, check with WAiNK")
  end
  if tracker_job.tries >= TRACKER_MAX_TRIES then
    tracker_job = nil
    return vh.notify("Tracker: the game kept the tracker part")
  end

  tracker_job.tries = tracker_job.tries + 1
  tracker_job.at = vh.ticks() + TRACKER_RETRY_MS
  if not request_tracker_removal(tracker_job.vehicle, found) then
    tracker_job = nil
    return vh.notify("Tracker: the game refused a retry")
  end
end)

refresh()
