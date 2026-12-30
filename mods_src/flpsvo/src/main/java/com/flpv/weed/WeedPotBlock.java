package com.flpv.weed;

import com.flpv.block.FLPVBlocks;
import com.flpv.block.entity.FLPVBlockEntities;
import com.flpv.item.FLPVItems;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class WeedPotBlock extends BaseEntityBlock {
   public static final int SOIL_EMPTY = 0;
   public static final int SOIL_HALF = 1;
   public static final int SOIL_FULL = 2;
   public static final int SOIL_POISON = 3;
   public static final IntegerProperty SOIL = IntegerProperty.create("soil", 0, 3);
   public static final BooleanProperty WET = BooleanProperty.create("wet");
   public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 4);
   public static final BooleanProperty PLANTED = BooleanProperty.create("planted");
   public static final BooleanProperty DEAD = BooleanProperty.create("dead");
   private static final VoxelShape SHAPE = Block.box(2.5, 0.0, 2.5, 13.5, 9.0, 13.5);

   public WeedPotBlock(Properties var1) {
      super(var1);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(SOIL, 0)).setValue(WET, false))
                  .setValue(STAGE, 0))
               .setValue(PLANTED, false))
            .setValue(DEAD, false)
      );
   }

   public static Set<String> hiddenBones(BlockState var0, boolean var1) {
      int var2 = (Integer)var0.getValue(SOIL);
      int var3 = var2 == 2 ? (Integer)var0.getValue(STAGE) : 0;
      boolean var4 = (Boolean)var0.getValue(WET);
      HashSet var5 = new HashSet();
      if (var2 != 1) {
         var5.add("soil_half");
      }

      if (var2 != 2 || var4) {
         var5.add("soil_full");
      }

      if (var2 != 2 || !var4) {
         var5.add("soil_wet");
      }

      if (var2 != 3) {
         var5.add("soil_poison");
      }

      if (var2 != 2 || !(Boolean)var0.getValue(PLANTED) || var3 != 0) {
         var5.add("seed_mound");
      }

      if (!(Boolean)var0.getValue(DEAD)) {
         var5.add("plant_dead");
      }

      for (int var6 = 1; var6 <= 4; var6++) {
         if (var6 != var3 || var1) {
            var5.add("plant_" + var6);
         }

         if (var6 != var3 || !var1) {
            var5.add("tobacco_" + var6);
         }
      }

      return var5;
   }

   public static BlockState stateOf(ItemStack var0) {
      BlockState var1 = ((Block)FLPVBlocks.WEED_POT.get()).defaultBlockState();
      CompoundTag var2 = var0.getTagElement("BlockStateTag");
      if (var2 == null) {
         return var1;
      } else {
         try {
            var1 = (BlockState)var1.setValue(SOIL, Math.max(0, Math.min(3, Integer.parseInt(var2.getString("soil")))));
         } catch (NumberFormatException var5) {
         }

         try {
            var1 = (BlockState)var1.setValue(STAGE, Math.max(0, Math.min(4, Integer.parseInt(var2.getString("stage")))));
         } catch (NumberFormatException var4) {
         }

         return (BlockState)((BlockState)((BlockState)var1.setValue(WET, "true".equals(var2.getString("wet"))))
               .setValue(PLANTED, "true".equals(var2.getString("planted"))))
            .setValue(DEAD, "true".equals(var2.getString("dead")));
      }
   }

   public static ItemStack itemOf(BlockState var0, BlockEntity var1) {
      ItemStack var2 = new ItemStack((ItemLike)FLPVItems.WEED_POT.get());
      if (!var0.equals(var0.getBlock().defaultBlockState())) {
         CompoundTag var3 = var2.getOrCreateTagElement("BlockStateTag");
         var3.putString("soil", String.valueOf(var0.getValue(SOIL)));
         var3.putString("wet", String.valueOf(var0.getValue(WET)));
         var3.putString("stage", String.valueOf(var0.getValue(STAGE)));
         var3.putString("planted", String.valueOf(var0.getValue(PLANTED)));
         var3.putString("dead", String.valueOf(var0.getValue(DEAD)));
      }

      if (var1 instanceof WeedGeoBlockEntity var5) {
         CompoundTag var4 = var5.saveWithoutMetadata();
         if (!var4.isEmpty()) {
            var2.getOrCreateTag().put("BlockEntityTag", var4);
         }
      }

      return var2;
   }

   public List<ItemStack> getDrops(BlockState var1, Builder var2) {
      return List.of(itemOf(var1, (BlockEntity)var2.getOptionalParameter(LootContextParams.BLOCK_ENTITY)));
   }

   public ItemStack getCloneItemStack(BlockGetter var1, BlockPos var2, BlockState var3) {
      return itemOf(var3, var1.getBlockEntity(var2));
   }

   public void setPlacedBy(Level var1, BlockPos var2, BlockState var3, LivingEntity var4, ItemStack var5) {
      super.setPlacedBy(var1, var2, var3, var4, var5);
      if (!var1.isClientSide && var4 instanceof Player var6 && var1.getBlockEntity(var2) instanceof WeedGeoBlockEntity var7 && var7.owner() == null) {
         var7.setOwner(var6.getUUID());
      }
   }

   public InteractionResult use(BlockState var1, Level var2, BlockPos var3, Player var4, InteractionHand var5, BlockHitResult var6) {
      if (var5 != InteractionHand.MAIN_HAND || !var4.getMainHandItem().isEmpty() || var4.isShiftKeyDown()) {
         return InteractionResult.PASS;
      } else if (var2.isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (!WeedGuard.mayTake(var4, var2, var3)) {
         return InteractionResult.CONSUME;
      } else {
         ItemStack var7 = itemOf(var1, var2.getBlockEntity(var3));
         var2.removeBlock(var3, false);
         var4.setItemInHand(InteractionHand.MAIN_HAND, var7);
         var2.playSound(null, var3, SoundEvents.DECORATED_POT_HIT, SoundSource.BLOCKS, 0.8F, 1.0F);
         boolean var8 = (Integer)stateOf(var7).getValue(SOIL) != 0;
         WeedNotes.info(var4, var7.getItem(), "ГОРШОК В РУКАХ", "ПКМ — поставить", var8 ? "ЛКМ на улице — высыпать землю" : "");
         return InteractionResult.CONSUME;
      }
   }

   static void dump(Level var0, double var1, double var3, double var5) {
      var0.playSound(null, var1, var3, var5, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F);
      if (var0 instanceof ServerLevel var7) {
         var7.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState()), var1, var3, var5, 24, 0.25, 0.15, 0.25, 0.05);
      }
   }

   public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
      return new WeedGeoBlockEntity(var1, var2);
   }

   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level var1, BlockState var2, BlockEntityType<T> var3) {
      return var1.isClientSide ? null : createTickerHelper(var3, (BlockEntityType)FLPVBlockEntities.WEED_GEO.get(), WeedGeoBlockEntity::serverTick);
   }

   public RenderShape getRenderShape(BlockState var1) {
      return RenderShape.INVISIBLE;
   }

   public VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      return SHAPE;
   }

   protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> var1) {
      var1.add(new Property[]{SOIL, WET, STAGE, PLANTED, DEAD});
   }
}
