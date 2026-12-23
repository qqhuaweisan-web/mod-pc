package com.qqhuaweisan.modpc;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Persistent, server-authoritative assembly state for one PC chassis.
 * Each installed component occupies a named physical bay; each cable occupies
 * one compatible connector port. The state survives chunk reloads.
 */
public final class PCCaseBlockEntity extends BlockEntity {
    private final Map<String, String> installedParts = new LinkedHashMap<>();
    private final Set<String> connectedCables = new LinkedHashSet<>();
    private final Map<String, String> connectedPorts = new LinkedHashMap<>();
    private boolean poweredOn;

    public PCCaseBlockEntity(BlockPos pos, BlockState state) {
        super(ModPCContent.PC_CASE_ENTITY.get(), pos, state);
    }

    public String partInstallError(String slot, String itemId) {
        if (slot == null) return "Неизвестная деталь.";
        if (poweredOn) return "Сначала выключи компьютер.";
        if (installedParts.containsKey(slot)) return "Это место уже занято.";

        if ("motherboard".equals(slot)) {
            if ("motherboard_intel_lga1851".equals(itemId) && hasPart("cpu")
                    && "cpu_amd_am5".equals(getPart("cpu"))) {
                return "Материнская плата LGA1851 несовместима с процессором AMD AM5.";
            }
            if ("motherboard_intel_lga1851".equals(itemId) && hasPart("cpu")
                    && "cpu_amd_am4".equals(getPart("cpu"))) {
                return "Материнская плата LGA1851 несовместима с процессором AMD AM4.";
            }
            if ("motherboard_amd_am5".equals(itemId) && hasPart("cpu")
                    && !"cpu_amd_am5".equals(getPart("cpu")) && !"cpu".equals(getPart("cpu"))) {
                return "Материнская плата AM5 несовместима с установленным процессором.";
            }
            if ("motherboard_amd_am4".equals(itemId) && hasPart("cpu")
                    && !"cpu_amd_am4".equals(getPart("cpu")) && !"cpu".equals(getPart("cpu"))) {
                return "Материнская плата AM4 несовместима с установленным процессором.";
            }
            if ("motherboard_amd_am4".equals(itemId) && hasRamGeneration("ram_ddr5")) {
                return "Материнская плата AM4 поддерживает DDR4, а не DDR5.";
            }
            if (("motherboard_intel_lga1851".equals(itemId) || "motherboard_amd_am5".equals(itemId))
                    && hasRamGeneration("ram_ddr4")) {
                return "Эта материнская плата поддерживает DDR5, а не DDR4.";
            }
        }

        if ("cpu".equals(slot) && hasPart("motherboard")) {
            String board = getPart("motherboard");
            if ("cpu_intel_lga1851".equals(itemId) && !"motherboard_intel_lga1851".equals(board)) {
                return "Этот процессор Intel LGA1851 несовместим с установленной материнской платой.";
            }
            if ("cpu_amd_am5".equals(itemId) && !"motherboard_amd_am5".equals(board)) {
                return "Этот процессор AMD AM5 несовместим с установленной материнской платой.";
            }
            if ("cpu_amd_am4".equals(itemId) && !"motherboard_amd_am4".equals(board)) {
                return "Этот процессор AMD AM4 несовместим с установленной материнской платой.";
            }
        }
        if ("gpu".equals(slot) && hasPart("power_supply")
                && psuWatts(getPart("power_supply")) < requiredPsuWatts(itemId)) {
            return "Для этой видеокарты нужен блок питания минимум на "
                    + requiredPsuWatts(itemId) + " Вт.";
        }
        if ("power_supply".equals(slot) && hasPart("gpu")
                && psuWatts(itemId) < requiredPsuWatts(getPart("gpu"))) {
            return "Этот блок питания слабее требуемых " + requiredPsuWatts(getPart("gpu"))
                    + " Вт для установленной видеокарты.";
        }

        if (isRamSlot(slot) && hasAnyRam() && firstRamId() != null
                && (("ram_ddr4".equals(itemId) && !"ram_ddr4".equals(firstRamId()))
                    || ("ram_ddr5".equals(itemId) && !"ram_ddr5".equals(firstRamId())))) {
            return "Нельзя смешивать DDR4 и DDR5 в одной сборке.";
        }

        if (isRamSlot(slot) && hasPart("motherboard")) {
            String board = getPart("motherboard");
            if ("ram_ddr4".equals(itemId)
                    && ("motherboard_intel_lga1851".equals(board) || "motherboard_amd_am5".equals(board))) {
                return "Память DDR4 не подходит к этой материнской плате. Нужна DDR5.";
            }
            if ("ram_ddr5".equals(itemId) && "motherboard_amd_am4".equals(board)) {
                return "Память DDR5 не подходит к этой материнской плате. Нужна DDR4.";
            }
        }

        return switch (slot) {
            case "motherboard", "power_supply" -> null;
            case "cpu", "ram", "ram_1", "ram_2", "ram_3", "ram_4",
                    "gpu", "ssd", "nvme", "hdd" ->
                    hasPart("motherboard") ? null : "Сначала установи материнскую плату.";
            case "cpu_cooler" ->
                    hasPart("cpu_water_block") ? "Водоблок уже установлен на процессор."
                            : hasPart("cpu") ? null : "Сначала установи процессор.";
            case "cpu_water_block" ->
                    hasPart("cpu_cooler") ? "Сначала освободи крепление от воздушного кулера."
                            : hasPart("cpu") ? null : "Сначала установи процессор.";
            case "thermal_paste" ->
                    hasPart("cpu") ? null : "Сначала установи процессор.";
            case "gpu_water_block" ->
                    hasPart("gpu") ? null : "Сначала установи видеокарту.";
            case "fan_front", "fan_rear", "fan_top", "radiator", "water_pump", "coolant_reservoir",
                    "coolant_tube", "coolant_fitting" ->
                    hasPart("motherboard") ? null : "Сначала установи материнскую плату.";
            default -> "Для этой детали нет монтажного места.";
        };
    }

    private static int psuWatts(String itemId) {
        if (itemId == null) return 0;
        return switch (itemId) {
            case "power_supply_550w" -> 550;
            case "power_supply_650w" -> 650;
            case "power_supply_750w" -> 750;
            case "power_supply_850w" -> 850;
            case "power_supply_1000w" -> 1000;
            case "power_supply_1600w" -> 1600;
            case "power_supply" -> 750;
            default -> 0;
        };
    }

    private static int requiredPsuWatts(String gpuId) {
        if (gpuId == null) return 0;
        return switch (gpuId) {
            case "gpu_rtx_4060" -> 550;
            case "gpu_rtx_4070_super" -> 650;
            case "gpu_rtx_4080_super", "gpu" -> 750;
            case "gpu_rtx_5090" -> 1000;
            case "gpu_rx_7800_xt" -> 650;
            case "gpu_rx_7900_xtx", "gpu_radeon_high_end" -> 850;
            default -> 0;
        };
    }

    public boolean installPart(String slot, String itemId) {
        if (itemId == null || partInstallError(slot, itemId) != null) return false;
        installedParts.put(slot, itemId);
        setChanged();
        return true;
    }

    /** Removes a component only when the player is holding its exact installed variant. */
    public boolean removePart(String slot, String itemId) {
        if (poweredOn || slot == null || itemId == null) return false;
        if (!itemId.equals(installedParts.get(slot))) return false;
        installedParts.remove(slot);
        setChanged();
        return true;
    }

    public boolean hasPart(String slot) {
        return installedParts.containsKey(slot);
    }

    public String getPart(String slot) {
        return installedParts.get(slot);
    }

    public Map<String, String> getInstalledParts() {
        return Map.copyOf(installedParts);
    }

    public String cableConnectError(String cableId, String portId) {
        if (cableId == null || portId == null) return "Не удалось определить кабель или разъём.";
        if (poweredOn) return "Сначала выключи компьютер.";
        if (connectedPorts.containsKey(portId)) return "Этот разъём уже занят.";
        if (!cableFitsPort(cableId, portId)) return "Неподходящий разъём для этого кабеля.";
        if ("cable_pcie_8_pin".equals(cableId) && "gpu_rtx_5090".equals(getPart("gpu"))) {
            return "RTX 5090 требует кабель питания 12V-2x6, а не PCIe 8-pin.";
        }
        return switch (cableId) {
            case "cable_atx_24_pin" ->
                    hasPart("motherboard") && hasPart("power_supply") ? null
                            : "Для ATX 24-pin нужны материнская плата и блок питания.";
            case "cable_eps_8_pin" ->
                    hasPart("cpu") && hasPart("power_supply") ? null
                            : "Для EPS 8-pin нужны процессор и блок питания.";
            case "cable_12v_2x6", "cable_pcie_8_pin" ->
                    hasPart("gpu") && hasPart("power_supply") ? null
                            : "Для питания видеокарты установи GPU и блок питания.";
            case "cable_sata_power", "cable_sata_data" ->
                    (hasPart("ssd") && !"ssd_nvme_m2".equals(getPart("ssd"))) || hasPart("hdd")
                            ? null : "Для SATA-кабеля нужен SATA SSD или HDD. NVMe M.2 подключается без SATA-кабеля.";
            case "cable_fan_pwm" ->
                    hasPart("cpu_cooler") || hasAnyFan() || hasPart("water_pump") ? null
                            : "Сначала установи кулер, помпу или корпусной вентилятор.";
            case "cable_argb" ->
                    hasAnyFan() || hasPart("cpu_cooler") ? null
                            : "Сначала установи компонент с ARGB-подсветкой.";
            case "cable_front_panel", "cable_usb_3", "cable_hd_audio" ->
                    hasPart("motherboard") ? null : "Сначала установи материнскую плату.";
            default -> "Неизвестный тип кабеля.";
        };
    }

    private static boolean cableFitsPort(String cable, String port) {
        return switch (cable) {
            case "cable_atx_24_pin" -> port.equals("atx_24_pin");
            case "cable_eps_8_pin" -> port.equals("eps_8_pin");
            case "cable_12v_2x6", "cable_pcie_8_pin" -> port.equals("gpu_power");
            case "cable_sata_power" -> port.startsWith("sata_power");
            case "cable_sata_data" -> port.startsWith("sata_data");
            case "cable_fan_pwm" -> port.startsWith("fan_pwm");
            case "cable_argb" -> port.startsWith("argb");
            case "cable_front_panel" -> port.equals("front_panel");
            case "cable_usb_3" -> port.equals("usb_3");
            case "cable_hd_audio" -> port.equals("hd_audio");
            default -> false;
        };
    }

    public boolean connect(String cableId, String portId) {
        if (cableConnectError(cableId, portId) != null) return false;
        connectedCables.add(cableId);
        connectedPorts.put(portId, cableId);
        setChanged();
        return true;
    }

    /** Unplugs a cable only when the player is holding the same cable type. */
    public boolean disconnect(String cableId, String portId) {
        if (poweredOn || cableId == null || portId == null) return false;
        if (!cableId.equals(connectedPorts.get(portId))) return false;
        connectedPorts.remove(portId);
        if (!connectedPorts.containsValue(cableId)) connectedCables.remove(cableId);
        setChanged();
        return true;
    }

    public boolean isConnected(String cableId) {
        return connectedCables.contains(cableId);
    }

    public Set<String> getConnectedCables() {
        return Set.copyOf(connectedCables);
    }

    public Map<String, String> getConnectedPorts() {
        return Map.copyOf(connectedPorts);
    }

    public boolean isPoweredOn() {
        return poweredOn;
    }

    /** Returns the first missing component or cable needed for a safe boot. */
    public String missingRequirement() {
        String[] requiredParts = {"motherboard", "cpu", "power_supply"};
        for (String part : requiredParts) {
            if (!hasPart(part)) {
                return switch (part) {
                    case "motherboard" -> "материнская плата";
                    case "cpu" -> "процессор";
                    case "ram" -> "оперативная память";
                    case "power_supply" -> "блок питания";
                    case "cpu_cooler" -> "охлаждение процессора";
                    default -> part;
                };
            }
        }

        if (!hasAnyRam()) return "оперативная память";

        if (!hasPart("cpu_cooler") && !hasPart("cpu_water_block")) {
            return "охлаждение процессора";
        }
        if ((hasPart("cpu_cooler") || hasPart("cpu_water_block"))
                && !hasPart("thermal_paste")) {
            return "термопаста";
        }
        if (hasPart("cpu_water_block") || hasPart("gpu_water_block")) {
            if (!hasPart("radiator")) return "радиатор жидкостного охлаждения";
            if (!hasPart("water_pump")) return "помпа водяного охлаждения";
            if (!hasPart("coolant_reservoir")) return "резервуар охлаждающей жидкости";
            if (!hasPart("coolant_tube")) return "трубка жидкостного охлаждения";
            if (!hasPart("coolant_fitting")) return "фитинги жидкостного охлаждения";
        }

        if (hasPart("gpu") && hasPart("power_supply")
                && psuWatts(getPart("power_supply")) < requiredPsuWatts(getPart("gpu"))) {
            return "блок питания не соответствует мощности видеокарты";
        }
        if (!isConnected("cable_atx_24_pin")) return "кабель ATX 24-pin";
        if (!isConnected("cable_eps_8_pin")) return "кабель EPS 8-pin";
        if (!isConnected("cable_front_panel")) return "кабель передней панели (кнопка питания)";
        if ("gpu_rtx_5090".equals(getPart("gpu"))) {
            if (!isConnected("cable_12v_2x6")) return "кабель 12V-2x6 для RTX 5090";
        } else if (hasPart("gpu") && !isConnected("cable_12v_2x6")
                && !isConnected("cable_pcie_8_pin")) {
            return "питание видеокарты (12V-2x6 или PCIe 8-pin)";
        }
        int sataDrives = ((hasPart("ssd") && !"ssd_nvme_m2".equals(getPart("ssd"))) ? 1 : 0)
                + (hasPart("hdd") ? 1 : 0);
        if (countConnected("cable_sata_power") < sataDrives) return "кабель питания SATA для каждого накопителя";
        if (countConnected("cable_sata_data") < sataDrives) return "кабель данных SATA для каждого накопителя";
        int coolingDevices = countFans() + (hasPart("cpu_cooler") ? 1 : 0)
                + (hasPart("water_pump") ? 1 : 0);
        if (coolingDevices > 0 && countConnected("cable_fan_pwm") < coolingDevices) {
            return "кабель PWM для каждого кулера, вентилятора и помпы";
        }
        return null;
    }

    private void syncPoweredBlockState() {
        if (level != null && getBlockState().hasProperty(PCCaseBlock.POWERED)) {
            level.setBlock(worldPosition,
                    getBlockState().setValue(PCCaseBlock.POWERED, poweredOn), 3);
        }
    }

    public boolean togglePower() {
        if (poweredOn) {
            poweredOn = false;
            setChanged();
            syncPoweredBlockState();
            return true;
        }
        if (missingRequirement() != null) return false;
        poweredOn = true;
        setChanged();
        syncPoweredBlockState();
        return true;
    }

    private boolean isRamSlot(String slot) {
        return "ram".equals(slot) || slot.startsWith("ram_");
    }

    private boolean hasAnyRam() {
        return hasPart("ram") || hasPart("ram_1") || hasPart("ram_2")
                || hasPart("ram_3") || hasPart("ram_4");
    }

    private boolean hasRamGeneration(String generation) {
        for (String slot : new String[] {"ram", "ram_1", "ram_2", "ram_3", "ram_4"}) {
            if (generation.equals(getPart(slot))) return true;
        }
        return false;
    }

    private String firstRamId() {
        for (String slot : new String[] {"ram_1", "ram_2", "ram_3", "ram_4", "ram"}) {
            if (hasPart(slot)) return getPart(slot);
        }
        return null;
    }

    private int countRamSticks() {
        int count = 0;
        for (String slot : new String[] {"ram", "ram_1", "ram_2", "ram_3", "ram_4"}) {
            if (hasPart(slot)) count++;
        }
        return count;
    }

    private boolean hasAnyFan() {
        return hasPart("fan_front") || hasPart("fan_rear") || hasPart("fan_top");
    }

    private int countFans() {
        int count = 0;
        if (hasPart("fan_front")) count++;
        if (hasPart("fan_rear")) count++;
        if (hasPart("fan_top")) count++;
        return count;
    }

    private int countConnected(String cableId) {
        int count = 0;
        for (String value : connectedPorts.values()) {
            if (cableId.equals(value)) count++;
        }
        return count;
    }

    private int performanceScore() {
        int score = switch (getPart("cpu") == null ? "" : getPart("cpu")) {
            case "cpu_intel_lga1851" -> 95;
            case "cpu_amd_am5" -> 92;
            case "cpu_amd_am4" -> 72;
            case "cpu" -> 50;
            default -> 0;
        };
        score += switch (getPart("gpu") == null ? "" : getPart("gpu")) {
            case "gpu_rtx_4060" -> 62;
            case "gpu_rtx_4070_super" -> 78;
            case "gpu_rtx_4080_super" -> 90;
            case "gpu_rtx_5090" -> 100;
            case "gpu_rx_7800_xt" -> 78;
            case "gpu_rx_7900_xtx", "gpu_radeon_high_end" -> 88;
            case "gpu" -> 55;
            default -> 0;
        };
        String ramId = firstRamId();
        score += switch (ramId == null ? "" : ramId) {
            case "ram_ddr5" -> 20;
            case "ram_ddr4" -> 15;
            case "ram" -> 10;
            default -> 0;
        };
        score += Math.max(0, countRamSticks() - 1) * 5;
        score += hasPart("nvme") ? 20 : hasPart("ssd") ? 12 : hasPart("hdd") ? 5 : 0;
        return score;
    }

    private String performanceTier(int score) {
        if (score >= 190) return "Энтузиаст";
        if (score >= 145) return "Игровой";
        if (score >= 90) return "Средний";
        return "Начальный";
    }

    public String getAssemblySummary() {
        int score = performanceScore();
        return "CPU: " + installedParts.getOrDefault("cpu", "—")
                + ", GPU: " + installedParts.getOrDefault("gpu", "—")
                + ", планки RAM: " + countRamSticks() + " (" + (firstRamId() == null ? "—" : firstRamId()) + ")"
                + ", накопители: " + (hasPart("ssd") || hasPart("nvme") || hasPart("hdd") ? "установлены" : "нет")
                + ", вентиляторы: " + countFans()
                + ", кабели: " + connectedPorts.size()
                + ", рейтинг сборки: " + score + " (" + performanceTier(score) + ")";
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag parts = new CompoundTag();
        installedParts.forEach(parts::putString);
        tag.put("InstalledParts", parts);

        // Keep the old key for worlds created by earlier PC Builder builds.
        tag.putString("ConnectedCables", String.join(",", connectedCables));
        CompoundTag ports = new CompoundTag();
        connectedPorts.forEach(ports::putString);
        tag.put("ConnectedPorts", ports);
        tag.putBoolean("PoweredOn", poweredOn);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        installedParts.clear();
        CompoundTag parts = tag.getCompound("InstalledParts");
        for (String key : parts.getAllKeys()) {
            installedParts.put(key, parts.getString(key));
        }

        connectedCables.clear();
        String cables = tag.getString("ConnectedCables");
        if (!cables.isBlank()) {
            for (String cable : cables.split(",")) connectedCables.add(cable);
        }
        connectedPorts.clear();
        CompoundTag ports = tag.getCompound("ConnectedPorts");
        for (String key : ports.getAllKeys()) {
            connectedPorts.put(key, ports.getString(key));
        }
        // Migrate cable-only saves from early builds to their first physical port.
        if (connectedPorts.isEmpty()) {
            for (String cable : connectedCables) {
                String legacyPort = switch (cable) {
                    case "cable_atx_24_pin" -> "atx_24_pin";
                    case "cable_eps_8_pin" -> "eps_8_pin";
                    case "cable_12v_2x6", "cable_pcie_8_pin" -> "gpu_power";
                    case "cable_sata_power" -> "sata_power_1";
                    case "cable_sata_data" -> "sata_data_1";
                    case "cable_fan_pwm" -> "fan_pwm_1";
                    case "cable_argb" -> "argb_1";
                    case "cable_front_panel" -> "front_panel";
                    case "cable_usb_3" -> "usb_3";
                    case "cable_hd_audio" -> "hd_audio";
                    default -> null;
                };
                if (legacyPort != null) connectedPorts.put(legacyPort, cable);
            }
        }
        poweredOn = tag.getBoolean("PoweredOn");
    }
}
