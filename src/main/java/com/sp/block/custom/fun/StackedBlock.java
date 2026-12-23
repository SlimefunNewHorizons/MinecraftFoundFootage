package com.sp.block.custom.fun;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;

/**
 * Something as tall as it is stacked, with a foot and a head of its own: the columns and the curtain of Level FUN.
 */
public class StackedBlock extends Block {
    public enum Part implements StringIdentifiable {
        BOTTOM, MIDDLE, TOP;

        @Override
        public String asString() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Part> PART = EnumProperty.of("part", Part.class);
    /**
     * The way it is wide.
     */
    public static final EnumProperty<Direction.Axis> AXIS = Properties.HORIZONTAL_AXIS;

    private final VoxelShape alongX;
    private final VoxelShape alongZ;

    public StackedBlock(Settings settings, VoxelShape alongX, VoxelShape alongZ) {
        super(settings);
        this.alongX = alongX;
        this.alongZ = alongZ;
        this.setDefaultState(this.getDefaultState().with(PART, Part.MIDDLE).with(AXIS, Direction.Axis.X));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(PART, AXIS);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState state = this.getDefaultState().with(AXIS, ctx.getHorizontalPlayerFacing().rotateYClockwise().getAxis());
        return state.with(PART, this.part(ctx.getWorld(), ctx.getBlockPos()));
    }

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState, WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        return direction.getAxis() == Direction.Axis.Y ? state.with(PART, this.part(world, pos)) : state;
    }

    private Part part(BlockView world, BlockPos pos) {
        if (!world.getBlockState(pos.down()).isOf(this)) return Part.BOTTOM;
        return world.getBlockState(pos.up()).isOf(this) ? Part.MIDDLE : Part.TOP;
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(AXIS) == Direction.Axis.X ? this.alongX : this.alongZ;
    }
}
