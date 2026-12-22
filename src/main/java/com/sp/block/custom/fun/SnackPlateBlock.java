package com.sp.block.custom.fun;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * A plate with a cupcake in the safe rooms of Level FUN. Eating it gives a short burst of speed; the plate stays
 * empty until the maze is built again.
 */
public class SnackPlateBlock extends Block {
    public static final int SPEED_TICKS = 160;
    public static final int SPEED_AMPLIFIER = 1;
    public static final BooleanProperty HAS_SNACK = BooleanProperty.of("has_snack");
    private static final VoxelShape SHAPE = Block.createCuboidShape(3, 0, 3, 13, 5, 13);

    public SnackPlateBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.getDefaultState().with(HAS_SNACK, true));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(HAS_SNACK);
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!state.get(HAS_SNACK)) {
            return ActionResult.PASS;
        }
        if (!world.isClient()) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, SPEED_TICKS, SPEED_AMPLIFIER));
            world.playSound(null, pos, SoundEvents.ENTITY_GENERIC_EAT, SoundCategory.PLAYERS, 1.0f, 1.0f);
            world.setBlockState(pos, state.with(HAS_SNACK, false));
        }
        return ActionResult.success(world.isClient());
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }
}
