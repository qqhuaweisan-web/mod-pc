-- World Real Cars Overhaul
-- Finds and spawns real-brand add-on vehicles already installed in the game.
-- It never relabels a stock fictional vehicle as a real manufacturer.

local OWNER = "World Real Cars Overhaul"

local regions = {
  {
    name = "China",
    brands = {
      "byd", "denza", "yangwang", "zeekr", "xiaomi", "nio",
      "hongqi", "aito", "xpeng", "avatr", "lixiang", "li auto", "lixang",
      "geely", "chery", "omoda", "jaecoo", "tank", "wey", "leapmotor"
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
      "ford", "chevrolet", "chevy", "cadillac", "dodge", "jeep", "tesla",
      "gmc", "lincoln", "hummer", "rivian", "lucid"
    }
  },
  {
    name = "United Kingdom",
    brands = {
      "rolls royce", "rollsroyce", "bentley", "aston martin", "astonmartin",
      "mclaren", "jaguar", "land rover", "landrover", "lotus", "mini"
    }
  },
  {
    name = "Europe",
    brands = {
      "volvo", "polestar", "koenigsegg", "bugatti", "peugeot",
      "renault", "citroen", "alpine", "cupra", "seat", "skoda",
      "audi", "bmw", "mercedes", "mercedes benz", "mercedesbenz",
      "porsche", "ferrari", "lamborghini", "maserati", "alfa romeo",
      "alfaromeo", "fiat", "opel", "volkswagen", "vw"
    }
  }
}

local root = vh.page("World Real Cars")
local pages = {}

for _, region in ipairs(regions) do
  pages[region.name] = vh.page(region.name)
  root:link(region.name, pages[region.name])
end

local function normalize(value)
  if type(value) ~= "string" then return "" end
  value = string.lower(value)
  value = value:gsub("ë", "e"):gsub("ö", "o"):gsub("ü", "u")
  value = value:gsub("š", "s"):gsub("č", "c"):gsub("ž", "z")
  value = value:gsub("[^%w]+", " ")
  return " " .. value:gsub("%s+", " ") .. " "
end

local function matches_region(vehicle, region)
  local haystack = normalize(vehicle.name) .. normalize(vehicle.shown)
  for _, brand in ipairs(region.brands) do
    local needle = normalize(brand)
    if string.find(haystack, needle, 1, true) then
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

  if not position or heading_degrees == nil then
    return vh.notify("Could not read the player's position")
  end

  local entity = vh.spawn_vehicle(vehicle.key, position, math.rad(heading_degrees))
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
    root:clear()
    root:info("Could not read the installed vehicle list")
    root:action("Refresh installed cars", refresh)
    vh.notify("Could not read the installed vehicle list")
    return
  end

  local counts = {}
  for _, region in ipairs(regions) do counts[region.name] = 0 end

  for _, vehicle in ipairs(vehicles) do
    if vehicle.addon == true and vehicle.key ~= nil then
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
    pages[region.name]:info(
      count == 0 and "No matching add-on vehicles installed"
        or (tostring(count) .. " installed model(s)")
    )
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
root:info("Scans installed add-on models. Stock fictional vehicles are never substituted.")
refresh()
