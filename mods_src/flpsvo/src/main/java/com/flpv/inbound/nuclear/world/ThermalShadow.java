package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.util.Terrain;
import java.util.function.IntBinaryOperator;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public final class ThermalShadow {
   private static final int SAMPLES = 16;

   private ThermalShadow() {
   }

   public static boolean visible(Level var0, Vec3 var1, Vec3 var2) {
      return visible(var1, var2, (var1x, var2x) -> Terrain.height(var0, Types.MOTION_BLOCKING, var1x, var2x));
   }

   static boolean visible(Vec3 var0, Vec3 var1, IntBinaryOperator var2) {
      for (int var3 = 1; var3 <= 16; var3++) {
         double var4 = var3 / 17.0;
         double var6 = var1.x + (var0.x - var1.x) * var4;
         double var8 = var1.y + (var0.y - var1.y) * var4;
         double var10 = var1.z + (var0.z - var1.z) * var4;
         if (var2.applyAsInt(Mth.floor(var6), Mth.floor(var10)) > var8 + 0.5) {
            return false;
         }
      }

      return true;
   }
}
