package com.flpv.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class WarbornArmorCulling {
   private static final double ALWAYS_RENDER_DISTANCE_SQ = 144.0;
   private static final double MAX_RENDER_DISTANCE_SQ = 16384.0;
   private static final double HIT_EPSILON_SQ = 0.25;
   private static final int MAX_CACHE_SIZE = 256;
   private static final Map<Integer, WarbornArmorCulling.CachedResult> CACHE = new HashMap<>();

   private WarbornArmorCulling() {
   }

   public static boolean shouldRender(LivingEntity var0) {
      return true;
   }

   private static double distanceToEntitySq(LivingEntity var0, Vec3 var1) {
      double var2 = var0.getX() - var1.x;
      double var4 = var0.getY() + var0.getBbHeight() * 0.5 - var1.y;
      double var6 = var0.getZ() - var1.z;
      return var2 * var2 + var4 * var4 + var6 * var6;
   }

   private static boolean hasVisibleBodyPoint(Minecraft var0, LivingEntity var1, Vec3 var2) {
      double var3 = var1.getX();
      double var5 = var1.getY();
      double var7 = var1.getZ();
      double var9 = Math.max(var1.getBbWidth() * 0.35, 0.18);
      double var11 = var5 + var1.getEyeHeight();
      double var13 = var5 + var1.getBbHeight() * 0.65;
      double var15 = var5 + var1.getBbHeight() * 0.35;
      return canSee(var0, var2, new Vec3(var3, var11, var7))
         || canSee(var0, var2, new Vec3(var3, var13, var7))
         || canSee(var0, var2, new Vec3(var3, var15, var7))
         || canSee(var0, var2, new Vec3(var3 + var9, var13, var7))
         || canSee(var0, var2, new Vec3(var3 - var9, var13, var7))
         || canSee(var0, var2, new Vec3(var3, var13, var7 + var9))
         || canSee(var0, var2, new Vec3(var3, var13, var7 - var9));
   }

   private static boolean canSee(Minecraft var0, Vec3 var1, Vec3 var2) {
      BlockHitResult var3 = var0.level.clip(new ClipContext(var1, var2, Block.COLLIDER, Fluid.NONE, var0.player));
      return var3.getType() == Type.MISS || var3.getLocation().distanceToSqr(var1) + 0.25 >= var2.distanceToSqr(var1);
   }

   private static void trimCache(long var0) {
      if (CACHE.size() > 256) {
         CACHE.entrySet().removeIf(var2 -> var2.getValue().gameTime + 20L < var0);
         if (CACHE.size() > 256) {
            CACHE.clear();
         }
      }
   }

   private record CachedResult(long gameTime, double cameraX, double cameraY, double cameraZ, boolean shouldRender) {
   }
}
