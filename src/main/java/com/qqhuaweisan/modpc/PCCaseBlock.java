package com.qqhuaweisan.modpc;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public final class PCCaseBlock extends BaseEntityBlock {
    public static final MapCodec<PCCaseBlock> CODEC = MapCodec.unit(PCCaseBlock::new);

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    public PCCaseBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                .strength(3.0F).requiresCorrectToolForDrops());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PCCaseBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PCCaseBlockEntity pc)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        String cable = cableId(stack);
        String slot = partSlot(stack);
        if (cable == null && slot == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (!level.isClientSide) {
            if (pc.isPoweredOn()) {
                player.displayClientMessage(Component.literal("Сначала выключи компьютер."), true);
                return ItemInteractionResult.SUCCESS;
            }

            boolean accepted;
            if (cable != null) {
                accepted = pc.connect(cable);
                player.displayClientMessage(Component.literal(accepted
                        ? "Подключён кабель: " + cable
                        : "Этот кабель уже подключён."), true);
            } else {
                accepted = pc.installPart(slot, partId(stack));
                player.displayClientMessage(Component.literal(accepted
                        ? "Установлен компонент: " + partId(stack)
                        : "Слот «" + slot + "» уже занят."), true);
            }

            if (accepted && !player.getAbilities().instabuild) stack.shrink(1);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PCCaseBlockEntity pc)) return InteractionResult.PASS;

        if (!level.isClientSide) {
            if (pc.isPoweredOn()) {
                pc.togglePower();
                player.displayClientMessage(Component.literal("ПК выключен."), false);
            } else {
                String missing = pc.missingRequirement();
                if (missing != null) {
                    player.displayClientMessage(Component.literal(
                            "ПК не запускается. Не хватает: " + missing + ". " + pc.getAssemblySummary()), false);
                } else {
                    pc.togglePower();
                    player.displayClientMessage(Component.literal(
                            "ПК успешно включён! " + pc.getAssemblySummary()), false);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    private static String partSlot(ItemStack stack) {
        if (stack.is(ModPCContent.MOTHERBOARD.get())) return "motherboard";
        if (stack.is(ModPCContent.CPU.get())) return "cpu";
        if (stack.is(ModPCContent.GPU.get())) return "gpu";
        if (stack.is(ModPCContent.RAM.get())) return "ram";
        if (stack.is(ModPCContent.SSD.get())) return "ssd";
        if (stack.is(ModPCContent.POWER_SUPPLY.get())) return "power_supply";
        if (stack.is(ModPCContent.CPU_COOLER.get())) return "cpu_cooler";
        if (stack.is(ModPCContent.FAN.get())) return "fan";
        if (stack.is(ModPCContent.RADIATOR.get())) return "radiator";
        if (stack.is(ModPCContent.WATER_PUMP.get())) return "water_pump";
        if (stack.is(ModPCContent.CPU_WATER_BLOCK.get())) return "cpu_water_block";
        if (stack.is(ModPCContent.GPU_WATER_BLOCK.get())) return "gpu_water_block";
        if (stack.is(ModPCContent.COOLANT_RESERVOIR.get())) return "coolant_reservoir";
        if (stack.is(ModPCContent.COOLANT_TUBE.get())) return "coolant_tube";
        if (stack.is(ModPCContent.COOLANT_FITTING.get())) return "coolant_fitting";
        if (stack.is(ModPCContent.THERMAL_PASTE.get())) return "thermal_paste";
        return null;
    }

    private static String partId(ItemStack stack) {
        String slot = partSlot(stack);
        return slot == null ? "unknown" : slot;
    }

    @Nullable
    private static String cableId(ItemStack stack) {
        if (stack.is(ModPCContent.CABLE_ATX_24_PIN.get())) return "cable_atx_24_pin";
        if (stack.is(ModPCContent.CABLE_EPS_8_PIN.get())) return "cable_eps_8_pin";
        if (stack.is(ModPCContent.CABLE_12V_2X6.get())) return "cable_12v_2x6";
        if (stack.is(ModPCContent.CABLE_SATA_POWER.get())) return "cable_sata_power";
        if (stack.is(ModPCContent.CABLE_SATA_DATA.get())) return "cable_sata_data";
        if (stack.is(ModPCContent.CABLE_FAN_PWM.get())) return "cable_fan_pwm";
        if (stack.is(ModPCContent.CABLE_PCIE_8_PIN.get())) return "cable_pcie_8_pin";
        if (stack.is(ModPCContent.CABLE_ARGB.get())) return "cable_argb";
        if (stack.is(ModPCContent.CABLE_FRONT_PANEL.get())) return "cable_front_panel";
        if (stack.is(ModPCContent.CABLE_USB_3.get())) return "cable_usb_3";
        if (stack.is(ModPCContent.CABLE_HD_AUDIO.get())) return "cable_hd_audio";
        return null;
    }
}
