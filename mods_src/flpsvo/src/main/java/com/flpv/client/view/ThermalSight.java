package com.flpv.client.view;

import com.flpv.FLPV;
import com.mojang.blaze3d.systems.RenderSystem;
import com.tacz.guns.client.renderer.scope.ScopeThermalRenderer;
import com.tacz.guns.util.ThermalImagingHelper;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

public final class ThermalSight {
   private static final long RECHECK_MS = 120L;
   private static final int MAX_CACHED = 1024;
   private static final Int2LongOpenHashMap CHECKED = new Int2LongOpenHashMap();
   private static final MutableBlockPos POS = new MutableBlockPos();
   private static boolean broken;

   private ThermalSight() {
   }

   public static boolean hides(Entity var0, double var1, double var3, double var5) {
      if (broken) {
         return false;
      } else {
         try {
            if (!ScopeThermalRenderer.enabled() || !ThermalImagingHelper.isHeatSource(var0)) {
               return false;
            }
         } catch (LinkageError var13) {
            broken = true;
            FLPV.LOGGER.warn("[FLPV] thermal sight guard is off: {}", var13.toString());
            return false;
         }

         Minecraft var7 = Minecraft.getInstance();
         if (var7.level != null && var0 != var7.getCameraEntity()) {
            long var8 = System.nanoTime() / 1000000L;
            int var10 = var0.getId();
            if (CHECKED.containsKey(var10)) {
               long var11 = CHECKED.get(var10);
               if (var8 - (var11 >> 1) < 120L) {
                  return (var11 & 1L) != 0L;
               }
            } else if (CHECKED.size() >= 1024) {
               CHECKED.clear();
            }

            boolean var14 = !inSight(var7, var0, var1, var3, var5);
            CHECKED.put(var10, var8 << 1 | (var14 ? 1L : 0L));
            return var14;
         } else {
            return false;
         }
      }
   }

   private static boolean inSight(Minecraft var0, Entity var1, double var2, double var4, double var6) {
      double var8 = var1.getX();
      double var10 = var1.getY();
      double var12 = var1.getZ();
      double var14 = var0.options.getEffectiveRenderDistance() * 16.0;
      float var16 = RenderSystem.getShaderFogEnd();
      if (var16 > 1.0F && var16 < var14) {
         var14 = var16;
      }

      double var17 = var8 - var2;
      double var19 = var12 - var6;
      return var17 * var17 + var19 * var19 > var14 * var14
         ? false
         : built(var0, var2, var4, var6, var8, var1.getEyeY(), var12) || built(var0, var2, var4, var6, var8, var10 + 0.3, var12);
   }

   private static boolean built(Minecraft var0, double var1, double var3, double var5, double var7, double var9, double var11) {
      ClientLevel var13 = var0.level;
      LevelRenderer var14 = var0.levelRenderer;
      int var15 = Mth.floor(var1) >> 4;
      int var16 = Mth.floor(var3) >> 4;
      int var17 = Mth.floor(var5) >> 4;
      int var18 = Mth.floor(var7) >> 4;
      int var19 = Mth.floor(var9) >> 4;
      int var20 = Mth.floor(var11) >> 4;
      double var21 = var7 - var1;
      double var23 = var9 - var3;
      double var25 = var11 - var5;
      int var27 = var21 > 0.0 ? 1 : -1;
      int var28 = var23 > 0.0 ? 1 : -1;
      int var29 = var25 > 0.0 ? 1 : -1;
      double var30 = var21 == 0.0 ? Double.POSITIVE_INFINITY : 16.0 / Math.abs(var21);
      double var32 = var23 == 0.0 ? Double.POSITIVE_INFINITY : 16.0 / Math.abs(var23);
      double var34 = var25 == 0.0 ? Double.POSITIVE_INFINITY : 16.0 / Math.abs(var25);
      double var36 = var21 == 0.0 ? Double.POSITIVE_INFINITY : ((var15 + (var27 > 0 ? 1 : 0)) * 16.0 - var1) / var21;
      double var38 = var23 == 0.0 ? Double.POSITIVE_INFINITY : ((var16 + (var28 > 0 ? 1 : 0)) * 16.0 - var3) / var23;
      double var40 = var25 == 0.0 ? Double.POSITIVE_INFINITY : ((var17 + (var29 > 0 ? 1 : 0)) * 16.0 - var5) / var25;
      int var42 = Math.abs(var18 - var15) + Math.abs(var19 - var16) + Math.abs(var20 - var17);
      int var43 = var13.getMinSection();
      int var44 = var13.getMaxSection();

      while (var16 >= var43 && var16 < var44 ? var14.isChunkCompiled(POS.set(var15 << 4, var16 << 4, var17 << 4)) : var13.getChunkSource().hasChunk(var15, var17)) {
         if (var42-- <= 0) {
            return true;
         }

         if (var36 <= var38 && var36 <= var40) {
            var15 += var27;
            var36 += var30;
         } else if (var38 <= var40) {
            var16 += var28;
            var38 += var32;
         } else {
            var17 += var29;
            var40 += var34;
         }
      }

      return false;
   }
}
