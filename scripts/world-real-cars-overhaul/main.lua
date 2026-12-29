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
root:info("Only installed add-on models are listed. No stock cars are relabelled.")
refresh()
