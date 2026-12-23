package com.qqhuaweisan.modpc;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class PCFurnitureBlock extends Block implements EntityBlock {
    public enum Kind { MONITOR, CHAIR, KEYBOARD, MOUSE }
    private static final VoxelShape MONITOR_SHAPE = Shapes.or(box(1,7,3,15,16,7), box(7,1,6,9,7,8), box(4,0,7,12,1,12));
    private static final VoxelShape CHAIR_SHAPE = Shapes.or(box(3,7,4,13,9,13), box(3,9,11,13,16,13), box(2,5,7,4,8,9), box(12,5,7,14,8,9), box(7,1,7,9,7,9), box(1,0,1,15,1,15));
    private static final VoxelShape KEYBOARD_SHAPE = box(1,0,3,15,2,13);
    private static final VoxelShape MOUSE_SHAPE = box(5,0,4,11,2,12);
    private final Kind kind;

    public PCFurnitureBlock(Kind kind) {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(1.5F).noOcclusion());
        this.kind = kind;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return kind == Kind.MONITOR ? new PCFurnitureBlockEntity(pos, state) : null;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (kind) {
            case MONITOR -> MONITOR_SHAPE;
            case CHAIR -> CHAIR_SHAPE;
            case KEYBOARD -> KEYBOARD_SHAPE;
            case MOUSE -> MOUSE_SHAPE;
        };
    }
}
