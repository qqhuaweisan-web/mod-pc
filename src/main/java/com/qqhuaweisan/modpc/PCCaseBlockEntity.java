package com.qqhuaweisan.modpc;

import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class PCCaseBlockEntity extends BlockEntity {
    private final Set<String> connected = new LinkedHashSet<>();
    private boolean poweredOn;

    public PCCaseBlockEntity(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        super(ModPCContent.PC_CASE_ENTITY.get(), pos, state);
    }

    public boolean connect(String cableId) {
        if (connected.contains(cableId)) return false;
        connected.add(cableId);
        setChanged();
        return true;
    }

    public boolean isConnected(String cableId) {
        return connected.contains(cableId);
    }

    public boolean isPoweredOn() {
        return poweredOn;
    }

    public String missingConnection() {
        String[][] required = {
            {"cable_atx_24_pin", "24-pin ATX: питание материнской платы"},
            {"cable_eps_8_pin", "EPS 8-pin: питание процессора"},
            {"cable_12v_2x6", "12V-2x6: питание видеокарты"},
            {"cable_sata_power", "SATA Power: питание SSD"},
            {"cable_sata_data", "SATA Data: передача данных SSD"},
            {"cable_fan_pwm", "PWM: питание/управление кулером"}
        };
        for (String[] entry : required) {
            if (!connected.contains(entry[0])) return entry[1];
        }
        return null;
    }

    public boolean togglePower() {
        if (poweredOn) {
            poweredOn = false;
            setChanged();
            return true;
        }
        if (missingConnection() != null) return false;
        poweredOn = true;
        setChanged();
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("ConnectedCables", String.join(",", connected));
        tag.putBoolean("PoweredOn", poweredOn);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        connected.clear();
        String value = tag.getString("ConnectedCables");
        if (!value.isBlank()) {
            for (String cable : value.split(",")) connected.add(cable);
        }
        poweredOn = tag.getBoolean("PoweredOn");
    }
}
