package dev.mcsrts.block;

import dev.mcsrts.TeamColor;
import dev.mcsrts.server.PveWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class SpawnPadBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0);
    private final PveWorldData.MarkerType markerType;

    SpawnPadBlock(TeamColor team, BlockBehaviour.Properties properties) {
        super(properties);
        this.markerType = team == TeamColor.BLUE ? PveWorldData.MarkerType.BLUE : PveWorldData.MarkerType.RED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(this) && level instanceof ServerLevel serverLevel) {
            PveWorldData.get(serverLevel).addMarker(this.markerType, pos);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!newState.is(this) && level instanceof ServerLevel serverLevel) {
            PveWorldData.get(serverLevel).removeMarker(pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
