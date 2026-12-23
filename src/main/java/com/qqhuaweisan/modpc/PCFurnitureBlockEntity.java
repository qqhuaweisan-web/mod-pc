package com.qqhuaweisan.modpc;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Client-rendered browser surface attached to the Odyssey monitor. */
public final class PCFurnitureBlockEntity extends BlockEntity {
    public PCFurnitureBlockEntity(BlockPos pos, BlockState state) {
        super(ModPCContent.PC_FURNITURE_ENTITY.get(), pos, state);
    }
}
