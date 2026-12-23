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
 * Persistent assembly state for one PC chassis.
 * Parts and cables are stored independently so the case survives chunk reloads.
 */
public final class PCCaseBlockEntity extends BlockEntity {
    private final Map<String, String> installedParts = new LinkedHashMap<>();
    private final Set<String> connectedCables = new LinkedHashSet<>();
    private boolean poweredOn;

    public PCCaseBlockEntity(BlockPos pos, BlockState state) {
        super(ModPCContent.PC_CASE_ENTITY.get(), pos, state);
    }

    public boolean installPart(String slot, String itemId) {
        if (slot == null || itemId == null || installedParts.containsKey(slot) || poweredOn) {
            return false;
        }
        installedParts.put(slot, itemId);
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

    public boolean connect(String cableId) {
        if (cableId == null || poweredOn || !connectedCables.add(cableId)) {
            return false;
        }
        setChanged();
        return true;
    }

    public boolean isConnected(String cableId) {
        return connectedCables.contains(cableId);
    }

    public Set<String> getConnectedCables() {
        return Set.copyOf(connectedCables);
    }

    public boolean isPoweredOn() {
        return poweredOn;
    }

    /**
     * Checks only the cables required by the parts actually installed.
     * A GPU power cable and SATA cables are not demanded when those devices
     * are not installed.
     */
    public String missingRequirement() {
        String[] requiredParts = {"motherboard", "cpu", "ram", "power_supply", "cpu_cooler"};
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

        if (!isConnected("cable_atx_24_pin")) return "кабель ATX 24-pin";
        if (!isConnected("cable_eps_8_pin")) return "кабель EPS 8-pin";

        if (hasPart("gpu")
                && !isConnected("cable_12v_2x6")
                && !isConnected("cable_pcie_8_pin")) {
            return "питание видеокарты (12V-2x6 или PCIe 8-pin)";
        }

        if (hasPart("ssd")) {
            if (!isConnected("cable_sata_power")) return "питание SATA накопителя";
            if (!isConnected("cable_sata_data")) return "кабель данных SATA";
        }

        if ((hasPart("cpu_cooler") || hasPart("fan")) && !isConnected("cable_fan_pwm")) {
            return "кабель вентилятора PWM";
        }

        return null;
    }

    public boolean togglePower() {
        if (poweredOn) {
            poweredOn = false;
            setChanged();
            return true;
        }
        if (missingRequirement() != null) return false;
        poweredOn = true;
        setChanged();
        return true;
    }

    public String getAssemblySummary() {
        return "Комплектующие: " + installedParts.size() + ", кабели: " + connectedCables.size();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag parts = new CompoundTag();
        installedParts.forEach(parts::putString);
        tag.put("InstalledParts", parts);
        tag.putString("ConnectedCables", String.join(",", connectedCables));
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
        poweredOn = tag.getBoolean("PoweredOn");
    }
}
