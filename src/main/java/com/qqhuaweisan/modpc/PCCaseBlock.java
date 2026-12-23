package com.qqhuaweisan.modpc;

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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.state.BlockBehaviour;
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
        String id = cableId(stack);
        if (id == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            if (pc.connect(id)) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                player.displayClientMessage(Component.literal("Кабель подключён: " + id), true);
            } else {
                player.displayClientMessage(Component.literal("Этот кабель уже подключён."), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PCCaseBlockEntity pc)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (pc.isPoweredOn()) {
                pc.togglePower();
                player.displayClientMessage(Component.literal("ПК выключен."), true);
            } else {
                String missing = pc.missingConnection();
                if (missing != null) {
                    player.displayClientMessage(Component.literal("ПК не запускается! Не подключено: " + missing), false);
                } else {
                    pc.togglePower();
                    player.displayClientMessage(Component.literal("ПК запущен! Все обязательные кабели подключены."), false);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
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
