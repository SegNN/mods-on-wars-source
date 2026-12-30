package com.flpv.inbound.target;

import com.flpv.inbound.util.Terrain;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class Sight {
   private Sight() {
   }

   public static boolean sees(ServerPlayer var0, Entity var1) {
      return sees(var0, var0.getEyePosition(), var1);
   }

   public static boolean sees(ServerPlayer var0, Vec3 var1, Entity var2) {
      if (var2 == var0 || var2.level() != var0.level() || !var2.isAlive()) {
         return false;
      } else if (var2.isInvisibleTo(var0) || !var2.broadcastToPlayer(var0)) {
         return false;
      } else if (!within(var0, var2.position(), range(var0, var2))) {
         return false;
      } else {
         ServerLevel var3 = var0.serverLevel();
         return clear(var3, var1, var2.getEyePosition()) || clear(var3, var1, var2.getBoundingBox().getCenter());
      }
   }

   public static boolean within(ServerPlayer var0, Vec3 var1) {
      return within(var0, var1, viewRange(var0));
   }

   public static double range(ServerPlayer var0, Entity var1) {
      int var2 = var1.getType().clientTrackingRange() * 16;

      for (Entity var4 : var1.getIndirectPassengers()) {
         var2 = Math.max(var2, var4.getType().clientTrackingRange() * 16);
      }

      return Math.min(var0.server.getScaledTrackingDistance(var2), viewRange(var0));
   }

   public static int viewRange(ServerPlayer var0) {
      int var1 = Mth.clamp(var0.server.getPlayerList().getViewDistance(), 2, 32);
      return Mth.clamp(var1, 2, var1) * 16;
   }

   private static boolean within(ServerPlayer var0, Vec3 var1, double var2) {
      double var4 = var1.x - var0.getX();
      double var6 = var1.z - var0.getZ();
      return var4 * var4 + var6 * var6 <= var2 * var2;
   }

   public static boolean clear(ServerLevel var0, Vec3 var1, Vec3 var2) {
      return !Terrain.readyAlong(var0, var1, var2)
         ? false
         : var0.clip(new ClipContext(var1, var2, Block.VISUAL, Fluid.NONE, (Entity)null)).getType() == Type.MISS;
   }
}
