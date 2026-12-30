package com.flpv.inbound.nuclear.flash;

import com.flpv.inbound.nuclear.model.Fragility;
import com.flpv.inbound.nuclear.model.WorldNoise;
import com.flpv.inbound.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class FlashChar {
   public static final int LEVELS = 7;
   public static final int NONE = 0;
   public static final int CHARS = 1;
   public static final int SOOTS = 2;
   static final double CHAR_MEDIAN = 10.0;
   static final double CHAR_BETA = 0.5;
   static final double SOOT_MEDIAN = 12.0;
   static final double SOOT_BETA = 0.5;
   static final double SOOT_MAX = 0.45;
   public static final double SMOOTH = 0.85;
   public static final double GRAIN = 0.53;
   public static final int LAYER = 6;
   public static final int KEY_MASK = 8388607;
   public static final int PLACE_MASK = 1048575;

   private FlashChar() {
   }

   public static int material(BlockState var0) {
      if (!var0.isAir() && var0.canOcclude()) {
         boolean var1 = var0.is(ModTags.NUKE_CHARS);
         boolean var2 = !var1 && var0.is(ModTags.NUKE_SOOTS);
         if (!var1 && !var2) {
            return 0;
         } else if (!var0.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
            return 0;
         } else {
            return var1 ? 1 : 2;
         }
      } else {
         return 0;
      }
   }

   public static int level(double var0, int var2, double var3) {
      if (!(var0 <= 0.0) && var2 != 0) {
         double var5 = var2 == 1 ? 10.0 : 12.0;
         double var7 = var2 == 1 ? 0.5 : 0.5;
         double var9 = Fragility.cdf(Math.log(var0 / var5) / var7 + Math.max(-2.5, Math.min(2.5, var3)));
         if (var2 == 2) {
            var9 *= 0.45;
         }

         return Math.min(7, (int)Math.round(var9 * 7.0));
      } else {
         return 0;
      }
   }

   public static boolean possible(double var0, int var2) {
      return var0 > 0.0 && var2 != 0 && level(var0, var2, 2.5) > 0;
   }

   public static boolean saturated(double var0, int var2) {
      return level(var0, var2, -2.5) == level(var0, var2, 2.5);
   }

   public static double chance(WorldNoise var0, int var1, int var2, int var3, Direction var4) {
      double var5 = var0.at(var1 + 0.5 + 0.5 * var4.getStepX(), var2 + 0.5 + 0.5 * var4.getStepY(), var3 + 0.5 + 0.5 * var4.getStepZ(), 6);
      int var7 = Mth.murmurHash3Mixer(Long.hashCode(BlockPos.asLong(var1, var2, var3)) * 31 + 53 + var4.get3DDataValue());
      return 0.85 * var5 + 0.53 * Fragility.inverse(((var7 >>> 8) + 0.5) / 1.6777216E7);
   }

   public static double incidence(Vec3 var0, int var1, int var2, int var3, Direction var4) {
      double var5 = var0.x - (var1 + 0.5 + 0.5 * var4.getStepX());
      double var7 = var0.y - (var2 + 0.5 + 0.5 * var4.getStepY());
      double var9 = var0.z - (var3 + 0.5 + 0.5 * var4.getStepZ());
      double var11 = Math.sqrt(var5 * var5 + var7 * var7 + var9 * var9);
      return var11 < 1.0E-6 ? 1.0 : Math.max(0.0, (var5 * var4.getStepX() + var7 * var4.getStepY() + var9 * var4.getStepZ()) / var11);
   }

   public static Vec3 front(int var0, int var1, int var2, Direction var3) {
      return new Vec3(var0 + 0.5 + 0.55 * var3.getStepX(), var1 + 0.5 + 0.55 * var3.getStepY(), var2 + 0.5 + 0.55 * var3.getStepZ());
   }

   public static int key(int var0, int var1, int var2, Direction var3) {
      return var0 & 15 | (var2 & 15) << 4 | (var1 + 2048 & 4095) << 8 | var3.get3DDataValue() << 20;
   }

   public static int mark(int var0, int var1, int var2) {
      return var0 & 8388607 | (var1 & 7) << 23 | (var2 & 63) << 26;
   }

   public static int lx(int var0) {
      return var0 & 15;
   }

   public static int lz(int var0) {
      return var0 >> 4 & 15;
   }

   public static int y(int var0) {
      return (var0 >> 8 & 4095) - 2048;
   }

   public static Direction face(int var0) {
      return Direction.from3DDataValue(var0 >> 20 & 7);
   }

   public static int level(int var0) {
      return var0 >>> 23 & 7;
   }

   public static int hashOf(int var0) {
      return var0 >>> 26 & 63;
   }

   public static int hash(Block var0) {
      return Mth.murmurHash3Mixer(BuiltInRegistries.BLOCK.getKey(var0).hashCode()) >>> 7 & 63;
   }

   public static boolean holds(BlockState var0, int var1) {
      return material(var0) != 0 && hash(var0.getBlock()) == hashOf(var1);
   }

   public static BlockPos pos(int var0, int var1, int var2) {
      return new BlockPos(var1 << 4 | lx(var0), y(var0), var2 << 4 | lz(var0));
   }
}
