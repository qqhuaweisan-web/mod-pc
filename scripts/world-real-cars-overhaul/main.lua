-- World Real Cars Overhaul
-- Discovers and spawns real-brand vehicle add-ons already installed in the game.
-- Does not substitute unrelated vanilla models when an add-on is missing.

local OWNER = "World Real Cars Overhaul"

local regions = {
  {
    name = "China",
    brands = {
      "byd", "denza", "yangwang", "zeekr", "xiaomi", "nio",
      "hongqi", "aito", "xpeng", "avatr", "lixiang", "li_auto", "li auto", "li-auto",
      "geely", "chery", "omoda", "jaecoo", "tank", "wey",
      "leapmotor"
    }
  },
  {
    name = "Japan",
    brands = {
      "toyota", "lexus", "nissan", "infiniti", "honda", "acura",
      "mazda", "subaru", "mitsubishi", "suzuki"
    }
  },
  {
    name = "South Korea",
    brands = { "hyundai", "genesis", "kia" }
  },
  {
    name = "United States",
    brands = {
      "ford", "chevrolet", "cadillac", "dodge", "jeep", "tesla",
      "gmc", "lincoln", "hummer", "rivian", "lucid"
    }
  },
  {
    name = "United Kingdom",
    brands = {
      "rolls", "bentley", "aston", "mclaren", "jaguar", "land_rover", "landrover",
      "land rover", "lotus", "mini"
    }
  },
  {
    name = "Europe",
    brands = {
      "volvo", "polestar", "koenigsegg", "bugatti", "peugeot",
      "renault", "citroen", "citroën", "alpine", "cupra", "seat",
      "skoda", "škoda", "audi", "bmw", "mercedes", "mercedes_benz", "mercedes-benz", "porsche",
      "ferrari", "lamborghini", "maserati", "alfa_romeo", "alfa-romeo",
      "alfa romeo", "fiat", "opel", "volkswagen", "vw"
    }
  }
}

local root = vh.page("World Real Cars")
local pages = {}

for _, region in ipairs(regions) do
  pages[region.name] = vh.page(region.name)
  root:link(region.name, pages[region.name])
end

local function lower(value)
  if type(value) ~= "string" then return "" end
  return string.lower(value)
end

local function matches_region(vehicle, region)
  local haystack = lower(vehicle.name) .. " " .. lower(vehicle.shown)
  for _, brand in ipairs(region.brands) do
    if string.find(haystack, lower(brand), 1, true) then
      return true
    end
  end
  return false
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
  local heading_degrees = vh.native("ENTITY::GET_ENTITY_HEADING", ped)

  if not position or not heading_degrees then
    return vh.notify("Could not read the player's position")
  end

  -- GET_ENTITY_HEADING returns degrees; vh.spawn_vehicle expects radians.
  local heading_radians = math.rad(heading_degrees)
  local entity = vh.spawn_vehicle(vehicle.key, position, heading_radians)
  if not entity then
    return vh.notify("The game refused model: " .. tostring(vehicle.name))
  end

  vh.entity_owner(entity, OWNER)
  vh.notify("Spawned " .. tostring(vehicle.shown or vehicle.name))
end

local function refresh()
  for _, region in ipairs(regions) do
    pages[region.name]:clear()
    pages[region.name]:info("Installed real-brand add-on vehicles")
  end

  local ok, vehicles = pcall(vh.vehicles)
  if not ok or type(vehicles) ~= "table" then
    vh.notify("Could not read the installed vehicle list")
    return
  end

  local counts = {}
  for _, region in ipairs(regions) do counts[region.name] = 0 end

  for _, vehicle in ipairs(vehicles) do
    -- Only add-on models are eligible. This avoids relabelling stock game cars.
    if vehicle.addon and vehicle.key then
      for _, region in ipairs(regions) do
        if matches_region(vehicle, region) then
          local entry = {
            key = vehicle.key,
            name = vehicle.name,
            shown = vehicle.shown
          }
          local label = tostring(entry.shown or entry.name or "Unknown model")
          pages[region.name]:action(label, function()
            spawn_vehicle(entry)
          end)
          counts[region.name] = counts[region.name] + 1
          break
        end
      end
    end
  end

  local total = 0
  for _, region in ipairs(regions) do
    local count = counts[region.name]
    total = total + count
    if count == 0 then
      pages[region.name]:info("No matching add-on vehicles installed")
    else
      pages[region.name]:info(tostring(count) .. " installed model(s)")
    end
  end

  root:clear()
  root:info("Real-brand add-ons found: " .. tostring(total))
  root:action("Refresh installed cars", refresh)
  for _, region in ipairs(regions) do
    root:link(region.name, pages[region.name])
  end

  if total == 0 then
    vh.notify("No matching real-brand add-ons found. Install compatible vehicle assets, then refresh.")
  else
    vh.notify("Found " .. tostring(total) .. " real-brand add-on vehicle(s)")
  end
end

root:action("Refresh installed cars", refresh)
root:info("Scans installed add-on vehicle models. No fictional car substitutions.")
refresh()
