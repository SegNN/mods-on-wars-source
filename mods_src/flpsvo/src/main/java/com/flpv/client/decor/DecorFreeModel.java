package com.flpv.client.decor;

import com.flpv.decor.DecorFreeBlockEntity;
import com.flpv.decor.DecorPiece;
import com.flpv.decor.FLPVDecor;
import com.google.common.collect.UnmodifiableIterator;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.event.ModelEvent.ModifyBakingResult;
import net.minecraftforge.client.model.IDynamicBakedModel;
import net.minecraftforge.client.model.IQuadTransformer;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

public final class DecorFreeModel implements IDynamicBakedModel {
   private static final Direction[] SIDES = new Direction[]{
      Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null
   };
   private final BakedModel empty;

   private DecorFreeModel(BakedModel var1) {
      this.empty = var1;
   }

   static BakedModel of(DecorPiece var0) {
      return Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getBlockModel(var0.look());
   }

   public List<BakedQuad> getQuads(BlockState var1, Direction var2, RandomSource var3, ModelData var4, RenderType var5) {
      List<DecorPiece> var6 = (List<DecorPiece>)var4.get(DecorFreeBlockEntity.PIECES);
      if (var2 == null && var6 != null && !var6.isEmpty()) {
         DecorPiece var7 = var5 == null ? DecorAim.piece() : null;
         if (var7 != null && !var6.contains(var7)) {
            var7 = null;
         }

         ArrayList var8 = new ArrayList();

         for (DecorPiece var10 : var6) {
            if (var7 == null || var10 == var7) {
               BakedModel var11 = of(var10);
               if (var5 == null || var11.getRenderTypes(var10.look(), var3, ModelData.EMPTY).contains(var5)) {
                  for (Direction var15 : SIDES) {
                     for (BakedQuad var17 : var11.getQuads(var10.look(), var15, var3, ModelData.EMPTY, var5)) {
                        var8.add(turned(var17, var10));
                     }
                  }
               }
            }
         }

         return var8;
      } else {
         return List.of();
      }
   }

   private static BakedQuad turned(BakedQuad var0, DecorPiece var1) {
      int[] var2 = (int[])var0.getVertices().clone();
      double[] var3 = new double[3];
      Direction var4 = null;

      for (int var5 = 0; var5 < 4; var5++) {
         int var6 = var5 * IQuadTransformer.STRIDE + IQuadTransformer.POSITION;
         int var7 = var5 * IQuadTransformer.STRIDE + IQuadTransformer.NORMAL;
         var1.point(Float.intBitsToFloat(var2[var6]) * 16.0, Float.intBitsToFloat(var2[var6 + 1]) * 16.0, Float.intBitsToFloat(var2[var6 + 2]) * 16.0, var3);

         for (int var8 = 0; var8 < 3; var8++) {
            var2[var6 + var8] = Float.floatToRawIntBits((float)(var3[var8] / 16.0));
         }

         if ((var2[var7] & 16777215) != 0) {
            var1.turn((byte)var2[var7], (byte)(var2[var7] >> 8), (byte)(var2[var7] >> 16), var3);
            if (var4 == null) {
               var4 = Direction.getNearest(var3[0], var3[1], var3[2]);
            }

            var2[var7] = var2[var7] & 0xFF000000
               | (int)Math.round(var3[0]) & 0xFF
               | ((int)Math.round(var3[1]) & 0xFF) << 8
               | ((int)Math.round(var3[2]) & 0xFF) << 16;
         }
      }

      if (var4 == null) {
         Direction var9 = var0.getDirection();
         var1.turn(var9.getStepX(), var9.getStepY(), var9.getStepZ(), var3);
         var4 = Direction.getNearest(var3[0], var3[1], var3[2]);
      }

      return new BakedQuad(var2, var0.getTintIndex(), var4, var0.getSprite(), var0.isShade(), var0.hasAmbientOcclusion());
   }

   public ChunkRenderTypeSet getRenderTypes(BlockState var1, RandomSource var2, ModelData var3) {
      List<DecorPiece> var4 = (List<DecorPiece>)var3.get(DecorFreeBlockEntity.PIECES);
      if (var4 != null && !var4.isEmpty()) {
         ArrayList var5 = new ArrayList();

         for (DecorPiece var7 : var4) {
            var5.add(of(var7).getRenderTypes(var7.look(), var2, ModelData.EMPTY));
         }

         return ChunkRenderTypeSet.union(var5);
      } else {
         return ChunkRenderTypeSet.of(new RenderType[]{RenderType.cutout()});
      }
   }

   public TextureAtlasSprite getParticleIcon(ModelData var1) {
      List var2 = (List)var1.get(DecorFreeBlockEntity.PIECES);
      return var2 != null && !var2.isEmpty() ? of((DecorPiece)var2.get(0)).getParticleIcon(ModelData.EMPTY) : this.getParticleIcon();
   }

   public TextureAtlasSprite getParticleIcon() {
      return this.empty.getParticleIcon();
   }

   public boolean useAmbientOcclusion() {
      return false;
   }

   public boolean isGui3d() {
      return false;
   }

   public boolean usesBlockLight() {
      return false;
   }

   public boolean isCustomRenderer() {
      return false;
   }

   public ItemOverrides getOverrides() {
      return ItemOverrides.EMPTY;
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class DecorFreeModels {
      @SubscribeEvent
      public static void baked(ModifyBakingResult var0) {
         UnmodifiableIterator var1 = ((Block)FLPVDecor.FREE.get()).getStateDefinition().getPossibleStates().iterator();

         while (var1.hasNext()) {
            BlockState var2 = (BlockState)var1.next();
            var0.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(var2), (var0x, var1x) -> new DecorFreeModel(var1x));
         }
      }
   }
}
