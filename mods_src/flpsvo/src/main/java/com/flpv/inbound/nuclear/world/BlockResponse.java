package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.nuclear.model.BlastDamage;
import com.flpv.inbound.nuclear.model.BlastModel;
import com.flpv.inbound.registry.ModTags;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.TagsUpdatedEvent.UpdateCause;

public record BlockResponse(float thresholdPsi, BlockResponse.Kind kind) {
   public static final float NEVER = Float.MAX_VALUE;
   public static final float FRAGILE_PSI = 0.8F;
   public static final float PLANT_PSI = 8.0F;
   private static final float JITTER_SPAN = 0.3F;
   public static final float JITTER_MIN = 0.85F;
   public static final float JITTER_MAX = 1.1500001F;
   private static final BlockResponse NONE = new BlockResponse(Float.MAX_VALUE, BlockResponse.Kind.NONE);
   private static final BlockResponse GROUND = new BlockResponse(15.0F, BlockResponse.Kind.GROUND);
   private static final Map<BlockState, BlockResponse> CACHE = new IdentityHashMap<>();

   public static synchronized BlockResponse of(BlockState var0) {
      return CACHE.computeIfAbsent(var0, BlockResponse::classify);
   }

   public static synchronized void clearCache() {
      CACHE.clear();
      Blast.clearProps();
   }

   public static void onTagsUpdated(TagsUpdatedEvent var0) {
      if (var0.getUpdateCause() == UpdateCause.SERVER_DATA_LOAD) {
         clearCache();
      }
   }

   public boolean breaksAt(double var1, int var3) {
      return this.thresholdPsi == Float.MAX_VALUE ? false : var1 >= this.thresholdPsi * jitter(var3);
   }

   public boolean breaksAt(double var1, double var3, int var5) {
      if (this.thresholdPsi == Float.MAX_VALUE) {
         return false;
      } else {
         float var6 = jitter(var5);
         return BlastDamage.breaks(BlastModel.kpa(var1) / var6, var3 / var6, BlastModel.kpa(this.thresholdPsi));
      }
   }

   public double passes(double var1, double var3, int var5) {
      if (this.thresholdPsi == Float.MAX_VALUE) {
         return 0.0;
      } else {
         float var6 = jitter(var5);
         return BlastDamage.passes(BlastModel.kpa(var1) / var6, var3 / var6, BlastModel.kpa(this.thresholdPsi));
      }
   }

   public static float jitterAt(BlockPos var0) {
      return jitter(Mth.murmurHash3Mixer(Long.hashCode(var0.asLong())));
   }

   private static float jitter(int var0) {
      return 0.85F + 0.3F * (var0 * -1640531527 >>> 8 & 65535) / 65535.0F;
   }

   private static BlockResponse classify(BlockState var0) {
      if (!var0.isAir() && !(var0.getBlock() instanceof LiquidBlock)) {
         float var1 = var0.getBlock().defaultDestroyTime();
         if (var1 < 0.0F || var1 >= 50.0F) {
            return NONE;
         } else if (var0.is(ModTags.NUKE_GROUND)) {
            return GROUND;
         } else if (var0.is(ModTags.NUKE_FRAGILE)) {
            return new BlockResponse(0.8F, BlockResponse.Kind.BREAK);
         } else if (var0.is(ModTags.NUKE_PLANTS)) {
            return new BlockResponse(8.0F, BlockResponse.Kind.BREAK);
         } else if (var0.is(BlockTags.LEAVES)) {
            return new BlockResponse(2.0F, BlockResponse.Kind.LEAVES);
         } else if (var0.is(BlockTags.LOGS)) {
            return new BlockResponse(5.0F, BlockResponse.Kind.LOG);
         } else if (var0.is(ModTags.NUKE_LIGHT)) {
            return new BlockResponse(4.0F, BlockResponse.Kind.BREAK);
         } else if (var0.is(ModTags.NUKE_MASONRY)) {
            return new BlockResponse(12.0F, BlockResponse.Kind.BREAK);
         } else {
            Block var2 = var0.getBlock();
            float var3 = var2.defaultDestroyTime();
            if (var3 < 0.0F) {
               return NONE;
            } else if (var3 <= 0.5F) {
               return new BlockResponse(1.0F, BlockResponse.Kind.BREAK);
            } else if (var3 <= 3.0F) {
               return new BlockResponse(5.0F, BlockResponse.Kind.BREAK);
            } else if (var3 <= 6.0F) {
               return new BlockResponse(12.0F, BlockResponse.Kind.BREAK);
            } else {
               return var3 <= 9.0F ? new BlockResponse(25.0F, BlockResponse.Kind.BREAK) : NONE;
            }
         }
      } else {
         return NONE;
      }
   }

   public static enum Kind {
      NONE,
      GROUND,
      BREAK,
      LEAVES,
      LOG;
   }
}
