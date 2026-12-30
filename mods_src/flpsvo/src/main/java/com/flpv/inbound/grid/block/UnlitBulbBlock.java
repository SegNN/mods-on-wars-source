package com.flpv.inbound.grid.block;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;

public class UnlitBulbBlock extends Block implements Unlit {
   private final Supplier<Block> lit;

   public UnlitBulbBlock(Properties var1, Supplier<Block> var2) {
      super(var1);
      this.lit = var2;
      this.registerDefaultState((BlockState)((BlockState)this.defaultBlockState().setValue(BlockStateProperties.LIT, false)).setValue(BlockStateProperties.POWERED, false));
   }

   public void createBlockStateDefinition(Builder<Block, BlockState> var1) {
      var1.add(new Property[]{BlockStateProperties.LIT, BlockStateProperties.POWERED});
   }

   public boolean hasAnalogOutputSignal(BlockState var1) {
      return true;
   }

   public int getAnalogOutputSignal(BlockState var1, Level var2, BlockPos var3) {
      return var1.getValue(BlockStateProperties.LIT) ? 15 : 0;
   }

   @Override
   public Block lit() {
      return this.lit.get();
   }

   public MutableComponent getName() {
      return Unlit.name(this.lit);
   }

   public void onPlace(BlockState var1, Level var2, BlockPos var3, BlockState var4, boolean var5) {
      super.onPlace(var1, var2, var3, var4, var5);
      Unlit.placed(var1, var2, var3, var4);
   }

   public void neighborChanged(BlockState var1, Level var2, BlockPos var3, Block var4, BlockPos var5, boolean var6) {
      super.neighborChanged(var1, var2, var3, var4, var5, var6);
      Unlit.neighborChanged(var1, var2, var3);
   }

   public boolean isRandomlyTicking(BlockState var1) {
      return true;
   }

   public void randomTick(BlockState var1, ServerLevel var2, BlockPos var3, RandomSource var4) {
      Unlit.randomTick(var1, var2, var3);
   }

   public ItemStack getCloneItemStack(BlockGetter var1, BlockPos var2, BlockState var3) {
      return Unlit.clone(this.lit);
   }
}
